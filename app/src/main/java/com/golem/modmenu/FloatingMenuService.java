package com.golem.modmenu;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Toast;

/** Owns the application overlay. Always removes the view when the service is stopped. */
public final class FloatingMenuService extends Service {
    private WindowManager windowManager;
    private MenuRenderer renderer;
    private android.view.View menuView;

    @Override public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        renderer = new MenuRenderer(this, new FeatureController(this));
        menuView = renderer.create();
        int type = android.os.Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 24;
        params.y = 120;
        try {
            windowManager.addView(menuView, params);
        } catch (SecurityException ex) {
            Toast.makeText(this, "Overlay permission was not granted.", Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        if (windowManager != null && menuView != null && menuView.isAttachedToWindow()) {
            windowManager.removeView(menuView);
        }
        if (renderer != null) renderer.dispose();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
