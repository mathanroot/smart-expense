# Walkthrough: TapTap Custom – Realme Edition

Customized the open-source TapTap application for **Realme UI 7.0 (Android 15)** on the **Realme Narzo 70 Turbo 5G**, resolved overlay permission barriers, implemented robust double-tap and triple-tap gesture discrimination, conducted a comprehensive OWASP MASVS security audit, and integrated configurable launching for the Smart Expense Tracker APK.

---

## 1. Key Accomplishments by Major Phase

### Phase 1: Repository Inspection & Toolchain Setup
- Preserved the multi-project architecture: `:app`, `:columbus`, `:samsung`, `:shared`, `:systemstubs`.
- Preserved AGP 8.7.1, Gradle 8.9 wrapper, Kotlin 2.0.21, and Java 17 compatibility.
- Configured purely for command-line toolchain on Linux Mint and Cloud Build—**no Android Studio required**.

### Phase 2: OWASP MASVS Security & Permission Audit
- Generated two in-depth security documentation artifacts:
  - [security-audit.md](file:///home/mathankumar/private/expense%20app/TapTap-master/security-audit.md)
  - [permission-analysis.md](file:///home/mathankumar/private/expense%20app/TapTap-master/permission-analysis.md)
- **Eliminated High-Risk Permissions**:
  - Removed `REQUEST_INSTALL_PACKAGES` (removed legacy auto-update APK attack surface).
  - Removed `READ_LOGS` (unnecessary risk; Google Pixel Columbus logcat snooping is irrelevant on Realme UI).
- **Hardened Broadcast IPC**:
  - Added custom signature permission `com.kieronquinn.app.taptap.permission.CONTROL_SERVICE`.
  - Guarded `TapTapServiceStartReceiver` and `TapTapServiceStopReceiver` against rogue broadcast injection.
  - Separated system boot handling into [TapTapBootReceiver.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/receivers/TapTapBootReceiver.kt).
- **Hardened Package Visibility**:
  - Added explicit `<queries>` blocks in [AndroidManifest.xml](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/AndroidManifest.xml) for `com.smartexpense`, `com.smartexpense.debug`, and `com.example.smartexpense`.
- **Enforced Component Security**:
  - Added explicit `android:exported="false"` to `WakeUpActivity`, `UnlockDeviceActivity`, `FlashlightToggleActivity`, `CrashReportingActivity`, `TapTapForegroundService`, and `ReachabilityActivity`.

### Phase 3 & 4: Overlay & Realme UI 7.0 Compatibility
- **Decoupled Gesture Sensing from Overlay**:
  - Clarified and resolved that IMU accelerometer/gyroscope gesture sensing operates in the foreground service and *does not require overlay permission*.
  - Updated [TapTapAction.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/actions/TapTapAction.kt) and [ActionsRepository.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/repositories/actions/ActionsRepository.kt) so that having `TapTapAccessibilityService` enabled allows activity execution without forcing overlay requirements.
- **Created [RealmeOverlayHelper.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/utils/realme/RealmeOverlayHelper.kt)**:
  - Multi-tier safe navigation: catches `ActivityNotFoundException` and falls back from `ACTION_MANAGE_OVERLAY_PERMISSION` to `ACTION_APPLICATION_DETAILS_SETTINGS`.
  - Interactive guidance explaining how to unblock Android 13/14/15 **"Restricted settings"** on sideloaded APKs (`Settings -> Apps -> App management -> TapTap -> [3 dots] -> Allow restricted settings`).
- **Created [RealmeCompatibilityHelper.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/utils/realme/RealmeCompatibilityHelper.kt)**:
  - Verifies exact states (Granted, Not granted, Restricted by system, Needs manual configuration) for Background Service, Battery Optimization, Overlay, Notifications, Auto-Start, and Expense Tracker installation.

### Phase 5: Gesture Detection & Timing Improvements
- **Fixed the Double/Triple Tap Window Stalling Bug**:
  - In [TapTapTapRT.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/sensors/TapTapTapRT.kt), converted tap detection into a deterministic counter with `mMinTimeGapNs` (100ms) debounce.
  - In [TapTapGestureSensorImpl.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/sensors/TapTapGestureSensorImpl.kt), implemented a 320ms window dispatcher:
    - If user double-taps and stops, double-tap triggers reliably when the window expires without needing a 3rd tap.
    - If user taps a 3rd time within 320ms, the pending double-tap is canceled and triple-tap triggers immediately.
  - Added a 500ms post-gesture cooldown to prevent false-positive re-triggering from vibration reverberations.

### Phase 6: Smart Expense APK Launch Integration
- **Created [LaunchSmartExpenseAction.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/actions/custom/LaunchSmartExpenseAction.kt)**:
  - **Double Back Tap** → Launches Quick Expense Entry (`presentation.quickentry.QuickEntryActivity` / `QuickExpenseActivity` / action `com.smartexpense.action.QUICK_ENTRY`).
  - **Triple Back Tap** → Launches Main Dashboard (`MainActivity`).
  - **Configurability**: Target package (`smartExpensePackageName`) and activities are stored in [TapTapSettings.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/settings/TapTapSettings.kt) and can be modified at runtime.
  - **Lockscreen Security**: Checks `KeyguardManager.isKeyguardLocked`. When locked, opening the private main expense overview prompts keyguard dismissal and authentication; no expense data is leaked on the lockscreen.
  - **Background Launch Fallback**: If background activity launch (BAL) is restricted by Android, posts a high-priority Heads-Up Notification with a PendingIntent so the user can tap to launch directly.

### Phase 7: UI Customization
- Application Name set to: `TapTap Custom – Realme Edition`.
- Added **"Realme UI 7.0 Compatibility"** diagnostic card directly in [SettingsMainFragment.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/ui/screens/settings/main/SettingsMainFragment.kt).
- Pre-populated default gestures in [ActionsRepository.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/repositories/actions/ActionsRepository.kt):
  - Double Tap: `SMART_EXPENSE_QUICK`
  - Triple Tap: `SMART_EXPENSE_MAIN`

### Phase 8 & 10: Build, CI/CD & Testing Matrix
- Added dynamic release signing configuration in [app/build.gradle](file:///home/mathankumar/private/expense%20app/TapTap-master/app/build.gradle).
- Created [.github/workflows/build-taptap-apk.yml](file:///home/mathankumar/private/expense%20app/.github/workflows/build-taptap-apk.yml) for GitHub Actions / Cloud Build to produce both `app-debug.apk` and `app-release.apk` automatically on push.
- Created [build-instructions.md](file:///home/mathankumar/private/expense%20app/TapTap-master/build-instructions.md) for pure CLI compilation on Linux Mint.
- Created [realme-ui-7-setup.md](file:///home/mathankumar/private/expense%20app/TapTap-master/realme-ui-7-setup.md) detailing the step-by-step setup and 13-point hardware test plan on the Realme Narzo 70 Turbo 5G.

---

## 2. Modified & Created Files Summary

| File | Status | Description |
| :--- | :--- | :--- |
| [AndroidManifest.xml](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/AndroidManifest.xml) | Modified | Removed dangerous permissions; added `<queries>`; secured exported components; added signature permission. |
| [TapTapAction.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/actions/TapTapAction.kt) | Modified | Decoupled gesture detection from overlay; added accessibility service check; safe intent creation. |
| [ActionsRepository.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/repositories/actions/ActionsRepository.kt) | Modified | Configured `SMART_EXPENSE_QUICK` (Double Tap) and `SMART_EXPENSE_MAIN` (Triple Tap) as defaults. |
| [TapTapTapRT.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/sensors/TapTapTapRT.kt) | Modified | Fixed double/triple tap timing; deterministic tap queue counting. |
| [TapTapGestureSensorImpl.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/sensors/TapTapGestureSensorImpl.kt) | Modified | 320ms window dispatcher; false-positive filtering; 500ms gesture cooldown. |
| [TapTapSettings.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/settings/TapTapSettings.kt) | Modified | Added configurable Smart Expense target package and activity settings. |
| [LaunchSmartExpenseAction.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/components/columbus/actions/custom/LaunchSmartExpenseAction.kt) | **New** | Smart Expense launcher with keyguard authentication and fallback notification. |
| [RealmeOverlayHelper.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/utils/realme/RealmeOverlayHelper.kt) | **New** | Safe overlay launcher with fallbacks and restricted settings guide. |
| [RealmeCompatibilityHelper.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/utils/realme/RealmeCompatibilityHelper.kt) | **New** | Real-time system diagnostics modal for Realme UI 7.0. |
| [TapTapBootReceiver.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/receivers/TapTapBootReceiver.kt) | **New** | Dedicated boot completed receiver. |
| [PhoneSpecsRepository.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/repositories/phonespecs/PhoneSpecsRepository.kt) | Modified | Added offline dimensions for Realme Narzo 70 Turbo 5G (161.7mm). |
| [SettingsMainFragment.kt](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/java/com/kieronquinn/app/taptap/ui/screens/settings/main/SettingsMainFragment.kt) | Modified | Added Realme UI 7.0 Compatibility diagnostic item. |
| [strings.xml](file:///home/mathankumar/private/expense%20app/TapTap-master/app/src/main/res/values/strings.xml) | Modified | App rename to "TapTap Custom – Realme Edition" + strings for actions & setup. |
| [app/build.gradle](file:///home/mathankumar/private/expense%20app/TapTap-master/app/build.gradle) | Modified | Added signingConfigs for release builds. |
| [.github/workflows/build-taptap-apk.yml](file:///home/mathankumar/private/expense%20app/.github/workflows/build-taptap-apk.yml) | **New** | Cloud Build workflow for building and signing APKs. |
| [security-audit.md](file:///home/mathankumar/private/expense%20app/TapTap-master/security-audit.md) | **New** | Full OWASP MASVS security audit report. |
| [permission-analysis.md](file:///home/mathankumar/private/expense%20app/TapTap-master/permission-analysis.md) | **New** | Comprehensive permission audit and justification. |
| [build-instructions.md](file:///home/mathankumar/private/expense%20app/TapTap-master/build-instructions.md) | **New** | CLI build instructions for Linux Mint. |
| [realme-ui-7-setup.md](file:///home/mathankumar/private/expense%20app/TapTap-master/realme-ui-7-setup.md) | **New** | Realme UI 7.0 device setup guide & real-device test matrix. |
| [columbus/build.gradle](file:///home/mathankumar/private/expense%20app/TapTap-master/columbus/build.gradle) | Modified | Replaced `all().each` with `all().configureEach` to fix protobuf configuration-time resolution warning. |
| [app/AndroidManifest.xml](file:///home/mathankumar/private/expense%20app/app/src/main/AndroidManifest.xml) | Modified | Added `showWhenLocked="true"` and `turnScreenOn="true"` for Smart Expense lock-screen quick entry. |
| [QuickEntryActivity.kt](file:///home/mathankumar/private/expense%20app/app/src/main/java/com/smartexpense/presentation/quickentry/QuickEntryActivity.kt) | Modified | Added `setShowWhenLocked(true)` and `setTurnScreenOn(true)` to enable instant entry directly from lockscreen. |

---

## 3. How to Obtain the APKs

1. **Via Cloud Build (GitHub Actions)**:
   - Push this commit to your repository on GitHub.
   - The workflow `.github/workflows/build-taptap-apk.yml` triggers automatically.
   - Download `TapTap-Custom-Debug-APK` and `TapTap-Custom-Release-APK` from the GitHub Actions **Artifacts** tab.
2. **Via Local CLI (Linux Mint)**:
   - Follow the step-by-step instructions in [build-instructions.md](file:///home/mathankumar/private/expense%20app/TapTap-master/build-instructions.md) to generate `app-debug.apk` and `app-release.apk` with `keytool` and `apksigner`.
