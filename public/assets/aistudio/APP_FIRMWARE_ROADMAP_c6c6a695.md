# App / firmware roadmap — Advanced Level 2

## Recovery first

1. Verify-only legacy `.ino`.
2. Restore physical wiring using the new user-redrawn schematic + RC Man video, with power path checked before energizing.
3. Upload unchanged legacy sketch after review.
4. Use old Bluetooth RC Car Controller Android app to confirm legacy behavior.

## New app stack

- Google AI Studio Build mode.
- Native Android Kotlin + Jetpack Compose + Material 3.
- Bluetooth Classic RFCOMM/SPP to HC-05 (not BLE).

## Milestones

- P4: UI prototype with mock transport: Dashboard, paired-device picker, connection state, D-pad, diagonal buttons, STOP, event log.
- P5: Bluetooth Classic connection manager, Android permissions, background read/write, no motion command on connect.
- P6: shared versioned protocol and new Arduino C++ firmware.

## Compatibility rules

- Start with legacy command compatibility: `F/B/L/R/I/G/J/H/S`.
- Legacy speed remains fixed at PWM 150; disable speed slider until new firmware supports it.
- New features require both app and firmware changes and a protocol compatibility declaration.
- Add ACK, command timeout/watchdog, speed control and diagnostics in a versioned upgrade.
- Do not report simulated sensor values as real telemetry.
