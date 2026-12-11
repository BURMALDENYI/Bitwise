package com.flacplay.player;

import android.R;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

public class PlayerService extends Service {
    static volatile Bitmap cover;
    static volatile long dur;
    static volatile PlayerService inst;
    static volatile boolean playing;
    static volatile long position;
    boolean fg;
    MediaSession ms;
    PowerManager.WakeLock wake;
    static volatile String title = "";
    static volatile String sub = "";
    static volatile float spd = 1.0f;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
        try {
            if (I18n.index() == 0) {
                String lg = getSharedPreferences("ui", 0).getString("lang", null);
                if (lg != null) I18n.setCode(lg);
            }
        } catch (Throwable ignored) {}
        ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel("bw", Tx.t("channel_playback"), 2));
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Bitwise:playback");
            wake.setReferenceCounted(false);
        } catch (Throwable th) {
            Log.w("PlayerService", "wakelock unavailable", th);
        }
        this.ms = new MediaSession(this, "Bitwise");
        this.ms.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                PlayerService.this.cmd(4);
            }

            @Override
            public void onPause() {
                PlayerService.this.cmd(5);
            }

            @Override
            public void onSkipToNext() {
                PlayerService.this.cmd(2);
            }

            @Override
            public void onSkipToPrevious() {
                PlayerService.this.cmd(0);
            }

            @Override
            public void onStop() {
                PlayerService.this.cmd(3);
            }

            @Override
            public void onSeekTo(long j) {
                MainActivity mainActivity = MainActivity.inst;
                if (mainActivity != null) {
                    mainActivity.seekToMs(j);
                }
            }
        });
        this.ms.setActive(true);
    }

    void cmd(int i) {
        MainActivity mainActivity = MainActivity.inst;
        if (mainActivity != null) {
            mainActivity.mediaCmd(i);
        }
    }

    /** Wake lock держим только пока реально играет музыка. */
    void updateWake() {
        try {
            if (wake == null) return;
            if (playing) {
                if (!wake.isHeld()) wake.acquire(6 * 60 * 60 * 1000L); // страховка: максимум 6 часов
            } else if (wake.isHeld()) {
                wake.release();
            }
        } catch (Throwable th) {
            Log.w("PlayerService", "wakelock", th);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int i, int i2) {
        String action = intent == null ? null : intent.getAction();
        if (action != null) {
            if (MainActivity.inst == null) {
                // плеера (Activity) уже нет — кнопкам некому отвечать, не держим пустое уведомление
                stopSelfClean();
                return 2;
            }
            if (action.equals("prev")) {
                cmd(0);
            } else if (action.equals("toggle")) {
                cmd(1);
            } else if (action.equals("next")) {
                cmd(2);
            } else if (action.equals("stop")) {
                cmd(3);
                stopSelfClean();
            }
        } else {
            refresh();
        }
        return 2;
    }

    void stopSelfClean() {
        playing = false;
        updateWake();
        this.fg = false;
        try { stopForeground(true); } catch (Throwable th) {}
        stopSelf();
    }

    public void post() {
        refresh();
    }

    void refresh() {
        try {
            MediaMetadata.Builder mb = new MediaMetadata.Builder().putString("android.media.metadata.TITLE", title).putString("android.media.metadata.ARTIST", sub).putLong("android.media.metadata.DURATION", dur);
            // Обложка в метаданных сессии: именно её Android показывает крупно на экране блокировки
            // и в шторке (раньше там растягивалась маленькая иконка уведомления -> мыло).
            Bitmap art = cover;
            if (art != null && art.getWidth() > 1) {
                mb.putBitmap("android.media.metadata.ALBUM_ART", art);
                mb.putBitmap("android.media.metadata.ART", art);
            }
            this.ms.setMetadata(mb.build());
            this.ms.setPlaybackState(new PlaybackState.Builder().setActions(823L).setState(playing ? 3 : 2, position, playing ? spd : 0.0f).build());
            Notification notificationBuild = build();
            if (this.fg) {
                ((NotificationManager) getSystemService("notification")).notify(1, notificationBuild);
            } else {
                if (Build.VERSION.SDK_INT >= 29) {
                    startForeground(1, notificationBuild, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                } else {
                    startForeground(1, notificationBuild);
                }
                this.fg = true;
            }
        } catch (Throwable th) {
            Log.w("PlayerService", "refresh failed", th);
        }
        updateWake();
    }

    Notification build() {
        int i = R.drawable.ic_media_play;
        Notification.Builder contentIntent = new Notification.Builder(this, "bw").setSmallIcon(R.drawable.ic_media_play).setContentTitle(title).setContentText(sub).setOngoing(playing).setShowWhen(false).setVisibility(1).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class).addFlags(805306368), 67108864));
        Bitmap bitmap = cover;
        if (bitmap != null && bitmap.getWidth() > 1) {
            contentIntent.setLargeIcon(bitmap);
        }
        contentIntent.addAction(act("prev", R.drawable.ic_media_previous, Tx.t("notif_prev"), 1));
        if (playing) {
            i = R.drawable.ic_media_pause;
        }
        contentIntent.addAction(act("toggle", i, playing ? I18n.t(17) : I18n.t(16), 2));
        contentIntent.addAction(act("next", R.drawable.ic_media_next, Tx.t("notif_next"), 3));
        contentIntent.addAction(act("stop", R.drawable.ic_menu_close_clear_cancel, Tx.t("notif_stop"), 4));
        contentIntent.setStyle(new Notification.MediaStyle().setMediaSession(this.ms.getSessionToken()).setShowActionsInCompactView(0, 1, 2));
        return contentIntent.build();
    }

    Notification.Action act(String str, int i, String str2, int i2) {
        return new Notification.Action.Builder(Icon.createWithResource(this, i), str2, PendingIntent.getService(this, i2, new Intent(this, PlayerService.class).setAction(str), 201326592)).build();
    }

    @Override
    public void onDestroy() {
        inst = null;
        playing = false;
        updateWake();
        try {
            this.ms.release();
        } catch (Throwable th) {
        }
        super.onDestroy();
    }
}
