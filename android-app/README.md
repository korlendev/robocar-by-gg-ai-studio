# ROBOCAR Controller — P6 Native Android

Native Kotlin + Jetpack Compose controller for the Arduino UNO + L298N + HC-05 build.
Current version: **0.8.2**.

## Active protocol

- **Only live firmware protocol:** ROBOCAR Protocol v2 (P6). The app no longer offers or sends Legacy RC Man one-byte commands.
- **Default behavior:** every real HC-05 connection starts with `rb2,hello,2`; drive input stays locked until P6 READY is received. Capability flags are negotiated separately for the horn, battery voltage, ultrasonic distance, and graceful disconnect.
- **Transport:** Android Bluetooth Classic RFCOMM/SPP to an already-paired HC-05, 9600 baud.
- **Frames:** newline-terminated lowercase `rb2,` ASCII frames with sequence numbers, ACK/PONG responses, STOP, and firmware watchdog reporting.
- **Command pacing:** one conflated latest-value writer sends at most one frame per 100 ms half-duplex wire interval. Live drive commands take priority over routine PING and battery telemetry. Queue-priority state is synchronized with enqueue/clear operations; all real frames remain printable-ASCII and are encoded as US-ASCII.
- **Error handling:** a protocol error, watchdog trip or missed heartbeat locks drive input, clears pending movement and requests STOP. Manual emergency STOP remains latched until the operator explicitly resets it while P6 is READY.
- **Drive input:** The original two-deck layout is preserved: the left deck has separate FORWARD / REVERSE hold buttons, and the right deck has separate LEFT / RIGHT hold buttons. The analog sticks and their mode selector are removed. Releasing a button returns only that axis to neutral, preserving the other deck's current axis. The Android writer uses the existing conflated latest-command slot; every new target invalidates older unsent movement. Old movement is never replayed from a backlog. Background telemetry yields while drive commands are pending, and frames from an old connection generation are discarded.
- **Ultrasonic obstacle guard:** HC-SR04 measurements are sampled non-blockingly and shown in the Dashboard whether automatic safety is OFF or ON. The Settings switch defaults OFF (distance display only, no proximity beeps or forward lock). When ON, the firmware latches a forward STOP at 25 cm or less and clears it after a valid reading reaches 30 cm or more. Reverse remains available; a cancelled forward target never resumes automatically, and a fresh drive command is required. The setting can be toggled over the active Bluetooth connection without reconnecting. A single forward sensor does not autonomously steer around obstacles.
- **Battery voltage:** firmware advertises `voltage` by default, and the app requests a sample every second and displays the returned `rb2,voltage,mV`. A0 uses the recorded 4.95 kΩ / 4.97 kΩ divider values and a nominal 5.00 V ADC reference. The dashboard displays voltage plus a clearly labelled approximate 2S Li-ion percentage derived from a typical resting-voltage curve; load sag and ADC-reference error can shift the estimate.
- **Buzzer:** the dashboard horn button is enabled after P6 READY advertises `buzzer`. The current firmware targets a 3-pin active buzzer module with a documented 5 V logic input and onboard driver. D11 drives its I/O pin using active-HIGH ON/OFF logic; the firmware also uses short pulses for proximity warnings. Confirm the exact module pin labels and polarity before connecting.
- **Safety:** P6 firmware watchdog is 850 ms. Loss of Bluetooth disarms the session and stops both motor outputs; the obstacle sensor does not steer during link loss. Software STOP is not a physical battery isolator. Voltage and an approximate 2S Li-ion percentage are shown only after real firmware telemetry is received; no current/RPM telemetry is fabricated.

## Firmware

- P6 sketch: `firmware/p6/robocar_p6/robocar_p6.ino`.
- HC-SR04: VCC → 5V, TRIG → D12, ECHO → D2, GND → GND. The firmware samples it non-blockingly.
- Active buzzer module supported by this build: I/O → D11, VCC/+ → regulated 5V, GND/− → common GND. This applies only to a 3-pin module with a documented logic input and onboard driver. Active-LOW modules require `ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL LOW` after confirming their datasheet. Modules marked S/NC/− and bare 2-wire sounders are not covered by this wiring; do not connect them directly to D11.
- D11 now uses steady logic ON/OFF for the active buzzer's internal oscillator; Timer2/PWM is not used. See `docs/P6_HARDWARE_WIRING.md` and [`docs/P6_HARDWARE_WIRING.svg`](../docs/P6_HARDWARE_WIRING.svg) for the three-pin 5V/GND/I/O buzzer and L298N 5V jumper warning.
- Full wire specification: `docs/P6_PROTOCOL_V2.md`.
- Legacy RC Man is not supported by this app. The old firmware file is not overwritten by the P6 sketch and should only be retained as an archive/reference.

## Architecture

- `domain/` — drive models and differential command mixing.
- `protocol/RobocarV2ProtocolCodec.kt` — P6 frame encoder/decoder.
- `protocol/V2FrameWritePacer.kt` — 100 ms P6 wire quiet interval shared by all outbound frames.
- `protocol/V2FrameValidator.kt` — outbound one-line printable-ASCII guard.
- `bluetooth/AndroidClassicBluetoothTransport.kt` — native RFCOMM/SPP transport.
- `bluetooth/MockBluetoothTransport.kt` — isolated demo/test transport.
- `ui/components/SplitDriveControls.kt` — original separate throttle and steering button decks; no analog sticks or control-mode selector.
- `ui/viewmodel/` — connection lifecycle, P6 handshake, latest-value drive writer, sequence allocation, ACK/PONG health monitoring, and STOP handling.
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
