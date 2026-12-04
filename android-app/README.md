# ROBOCAR Controller — P6 Native Android

Native Kotlin + Jetpack Compose controller for the Arduino UNO + L298N + HC-05 build.
Current version: **0.8.9**.

## Active protocol

- **Only live firmware protocol:** ROBOCAR Protocol v2 (P6). The app no longer offers or sends Legacy RC Man one-byte commands.
- **Default behavior:** every real HC-05 connection starts with `rb2,hello,2`; drive input stays locked until P6 READY is received. Capability flags are negotiated separately for the horn, battery voltage, ultrasonic distance, and graceful disconnect.
- **Transport:** Android Bluetooth Classic RFCOMM/SPP to an already-paired HC-05, 9600 baud.
- **Frames:** newline-terminated lowercase `rb2,` ASCII frames with sequence numbers, ACK/PONG responses, STOP, and firmware watchdog reporting. Outbound strings are rejected unless they are a single printable-ASCII frame; inbound bytes are parsed strictly as bounded ASCII lines instead of silently replacing invalid bytes.
- **Command pacing:** one conflated latest-value writer sends at most one frame per 100 ms half-duplex wire interval. PING is prioritized at approximately every 350 ms; HC-SR04 requests are polled every 300 ms and battery voltage every 2 seconds. Low-priority telemetry yields while a drive command is pending, but cannot block the heartbeat loop. All real frames remain printable-ASCII and are encoded as US-ASCII.
- **Error handling:** a protocol error, watchdog trip or missed heartbeat locks drive input, clears pending movement and requests STOP. Manual emergency STOP remains latched until the operator explicitly resets it while P6 is READY.
- **Drive input:** The original two-deck layout is preserved: the left deck has separate FORWARD / REVERSE hold buttons, and the right deck has separate LEFT / RIGHT hold buttons. The analog sticks and their mode selector are removed. Releasing a button returns only that axis to neutral, preserving the other deck's current axis. The Android writer uses the existing conflated latest-command slot; every new target invalidates older unsent movement. Old movement is never replayed from a backlog. Background telemetry yields while drive commands are pending, and frames from an old connection generation are discarded.
- **Ultrasonic obstacle guard:** HC-SR04 measurements are sampled every ~70 ms and dashboard telemetry is polled every 300 ms. The Settings switch defaults OFF. When ON, only a fresh valid reading at 25 cm or less latches forward STOP; a valid reading at 30 cm or more clears it. No-echo/`-- cm` clears the proximity latch and does not block forward movement, as requested; in that state the sensor is unavailable and provides no forward protection. Reverse remains available. A cancelled forward target never resumes automatically; a fresh drive command is required. Proximity beeps run only on valid readings. A single front sensor cannot autonomously steer.
- **Battery display:** the dashboard battery panel always reserves a separate, readable `VOLT 7.XXV` line for measured pack voltage; it shows a waiting indicator until the first real reading arrives. The percentage remains based on the filtered voltage.
- **Battery voltage:** firmware samples 32 ADC readings per request and returns `rb2,voltage,measured_mV,filtered_mV`. The app polls every 2 seconds. The small Volt line shows the measured averaged voltage; SOC uses the filtered value so motor-start voltage sag does not cause a large instant percentage jump. A0 uses the recorded 4.95 kΩ / 4.97 kΩ divider and nominal 5.00 V ADC reference. The 2S Li-ion percentage is still an estimate from resting-voltage behavior, not a BMS fuel gauge; calibrate the ADC-reference constant against a multimeter reading for the actual UNO 5V rail.
- **Buzzer:** the dashboard horn button is enabled after P6 READY advertises `buzzer`. The current firmware targets a 3-pin active buzzer module with a documented 5 V logic input and onboard driver. D11 drives its I/O pin using active-LOW ON/OFF logic (LOW = sound, HIGH = silent); the firmware also uses finite event tones and short proximity pulses when obstacle safety is enabled. Confirm the exact module pin labels and polarity before connecting.
- **Bluetooth diagnostics:** connection failures are logged once; remote socket closure is distinguished from malformed P6 protocol frames. An `INVALID_CHARACTER_0xNN` response means the UNO received a non-ASCII byte; the app's outbound validator blocks such bytes. A single corrupt line latches drive STOP but keeps the high-priority PING alive. After an unexpected RFCOMM peer close, the app makes at most three reconnect attempts (1/2/4 s backoff); every reconnect negotiates a new P6 session with zero drive targets and requires a fresh operator command. No previous movement is restored.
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
