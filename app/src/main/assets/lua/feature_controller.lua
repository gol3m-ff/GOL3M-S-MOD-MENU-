-- GOL3M'S MOD MENU - authorized sandbox-only Lua controller.
-- The host game must expose the documented `practice_api` table.
local M = {}

function M.set_enabled(feature, enabled, api)
    assert(type(api) == "table", "practice_api is required")
    if feature == "head_targeting" then
        api:set_head_tracking_demo(enabled)
    elseif feature == "flight_mode" then
        api:set_flight_demo(enabled)
    elseif feature == "teleport_simulator" then
        api:set_teleport_demo(enabled)
    else
        return false, "Unknown demo feature: " .. tostring(feature)
    end
    return true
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
