package com.nova.app;


import android.graphics.Color;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.activity.EdgeToEdge;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.getcapacitor.BridgeActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

public class MainActivity extends BridgeActivity {
    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_REQ = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    try { handleNovaCall(getIntent()); } catch (Exception e) { }
    try {
      Intent svcIntent = new Intent(this, ForegroundService.class);
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) startForegroundService(svcIntent);
      else startService(svcIntent);
    } catch (Exception e) { }
    try {
      WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
      getWindow().setStatusBarColor(Color.TRANSPARENT);
      getWindow().setNavigationBarColor(Color.TRANSPARENT);
      WindowInsetsControllerCompat c = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
      c.setAppearanceLightStatusBars(false);
      c.setAppearanceLightNavigationBars(false);
    } catch (Exception e) { }
        EdgeToEdge.enable(this);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA}, 1);
        }
        WebView webView = getBridge().getWebView();
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                request.grant(request.getResources());
            }
            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback, FileChooserParams params) {
                filePathCallback = callback;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(i, "Выбери фото"), FILE_REQ);
                return true;
            }
        });
        webView.addJavascriptInterface(new NovaBridge(), "NovaBridge");
      webView.loadUrl("file:///android_asset/public/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == RC_GOOGLE) { handleGoogleResult(data); return; }
      if (requestCode == FILE_REQ) {
            if (filePathCallback != null) {
                Uri[] results = null;
                if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                    results = new Uri[]{ data.getData() };
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    try { handleNovaCall(intent); } catch (Exception e) { }
  }

  private void handleNovaCall(Intent intent) {
    try {
      if (intent == null) return;
      if (!intent.getBooleanExtra("nova_call", false)) return;
      final String from = intent.getStringExtra("nova_from");
      final String room = intent.getStringExtra("nova_room");
      final boolean video = intent.getBooleanExtra("nova_video", false);
      runOnUiThread(new Runnable() {
        @Override public void run() {
          try {
            String js = "window.__showCallFromPush && window.__showCallFromPush({from:'" + from + "', room:'" + room + "', video:" + video + "})";
            if (getBridge() != null && getBridge().getWebView() != null) getBridge().getWebView().evaluateJavascript(js, null);
          } catch (Exception e) { }
        }
      });
    } catch (Exception e) { }
  }

  // === Google Sign-In (native) ===
  private static final int RC_GOOGLE = 8912;
  private static final String GOOGLE_WEB_CLIENT_ID = "884062066684-dj46nsa2lu5n920h4iakfhl70sp46ha3.apps.googleusercontent.com";
  private GoogleSignInClient googleClient;

  public void startGoogleSignIn() {
    try {
      GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(GOOGLE_WEB_CLIENT_ID)
        .requestEmail()
        .build();
      googleClient = GoogleSignIn.getClient(this, gso);
      startActivityForResult(googleClient.getSignInIntent(), RC_GOOGLE);
    } catch (Exception e) {
      sendGoogleResult(null, "init err: " + e.getMessage());
    }
  }

  private void sendGoogleResult(String token, String err) {
    try {
      final String js;
      if (token != null) js = "window.__onGoogleToken && window.__onGoogleToken('" + token.replace("'", "") + "')";
      else js = "window.__onGoogleError && window.__onGoogleError('" + (err == null ? "" : err.replace("'", "")) + "')";
      runOnUiThread(new Runnable() { @Override public void run() {
        try { if (getBridge() != null && getBridge().getWebView() != null) getBridge().getWebView().evaluateJavascript(js, null); } catch (Exception e) { }
      }});
    } catch (Exception e) { }
  }

  private void handleGoogleResult(Intent data) {
    try {
      Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
      GoogleSignInAccount acc = task.getResult(ApiException.class);
      String idToken = acc != null ? acc.getIdToken() : null;
      if (idToken != null) sendGoogleResult(idToken, null);
      else sendGoogleResult(null, "no idToken");
    } catch (ApiException e) {
      sendGoogleResult(null, "ApiException " + e.getStatusCode());
    } catch (Exception e) {
      sendGoogleResult(null, e.getMessage());
    }
  }

  public class NovaBridge {
    @android.webkit.JavascriptInterface
    public void googleSignIn() {
      runOnUiThread(new Runnable() { @Override public void run() { startGoogleSignIn(); } });
    }
  }
}
