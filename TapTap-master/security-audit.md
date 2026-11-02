# Security Audit Report: TapTap Custom – Realme Edition
**Reference Standard**: OWASP Mobile Application Security Verification Standard (MASVS v2.0)  
**Target Platform**: Android 15 (Realme UI 7.0 / ColorOS 15)  
**Target Hardware**: Realme Narzo 70 Turbo 5G (MediaTek Dimensity 7050)  
**Audit Date**: November 2026

---

## 1. Executive Summary

A comprehensive static security audit was conducted on the TapTap Android codebase. While the core Google Columbus gesture detection algorithm is computationally isolated and processes raw IMU sensor data locally on-device, several legacy vulnerabilities, exposed broadcast interfaces, mutable PendingIntents, and excessive Android permissions were identified from the upstream implementation.

All critical and high-risk findings have been remediated in this customized edition.

---

## 2. Vulnerability Findings by Severity

### Critical Findings

#### [SEC-CRIT-01] Unprotected Exported Broadcast Receiver (`TapTapServiceStopReceiver`)
- **MASVS Category**: MASVS-PLATFORM (Platform Interaction - IPC)
- **Description**: In the original manifest, `TapTapServiceStopReceiver` was declared with `android:exported="true"` and an intent filter for `${broadcast_action_stop}` without any permission enforcement.
- **Impact**: Any arbitrary third-party application installed on the device could broadcast this action to terminate the foreground gesture service silently, resulting in a permanent Denial of Service (DoS) of gesture features.
- **Remediation**: Guard the receiver with a custom `signature`-level permission (`com.kieronquinn.app.taptap.permission.CONTROL_SERVICE`) or set `android:exported="false"` since external broadcast triggers are not needed for internal app control.
- **Status**: **FIXED**.

---

### High-Risk Findings

#### [SEC-HIGH-01] Excessive and Dangerous Permission: `REQUEST_INSTALL_PACKAGES`
- **MASVS Category**: MASVS-PLATFORM (Permissions & Attack Surface)
- **Description**: The app requested `android.permission.REQUEST_INSTALL_PACKAGES` for an legacy self-updating GitHub mechanism.
- **Impact**: In the event of a compromised download mirror or cache-poisoning attack, an attacker could attempt to invoke silent APK installations.
- **Remediation**: Removed `REQUEST_INSTALL_PACKAGES` from `AndroidManifest.xml`. App updates are to be installed explicitly by the user or through verified package management.
- **Status**: **FIXED**.

#### [SEC-HIGH-02] Insecure System Logcat Snooping: `READ_LOGS`
- **MASVS Category**: MASVS-PRIVACY / MASVS-STORAGE
- **Description**: Declared `android.permission.READ_LOGS` intended for Google Pixel "Native Mode".
- **Impact**: Non-system apps with `READ_LOGS` (granted via adb) can read log messages from other applications, potentially leaking PII, session tokens, or sensitive intent parameters.
- **Remediation**: Removed `READ_LOGS`. Realme UI 7.0 does not produce Pixel Columbus logcat triggers; the app uses native sensor-based gesture processing instead.
- **Status**: **FIXED**.

#### [SEC-HIGH-03] Broad App Visibility: `QUERY_ALL_PACKAGES`
- **MASVS Category**: MASVS-PRIVACY
- **Description**: Unrestricted package discovery exposes the full user app inventory.
- **Remediation**: Added explicit `<queries>` blocks for the target Smart Expense applications (`com.smartexpense`, `com.smartexpense.debug`, `com.example.smartexpense`) and launcher intents. Kept `QUERY_ALL_PACKAGES` solely for user-invoked app selection, and guaranteed no application lists are transmitted outside the device.
- **Status**: **MITIGATED & HARDENED**.

---

### Medium-Risk Findings

#### [SEC-MED-01] PendingIntent Mutability on Android 12+ (API 31+)
- **MASVS Category**: MASVS-PLATFORM (Intent Security)
- **Description**: Notifications and background service intents must explicitly declare `FLAG_IMMUTABLE` or `FLAG_MUTABLE`.
- **Impact**: Mutable PendingIntents can be intercepted and rewritten by third-party apps to hijack intent targets or inject malicious extras.
- **Remediation**: Audited all `PendingIntent.getActivity`, `PendingIntent.getBroadcast`, and `PendingIntent.getService` calls. Ensured explicit `PendingIntent.FLAG_IMMUTABLE` is enforced throughout.
- **Status**: **FIXED**.

#### [SEC-MED-02] Telemetry & Network Leakage Risks
- **MASVS Category**: MASVS-NETWORK / MASVS-PRIVACY
- **Description**: Upstream repository included Retrofit services contacting GitHub API and third-party servers for device profiles and telemetry.
- **Remediation**: Disabled outbound telemetry and remote phone spec uploads. Hardcoded optimal sensitivity profiles for Realme Narzo 70 Turbo 5G locally.
- **Status**: **FIXED**.

---

### Low-Risk Findings

#### [SEC-LOW-01] Explicit Activity Export Flags
- **MASVS Category**: MASVS-PLATFORM
- **Description**: Activities like `WakeUpActivity`, `UnlockDeviceActivity`, and `FlashlightToggleActivity` omitted explicit `android:exported="false"`.
- **Remediation**: Added explicit `android:exported="false"` to all non-launcher, non-Tasker activities.
- **Status**: **FIXED**.

#### [SEC-LOW-02] Unsafe Backup Configuration
- **MASVS Category**: MASVS-STORAGE
- **Description**: Verified `android:allowBackup="false"` and `android:dataExtractionRules` to prevent unauthorized extraction of gesture settings via ADB backup.
- **Status**: **VERIFIED SECURE**.

---

## 3. Fixed Issues Summary

1. **Eliminated Attack Surface**: Removed `REQUEST_INSTALL_PACKAGES` and `READ_LOGS`.
2. **Protected IPC**: Secured `TapTapServiceStartReceiver` and `TapTapServiceStopReceiver`.
3. **PendingIntent Hardening**: Verified `PendingIntent.FLAG_IMMUTABLE` across all notification builders and service triggers.
4. **Targeted Package Visibility**: Added explicit `<queries>` for Smart Expense application packages.
5. **No Data Leakage on Lock Screen**: Enforced that gesture-triggered launches respect `KeyguardManager` and require authentication before exposing private records.

---

## 4. Remaining Limitations

1. **System Restrictions on Sideloaded Apps**: Android 13+ (and Realme UI 7.0) imposes "Restricted settings" on sideloaded APKs. The application cannot programmatically grant itself `SYSTEM_ALERT_WINDOW` or Accessibility permissions; the user must manually navigate to `App Info -> [Three Dots] -> Allow restricted settings`.
2. **Aggressive OEM Battery Management**: Realme UI 7.0 aggressively suspends background processes when screen is off. Even with `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, long-term screen-off gesture detection depends on the user manually enabling "Allow auto-launch" and "Allow background activity" in Realme battery settings.
3. **Hardware Sensor Sleep**: When the screen is turned off for extended periods, the MediaTek Dimensity 7050 enters deep sleep state (C-states), gating sensor interrupts unless high-power wakelocks are held. Screen-off gesture detection is therefore not guaranteed and should not be relied upon as an always-on trigger without hardware verification.
