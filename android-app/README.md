# ROBOCAR Controller — P6 Native Android

Native Kotlin + Jetpack Compose controller for the Arduino UNO + L298N + HC-05 build.

## Active protocol

- **Only live firmware protocol:** ROBOCAR Protocol v2 (P6). The app no longer offers or sends Legacy RC Man one-byte commands.
- **Default behavior:** every real HC-05 connection starts with `rb2,hello,2`; drive input stays locked until `rb2,ready,ROBOCAR-UNO,2` is received.
- **Transport:** Android Bluetooth Classic RFCOMM/SPP to an already-paired HC-05, 9600 baud.
- **Frames:** newline-terminated lowercase `rb2,` ASCII frames with sequence numbers, ACK/PONG responses, STOP, and firmware watchdog reporting.
- **Command pacing:** live drive input is sampled at 10 Hz; a shared writer enforces a 100 ms minimum quiet interval between every host frame (CMD, PING, STOP and HELLO) because UNO SoftwareSerial cannot transmit and receive at the same time.
- **Error handling:** a protocol error or missed heartbeat locks drive input, requests STOP, and leaves the Bluetooth socket open for diagnosis. A physical RFCOMM closure is still reported as a Bluetooth disconnect.
- **Safety:** P6 firmware watchdog is 1250 ms. Software STOP is not a physical battery isolator. No voltage/current/RPM telemetry is fabricated.

## Firmware

- P6 sketch: `firmware/p6/robocar_p6/robocar_p6.ino`.
- Full wire specification: `docs/P6_PROTOCOL_V2.md`.
- Legacy RC Man is not supported by this app. The old firmware file is not overwritten by the P6 sketch and should only be retained as an archive/reference.

## Architecture

- `domain/` — drive models and differential command mixing.
- `protocol/RobocarV2ProtocolCodec.kt` — P6 frame encoder/decoder.
- `protocol/V2DriveCommandRateLimiter.kt` — 10 Hz command pacing and duplicate suppression.
- `bluetooth/AndroidClassicBluetoothTransport.kt` — native RFCOMM/SPP transport.
- `bluetooth/MockBluetoothTransport.kt` — isolated demo/test transport.
- `ui/viewmodel/` — connection lifecycle, P6 handshake, sequence allocation, ACK/PONG health monitoring, and STOP handling.
- `ui/screens/ActivityLogScreen.kt` — diagnostic log, including protocol errors and timeout reasons.

## Bluetooth permissions

- Android 12+ requests `BLUETOOTH_CONNECT` when the user opens the device picker.
- Android 11 and lower use the install-time `BLUETOOTH` permission.
- The app uses already-paired devices; it does not start discovery.
- Pair HC-05 in Android Bluetooth settings, then select it in the app. SPP UUID: `00001101-0000-1000-8000-00805F9B34FB`.

## Build

Open `android-app/` in Android Studio (AGP 8.8.0, Kotlin 2.1.10, Gradle 8.10.2, JDK 17), or use `.github/workflows/robocar-android-apk.yml`.

CI runs Android unit tests, assembles the Debug APK, compiles the P6 sketch for Arduino UNO, and uploads the APK/test report artifacts.

## Verification limits

CI proves compilation and unit tests only. It does not validate HC-05 wiring, serial signal direction, L298N power connections, motor-current behavior, battery stability, watchdog timing on the physical board, or vehicle motion. Physical hardware work requires an experienced adult to review the setup.
