# Expense Management Application

A university final project for managing personal income and expenses, built in Android Studio.

**Planned features:**

- Income and expense tracking
- Categories
- Budgets
- Debts and loans
- Reports
- Payment reminders
- Data synchronization

This is an initial feature plan, not the full assignment scope. Requirements, task assignments, and progress are managed through [GitHub Issues](https://github.com/xiongfei2011/mobile-final-expense-manager/issues).

## Technology stack

- Java (Java 11 source compatibility) and XML layouts
- AndroidX AppCompat, Activity, ConstraintLayout, and Material Components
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
|   |   |-- ui/                # App screens, grouped by feature
|   |   |   |-- common/        # Reusable loading/empty/error view
|   |   |   |-- navigation/    # Shell route definitions
|   |   |   |-- dashboard/     # Overview screen
|   |   |   |-- transaction/   # Income, expenses, and categories
|   |   |   |-- budget/        # Budget screens
|   |   |   |-- debt/          # Debt and loan screens
|   |   |   |-- report/        # Report screens
|   |   |   |-- settings/      # Settings screens
|   |   |-- data/              # App data handling
|   |   |   |-- model/         # Data objects
|   |   |   |-- repository/    # Data access and synchronization
|   |   |-- util/              # Shared helper code
|   |-- res/                  # XML layouts, strings, themes, and images
|   |-- keepRules/            # Existing code optimization rules
|   |-- AndroidManifest.xml  # App and activity declarations
|-- test/                     # Local unit tests
|-- androidTest/              # Tests on an emulator or device
gradle/                       # Gradle wrapper, versions, and JVM settings
```
The new folders are empty and tracked with `.gitkeep` files.

Feature folders not used by P03 remain empty and tracked with `.gitkeep` files. P03 uses shared placeholder layouts; future issues can replace their content with feature screens.

Shared UI resources live in `res/values/{colors,dimens,strings,styles,themes}.xml`, with dark colors in `res/values-night/colors.xml`. `Widget.ExpenseManager.Button`, `Widget.ExpenseManager.TextInputLayout`, and `Widget.ExpenseManager.TextInputEditText` provide consistent controls for later forms. `UiStateView` exposes `showLoading()`, `showEmpty(title, message)`, and `showError(onRetry)` (also a custom error message overload). Call them on the main thread. The retry callback is supplied by the caller; the component performs no data requests. P03 screens use Empty; instrumentation tests exercise Loading and Error without adding debug controls to the app.

## Clone, open, and run

1. Install Git and Android Studio compatible with the Gradle versions above.
2. Clone the repository:
   ```sh
   git clone https://github.com/xiongfei2011/mobile-final-expense-manager.git
   ```
3. In Android Studio, select **Open** and choose the cloned `mobile-final-expense-manager` folder containing `settings.gradle.kts`.
4. Let Gradle sync finish. Install Android SDK Platform 37 through **SDK Manager** if needed. The project requests JDK 25 for Gradle; allow its download or configure a matching JDK when prompted.
5. Start an emulator or connect an Android device with USB debugging enabled (API 31 or higher).
6. Select the `app` run configuration and click **Run**. The Overview shell should appear.

## Git workflow

- `main`: stable code.
- `dev`: integration branch for combining team changes.
- `feature/<name>`: individual feature branches created from `dev`, such as `feature/transactions`.
- Commit and push your work to your feature branch, then create a pull request into `dev` for review.
- Merge tested, stable changes from `dev` into `main`.
