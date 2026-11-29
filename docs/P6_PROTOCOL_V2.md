# ROBOCAR Protocol v2 — P6

## Current status

P6 is the active app-to-firmware protocol.

- Android app: **ROBOCAR Controller v0.6.1**.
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
| MCU → Host | `rb2,ready,ROBOCAR-UNO,2` | Firmware accepted session |
| Host → MCU | `rb2,cmd,seq,left,right` | Signed channel requests, each -255…255 |
| MCU → Host | `rb2,ack,seq` | Command sequence accepted |
| Host → MCU | `rb2,ping,seq` | Keepalive |
| MCU → Host | `rb2,pong,seq` | Keepalive response |
| Host → MCU | `rb2,stop` | Set both channels to zero |
| MCU → Host | `rb2,ack,0` | STOP accepted |
| MCU → Host | `rb2,status,ROBOCAR-P6,0,0,tripped` | Watchdog stopped outputs and disarmed session |
| MCU → Host | `rb2,err,CODE` | Frame/session/sequence/character error |

Sequence numbers range from 1 to 65535, are shared by CMD and PING, and must
increase modulo 16-bit wrap. Duplicate or stale sequences are rejected.

## Session and watchdog behavior

1. Firmware boots with both PWM outputs and direction pins set to zero.
2. Firmware ignores drive and ping frames until a valid v2 HELLO is received.
3. A successful HELLO returns READY and arms a session in the stopped state.
4. Valid CMD applies the two signed channel values and returns ACK.
5. PING refreshes the same 1250 ms firmware watchdog and returns PONG.
6. If no valid host frame arrives within 1250 ms, firmware sets both channel
   outputs to zero, disarms the session and emits the tripped STATUS frame.
7. After watchdog trip, the host must reconnect and negotiate again. Firmware
   will not silently resume the previous command.

The Android implementation sends PING approximately every 350 ms after READY.
Joystick CMD frames are rate-limited to at most 10 per second. A shared writer
enforces a 100 ms minimum quiet interval between every host frame (CMD, PING,
HELLO and STOP). This gives the Arduino UNO SoftwareSerial link time to switch
between transmitting and receiving ACK/PONG responses. Drive updates are
coalesced; high-frequency UI samples are not queued into a stale backlog.

If ACK/PONG traffic is absent for 1700 ms, the app requests STOP and locks drive
input while leaving the Bluetooth socket open for diagnosis. Protocol errors
also lock drive input and request STOP without automatically closing the
socket. The firmware watchdog is an independent fallback.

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
  hardware tests.
- STOP sets motor-control outputs to zero; it is not a physical battery isolator.
- No voltage/current/RPM telemetry is claimed. STATUS contains firmware state
  and commanded channel values only.
- Wiring, driver power connections, battery condition and motor behavior must
  be reviewed by an experienced adult before physical testing.
