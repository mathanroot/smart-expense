# Realme UI 7.0 Setup Guide & Real-Device Test Plan
**Target Device**: Realme Narzo 70 Turbo 5G (MediaTek Dimensity 7050)  
**Operating System**: Realme UI 7.0 (Android 15)  
**Application**: TapTap Custom – Realme Edition

---

## Part 1: Step-by-Step Realme UI 7.0 Setup Guide

Due to Android 13+ security features and Realme UI (ColorOS) process management, sideloaded applications must follow these explicit configuration steps to achieve reliable background gesture execution.

### Step 1: Unblock "Restricted Settings" (Mandatory for Sideloaded APKs)
By default, Android 13/14/15 greys out Accessibility and Display Over Other Apps for sideloaded APKs.
1. Open **Settings** on your Realme Narzo 70 Turbo 5G.
2. Navigate to **Apps** → **App management**.
3. Select **TapTap Custom – Realme Edition**.
4. In the top-right corner, tap the **three dots (⋮)** menu.
5. Tap **Allow restricted settings**.
6. Authenticate using your fingerprint, pattern, or PIN.
*(The restricted settings toggle is now unlocked).*

---

### Step 2: Grant Permissions
Return to **TapTap Custom**:
1. Open the **Realme UI 7.0 Compatibility** panel from the main screen.
2. **Display over other apps**: Tap to grant. (Toggle to ON).
3. **Notifications**: Allow when prompted (required for the foreground sensor service notification).
4. **Accessibility Service** *(Optional but recommended)*:
   - Go to **Settings** → **Additional settings** → **Accessibility**.
   - Select **TapTap Custom** and toggle ON.

---

### Step 3: Realme UI Background Execution & Battery Optimization
Realme UI aggressively terminates background services unless these three toggles are configured:

1. **Allow Background Activity**:
   - Long-press the **TapTap Custom** icon on your home screen → tap **App info** (ⓘ).
   - Tap **Battery usage**.
   - Enable **Allow background activity**.
   - Enable **Allow auto-launch**.
   - Enable **Allow secondary launch**.

2. **Disable Android Battery Optimization**:
   - Go to **Settings** → **Battery** → **More settings** → **Optimize battery use**.
   - Find **TapTap Custom – Realme Edition** and set to **Don't optimize**.

3. **Lock App in Recent Tasks (Memory Protection)**:
   - Open Recent Apps (swipe up and hold from the bottom).
   - Tap the three dots (⋮) above the TapTap card.
   - Tap **Lock**. *(A small padlock icon will appear on the card)*.

---

### Step 4: Configure Smart Expense Integration
1. Ensure the **Smart Expense** APK (`com.smartexpense`) is installed on the device.
2. Open **TapTap Custom – Realme Edition**.
3. Confirm gesture assignments:
   - **Double Back Tap** → **Smart Expense (Quick Entry)**
   - **Triple Back Tap** → **Smart Expense (Dashboard)**
4. Test the sensitivity slider in **Gesture Configuration**:
   - For Realme Narzo 70 Turbo 5G (flat composite back panel, 161.7mm height), the recommended model is **Bramble (Medium)** or **Coral (Large)** with sensitivity level **5 or 6**.

---

## Part 2: Real-Device Test Plan Matrix

Execute these tests on the actual Realme Narzo 70 Turbo 5G hardware and record the observed behavior.

| Test ID | Test Scenario | Steps | Expected Result | Pass/Fail Criteria |
| :--- | :--- | :--- | :--- | :--- |
| **TC-01** | **Screen On, Unlocked – Double Tap** | Device unlocked on home screen. Double-tap firmly on center-back of phone. | Quick Expense modal opens immediately. Haptic vibration confirms tap. | Quick entry sheet appears without delay. |
| **TC-02** | **Screen On, Unlocked – Triple Tap** | Device unlocked on home screen. Triple-tap firmly on center-back of phone. | Smart Expense Main Dashboard opens. | Full dashboard displays. |
| **TC-03** | **Screen On, Locked – Double Tap** | Turn screen on, stay on lock screen. Double back tap. | Quick Expense activity opens securely over lock screen (or prompts keyguard dismissal). | No private financial transactions visible without authentication. |
| **TC-04** | **Screen On, Locked – Triple Tap** | Turn screen on, stay on lock screen. Triple back tap. | Device requests fingerprint/PIN authentication before opening main financial overview. | Financial data is NEVER displayed on the lockscreen without authentication. |
| **TC-05** | **Screen Off – Standby Tap** | Turn screen off. Wait 10 seconds. Double-tap back. | Note: Screen-off sensor availability depends on MediaTek Dimensity low-power sensor hub state. | If screen-off wake is supported by firmware, phone wakes and triggers; if firmware gates sensor in deep sleep, behavior is documented as hardware-gated. |
| **TC-06** | **False-Positive Immunity – Walking** | Put phone in pocket, walk around for 2 minutes. | No accidental launches. | Gesture detection ignored. |
| **TC-07** | **False-Positive Immunity – Desk Placement** | Place phone firmly down on table or desk. | No accidental launches. | Peak detector and slope filter reject flat surface impact. |
| **TC-08** | **Gesture Cooldown Test** | Rapidly double tap twice in succession (4 taps within 1 second). | Exactly ONE action triggered; subsequent vibrations debounced by 500ms cooldown. | Prevents duplicate activity launches. |
| **TC-09** | **Battery Optimization Enabled vs Disabled** | Test background survival with "Optimize battery use" ON vs "Don't optimize". | With "Don't optimize", service stays alive indefinitely; with "Optimize", Realme UI kills after ~30 min idle. | Confirms necessity of Step 3 configuration. |
| **TC-10** | **Overlay Permission Denied Fallback** | Revoke "Display over other apps". Double-tap back. | A High-Priority Heads-Up Notification appears: *"Tap here to open Expense Tracker"*. Tapping notification opens app cleanly. | No crash; smooth fallback execution. |
| **TC-11** | **Target App Not Installed** | Temporarily uninstall Smart Expense. Double-tap back. | Notification displayed: *"Expense Tracker Not Found - Smart Expense APK is not installed"*. | Handled gracefully without crash. |
| **TC-12** | **Device Reboot Autostart** | Reboot Realme Narzo 70 Turbo 5G. Do NOT manually open TapTap. | `TapTapBootReceiver` automatically starts `TapTapForegroundService`. Persistent notification appears in status bar. | Gestures work immediately after boot. |
| **TC-13** | **Low Battery Mode** | Enable Realme Battery Saver mode (under 20% battery). | Service respects power restrictions. | Confirms power manager behavior. |
