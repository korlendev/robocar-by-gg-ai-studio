# ROBOCAR Protocol v2 — P6

## Status and compatibility

This is a new, separate firmware generation, added as a standalone sketch.
The legacy .ino source is not present in this repository tree; this PR does not
replace or modify the legacy firmware file kept with the existing hardware
project. The Android app defaults to Legacy RC Man mode. Select ROBOCAR v2 only
when this separate P6 sketch has been installed and the hardware setup has been
reviewed by an experienced adult.

P6 source paths:
- Firmware: firmware/p6/robocar_p6/robocar_p6.ino
- Android codec: android-app/app/src/main/java/com/robocar/controller/protocol/RobocarV2ProtocolCodec.kt

## Wire format

9600 baud, Bluetooth Classic SPP, ASCII text, comma-separated fields,
one LF-terminated frame per line. Frames are limited to 79 characters.

All host-to-device P6 frames begin with the lower-case prefix rb2,. This is
intentional: the legacy sketch reacts only to uppercase one-byte commands
(F/B/L/R/G/I/H/J/S), so the v2 handshake and commands do not match them.

| Direction | Frame | Meaning |
|---|---|---|
| Host → MCU | rb2,hello,2 | Negotiate protocol version 2 |
| MCU → Host | rb2,ready,ROBOCAR-UNO,2 | Firmware accepted session |
| Host → MCU | rb2,cmd,seq,left,right | Signed channel requests, each -255…255 |
| MCU → Host | rb2,ack,seq | Command sequence accepted |
| Host → MCU | rb2,ping,seq | Keepalive |
| MCU → Host | rb2,pong,seq | Keepalive response |
| Host → MCU | rb2,stop | Set both channels to zero |
| MCU → Host | rb2,ack,0 | STOP accepted |
| MCU → Host | rb2,status,ROBOCAR-P6,0,0,tripped | Watchdog stopped outputs and disarmed session |
| MCU → Host | rb2,err,CODE | Frame/session/sequence/character error |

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
7. After watchdog trip, the host must reconnect/negotiate again. Firmware will
   not silently resume the previous command.

The Android implementation sends PING approximately every 350 ms after READY.
Joystick CMD frames are rate-limited to at most 10 per second. A shared writer
also enforces a 100 ms minimum quiet interval between every host frame (CMD,
zero-output CMD, PING, HELLO and STOP). Arduino SoftwareSerial cannot transmit
and receive simultaneously, so the host leaves enough time for each ACK/PONG
response before sending another frame. Drive updates remain coalesced by the
input limiter, and queued CMD/PING frames are dropped after a protocol fault.
Intermediate high-frequency UI samples are not queued into a stale backlog.
If PONG/ACK traffic is absent for 1700 ms, the app requests STOP and locks drive
input while leaving the Bluetooth socket open for diagnosis. Protocol errors also
request STOP and lock drive input without automatically closing the socket.
The firmware watchdog is the independent final dead-man timeout.

## Motor channel mapping

- Channel A: ENA D5, IN1 D6, IN2 D7 (logical left).
- Channel B: ENB D10, IN3 D8, IN4 D9 (logical right).
- Positive values mean forward relative to the firmware's electrical mapping;
  negative values reverse. PWM duty is the absolute value, 0…255.

The code deliberately keeps the legacy pin mapping. The physical left/right
assignment and polarity depend on the actual chassis installation and are not
claimed verified by a compile.

## Safety / verification limits

- The legacy sketch is not supported by the current app; the P6 sketch is the sole live protocol.
- P6's all-lowercase rb2, host frames are designed not to match the legacy
  uppercase command switch.
- STOP sets motor-control outputs to zero but is not a physical battery isolator.
- No voltage/current/RPM telemetry is claimed. STATUS contains only firmware
  state and commanded channel values.
- CI compilation and unit tests prove software builds and codec behavior only.
  They do not verify serial wiring, driver power limits, battery health, wheel
  polarity, or physical motion.
