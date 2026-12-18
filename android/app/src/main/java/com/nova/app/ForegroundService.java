package com.nova.app;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;

public class ForegroundService extends Service {
  private static final String CHANNEL_ID = "nova_keepalive";
  private static final int NOTIF_ID = 7701;

  @Override
  public void onCreate() {
    super.onCreate();
    createChannel();
    Notification n = new NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle("NOVA")
      .setContentText("Приложение работает в фоне")
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setOngoing(true)
      .build();
    startForeground(NOTIF_ID, n);
  }

  private void createChannel() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null && nm.getNotificationChannel("call") == null) {
          NotificationChannel callCh = new NotificationChannel("call", "Входящие звонки", NotificationManager.IMPORTANCE_HIGH);
          callCh.setDescription("Звонки NOVA");
          callCh.enableVibration(true);
          callCh.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
          nm.createNotificationChannel(callCh);
        }
      }
    } catch (Exception e) { }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "NOVA keepalive", NotificationManager.IMPORTANCE_LOW);
      NotificationManager nm = getSystemService(NotificationManager.class);
      if (nm != null) nm.createNotificationChannel(ch);
    }
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }

  @Override
  public IBinder onBind(Intent intent) { return null; }

  public static void showIncomingCall(Context ctx, String from, String room, boolean video) {
    try {
      Intent full = new Intent(ctx, MainActivity.class);
      full.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
      full.putExtra("nova_call", true);
      full.putExtra("nova_from", from);
      full.putExtra("nova_room", room);
      full.putExtra("nova_video", video);
      PendingIntent pi = PendingIntent.getActivity(ctx, 8801, full, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

      Notification n = new NotificationCompat.Builder(ctx, "call")
        .setContentTitle("Входящий звонок")
        .setContentText("от " + from)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setFullScreenIntent(pi, true)
        .setAutoCancel(true)
        .build();
      NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) nm.notify(8801, n);
    } catch (Exception e) { }
  }
}
