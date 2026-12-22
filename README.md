
# Penny (Native Android Expense Tracker)

A **local-first, privacy-hardened** personal Expense Tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room + SQLCipher**, and **Android NotificationListenerService**.

No cloud services. No `INTERNET` permission. No analytics or tracking SDKs.

---

## Features

- **Home Dashboard** — Dark navy/violet fintech UI with profile/security status, dynamic greeting, `All Cards / Debit / Credit` filters, horizontal card carousel (`HorizontalPager`), quick actions, and real monthly `Cards Overview` with `% vs last month` and progress bars.
- **Transactions** — Manual Add/Edit/Delete with categories, notes, optional card linking, custom **Date Picker** (timezone-safe), `All / Debit / Credit` filters, and **instant search** across merchant, category, note, amount, card bank name, and last 4 digits.
- **Cards & Card Bills** — Manage Debit and Credit cards (last 4 digits only — never full card numbers, CVV, PIN, or OTP), monthly spending limits, Credit Card statement/bill due days with live countdown badges, per-card History, and `+ Expense` shortcut.
- **Budgets** — Monthly category limits stored in encrypted Room with `On track` / `Near limit` / `Over budget` status pills and 1-tap budget creation for unbudgeted spending.
- **Insights & Analytics** — Real `This Month / Last Month / All Time` views with Cash Flow bars, a Compose `Canvas` spending-by-category donut chart, and Top 5 Merchants.
- **Smart Notification Capture** — Opt-in app allowlist, automatic card linking by masked last 4 digits (`XX1234`), duplicate prevention (±2 min window), and Indian bank/UPI format parsing (`HDFC`, `ICICI`, `Axis`, `GPay`, `PhonePe`, `Paytm`, etc.).
- **Local CSV Export** — Export transactions via Android's Storage Access Framework (`CreateDocument("text/csv")`) with spreadsheet formula-injection protection and no `rawText` exported.

---

## Security & Privacy Highlights

- **Encrypted Database at Rest:** Room uses **SQLCipher (`sqlcipher-android:4.10.0`, 16 KB page-size compatible)** with a random 256-bit passphrase wrapped by an **AES-256-GCM master key in Android Keystore**.
- **Biometric / Device PIN App Lock:** Enabled by default when a device screen lock is set; locks on launch and after 30 seconds in the background.
- **Screen Privacy (`FLAG_SECURE`):** Blocks screenshots, screen recording, and Recents app-switcher previews.
- **Backup & Transfer Protection:** `allowBackup="false"` plus explicit `data_extraction_rules.xml` and `backup_rules.xml` excluding both cloud backups and Android 12+ device-to-device transfers.
- **Notification Privacy:** Default opt-in allowlist; drops alerts containing OTP, PIN, MPIN, CVV, CVC, password, passcode, failed/declined status, or UPI collect requests; never persists raw notification messages (`rawText`).
- **Secure Data Deletion (Crypto-Shredding):** Two-step **Delete All Data** action closes Room, removes DB/sidecar files, clears preferences, and destroys the Android Keystore master key.
- **Zero Network Access:** No `INTERNET` permission is declared in `AndroidManifest.xml`.

---

## Project Structure

```text
app/src/main/java/com/expensetracker/app/
├── MainActivity.kt                  # App lock, navigation, dialogs, CSV export
├── data/
│   ├── AppDatabase.kt               # Encrypted Room v5 DB + safe migrations (v1→v5)
│   ├── TransactionEntity.kt         # Transaction schema & category helper
│   ├── TransactionDao.kt            # Queries, duplicate checks, rawText scrubber
│   ├── CardEntity.kt / CardDao.kt   # Card & bill cycle schema/queries
│   ├── BudgetEntity.kt / BudgetDao.kt
│   ├── NotificationAllowlist.kt     # Local opt-in allowed-apps list
│   ├── NotificationParser.kt        # Privacy-first debit/credit alert parser
│   └── CsvExporter.kt               # Safe plaintext CSV export builder
├── security/
│   ├── DatabaseKeyManager.kt        # Android Keystore AES-GCM key wrapping
│   ├── DatabaseEncryptionMigrator.kt# Safe plaintext→SQLCipher migrator
│   ├── AppLockManager.kt            # Biometric / device credential lock
│   └── SecureDataWiper.kt           # Crypto-shredding full wipe
├── service/
│   └── TransactionNotificationListener.kt
└── ui/
    ├── theme/Theme.kt               # Dark navy/violet fintech palette & typography
    ├── HomeScreen.kt / HomeDashboardComponents.kt
    ├── TransactionsScreen.kt
    ├── CardsScreen.kt
    ├── BudgetsScreen.kt
    ├── InsightsScreen.kt
    ├── LockScreen.kt
    ├── AddEditTransactionDialog.kt
    ├── AddCardDialog.kt
    ├── NotificationAllowlistDialog.kt
    └── Formatters.kt
```

---

## Build, Test & Install (Windows PowerShell — No Android Studio UI)

### 1. Set Java for the current terminal session
This project uses Gradle **9.3.1** and Android Studio's bundled **Java 25 JBR** (no global `JAVA_HOME` change required):
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

### 2. Run unit tests & build debug APK
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
Output APK: `app\build\outputs\apk\debug\app-debug.apk`

### 3. Install on a connected phone (USB Debugging enabled)
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

> **Android 13–16 Notification Access tip:** For sideloaded APKs, if the **Expense Tracker Listener** toggle is greyed out as a *"Restricted setting"*, open **Settings → Apps → Expense Tracker → ⋮ → Allow restricted settings**, then enable Notification Access.

---

## Signed Release Build (R8 Minified)

1. Generate your personal keystore **outside** this folder:
   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" `
     -genkeypair -v `
     -keystore "$env:USERPROFILE\expense-tracker-release.jks" `
     -alias expensetracker `
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Copy `keystore.properties.example` to `keystore.properties` (git-ignored) and fill in your private path and passwords.
3. Build the signed release APK:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleRelease
   ```
   Output APK: `app\build\outputs\apk\release\app-release.apk`

Never commit `keystore.properties`, `*.jks`, `*.keystore`, `local.properties`, or `*.apk` files.

