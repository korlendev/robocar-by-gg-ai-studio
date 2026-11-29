# Legacy firmware analysis

Source: `../firmware/legacy/legacy_firmware_as_provided.ino` (preserved exactly as supplied).

## Pin map from code

`SoftwareSerial HC05(4,3)` uses `(RX, TX)` order, so Arduino D4 is software RX and D3 is software TX. Expected cross connection: HC-05 TXD -> D4; HC-05 RXD <- D3.

| Signal | UNO pin |
|---|---:|
| HC-05 TXD -> software RX | D4 |
| HC-05 RXD <- software TX | D3 |
| ENA | D5 |
| IN1 | D6 |
| IN2 | D7 |
| IN3 | D8 |
| IN4 | D9 |
| ENB | D10 |

Motor pin map aligns with the new schematic from 2026-11-28. This is document-to-document agreement only; it is not a physical test.

## Operating details

- HC-05 UART: 9600 baud.
- USB debug Serial: 9600 baud.
- PWM fixed at 150 on ENA/ENB; no Bluetooth speed command.
- Commands: F, B, L, R, I, G, J, H, S.
- No watchdog, no disconnect timeout, no ACK, no telemetry.

## Current verification state

Blink Verify/Upload passed on the UNO. The legacy sketch has not yet been Verify-tested or uploaded during this recovery. The source is considered a legacy reference because the user remembers it working previously; do not mark it as tested in the current session.
