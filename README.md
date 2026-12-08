# GOL3M'S MOD MENU — Authorized Sandbox Prototype

This is an Android floating-panel prototype paired with example Unity practice-scene code.
It is designed for a game you own or are explicitly authorized to test. It does **not**
inject into Free Fire, inspect another process, alter memory, bypass anti-cheat, or automate
real-player combat.

## Project layout

- `app/src/main/AndroidManifest.xml` — overlay permission and service declaration
- `MainActivity.java` — permission request and launcher screen
- `FloatingMenuService.java` — overlay lifecycle
- `MenuRenderer.java` — black/crimson UI, toggles and sliders
- `FeatureController.java` — sandbox event controller
- `ConfigManager.java` — runtime tuning defaults
- `LuaCommandBridge.java` — JSON command serialization contract
- `assets/lua/feature_controller.lua` — Lua-side demo API contract
- `unity/Assets/Scripts` — Unity practice targets and demo controller

## Build

1. Open this folder in Android Studio (JDK 17 recommended).
2. Allow Gradle sync to complete.
3. Build > Make Project.
4. Run on an Android 8.0+ device or emulator.
5. Tap **ENABLE FLOATING MENU** and grant the Android overlay permission.

## Unity setup

1. Create a Unity 3D test scene and a player GameObject.
2. Add `PracticeArenaController.cs` to the player.
3. Assign the player camera and create several dummy objects with `PracticeTarget.cs`.
4. Assign each target's head anchor and add the targets to the controller array.
5. Wire the UI controls in your own Unity build to `SetHeadTrackingDemo`,
   `SetFlightDemo`, and `SetTeleportDemo`.
6. Keep the scene isolated from third-party games.

## Java/Lua integration

`LuaCommandBridge.command(feature, enabled)` provides a JSON message contract.
In a production owned-game build, send that JSON over a local authenticated socket,
JNI bridge, or an embedded Lua runtime. The Lua module expects the host to provide a
`practice_api` object. This sample intentionally avoids bundling a Lua VM or pretending
that Android can directly control a separate Unity process.

## Permissions and lifecycle

The only special Android permission is `SYSTEM_ALERT_WINDOW`, granted explicitly by the
user in Android Settings. Stop the service using CLOSE MENU. The service removes its
window and disposes the controller in `onDestroy()`.

## Notes

- The UI is a prototype; sliders currently update runtime settings/logs.
- Unity C# is source intended to be copied into your own Unity project; it is not part
  of the Android Gradle build.
- Validate overlay behavior on target Android versions and add foreground-service
  handling if you later need a persistent overlay under modern Android background limits.
