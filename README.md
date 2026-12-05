# Expense Management Application

A university final project for managing personal income and expenses, built in Android Studio.

**Features:**

- Income and expense tracking with categories, tags, category suggestions and multiple currencies (daily exchange rates)
- Voice input and receipt scanning (OCR)
- Budgets per category with 80%/100% alerts and unusual-expense alerts
- Debts and loans with interest, repayment history and due-date reminders
- Reports: charts by day, week and month, 6-month comparison, insights, 50/30/20 income plan, PDF and Excel export, monthly report notification
- Payment reminders by notification, email (Google Apps Script) and a prefilled SMS
- Firebase sign-in (email or phone OTP), cloud sync, offline mode, backup and restore
- Groups that split spending, shared budgets, and a spending assistant chatbot
- Light/dark theme, accent colors, Vietnamese and English, app lock and hidden transactions

Requirements, task assignments, and progress are managed through [GitHub Issues](https://github.com/xiongfei2011/mobile-final-expense-manager/issues).

## Technology stack

- Java (Java 11 source compatibility) and XML layouts
- AndroidX AppCompat, Activity, ConstraintLayout, Lifecycle, Biometric and Material Components 3
- Room for local storage
- Firebase Authentication and Cloud Firestore
- ML Kit Text Recognition and MPAndroidChart
- Gradle 9.6.0 with Kotlin DSL build files and Android Gradle Plugin 9.4.1
- Android SDK: minimum API 31, compile and target API 37
- JUnit and AndroidX Test/Espresso for tests

## Folder structure

Java package: `com.example.expensemanager`.

```text
app/src/
|-- main/
|   |-- java/com/example/expensemanager/
|   |   |-- MainActivity.java   # Shell, navigation, insets and saved route
|   |   |-- ExpenseApp.java     # App start: theme, app lock, exchange rates, sync, daily reminder
|   |   |-- ui/                 # App screens, grouped by feature
|   |   |   |-- account/        # Sign-in with email or phone OTP
|   |   |   |-- budget/         # Budgets, alerts and shared budgets
|   |   |   |-- category/       # Custom categories
|   |   |   |-- chat/           # Spending assistant
|   |   |   |-- common/         # Shared dialogs and loading/empty/error view
|   |   |   |-- dashboard/      # Overview screen
|   |   |   |-- debt/           # Debts and loans
|   |   |   |-- group/          # Groups that split spending
|   |   |   |-- navigation/     # Shell route definitions
|   |   |   |-- reminder/       # Payment reminders, daily check, email reminders
|   |   |   |-- report/         # Charts, insights, PDF and Excel export
|   |   |   |-- settings/       # Theme, language, app lock, sync, backup
|   |   |   |-- tag/            # Tags
|   |   |   |-- transaction/    # Transactions, filters, voice input, receipt scanning
|   |   |-- data/
|   |   |   |-- model/          # Room entities (tables) and constants
|   |   |   |-- local/          # Room database, DAOs, default categories, migrations
|   |   |   |-- repository/     # The only data entry point for screens; runs off the UI thread
|   |   |   |-- shared/         # Groups and shared budgets in Firestore
|   |   |   |-- sync/           # Two-way sync of local data with Firestore
|   |   |-- util/               # Shared helpers: threads, date ranges, money
|   |-- res/                    # XML layouts, strings (vi, en), themes, and images
|   |-- keepRules/              # Existing code optimization rules
|   |-- AndroidManifest.xml     # App and activity declarations
|-- test/                       # Local unit tests
|-- androidTest/                # Tests on an emulator or device
app/schemas/                    # Room schema history (commit it; used by migrations)
docs/apps-script/               # Google Apps Script that sends reminder emails, and how to set it up
firestore.rules                 # Firestore security rules
gradle/                         # Gradle wrapper, versions, and JVM settings
```

## Using your own Firebase project (optional)

Not needed to run the app: it already uses the team's Firebase project and email script. To move it to your own:

1. Create a Firebase project, add an Android app with package `com.example.expensemanager`, and replace `app/google-services.json` with the downloaded file.
2. In Firebase Authentication, enable Email/Password and Phone sign-in.
3. Paste `firestore.rules` into Firebase console > Firestore Database > Rules, then Publish.
4. For email reminders, follow `docs/apps-script/README.md` to deploy the script, then set its URL in `EmailReminder.SCRIPT_URL`.

## Clone, open, and run

1. Install Git and Android Studio compatible with the Gradle versions above.
2. Clone the repository:
   ```sh
   git clone https://github.com/xiongfei2011/mobile-final-expense-manager.git
   ```
3. In Android Studio, select **Open** and choose the cloned `mobile-final-expense-manager` folder containing `settings.gradle.kts`.
4. Let Gradle sync finish. Install Android SDK Platform 37 through **SDK Manager** if needed. The project requests JDK 25 for Gradle; allow its download or configure a matching JDK when prompted.
5. Start an emulator or connect an Android device with USB debugging enabled (API 31 or higher).
6. Select the `app` run configuration and click **Run**. The Overview screen should appear.
   - Signing in is optional: without an account, data stays on the device. Sync, groups and shared budgets need an account (Settings > Account).
   - The app already connects to the team's Firebase project through `app/google-services.json`, so no Firebase setup is needed to run it.
   - Email and password sign-in works on any computer. Phone (OTP) sign-in also needs the SHA-1 of that computer's debug key (get it with `./gradlew signingReport`): send it to the project owner, who adds it in Firebase console > Project settings > Your apps. Until then, sign in with email.

## Git workflow

- `main`: stable code.
- `dev`: integration branch for combining team changes.
- `feature/<name>`: individual feature branches created from `dev`, such as `feature/transactions`.
- Commit and push your work to your feature branch, then create a pull request into `dev` for review.
- Merge tested, stable changes from `dev` into `main`.
