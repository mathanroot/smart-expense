# Build and Signing Instructions: TapTap Custom – Realme Edition

This guide provides end-to-end instructions for building, testing, and signing the customized TapTap Android application using standard command-line tools on **Linux Mint** without Android Studio.

---

## 1. Prerequisites on Linux Mint

### A. Java Development Kit (JDK 17 or 21)
The project requires Java 17 compatibility. Verify your installed Java version:
```bash
java -version
```
If not installed, install OpenJDK 17 on Linux Mint:
```bash
sudo apt update
sudo apt install openjdk-17-jdk -y
```

### B. Android SDK Command-Line Tools
If the Android SDK is not yet on your system, install the command-line tools and platform packages:
```bash
# Set Android SDK home in your profile or session
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
mkdir -p "$ANDROID_HOME/cmdline-tools"

# Download official Google cmdline-tools if needed:
# curl -o commandlinetools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
# unzip commandlinetools.zip -d "$ANDROID_HOME/cmdline-tools"
# mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"

# Accept licenses and install platform 35 + build-tools
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```

---

## 2. Generating a User-Controlled Signing Keystore

Never commit private keys or passwords to git. Generate a secure, user-controlled release keystore:

```bash
cd "/home/mathankumar/private/expense app/TapTap-master"

keytool -genkeypair -v \
  -keystore release-key.jks \
  -alias taptap_key \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storetype JKS
```
*Note: Keep `release-key.jks` in a secure location and back it up.*

---

## 3. Building Debug APK

```bash
cd "/home/mathankumar/private/expense app/TapTap-master"

# 1. Ensure gradlew is executable
chmod +x gradlew

# 2. Clean previous build artifacts
./gradlew clean

# 3. Run unit tests
./gradlew testDebugUnitTest

# 4. Build Debug APK
./gradlew :app:assembleDebug
```

The generated debug APK will be located at:
```
app/build/outputs/apk/debug/app-debug.apk
```

---

## 4. Building & Signing Release APK

### Method A: Gradle Integrated Build
```bash
./gradlew :app:assembleRelease \
  -PRELEASE_STORE_FILE="release-key.jks" \
  -PRELEASE_STORE_PASSWORD="YOUR_STORE_PASSWORD" \
  -PRELEASE_KEY_ALIAS="taptap_key" \
  -PRELEASE_KEY_PASSWORD="YOUR_KEY_PASSWORD"
```

The signed release APK will be generated at:
```
app/build/outputs/apk/release/app-release.apk
```

### Method B: Manual Signing with `apksigner`
If building without passing keystore properties:
```bash
./gradlew :app:assembleRelease

# Align the APK
zipalign -v -p 4 app/build/outputs/apk/release/app-release-unsigned.apk app-release-aligned.apk

# Sign with apksigner (v2 + v3 + v4 signature scheme)
apksigner sign --ks release-key.jks --ks-key-alias taptap_key --out app-release.apk app-release-aligned.apk
```

---

## 5. APK Inspection & Verification

Verify that the APK is signed properly and complies with Android 15 requirements:

```bash
# Verify signature
apksigner verify --verbose app-release.apk

# Inspect Android Manifest permissions
apkanalyzer manifest print app/build/outputs/apk/debug/app-debug.apk | grep "uses-permission"

# Inspect package visibility queries
apkanalyzer manifest print app/build/outputs/apk/debug/app-debug.apk | grep -A 10 "queries"
```

---

## 6. Sideloading onto Realme Narzo 70 Turbo 5G

```bash
# Enable USB Debugging in Developer Options on your Realme device
adb devices

# Install Debug APK
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Or Install Signed Release APK
adb install -r app-release.apk
```

After installation, proceed to [realme-ui-7-setup.md](file:///home/mathankumar/private/expense%20app/TapTap-master/realme-ui-7-setup.md) for Realme UI 7.0 system settings configuration.
