package com.golem.modmenu;

import android.content.Context;
import android.util.Log;

import org.json.JSONException;

/**
 * Sandbox controller. Turns menu actions into JSON commands for an owned Unity practice scene.
 * It deliberately contains no process attachment, game injection, or external-game APIs.
 * Commands are logged and, if a {@link CommandSink} is attached, handed to it.
 */
public final class FeatureController {
    /** Receives each JSON command (local socket, JNI bridge, embedded Lua runtime, ...). */
    public interface CommandSink { void send(String json); }

    private static final String TAG = "GolemDemo";
    private final Context app;
    private final ConfigManager config;
    private CommandSink sink;
    private boolean head, flight, teleport, esp, disposed;

    FeatureController(Context context) {
        app = context.getApplicationContext();
        config = ConfigManager.load(app);
    }

    public void setCommandSink(CommandSink sink) { this.sink = sink; }
    public ConfigManager getConfig() { return config; }

    public boolean isHeadTargeting() { return head; }
    public boolean isFlightMode() { return flight; }
    public boolean isTeleportMode() { return teleport; }
    public boolean isEspLines() { return esp; }

    public void setHeadTargeting(boolean enabled) {
        head = enabled; sendFeature("head_targeting", enabled);
    }
    public void setFlightMode(boolean enabled) {
        flight = enabled; sendFeature("flight_mode", enabled);
    }
    public void setTeleportMode(boolean enabled) {
        teleport = enabled; sendFeature("teleport_simulator", enabled);
    }
    public void setEspLines(boolean enabled) {
        esp = enabled; sendFeature("esp_lines", enabled);
    }
    public void setSensitivity(float value) {
        config.sensitivity = clamp(value, ConfigManager.SENSITIVITY_MIN, ConfigManager.SENSITIVITY_MAX);
        config.save(app);
        sendSetting("sensitivity", config.sensitivity);
    }
    public void setFlightSpeed(float value) {
        config.flightSpeed = clamp(value, ConfigManager.FLIGHT_SPEED_MIN, ConfigManager.FLIGHT_SPEED_MAX);
        config.save(app);
        sendSetting("flight_speed", config.flightSpeed);
    }
    public void setShotDelay(int value) {
        config.shotDelayMs = Math.max(ConfigManager.SHOT_DELAY_MIN_MS,
                Math.min(ConfigManager.SHOT_DELAY_MAX_MS, value));
        config.save(app);
        sendSetting("shot_delay_ms", config.shotDelayMs);
    }

    private void sendFeature(String feature, boolean enabled) {
        if (disposed) return;
        try {
            dispatch(LuaCommandBridge.command(feature, enabled));
        } catch (JSONException e) {
            Log.w(TAG, "Could not build command for " + feature, e);
        }
    }

    private void sendSetting(String name, double value) {
        if (disposed) return;
        try {
            dispatch(LuaCommandBridge.setting(name, value));
        } catch (JSONException e) {
            Log.w(TAG, "Could not build setting " + name, e);
        }
    }

    private void dispatch(String json) {
        Log.d(TAG, "Sandbox command: " + json);
        if (sink != null) sink.send(json);
    }

    private float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Switches every active feature off (telling the sink), then stops all further output. */
    public void dispose() {
        if (disposed) return;
        if (head) setHeadTargeting(false);
        if (flight) setFlightMode(false);
        if (teleport) setTeleportMode(false);
        if (esp) setEspLines(false);
        disposed = true;
        sink = null;
    }
}
