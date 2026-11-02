# Permission Analysis: TapTap Custom – Realme Edition

This document provides a comprehensive security and necessity audit of every permission declared in the original TapTap repository, mapped against the operational requirements of Realme UI 7.0 (Android 15) on the Realme Narzo 70 Turbo 5G.

---

## Permission Summary Table

| Permission | Category | Component | Essential? | Risk Level | Action / Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | System Overlay | `TapTapAction`, `WakeUpActivity` | Optional* | High | **Kept with fallbacks** (Needed for direct activity start without UI interaction) |
| `FOREGROUND_SERVICE` | Background Execution | `TapTapForegroundService` | **Yes** | Low | **Retained** (Required for continuous gesture sensing) |
| `FOREGROUND_SERVICE_SPECIAL_USE`| Android 14+ FGS Type | `TapTapForegroundService` | **Yes** | Low | **Retained** (Mandatory for Android 14+ background sensor services) |
| `POST_NOTIFICATIONS` | Notifications | `TapTapForegroundService`, Actions | **Yes** | Low | **Retained** (Mandatory for Android 13+ foreground service status) |
| `HIGH_SAMPLING_RATE_SENSORS` | Sensors | `TapTapGestureSensorImpl` | **Yes** | Low | **Retained** (Required on Android 12+ for 200Hz IMU sampling) |
| `android.hardware.sensor.accelerometer` | Hardware Feature | Columbus IMU Pipeline | **Yes** | Low | **Retained** (Required sensor) |
| `RECEIVE_BOOT_COMPLETED` | Boot Autostart | `TapTapServiceStartReceiver` | **Yes** | Low | **Retained** (Enables service auto-start after device reboot) |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Battery Management | `SettingsBatteryViewModel` | **Yes** | Medium | **Retained** (Allows requesting exclusion from aggressive battery killer) |
| `QUERY_ALL_PACKAGES` | Package Visibility | App Picker / Action Config | Optional | High | **Hardened** (Added specific `<queries>` for Smart Expense; retained for app selector) |
| `REQUEST_INSTALL_PACKAGES` | Package Installer | Legacy GitHub Updater | **No** | High | **REMOVED** (Insecure; app updates are user-managed or signed APK side-loaded) |
| `READ_LOGS` | System Logs | Google Pixel Native Mode | **No** | High | **REMOVED** (Realme UI 7.0 does not emit Pixel Quick Tap logs; unnecessary risk) |
| `WRITE_SETTINGS` | System Settings | System Settings Actions | Optional | High | **Retained as optional** (Only requested if user assigns system setting action) |
| `CAMERA` | Hardware | `LaunchCameraAction`, Flashlight | Optional | Medium | **Retained as optional** (Used only for flashlight toggle / camera action) |
| `VIBRATE` | Feedback | `HapticClickFeedback` | **Yes** | Low | **Retained** (Haptic confirmation upon successful back-tap) |
| `ACCESS_NOTIFICATION_POLICY`| DND Control | `DoNotDisturbAction` | Optional | Medium | **Retained as optional** (Only requested if user creates DND toggle action) |
| `READ_PHONE_STATE` | Phone Calls | Call Gates / Call Actions | Optional | Medium | **Retained as optional** (Used to suppress back tap during active call) |
| `ANSWER_PHONE_CALLS` | Phone Calls | `AcceptCallAction` | Optional | Medium | **Retained as optional** (Used only if user configures call answer action) |
| `SET_ALARM` | System Alarm | Alarm Actions | Optional | Low | **Retained as optional** |
| `INTERNET` | Network | Updates / Phone Specs | **No** | Medium | **Hardened / Isolated** (Telemetry disabled; local-only execution prioritized) |
| `ACCESS_NETWORK_STATE` | Network | Connectivity Checks | **No** | Low | **Retained for network state checks if user triggers web actions** |
| `net.dinglisch.android.tasker.PERMISSION_RUN_TASKS` | Integration | Tasker Integration | Optional | Low | **Retained for Tasker users** |

---

## Detailed Evaluation of Sensitive Permissions

### 1. `SYSTEM_ALERT_WINDOW` ("Display over other apps")
- **Why it was requested**: Starting in Android 10 and reinforced in Android 11–15, background activity launches (BAL) from a background process or foreground service without an active window are blocked. In the original TapTap codebase, `Settings.canDrawOverlays(context)` was used to bypass BAL so `context.startActivity()` would work.
- **Is it required for gesture detection?**: **NO.** Gesture detection relies solely on `SensorManager` accelerometer and gyroscope events within `TapTapForegroundService`. Sensors function independently of overlay permissions.
- **Realme UI 7.0 Behavior**: On Android 13/14/15, sideloaded applications receive the `RESTRICTED_APP` attribute, which disables the toggle in the Android system settings.
- **Handling**:
  - The application provides instructions for navigating to `App Info -> [Three Dots] -> Allow restricted settings`.
  - Fallback mechanisms are implemented: if overlay is missing, the service can route launches via the enabled `AccessibilityService` or post a high-priority Heads-Up Notification that allows the user to tap directly into the activity without violating Android BAL constraints.

### 2. `REQUEST_INSTALL_PACKAGES`
- **Why it was requested**: The upstream repository contained an in-app updater that downloaded new GitHub releases and called `PackageInstaller` to self-update.
- **Vulnerability**: Granting `REQUEST_INSTALL_PACKAGES` to background-running gesture apps creates an arbitrary APK installation vector if any network request or download cache is tampered with.
- **Decision**: **REMOVED**. The customized Realme Edition APK is installed and maintained directly by the user via ADB, local package installer, or CI.

### 3. `READ_LOGS`
- **Why it was requested**: Required solely for Google Pixel devices running "Native Mode" (monitoring `logcat` for Columbus gesture events triggered by Google's proprietary system service).
- **Vulnerability**: Allows reading system-wide log messages, which can expose sensitive user information or tokens printed by other apps.
- **Decision**: **REMOVED**. Realme UI 7.0 (ColorOS based) runs on a MediaTek Dimensity 7050 platform and has no Pixel Quick Tap service. Retaining `READ_LOGS` provides zero benefit while exposing a critical privacy flag during static analysis.

### 4. `QUERY_ALL_PACKAGES`
- **Why it was requested**: Used to populate the app selection list in the UI when the user selects "Launch App" from all installed applications.
- **Vulnerability**: Exposes the entire installed application catalog to the app.
- **Decision**: **HARDENED**.
  - Added specific `<queries>` elements for `com.smartexpense`, `com.smartexpense.debug`, and `com.example.smartexpense`.
  - Added explicit launcher intent queries (`android.intent.action.MAIN` with `CATEGORY_LAUNCHER`).
  - Retained `QUERY_ALL_PACKAGES` exclusively for the general app picker feature, but ensured no package inventory is ever transmitted off the device.

### 5. `INTERNET` and Network Telemetry
- **Why it was requested**: Used by `UpdateRepository` (polling GitHub releases) and `PhoneSpecsRepository` (querying device hardware profiles).
- **Vulnerability**: Exposing device specifications and model strings to remote endpoints.
- **Decision**: **DISABLED EXTERNAL TRANSMISSION**.
  - All hardware profile mappings for the Realme Narzo 70 Turbo 5G are embedded locally in code.
  - Telemetry and automatic update polling are disabled. Configuration is stored strictly in local Room and Encrypted SharedPreferences.
