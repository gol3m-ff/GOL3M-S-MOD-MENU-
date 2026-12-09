package com.golem.modmenu;

import org.json.JSONException;
import org.json.JSONObject;

/** Serializes sandbox commands as JSON for a companion Lua runtime in the owned test game. */
public final class LuaCommandBridge {
    private static final String SOURCE = "golems_android_demo";

    private LuaCommandBridge() {}

    /** A feature on/off message, e.g. {"type":"feature_toggle","feature":"flight_mode","enabled":true}. */
    public static String command(String feature, boolean enabled) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("type", "feature_toggle");
        json.put("feature", feature);
        json.put("enabled", enabled);
        json.put("source", SOURCE);
        return json.toString();
    }

    /** A numeric setting message, e.g. {"type":"setting_change","name":"flight_speed","value":3.0}. */
    public static String setting(String name, double value) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("type", "setting_change");
        json.put("name", name);
        json.put("value", value);
        json.put("source", SOURCE);
        return json.toString();
    }
}
