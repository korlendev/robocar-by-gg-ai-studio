# P6 hardware wiring — HC-SR04 + active buzzer module

This wiring sheet follows the current P6 firmware pin map. It covers only the low-voltage sensor and a specific kind of active buzzer module; it does not replace review of the motor driver or battery wiring.

## 1. Pin map verified against the firmware

| Arduino UNO | Device | Connection |
|---|---|---|
| 5V | HC-SR04 | VCC |
| D12 | HC-SR04 | TRIG |
| D2 | HC-SR04 | ECHO |
| GND | HC-SR04 | GND |
| D11 | Active buzzer logic module | SIG / IN |
| 5V | Active buzzer logic module | VCC / + |
| GND | Active buzzer logic module | GND / − |
| D4 / D3 | HC-05 | RX / TX in firmware's SoftwareSerial constructor order |
| D5, D6, D7 | L298N | ENA, IN1, IN2 |
| D8, D9, D10 | L298N | IN3, IN4, ENB |
| A0 | Battery divider | Sense output |

**HC- SR04:** connect VCC to regulated 5V, TRIG to D12, ECHO to D2, and GND to common ground. The Uno is a 5V-logic board, matching the common 5V HC-SR04 variant. Do not copy this direct ECHO connection to a 3.3V-only controller.

## 2. Active buzzer module supported by this firmware build

The firmware is configured for a **3-pin active buzzer module with a documented logic input and onboard driver**, labelled:

- SIG / IN
- VCC / +
- GND / −

Connect SIG/IN → D11, VCC/+ → regulated 5V, and GND/− → Arduino GND. The module and Uno must share ground. The module must explicitly support 5V supply and a 5V logic input.

The firmware defaults to active-HIGH: D11 HIGH = sound, D11 LOW = silent. If the exact module documentation confirms active-LOW, change `ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL HIGH` to `LOW` in the sketch and rebuild.

**Do not assume every 3-pin buzzer board has this pinout.** Some KY-012-style boards label their pins S / NC / −; the middle pin is not VCC on that variant. A bare 2-wire buzzer or the previously recovered motherboard sounder is not covered by this diagram. Do not connect those parts directly to D11. Identify the exact board and its input/current specification first.

An active buzzer has a built-in oscillator and fixed pitch. This firmware therefore uses simple ON/OFF pulses rather than a 2.4 kHz Timer2 waveform. The app's manual horn pulse is 220 ms. When automatic obstacle safety is enabled, the firmware also makes 60 ms warning pulses at approximately 800 / 420 / 230 / 140 ms intervals as the measured distance moves into nearer ranges.

## 3. Existing firmware pin assignments that must not be reused

- HC-05: D4 (software RX), D3 (software TX), 9600 baud.
- L298N: ENA D5, IN1 D6, IN2 D7, IN3 D8, IN4 D9, ENB D10.
- Battery divider sense: A0.
- Active buzzer logic: D11.
- HC-SR04: TRIG D12, ECHO D2.

Do not move these wires without changing the firmware and checking the pin conflicts.

## 4. Safe connection order

1. Turn off and disconnect USB and motor/battery power before moving any wire.
2. Read the labels printed on the sensor and buzzer board. Do not infer pin order from the board's physical orientation.
3. Connect the sensor and supported active-buzzer module only after confirming their exact pin labels and 5V ratings.
4. Check for loose strands and shorts; have an experienced adult review the low-voltage wiring before power is restored.
5. Test the sensor reading and horn with the drive wheels clear of the surface and the physical stop method available. Do not treat a blank/no-echo reading as proof that the path is clear.

## 5. What CI does and does not verify

CI compiles the Android app and Arduino UNO firmware. It does not identify the physical buzzer module, confirm its polarity/current, verify the actual wiring, or prove the sensor's stopping distance on the assembled vehicle.
