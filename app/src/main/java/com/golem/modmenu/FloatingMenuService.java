package com.golem.modmenu;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

/**
 * Owns the application overlay and runs as a foreground service (with a notification that has a
 * Stop button) so Android is much less likely to kill it in the background.
 * Always removes the view when the service is stopped.
 */
public final class FloatingMenuService extends Service {
    static final String ACTION_STOP = "com.golem.modmenu.action.STOP";
    private static final String CHANNEL_ID = "golem_overlay";
    private static final int NOTIFICATION_ID = 1;

    private static volatile boolean running;

    private WindowManager windowManager;
    private MenuRenderer renderer;
    private View menuView;
    private boolean viewAdded;

    @Override public void onCreate() {
        super.onCreate();
        // startForegroundService() requires startForeground() promptly, so do it first.
        startAsForeground();
        if (!Settings.canDrawOverlays(this)) {
            denyAndStop();
            return;
        }
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        renderer = new MenuRenderer(this, new FeatureController(this));
        menuView = renderer.create();

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 24;
        params.y = 120;
        renderer.bindWindow(windowManager, params);
        try {
            windowManager.addView(menuView, params);
            viewAdded = true;
            running = true;
        } catch (SecurityException | WindowManager.BadTokenException ex) {
            // Thrown when the overlay permission is missing or was revoked.
            denyAndStop();
        }
    }

    private void startAsForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_ID, "Floating menu", NotificationManager.IMPORTANCE_LOW));

        Intent stop = new Intent(this, FloatingMenuService.class).setAction(ACTION_STOP);
        PendingIntent stopIntent = PendingIntent.getService(this, 0, stop,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Action stopAction = new Notification.Action.Builder(
                Icon.createWithResource(this, R.drawable.ic_stat_menu),
                "Stop", stopIntent).build();
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_menu)
                .setContentTitle("GOL3M'S MOD MENU")
                .setContentText("Sandbox menu is running")
                .setOngoing(true)
                .addAction(stopAction)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void denyAndStop() {
        Toast.makeText(this, "Overlay permission was not granted.", Toast.LENGTH_LONG).show();
        stopSelf();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) stopSelf();
        return START_NOT_STICKY;
    }

    /** True while the floating menu window is showing. */
    static boolean isRunning() { return running; }

    /** The app window was closed (swiped away from recents): take the menu down with it. */
    @Override public void onTaskRemoved(Intent rootIntent) {
        stopSelf();
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        running = false;
        if (viewAdded) {
            try {
                windowManager.removeView(menuView);
            } catch (IllegalArgumentException ignored) {
                // Already removed by the system.
            }
            viewAdded = false;
        }
        if (renderer != null) renderer.dispose();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
