# GOL3M'S MOD MENU — Authorized Sandbox Prototype

This is an Android floating-panel prototype paired with example Unity practice-scene code.
It is designed for a game you own or are explicitly authorized to test. It does **not**
inject into Free Fire, inspect another process, alter memory, bypass anti-cheat, or automate
real-player combat.

## Download

Get the APK from **[Releases](../../releases/latest)** (file: `GolemsModMenu.apk`).
Requires Android 8.0 or newer. Allow "Install from unknown sources" when asked.

## Login

- Username: `ls_gol3m`
- Password: `081025`

## Project layout

- `app/src/main/AndroidManifest.xml` — overlay permission and service declaration
- `app/src/main/res/values/strings.xml` — app name
- `MainActivity.java` — login, overlay-permission step and "running" screen
- `Auth.java` — login check (PBKDF2-HMAC-SHA256, salted, 600,000 iterations)
- `LoginGuard.java` — lockout that survives closing the app
- `tools/make_auth_hash.py` — generates new login values for `Auth.java`
- `FloatingMenuService.java` — overlay lifecycle
- `Ui.java` — design tokens (colors, bundled fonts) and drawable helpers
- `MenuRenderer.java` — modern dark UI: switches, sliders with live values, reset, drag, collapse
- `FeatureController.java` — turns menu actions into JSON commands
- `ConfigManager.java` — defaults and allowed ranges (shared by UI and controller)
- `LuaCommandBridge.java` — JSON command serialization contract
- `assets/lua/feature_controller.lua` — Lua-side demo API contract
- `unity/Assets/Scripts` — Unity practice targets and demo controller
- `res/font` — bundled Inter and JetBrains Mono (licenses in `licenses/`)
- `res/mipmap-anydpi-v26`, `res/drawable` — adaptive app icon and notification icon
- `gradle/wrapper/gradle-wrapper.properties` — pins Gradle 8.9 (see Build)

## Build

1. Open this folder in Android Studio (JDK 17 recommended). Studio downloads Gradle 8.9
   from the wrapper properties. To use the command line, run `gradle wrapper` once to
   generate `gradlew` and `gradle-wrapper.jar`.
2. Allow Gradle sync to complete.
3. Build > Make Project.
4. Run on an Android 8.0+ device or emulator.
5. Open the app and log in. Then allow “Display over other apps” (and notifications on
   Android 13+). The menu starts when you return from the settings screen, and the app moves
   to the background.

### Build without Android Studio (GitHub)

1. Create a free GitHub repository and upload the **contents** of this folder to its root
   (the `.github` folder must be at the top level).
2. Open the **Actions** tab, choose **Build APK**, press **Run workflow**.
3. When it finishes, download `GolemsModMenu-debug-apk` from the run page and unzip it. The
   `.apk` inside is signed with a debug key, so it installs directly on a phone (allow
   installs from your file manager or browser when Android asks).

## Using the menu

- Drag the header to move the panel; tap the header to collapse or expand it.
- Each feature is a switch with a short description; **RESET** restores the sliders to their defaults.
- Each slider shows its live value: sensitivity 0.05–1.0, flight speed 0.1–10,
  shot delay 50–2000 ms.
- Slider values are saved and restored next time. Toggles always start off.
- While running, a notification with a **Stop** button is shown (the service is a foreground
  service, so Android is much less likely to kill the overlay). CLOSE MENU or Stop switches
  active features off and removes the window.

## Unity setup

1. Create a Unity 3D test scene and a player GameObject.
2. Add `PracticeArenaController.cs` to the player.
3. Assign the player camera and create several dummy objects with `PracticeTarget.cs`.
4. Assign each target's head anchor and add the targets to the controller array.
5. Wire the UI controls in your own Unity build to the controller methods below.
6. Keep the scene isolated from third-party games.

| Android command (JSON)                    | Unity method                          |
| ----------------------------------------- | ------------------------------------- |
| `feature_toggle` `head_targeting`         | `SetHeadTrackingDemo(bool)`           |
| `feature_toggle` `flight_mode`            | `SetFlightDemo(bool)`                 |
| `feature_toggle` `teleport_simulator`     | `SetTeleportDemo(bool)`               |
| `feature_toggle` `esp_lines`              | `SetEspLinesDemo(bool)`               |
| `setting_change` `sensitivity` (0.05–1)   | `SetSensitivity(float)` (x10 inside)  |
| `setting_change` `flight_speed` (0.1–10)  | `SetFlightSpeed(float)`               |
| `setting_change` `shot_delay_ms` (50–2000)| `SetShotDelayMs(int)`                 |

`ResetTargets()` re-enables all dummies after a run.

**ESP lines:** with the toggle on, a red line is drawn from in front of the camera to the head
anchor of every live `PracticeTarget` assigned to the controller, and it disappears when a
dummy is hit. It only knows the dummies you assign in your own scene; it cannot see or mark
anything in another app or game. For builds, assign `espLineMaterial` so the shader is not
stripped.

## Java/Lua integration

`FeatureController` builds every command with `LuaCommandBridge` and logs it (tag
`GolemDemo`). Attach a `FeatureController.CommandSink` to forward the JSON over a local
authenticated socket, JNI bridge, or an embedded Lua runtime. On the Lua side,
`handle_command(decoded_json, practice_api)` dispatches toggles and settings; the host must
provide a `practice_api` object whose methods call the Unity methods above. This sample
intentionally avoids bundling a Lua VM or pretending that Android can directly control a
separate Unity process.

## Permissions and lifecycle

The only special Android permission is `SYSTEM_ALERT_WINDOW`, granted explicitly by the
user in Android Settings. If it is missing or revoked, the service shows a message and
stops. Stop the service using CLOSE MENU. The service removes its window and disposes the
controller in `onDestroy()`.

## Notes

- Unity C# is source intended to be copied into your own Unity project; it is not part
  of the Android Gradle build.
- The foreground service uses type `specialUse` (needed on Android 14+). That is fine for
  sideloaded builds; Google Play would require a declaration for it.

## Fonts and licenses

The UI bundles **Inter** (headings and text) and **JetBrains Mono** (labels and values), both
under the SIL Open Font License. Their license files are in `licenses/`; keep them if you
redistribute the app.

## Login, icon and lifetime

- **Login:** username and password are checked with PBKDF2-HMAC-SHA256 (random salt, 600,000
  iterations), so every guess is slow, and the check runs off the UI thread. The password is
  never stored in plain text, and the typed characters are wiped from memory after the check.
- **Lockout:** every 5th wrong try locks the login (30 s, then 1 min, 2 min ... up to 1 hour).
  Tries are counted before they are checked and saved immediately, so closing or killing the
  app does not reset them. A correct login resets the counter.
- **Screen and keyboard protection:** the login screen blocks screenshots, screen recording and
  the recent-apps preview; autofill and keyboard learning are off for the fields; taps are
  ignored while another window covers the login screen.
- **Release build:** `minifyEnabled` and `shrinkResources` are on, which obfuscates the code and
  makes the login harder to read or patch. Backups are disabled.
- **Changing the login:** run `python3 tools/make_auth_hash.py`, then paste the three printed
  constants over `SALT_HEX`, `ITERATIONS` and `HASH_HEX` in `Auth.java`. Use 12 or more
  characters: a short numeric password can still be guessed quickly by anyone who has the APK.
- **Limits:** this is on-device protection. Someone with the APK file can still try guesses
  offline or modify the app. Only a login checked by a server you control closes that gap.
- **Icons:** the app icon is `res/drawable-nodpi/ic_launcher_foreground.webp` (adaptive icon);
  the floating/collapsed icon and header picture use `res/drawable-nodpi/avatar.webp`.
- **Lifetime:** the menu runs until you press **Close menu**, tap **Stop** in the notification,
  press **Stop menu and exit** in the app, or close the app from the recent-apps screen.
