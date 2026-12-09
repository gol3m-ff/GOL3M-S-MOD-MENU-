-- GOL3M'S MOD MENU - authorized sandbox-only Lua controller.
-- The host game must expose the documented `practice_api` table.
-- `command` tables are the decoded JSON sent by LuaCommandBridge.java.
local M = {}

function M.set_enabled(feature, enabled, api)
    assert(type(api) == "table", "practice_api is required")
    if feature == "head_targeting" then
        api:set_head_tracking_demo(enabled)
    elseif feature == "flight_mode" then
        api:set_flight_demo(enabled)
    elseif feature == "teleport_simulator" then
        api:set_teleport_demo(enabled)
    elseif feature == "esp_lines" then
        api:set_esp_lines_demo(enabled)
    else
        return false, "Unknown demo feature: " .. tostring(feature)
    end
    return true
end

function M.apply_setting(name, value, api)
    assert(type(api) == "table", "practice_api is required")
    if type(value) ~= "number" then
        return false, "Setting value must be a number: " .. tostring(name)
    end
    if name == "sensitivity" then
        api:set_sensitivity(value)
    elseif name == "flight_speed" then
        api:set_flight_speed(value)
    elseif name == "shot_delay_ms" then
        api:set_shot_delay_ms(value)
    else
        return false, "Unknown demo setting: " .. tostring(name)
    end
    return true
end

-- Dispatches one decoded command: {type="feature_toggle"|"setting_change", ...}
function M.handle_command(command, api)
    if type(command) ~= "table" then
        return false, "command must be a table"
    end
    if command.type == "feature_toggle" then
        return M.set_enabled(command.feature, command.enabled == true, api)
    elseif command.type == "setting_change" then
        return M.apply_setting(command.name, command.value, api)
    end
    return false, "Unknown command type: " .. tostring(command.type)
end

function M.nearest_practice_target(player_position, targets, api)
    local best, best_distance = nil, math.huge
    for _, target in ipairs(targets) do
        if target:is_alive() and target:is_practice_dummy() then
            local distance = api:distance(player_position, target:position())
            if distance < best_distance then
                best, best_distance = target, distance
            end
        end
    end
    return best
end

return M
