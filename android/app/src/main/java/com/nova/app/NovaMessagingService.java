package com.nova.app;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class NovaMessagingService extends FirebaseMessagingService {
  @Override
  public void onMessageReceived(RemoteMessage msg) {
    try {
      if (msg == null) return;
      if (msg.getData() != null && "call".equals(msg.getData().get("type"))) {
        String from = msg.getData().get("from");
        String room = msg.getData().get("room");
        boolean video = "1".equals(msg.getData().get("video")) || "true".equals(msg.getData().get("video"));
        ForegroundService.showIncomingCall(getApplicationContext(), from == null ? "" : from, room == null ? "" : room, video);
      }
    } catch (Exception e) { }
  }

  @Override
  public void onNewToken(String token) {
    super.onNewToken(token);
  }
}
