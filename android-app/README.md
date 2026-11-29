# ROBOCAR Controller — Native Android (Kotlin + Jetpack Compose)

Standalone Gradle Android project (P4 Mock Mode Completion) for controlling a four-wheel Arduino UNO + L298N + HC-05 robot car.

## Project Status (P4)

- **Active Transport:** `MockBluetoothTransport` (**MOCK MODE** — no real HC-05 hardware connection, no Bluetooth runtime permissions requested).
- **Simulated Telemetry Only:** Speedometer and Road view are explicitly labeled as simulated (`0..100%` command magnitude and differential wheel preview). No battery, voltage, RPM, or temperature telemetry is fabricated.
- **Activity Log:** Dedicated `ActivityLogScreen` (`RobocarRoute.LOGS`) displaying `RobocarUiState.logs` with distinguishable category badges (`LINK`, `COMMAND`, `PROTOCOL`, `SAFETY`, `ERROR`), category filters, and a **Clear Log** action.
- **Standalone Gradle Project:** Includes root `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, and `gradle/wrapper/` configuration so `android-app` opens independently in Android Studio.

## Architecture (MVVM)

- `domain/` — Pure Kotlin models (`RobocarModels.kt`) and `DriveMixer` differential-drive kinematics.
- `protocol/` — `RobocarProtocol.kt`:
  - `SharedDraftProtocolCodec` preserved as **Draft v1** (`HELLO`, `CMD`, `PING`, `STOP`).
  - `LegacyFirmwareReference` documents that the existing `.ino` firmware uses single-character commands `F/B/L/R/I/G/J/H/S` at `9600` baud with speed **fixed at PWM 150**. Draft v1 is **not compatible** with legacy firmware.
- `bluetooth/` — `BluetoothTransport` interface:
  - `MockBluetoothTransport` — Active demo transport with clearly labeled demo devices (`DEMO HC-05-...`).
  - `AndroidClassicBluetoothTransport` — Native RFCOMM/SPP client (kept **inactive** during P4; do not activate until P5/P6 firmware & hardware checks).
- `ui/viewmodel/` — `RobocarViewModel` managing `StateFlow<RobocarUiState>`, `MOCK MODE` state, STOP latching, settings, and event logs.
- `ui/screens/` & `ui/components/` — Material 3 Jetpack Compose screens (`DashboardScreen`, `ActivityLogScreen`, `SettingsScreen`, `BluetoothDeviceSheet`).

## Opening & Building in Android Studio

1. Open the `android-app/` folder directly in Android Studio (AGP `8.8.0`, Kotlin `2.1.10`, Gradle `8.10.2`, JDK `17`).
2. Let Android Studio sync Gradle (or generate `gradle/wrapper/gradle-wrapper.jar` via `gradle wrapper` locally if running `./gradlew assembleDebug` from CLI).

## Cloud APK build

The repository workflow `.github/workflows/robocar-android-apk.yml` builds this project on GitHub Actions using JDK 17, the pinned Gradle 8.10.2 runner installation and Android SDK 35. It verifies the checked-in Gradle Wrapper scripts and properties, runs `testDebugUnitTest` and `assembleDebug`, then publishes the Debug APK as the `robocar-controller-debug-apk` workflow artifact. The Gradle Wrapper JAR is not currently checked into the repository; CI does not depend on it because the runner invokes its pinned Gradle installation directly.

The Android UI source is not rewritten by the build workflow. The active transport remains `MockBluetoothTransport`; real HC-05 RFCOMM transport remains inactive.
