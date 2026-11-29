# ROBOCAR Controller — Native Android (Kotlin + Jetpack Compose)

Standalone Gradle Android project for the Arduino UNO + L298N + HC-05 robot car.

## Project Status (P6 Protocol v2 preparation)

- **Active Transport:** Android Bluetooth Classic RFCOMM/SPP to an already-paired HC-05.
- **Connection behavior:** user opens the Bluetooth picker and chooses a paired device; the app does not auto-connect or start discovery.
- **Legacy Adapter:** sends exactly one ASCII character without a line ending: `F/B/L/R/I/G/J/H/S` at 9600 baud.
- **No motion on connect:** connection sends only `S` to establish logic-stop state; no handshake is sent.
- **Fixed motor output:** legacy firmware sets PWM to 150/255 and has no speed command. Gear/speed/trim controls are disabled in live legacy mode.
- **No fabricated telemetry:** voltage/current remain unavailable until sensors and a telemetry protocol are added.
- **Legacy safety limitation:** firmware has no ACK, heartbeat, disconnect timeout or watchdog. A lost Bluetooth link may leave the last movement command latched. `S` is logic stop, not a physical power cutoff. Keep physical power isolation accessible during any later test.

## Architecture

- `domain/` — Pure Kotlin models and differential-drive preview calculations.
- `protocol/RobocarProtocol.kt` — Shared Draft v1 codec retained for Mock Mode only; not compatible with the legacy sketch.
- `protocol/LegacyFirmwareCommandAdapter.kt` — Maps eight directions and idle state to the legacy one-byte command alphabet.
- `bluetooth/AndroidClassicBluetoothTransport.kt` — Native RFCOMM/SPP socket. Blocking socket I/O runs on `Dispatchers.IO`.
- `bluetooth/MockBluetoothTransport.kt` — Retained for demo/tests; not the active transport.
- `ui/viewmodel/` — StateFlow, transport events, serialized writes and STOP handling.
- `ui/screens/` and `ui/components/` — Compose cockpit, paired-device dialog, settings and activity log.

## Bluetooth permissions and connection

- Android 12+ requests `BLUETOOTH_CONNECT` only after the user opens the Bluetooth device picker.
- Android 11 and lower use the legacy install-time `BLUETOOTH` permission.
- The app uses already-paired devices; it does not request scan/location permission or initiate discovery.
- Pair HC-05 in Android Bluetooth settings first, then select it in the app. SPP UUID: `00001101-0000-1000-8000-00805F9B34FB`.

## Build

Open the `android-app/` directory in Android Studio (AGP 8.8.0, Kotlin 2.1.10, Gradle 8.10.2, JDK 17), or use `.github/workflows/robocar-android-apk.yml`.

CI runs `testDebugUnitTest` and `assembleDebug`, then uploads `app-debug.apk` as `robocar-controller-debug-apk`.

## Deferred

- Real voltage/current telemetry until matching sensors and firmware reporting are added.
- Hardware installation and physical validation of the separate P6 firmware.
- Editing or replacing the archived legacy Arduino sketch.


## P6 Protocol v2

- The default firmware mode remains **Legacy RC Man** to preserve compatibility with the existing P5 installation.
- Settings now contains an explicit protocol selector. ROBOCAR v2 is locked while connected and must only be selected after the separate P6 Arduino sketch is installed.
- The P6 codec uses lower-case `rb2,` frames, READY/ACK/PONG responses, a 16-bit sequence counter, and a 1250 ms firmware watchdog.
- The app waits for READY v2 before sending drive frames, sends keepalive PING frames, and disconnects on missing responses.
- The P6 firmware source and full wire specification are in `firmware/p6/robocar_p6/` and `docs/P6_PROTOCOL_V2.md`.
- The legacy .ino remains unchanged. The P6 firmware is a separate sketch and is compiled by CI for Arduino UNO.
