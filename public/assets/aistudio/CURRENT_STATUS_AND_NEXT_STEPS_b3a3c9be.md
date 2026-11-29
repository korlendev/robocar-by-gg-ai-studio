# CURRENT STATUS & NEXT STEPS — v2.3

## Current status (2026-11-28)

| Item | Status |
|---|---|
| Arduino IDE / UNO selection | Done |
| USB COM detection | Done |
| VID/PID | `1A86:7523`, SN null |
| Blink Verify | Passed |
| Blink Upload | Passed; L LED blinked per user report |
| Current sketch in UNO | Blink |
| Legacy `.ino` Verify | Not done |
| Legacy `.ino` Upload | Not done |
| New schematic | User redrew based on RC Man video; included, not physically verified |
| Car modules / motors | Still disconnected |
| HC-05 Bluetooth | Not retested |
| L298N / motor direction | Not retested |
| New app | Not started |

## Next action: Phase P1

Open `../firmware/legacy/legacy_firmware_as_provided.ino` in Arduino IDE, select Arduino Uno + recognized COM, press **Verify only**. Do not Upload yet. Report exact compile result. This is a software compile check, not a circuit/motor test.

## Then

P2: review schematic power path and physical board terminal markings; restore wiring only after adult/experienced review. P3: upload legacy sketch and use the same old Bluetooth RC Car Controller app. P4-P6: build new app, native Bluetooth and synchronized new firmware/protocol.
