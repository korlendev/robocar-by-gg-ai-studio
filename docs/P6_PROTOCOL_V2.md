# ROBOCAR Protocol v2 — P6

## Current status

P6 is the active app-to-firmware protocol.

- Android app: **ROBOCAR Controller v0.8.7**.
- Live firmware protocol: **ROBOCAR Protocol v2 only**.
- The Android app no longer offers Legacy RC Man mode and does not send the legacy one-byte movement alphabet.
- Firmware source: `firmware/p6/robocar_p6/robocar_p6.ino`.
- Android codec: `android-app/app/src/main/java/com/robocar/controller/protocol/RobocarV2ProtocolCodec.kt`.

The earlier RC Man sketch is not replaced by this file. It is not compatible with the current Android app.

## Wire format

9600 baud, Bluetooth Classic SPP, printable ASCII text, comma-separated fields,
one LF-terminated frame per line. Frames are limited to 79 characters.

All host-to-device P6 frames use the lowercase `rb2,` prefix. This makes the
v2 handshake and commands distinct from the legacy uppercase one-byte command
alphabet.

| Direction | Frame | Meaning |
|---|---|---|
| Host → MCU | `rb2,hello,2` | Negotiate protocol version 2 |
| MCU → Host | `rb2,ready,ROBOCAR-UNO,2` | Firmware accepted session without optional commands |
| MCU → Host | `rb2,ready,ROBOCAR-UNO,2,bye+distance+safety` | Firmware supports graceful disarm, HC-SR04 telemetry and host-controlled obstacle safety |
| MCU → Host | `rb2,ready,ROBOCAR-UNO,2,buzzer+bye` | Firmware supports buzzer and graceful disconnect | 
| MCU → Host | `rb2,ready,ROBOCAR-UNO,2,bye+voltage` | Firmware supports voltage telemetry and graceful disconnect |
| Host → MCU | `rb2,cmd,seq,left,right` | Signed channel requests, each -255…255 |
| MCU → Host | `rb2,ack,seq` | Command sequence accepted |
| Host → MCU | `rb2,ping,seq` | Keepalive |
| Host → MCU | `rb2,voltage` | Request one battery-voltage sample when the voltage capability is advertised |
| Host → MCU | `rb2,distance` | Request one HC-SR04 distance sample when the distance capability is advertised |
| Host → MCU | `rb2,safety,on` / `rb2,safety,off` | Enable or disable the local forward obstacle interlock and distance beeper without reconnecting |
| MCU → Host | `rb2,distance,cm,blocked` | Distance in cm (0 means no valid echo); blocked is 1 when the forward obstacle interlock is latched |
| MCU → Host | `rb2,pong,seq` | Keepalive response |
| MCU → Host | `rb2,voltage,mV` | Battery voltage in millivolts, returned in response to the host request |
| Host → MCU | `rb2,stop` | Set both channels to zero |
| Host → MCU | `rb2,stop,alert` | Set both channels to zero and play the error/emergency sound pattern |
| MCU → Host | `rb2,ack,0` | STOP accepted |
| Host → MCU | `rb2,horn,on` / `rb2,horn,off` | Momentary horn pulse; sent only when `buzzer` capability is advertised |
| Host → MCU | `rb2,bye` | Graceful disconnect: stop outputs, disarm the session and play disconnect pattern |
| MCU → Host | `rb2,status,ROBOCAR-P6,0,0,tripped` | Watchdog stopped outputs and disarmed session |
| MCU → Host | `rb2,err,CODE` | Frame/session/sequence/character error |

Sequence numbers range from 1 to 65535, are shared by CMD and PING, and must
increase modulo 16-bit wrap. Duplicate or stale sequences are rejected.

## Session and watchdog behavior

1. Firmware boots with both PWM outputs and direction pins set to zero.
2. Firmware ignores drive and ping frames until a valid v2 HELLO is received.
3. A successful HELLO returns READY and arms a session in the stopped state.
4. Valid CMD applies the two signed channel values and returns ACK.
5. PING refreshes the same 850 ms firmware watchdog and returns PONG.
6. If no valid host frame arrives within 850 ms, firmware sets both channel
   outputs to zero, disarms the session and emits the tripped STATUS frame.
7. After watchdog trip, the host must reconnect and negotiate again. Firmware
   will not silently resume the previous command.

The Android implementation keeps the P6 watchdog alive with a priority PING
approximately every 350 ms after READY. It requests battery voltage every
2 seconds and ultrasonic distance every 300 ms. The conflated drive writer
keeps only the newest pending throttle/steering mix; low-priority telemetry
yields while a drive command is pending and cannot block the heartbeat loop.
A shared 100 ms minimum quiet interval remains between host frames to preserve
half-duplex margin for the 9600-baud SoftwareSerial reply. The transport accepts
only printable-ASCII P6 lines and writes US-ASCII bytes. The receive loop reads
bounded raw bytes and drops non-ASCII or overlong lines without replacement
characters. After an unexpected RFCOMM peer close, the app attempts at most
three reconnects with 1/2/4-second backoff; every new session starts with zero
drive output and requires a fresh operator command.

Each command carries the connection generation it was created in. Reconnects,
protocol faults, watchdog trips and STOP invalidate older pending drive samples.
The writer re-checks the generation after waiting for the half-duplex quiet
interval, immediately before transmitting.

If ACK/PONG traffic is absent for 1700 ms, the app locks drive input, discards
pending motion and requests `rb2,stop,alert`. Malformed protocol/session errors lock drive input and request STOP without automatically closing the socket. A firmware `INVALID_CHARACTER_0xNN` report is treated as a recoverable UART-corruption warning: the app latches drive STOP, sends STOP, keeps PING active and requires the operator to release the STOP latch manually after checking the physical link. This avoids turning one noisy byte into a needless session teardown. The firmware
watchdog remains an independent fallback.

## Battery voltage telemetry

The firmware samples the battery divider on A0 and answers a host
`rb2,voltage` request with `rb2,voltage,measured_mV,filtered_mV`. The first
value is the averaged ADC measurement displayed as the actual Volt line; the
second is a 3:1 low-pass value used for SOC so motor-load sag does not create
large instant percentage jumps. The app polls every 2 seconds after READY.
Calibration uses the recorded divider values: 4,950 ohms on the high side and
4,970 ohms on the low side, with a nominal 5,000 mV ADC reference. At 8,400 mV
pack input, the expected ADC input is about 4,208 mV and the ideal divider
scale factor is 1.99598.

**Voltage telemetry is enabled by default** with
`ROBOCAR_VOLTAGE_DIVIDER_ENABLED 1`. The app displays the real firmware
voltage and an explicitly approximate 2S Li-ion state-of-charge estimate.
The percentage is interpolated from a representative *resting-voltage* 2S
Li-ion curve (about 6.70 V = 0%, 7.34 V = 10%, 7.60 V = 50%, 7.96 V = 80%,
8.40 V = 100%). It is an estimate, not a fuel gauge: voltage under motor load,
temperature, cell chemistry/age, cell mismatch and ADC-reference error all
affect it. The 3:1 filter reduces short sag spikes; it cannot replace a BMS
coulomb counter or calibration. Check the actual battery datasheet and measure
the UNO 5V/AVcc rail with a multimeter before adjusting
`BATTERY_ADC_REFERENCE_MV`.

## HC-SR04 front obstacle interlock

The P6 firmware uses the HC-SR04 on D12 (TRIG) and D2 (ECHO). Echo timing is
sampled with a non-blocking state machine; it does not wait inside the main
loop for a full echo pulse. The minimum trigger interval is 70 ms and echo
collection times out after 25 ms. Valid distances are 2–400 cm.

Distance telemetry is always available independently of the safety setting.
The automatic interlock defaults to **OFF** after power-up and each new P6
session, so the default behavior is display-only with no proximity beeping.
The Android Settings switch sends `rb2,safety,on` or `rb2,safety,off`; it can
change state while Bluetooth remains connected.

When enabled, a fresh valid reading at or below 25 cm latches the forward
interlock and cancels a current forward target (both motor channels go to zero).
Reverse remains available. A fresh valid reading of 30 cm or more clears the
latch; readings from 26 to 29 cm retain its previous state for hysteresis.
**No echo / invalid / stale distance clears the proximity latch and does not
block a new forward command.** This matches the requested behavior for
`-- cm`: the vehicle may move forward, but the sensor is unavailable and no
forward obstacle protection is active until valid distance telemetry returns.
A cancelled target is never resumed automatically; a fresh drive command is
required after a stop. Turning the switch off also clears the latch without
restoring a cancelled target.

With the active buzzer module output enabled, proximity beeps become faster
as distance decreases: about 800 ms at 61–100 cm, 420 ms at 41–60 cm,
230 ms at 26–40 cm, and 140 ms at 25 cm or less. Each alert is a short
60 ms ON pulse. No proximity beep is scheduled above 100 cm. This is a
fixed-pitch active buzzer: distance changes the beep cadence, not the tone.

A single front-facing HC-SR04 cannot determine whether a left or right route
is clear. The firmware therefore does not autonomously steer around objects,
and it does not attempt to steer when Bluetooth is lost. The independent
850 ms host watchdog still disarms the session and stops both motors if host
traffic disappears. The sensor is an additional obstacle interlock, not a
replacement for supervision, a physical emergency stop, or safe testing.
No-echo readings are displayed as unavailable/out-of-range. In the requested
fail-open mode they do not block forward motion; treat `-- cm` as sensor
unavailable, not as a verified clear path.

## Buzzer capability

The P6 sketch contains distinct event patterns for a successful HELLO/READY
connection, graceful `rb2,bye` disconnect, emergency/error STOP, and unexpected
link loss after the 850 ms watchdog expires. A momentary horn press uses
`rb2,horn,on` followed by `rb2,horn,off`. An abrupt Bluetooth loss is detected
by the firmware watchdog because the app can no longer send a disconnect frame.

The active buzzer module signal is assigned to D11. The firmware now uses a
logic-level ON/OFF signal; it does not use Timer2 or generate a 2.4 kHz PWM
waveform. Active buzzers contain their own oscillator, so the app and firmware
create alerts by pulsing the input. The app's manual horn command is a
220 ms pulse. The firmware also plays connection/disconnection/error patterns
and the proximity cadence described above.

The firmware enables this capability with
`ROBOCAR_ACTIVE_BUZZER_MODULE_ENABLED 1` and advertises `buzzer` in READY,
which makes the existing app horn control available after a fresh Bluetooth
handshake. The current build uses active-LOW through
`ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL LOW`: D11 LOW turns the buzzer on and
D11 HIGH turns it off. This polarity was selected after the reported
hardware behavior (silent while the app's ON command is held, sounding again
after its OFF command), which is the inverse of the previous active-HIGH
configuration. Verify against the module's own specification before changing it.

**Wiring supported by this default build:** a 3-pin active buzzer module
explicitly labelled `I/O`, `VCC/+`, and `GND/-`, with an onboard input
driver and a documented 5 V supply. Connect D11 to I/O, regulated 5 V to
VCC/+, and common GND to GND/-. This schematic does not cover bare 2-wire
sounders or modules whose middle pin is marked NC. Module pin order and input
polarity vary; do not infer pin order from appearance. Do not connect the
previously recovered motherboard sounder directly to D11.

The firmware now reports the first rejected input byte as
`INVALID_CHARACTER_0xNN`, making the UART/parser failure easier to distinguish
from a malformed frame or stale sequence.
 
## Motor channel mapping

- Channel A: ENA D5, IN1 D6, IN2 D7 (logical left).
- Channel B: ENB D10, IN3 D8, IN4 D9 (logical right).
- Positive values mean forward relative to the firmware's electrical mapping;
  negative values reverse. PWM duty is the absolute value, 0…255.

The firmware keeps the established motor-driver pin mapping. Physical left/right
assignment and polarity depend on the actual chassis installation.

## Verification and safety limits

- CI checks Android unit tests, Android Debug APK assembly, and compilation for
  Arduino UNO. These checks do not prove hardware behavior.
- Basic movement using the current app and P6 firmware has been reported working
  on the assembled vehicle.
- STOP and watchdog behavior have not been separately recorded as accepted
  hardware tests. The active buzzer module output is now enabled in firmware
  and compile-tested, but its sound, polarity and current have not been
  physically verified on the user's exact module.
- STOP sets motor-control outputs to zero; it is not a physical battery isolator.
- Battery-voltage telemetry is enabled by default in the P6 build and is
  dependent on the external divider being present. Its accuracy depends on
  calibration of the nominal ADC reference; no current/RPM telemetry is
  claimed. STATUS contains firmware state and commanded channel values only.
- Wiring, driver power connections, battery condition and motor behavior must
  be reviewed by an experienced adult before physical testing.
