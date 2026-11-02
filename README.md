# Smart Expense – Quick Entry
### Native Android Expense Tracker for Realme Narzo 70 Turbo 5G

[![Android Build APK](https://github.com/your-username/smart-expense/actions/workflows/build-apk.yml/badge.svg)](https://github.com/your-username/smart-expense/actions)

A complete, production-ready, 100% offline Native Android Expense Tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room Database**.

Specifically designed and optimized for **Realme Narzo 70 Turbo 5G**, featuring a floating **Dynamic Island-inspired Quick Expense overlay** that can be triggered in 1 second via the **Realme Dynamic Button**, **Quick Settings Tile**, or **App Shortcuts** without leaving your active app (WhatsApp, Chrome, etc.).

---

## ⚡ Key Highlights

- **🇮🇳 Indian Rupee (INR ₹) Native**: Full support for Indian numbering and currency formats (`₹250.00`, `₹1,24,500.00`, Lakhs `L`, Crores `Cr`).
- **⚡ Automatic Bank & UPI SMS Debit Detection**: Automatically detects debit SMS messages (SBI, HDFC, ICICI, PhonePe, GPay, Paytm) in the background. The floating popup opens automatically with the amount and payment method already filled in — you only enter the expense name and save!
- **🚀 2–5 Second Quick Expense Entry**: Ultra-lightweight floating translucent overlay. Auto-focused numeric keypad, remembers last-used category and payment method, 1-tap save with haptic feedback, automatically dismisses back to your foreground app.
- **📱 Manual Entry Always Available**: Complete manual control whenever you want by opening the app, clicking the floating `+` button, using the Quick Settings Tile, or double-pressing your Realme power button.
- **🔋 100% Offline & Private**: Zero mandatory cloud accounts, zero tracking SDKs, zero advertising. All data is securely stored in a local SQLite Room database.
- **📄 Professional A4 PDF Reports**: Generates multi-page A4 reports using Android's native `PdfDocument` with tables, category breakdowns, Indian Rupee formatting, page numbering, and instant Android ShareSheet export (WhatsApp, Gmail, Drive).
- **📊 Real-time Compose Canvas Charts**: Animated daily bar charts, weekly comparisons, category donut charts, and payment method distribution charts powered by actual Room queries.
- **💾 Full Backup & Restore**: UTF-8 BOM CSV export for Microsoft Excel/Google Sheets, and structured versioned JSON backup with duplicate detection and merge/replace wizard.

---

## 📱 Hardware Integration for Realme Narzo 70 Turbo 5G

### 1. Realme Dynamic Button (Recommended Primary Trigger)
The Realme Narzo 70 Turbo 5G includes a hardware Dynamic Button (power button double-press / press-and-hold customizer):

**How to Configure on your Realme Device:**
1. Open your phone's **Settings**.
2. Scroll to **Special features** → tap **Dynamic Button**.
3. Under **Double-press** (or **Press and hold**), choose **Open app**.
4. Select **Smart Expense** (or **Quick Expense**).
5. **Usage**: Double-press the power button while inside WhatsApp, Chrome, or YouTube. The compact floating card appears at the top, enter ₹250 Petrol, tap Save, and return seamlessly to your app!

---

### 2. Realme Back Tap Investigation Findings
- **Investigation Analysis**: On Realme UI (ColorOS core), the "Double-tap back" gesture is controlled by proprietary system packages (`com.coloros.gesture` / `com.oplus.gesture`).
- **Firmware Whitelist**: Realme restricts this native gesture menu exclusively to system payment apps (Google Pay, PhonePe, and Paytm QR scan). It does not expose a public Android API for 3rd-party apps to inject custom shortcuts without system root or ROM modification.
- **Transparent Status**: The app includes a dedicated `BackTapIntegration` module that explains this restriction and routes you to the official alternatives: the **Realme Dynamic Button** and the **Quick Settings Tile**.

---

### 3. Quick Settings Tile ("Add Expense")
1. Pull down your Android notification shade twice to open Quick Settings.
2. Tap the **Edit / Pencil** icon.
3. Locate the **Add Expense** tile from Smart Expense.
4. Drag it into your active Quick Settings tiles.
5. Tap the tile anytime to open the Quick Entry overlay!

---

## 🛠️ Technology Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.0.20 |
| UI Framework | Jetpack Compose + Material 3 |
| Architecture | Clean Architecture + MVVM + Repository Pattern |
| Database | Room 2.6.1 (with KSP) |
| Local Preferences | Jetpack DataStore Preferences 1.1.1 |
| Concurrency | Kotlin Coroutines + Flow |
| PDF Engine | Native `android.graphics.pdf.PdfDocument` (A4 multi-page) |
| Charts | Custom Compose Canvas Animated Charts |
| Target SDK | Android 15 (SDK 35), Min SDK 29 (Android 10) |

---

## 🚀 How to Build the APK using GitHub Actions

You do **not** need Android Studio or the Android SDK installed on your computer! GitHub Actions builds both **Debug** and **Signed Release APKs** automatically in the cloud.

### Step 1: Initialize Git and Push to GitHub
Open a terminal in this project directory:

```bash
git init
git add .
git commit -m "Initial commit of Smart Expense Quick Entry"
git branch -M main
git remote add origin https://github.com/<YOUR-GITHUB-USERNAME>/smart-expense.git
git push -u origin main
```

### Step 2: Download Your Built APK
1. Open your repository on **GitHub** in your web browser.
2. Click on the **Actions** tab at the top.
3. You will see the **Build Smart Expense APK** workflow running.
4. When the build completes (usually takes 2–3 minutes), click on the workflow run.
5. Under **Artifacts** at the bottom of the page, download:
   - **`SmartExpense-Release-APK`** (Signed and ready to install directly)
   - **`SmartExpense-Debug-APK`** (For testing and debugging)
6. Transfer the `.apk` file to your **Realme Narzo 70 Turbo 5G** and tap to install!

---

## 📂 Project Structure

```
expense app/
├── .github/workflows/
│   └── build-apk.yml               # GitHub Actions CI/CD workflow
├── app/
│   ├── src/main/
│   │   ├── java/com/smartexpense/
│   │   │   ├── core/
│   │   │   │   ├── database/       # Room Database & Seed callback
│   │   │   │   ├── datastore/      # User preferences DataStore
│   │   │   │   └── utils/          # CurrencyFormatter (INR ₹), DateTimeUtils
│   │   │   ├── data/
│   │   │   │   ├── dao/            # Room DAOs (Expense, Category, PaymentMethod)
│   │   │   │   ├── entity/         # Room Entities
│   │   │   │   ├── model/          # ExpenseWithDetails, FinancialSummary
│   │   │   │   └── repository/     # Repository implementations
│   │   │   ├── di/                 # Dependency injection AppContainer
│   │   │   ├── integration/
│   │   │   │   ├── backtap/        # Realme Back Tap compatibility detector
│   │   │   │   ├── dynamicbutton/  # Realme Dynamic Button integration & guide
│   │   │   │   └── quicksettings/  # QuickExpenseTileService
│   │   │   ├── pdf/                # Native A4 multi-page ExpensePdfGenerator
│   │   │   ├── backup/             # CSV and JSON BackupManager
│   │   │   ├── presentation/
│   │   │   │   ├── quickentry/     # Dynamic Island floating overlay Activity
│   │   │   │   ├── dashboard/      # Financial overview & Canvas charts
│   │   │   │   ├── expenses/       # History, date grouping, filter, search, edit
│   │   │   │   ├── categories/     # Category manager with color palette
│   │   │   │   ├── reports/        # PDF & CSV export screen
│   │   │   │   ├── settings/       # Hardware cards, preferences, backup
│   │   │   │   └── navigation/     # Bottom navigation & Scaffold
│   │   │   ├── MainActivity.kt
│   │   │   └── SmartExpenseApp.kt
│   │   └── res/                    # Layouts, themes, shortcuts.xml, file_paths.xml
│   └── build.gradle.kts
├── gradle/wrapper/                 # Gradle 8.7 wrapper configuration
├── gradlew                         # Posix wrapper script
├── gradlew.bat                     # Windows wrapper script
└── build.gradle.kts                # Root build configuration
```

---

## 🔒 Security & Privacy

- **No Internet Permission Required for Core Operations**: The core application functions with zero internet access.
- **Storage Access Framework & FileProvider**: File sharing respects modern Android scoped storage and requires zero broad external storage permissions.
- **Local SQLite Encryption Ready**: Clean architecture makes SQLCipher easy to drop in if future database encryption is desired.
