package com.golem.modmenu;

import android.content.Context;
import android.util.Log;

/**
 * Safe demo controller. Emits named events for an owned Unity practice scene;
 * it deliberately contains no process attachment, game injection, or external-game APIs.
 */
public final class FeatureController {
    private static final String TAG = "GolemDemo";
    private final Context app;
    private final ConfigManager config = new ConfigManager();
    private boolean head, flight, teleport, disposed;

    FeatureController(Context context) { app = context.getApplicationContext(); }

    public void setHeadTargeting(boolean enabled) {
        head = enabled; emit("head_targeting", enabled);
    }
    public void setFlightMode(boolean enabled) {
        flight = enabled; emit("flight_mode", enabled);
    }
    public void setTeleportMode(boolean enabled) {
        teleport = enabled; emit("teleport_simulator", enabled);
    }
    public void setSensitivity(float value) {
        config.sensitivity = clamp(value, 0.05f, 1f);
        Log.d(TAG, "Sensitivity=" + config.sensitivity);
    }
    public void setFlightSpeed(float value) {
        config.flightSpeed = clamp(value, 0.1f, 10f);
        Log.d(TAG, "Flight speed=" + config.flightSpeed);
    }
    public void setShotDelay(int value) {
        config.shotDelayMs = Math.max(50, Math.min(2000, value));
        Log.d(TAG, "Shot delay=" + config.shotDelayMs);
    }
    private void emit(String feature, boolean enabled) {
        if (!disposed) Log.i(TAG, "Sandbox event: " + feature + "=" + enabled);
    }
    private float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
    public void dispose() {
        disposed = true; head = flight = teleport = false;
    }
}
