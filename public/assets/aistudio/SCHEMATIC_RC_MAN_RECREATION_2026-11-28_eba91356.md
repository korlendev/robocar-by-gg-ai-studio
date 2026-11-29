# Schematic — User redraw based on RC Man video (2026-11-28)

- Drawing title: ARDUINO RC CAR by KorlenDev
- Revision: 1.0
- Date: 2026-11-28
- Image: `../assets/06_user_recreated_rc_man_schematic_2026-11-28.png`
- Status: newest reference drawing; not physically verified because the modules remain disconnected.

## Arduino to L298N control pins

| UNO | L298N |
|---|---|
| D5 | ENA |
| D6 | IN1 |
| D7 | IN2 |
| D8 | IN3 |
| D9 | IN4 |
| D10 | ENB |

These match the motor pin constants in the supplied legacy sketch.

## HC-05 UART

The drawing appears to cross the HC-05 RXD/TXD pair to Arduino D3/D4. This matches `SoftwareSerial HC05(4,3)` interpreted as `(RX,TX)`: Arduino D4 receives from HC-05 TXD; Arduino D3 sends to HC-05 RXD. HC-05 VCC/GND are drawn to UNO 5V/GND. Confirm labels on the actual breakout before wiring.

## Motor grouping

- OUT1/OUT2: M1 and M2 in parallel (channel A).
- OUT3/OUT4: M3 and M4 in parallel (channel B).

The exact left/right vehicle side of each pair should be recorded during physical rebuild. The L298N has two H-bridge channels, so each pair moves together.

## Power review required

The drawing shows a 2x18650 pack labelled approximately 7.2V and L298N power labels +12V/GND/+5V. The L298N +5V net appears to be drawn to UNO VIN; treat this as a red flag and do not energize until verified. Arduino UNO Rev3 guidance recommends 7–12V at VIN; VIN feeds the onboard regulator. Verify whether the L298N 5V terminal is input or regulator output based on the module jumper. Check motor voltage compatibility and pack condition. Official power guidance: https://docs.arduino.cc/learn/electronics/power-pins/ . The 7.2V note is not a measurement and does not prove cell topology.
