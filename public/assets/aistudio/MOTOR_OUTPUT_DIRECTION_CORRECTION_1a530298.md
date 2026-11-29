# Motor output polarity / direction correction

Yes. A brushed DC motor reverses direction when its polarity across the two H-bridge outputs is reversed.

## As drawn

- Channel A: OUT1 + OUT2 -> M1/M2 parallel group.
- Channel B: OUT3 + OUT4 -> M3/M4 parallel group.

## Correction cases

| Observation | Correction after power is fully disconnected |
|---|---|
| Both M1 and M2 rotate opposite to desired direction | Swap the two common wires at OUT1 and OUT2, or invert channel A direction logic in firmware. |
| Both M3 and M4 rotate opposite to desired direction | Swap the two common wires at OUT3 and OUT4, or invert channel B direction logic in firmware. |
| Only one motor in a parallel pair rotates opposite to its partner | Swap only that motor's two leads. |
| Left/right groups are assigned to the wrong L298N channel | Correct group-to-channel assignment or update app/firmware mapping; polarity swap alone does not exchange sides. |

Disconnect the battery and turn off the switch before changing any motor lead. Never hot-plug motor wires. Verify the actual motor orientation and wheel movement with an adult/experienced electronics helper, a physical power cut-off, and the vehicle secured.

Two parallel motors share one channel and their currents add. Check current/temperature capability before sustained operation.
