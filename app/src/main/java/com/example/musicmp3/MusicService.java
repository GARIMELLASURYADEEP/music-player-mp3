package com.example.musicmp3;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;

/**
 * Foreground service for background music playback
 */
public class MusicService extends Service {
    private static final String CHANNEL_ID = "MUSICMP3_CHANNEL";
    private static final int NOTIFICATION_ID = 1;
    private final IBinder binder = new MusicBinder();
    private MusicPlayerManager playerManager;
    private NotificationManager notificationManager;

    public class MusicBinder extends Binder {
        MusicService getService() {
            return MusicService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        playerManager = MusicPlayerManager.getInstance(this);
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            if (action != null) {
                switch (action) {
                    case "PLAY_PAUSE":
                        if (playerManager.isPlaying()) {
                            playerManager.pause();
                        } else {
                            playerManager.resume();
                        }
                        updateNotification();
                        break;
                    case "NEXT":
                        playerManager.playNext();
                        updateNotification();
                        break;
                    case "PREV":
                        playerManager.playPrevious();
                        updateNotification();
                        break;
                }
            }
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Music Player",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Music playback controls");
            notificationManager.createNotificationChannel(channel);
        }
    }

    public void startForegroundService() {
        startForeground(NOTIFICATION_ID, createNotification());
    }

    public void updateNotification() {
        notificationManager.notify(NOTIFICATION_ID, createNotification());
    }

    private Notification createNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        Intent playPauseIntent = new Intent(this, MusicService.class);
        playPauseIntent.setAction("PLAY_PAUSE");
        PendingIntent playPausePending = PendingIntent.getService(
                this, 0, playPauseIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent nextIntent = new Intent(this, MusicService.class);
        nextIntent.setAction("NEXT");
        PendingIntent nextPending = PendingIntent.getService(
                this, 0, nextIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent prevIntent = new Intent(this, MusicService.class);
        prevIntent.setAction("PREV");
        PendingIntent prevPending = PendingIntent.getService(
                this, 0, prevIntent, PendingIntent.FLAG_IMMUTABLE);

        Song currentSong = playerManager.getCurrentSong();
        String title = currentSong != null ? currentSong.getTitle() : "No song playing";
        String text = playerManager.isPlaying() ? "Playing" : "Paused";

        int playPauseIcon = playerManager.isPlaying() ?
                android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play;

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pendingIntent)
                .addAction(android.R.drawable.ic_media_previous, "Previous", prevPending)
                .addAction(playPauseIcon, "Play/Pause", playPausePending)
                .addAction(android.R.drawable.ic_media_next, "Next", nextPending)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (playerManager != null) {
            playerManager.releaseMediaPlayer();
        }
    }
}

