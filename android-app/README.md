# ROBOCAR Controller — P6 Native Android

Native Kotlin + Jetpack Compose controller for the Arduino UNO + L298N + HC-05 build.
Current version: **0.8.6**.

## Active protocol

- **Only live firmware protocol:** ROBOCAR Protocol v2 (P6). The app no longer offers or sends Legacy RC Man one-byte commands.
- **Default behavior:** every real HC-05 connection starts with `rb2,hello,2`; drive input stays locked until P6 READY is received. Capability flags are negotiated separately for the horn, battery voltage, ultrasonic distance, and graceful disconnect.
- **Transport:** Android Bluetooth Classic RFCOMM/SPP to an already-paired HC-05, 9600 baud.
- **Frames:** newline-terminated lowercase `rb2,` ASCII frames with sequence numbers, ACK/PONG responses, STOP, and firmware watchdog reporting. Outbound strings are rejected unless they are a single printable-ASCII frame; inbound bytes are parsed strictly as bounded ASCII lines instead of silently replacing invalid bytes.
- **Command pacing:** one conflated latest-value writer sends at most one frame per 100 ms half-duplex wire interval. PING remains approximately every 350 ms; HC-SR04 requests are reduced to every 1000 ms and voltage requests to every 5 seconds to reduce SoftwareSerial traffic. Live drive commands take priority over routine telemetry. Queue-priority state is synchronized with enqueue/clear operations; all real frames remain printable-ASCII and are encoded as US-ASCII.
- **Error handling:** a protocol error, watchdog trip or missed heartbeat locks drive input, clears pending movement and requests STOP. Manual emergency STOP remains latched until the operator explicitly resets it while P6 is READY.
- **Drive input:** The original two-deck layout is preserved: the left deck has separate FORWARD / REVERSE hold buttons, and the right deck has separate LEFT / RIGHT hold buttons. The analog sticks and their mode selector are removed. Releasing a button returns only that axis to neutral, preserving the other deck's current axis. The Android writer uses the existing conflated latest-command slot; every new target invalidates older unsent movement. Old movement is never replayed from a backlog. Background telemetry yields while drive commands are pending, and frames from an old connection generation are discarded.
- **Ultrasonic obstacle guard:** HC-SR04 measurements are sampled non-blockingly and shown in the Dashboard whether automatic safety is OFF or ON. The Settings switch defaults OFF (distance display only, no proximity beeps or forward lock). When ON, the firmware latches a forward STOP at 25 cm or less and clears it after a valid reading reaches 30 cm or more. Reverse remains available; a cancelled forward target never resumes automatically, and a fresh drive command is required. The setting can be toggled over the active Bluetooth connection without reconnecting. A single forward sensor does not autonomously steer around obstacles.
- **Battery voltage:** firmware advertises `voltage` by default, and the app requests a sample every 5 seconds and displays the returned `rb2,voltage,mV`. A0 uses the recorded 4.95 kΩ / 4.97 kΩ divider values and a nominal 5.00 V ADC reference. The dashboard displays voltage plus a clearly labelled approximate 2S Li-ion percentage derived from a typical resting-voltage curve; load sag and ADC-reference error can shift the estimate.
- **Buzzer:** the dashboard horn button is enabled after P6 READY advertises `buzzer`. The current firmware targets a 3-pin active buzzer module with a documented 5 V logic input and onboard driver. D11 drives its I/O pin using active-LOW ON/OFF logic (LOW = sound, HIGH = silent); the firmware also uses finite event tones and short proximity pulses when obstacle safety is enabled. Confirm the exact module pin labels and polarity before connecting.
- **Bluetooth diagnostics:** connection failures are logged once; remote socket closure is distinguished from malformed P6 protocol frames. An `INVALID_CHARACTER_0xNN` response means the UNO received a non-ASCII byte; the app's outbound validator blocks such bytes. A single corrupt line latches drive STOP but keeps PING alive for diagnosis; repeated events point to HC-05 UART signal/ground/baud/power noise or another serial host rather than a valid app frame. Socket read failures are reported once with their terminal reason, and the app never auto-reconnects or restores motion.
- **Safety:** P6 firmware watchdog is 850 ms. Loss of Bluetooth disarms the session and stops both motor outputs; the obstacle sensor does not steer during link loss. Software STOP is not a physical battery isolator. Voltage and an approximate 2S Li-ion percentage are shown only after real firmware telemetry is received; no current/RPM telemetry is fabricated.

## Firmware

- P6 sketch: `firmware/p6/robocar_p6/robocar_p6.ino`.
- HC-SR04: VCC → Arduino UNO 5V, TRIG → D12, ECHO → D2, GND → common GND.
- Three-pin active buzzer labelled 5V / GND / I/O: 5V → Arduino UNO 5V, GND → common GND, I/O → D11. The current firmware is active-LOW by default (D11 LOW = ON, HIGH = OFF), selected to match the reported inverted behavior. Use this only if the module accepts 5V supply and 5V logic on I/O.
- GND may be taken from the UNO or L298N GND terminal only when those grounds are electrically connected. The L298N +5V terminal is not always an output: on common boards, 5V-EN installed makes it a regulator output; 5V-EN removed makes it a logic 5V input. Do not tie that regulator output to the Arduino 5V rail. Until the exact L298N board/jumper state is checked, use the UNO regulated 5V pin or a separate regulated 5V rail and keep grounds common.
- D11 now uses steady logic ON/OFF for the active buzzer's internal oscillator; Timer2/PWM is not used. See `docs/P6_HARDWARE_WIRING.md` and [`docs/P6_HARDWARE_WIRING.svg`](../docs/P6_HARDWARE_WIRING.svg) for the three-pin 5V/GND/I/O buzzer and L298N 5V jumper warning.
- Full wire specification: `docs/P6_PROTOCOL_V2.md`.
- Legacy RC Man is not supported by this app. The old firmware file is not overwritten by the P6 sketch and should only be retained as an archive/reference.

## Architecture

- `domain/` — drive models and differential command mixing.
- `protocol/RobocarV2ProtocolCodec.kt` — P6 frame encoder/decoder.
- `protocol/V2FrameWritePacer.kt` — 100 ms P6 wire quiet interval shared by all outbound frames.
- `protocol/V2FrameValidator.kt` — outbound one-line printable-ASCII guard.
- `bluetooth/AndroidClassicBluetoothTransport.kt` — native RFCOMM/SPP transport with bounded strict-ASCII receive parsing, serialized writes, and stale-socket cleanup.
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
