package com.golem.modmenu;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Runtime configuration defaults and the allowed ranges for each setting.
 * The UI and the controller both read these constants so they can never disagree.
 * Slider values are saved with SharedPreferences and restored on the next start.
 * Feature toggles are deliberately not saved: every session starts with them off.
 */
public final class ConfigManager {
    public static final float SENSITIVITY_MIN = 0.05f;
    public static final float SENSITIVITY_MAX = 1.0f;
    public static final float SENSITIVITY_DEFAULT = 0.5f;

    public static final float FLIGHT_SPEED_MIN = 0.1f;
    public static final float FLIGHT_SPEED_MAX = 10.0f;
    public static final float FLIGHT_SPEED_DEFAULT = 3.0f;

    public static final int SHOT_DELAY_MIN_MS = 50;
    public static final int SHOT_DELAY_MAX_MS = 2000;
    public static final int SHOT_DELAY_DEFAULT_MS = 500;

    private static final String PREFS = "golem_config";

    public float sensitivity = SENSITIVITY_DEFAULT;
    public float flightSpeed = FLIGHT_SPEED_DEFAULT;
    public int shotDelayMs = SHOT_DELAY_DEFAULT_MS;

    /** Loads saved values (clamped to the allowed ranges), or defaults on first run. */
    public static ConfigManager load(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        ConfigManager c = new ConfigManager();
        c.sensitivity = Math.max(SENSITIVITY_MIN, Math.min(SENSITIVITY_MAX,
                prefs.getFloat("sensitivity", SENSITIVITY_DEFAULT)));
        c.flightSpeed = Math.max(FLIGHT_SPEED_MIN, Math.min(FLIGHT_SPEED_MAX,
                prefs.getFloat("flight_speed", FLIGHT_SPEED_DEFAULT)));
        c.shotDelayMs = Math.max(SHOT_DELAY_MIN_MS, Math.min(SHOT_DELAY_MAX_MS,
                prefs.getInt("shot_delay_ms", SHOT_DELAY_DEFAULT_MS)));
        return c;
    }

    public void save(Context context) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putFloat("sensitivity", sensitivity)
                .putFloat("flight_speed", flightSpeed)
                .putInt("shot_delay_ms", shotDelayMs)
                .apply();
    }
}
