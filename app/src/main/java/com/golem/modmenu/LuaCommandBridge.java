package com.golem.modmenu;

import org.json.JSONException;
import org.json.JSONObject;

/** Serializes safe feature commands as JSON for a companion Lua runtime in the owned test game. */
public final class LuaCommandBridge {
    private LuaCommandBridge() {}
    public static String command(String feature, boolean enabled) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("type", "feature_toggle");
        json.put("feature", feature);
        json.put("enabled", enabled);
        json.put("source", "golems_android_demo");
        return json.toString();
    }
}
