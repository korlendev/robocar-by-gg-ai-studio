#include <SoftwareSerial.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>

// ROBOCAR Protocol v2 — separate from the immutable RC Man legacy sketch.
// HC-05 UART mapping: SoftwareSerial RX=D4, TX=D3, 9600 baud.
SoftwareSerial HC05(4, 3);

const uint8_t ENA = 5;
const uint8_t IN1 = 6;
const uint8_t IN2 = 7;
const uint8_t IN3 = 8;
const uint8_t IN4 = 9;
const uint8_t ENB = 10;

// Enable a 3-pin ACTIVE buzzer module that has a documented logic input
// and its own onboard driver. This is not for a bare 2-wire buzzer element.
#define ROBOCAR_ACTIVE_BUZZER_MODULE_ENABLED 1

// The user's 3-pin 5V/GND/I/O module behaves as active-LOW:
// I/O LOW = buzzer ON; I/O HIGH = buzzer OFF.
// Override only if the exact module documentation proves otherwise.
#ifndef ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL
#define ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL LOW
#endif

// Battery voltage measurement uses the verified 4.95 kΩ / 4.97 kΩ divider.
// Set this to 0 at build time to produce a firmware image without voltage polling.
#ifndef ROBOCAR_VOLTAGE_DIVIDER_ENABLED
#define ROBOCAR_VOLTAGE_DIVIDER_ENABLED 1
#endif
const uint8_t BATTERY_SENSE_PIN = A0;
const uint16_t BATTERY_DIVIDER_TOP_OHMS = 4950;
const uint16_t BATTERY_DIVIDER_BOTTOM_OHMS = 4970;
const uint16_t BATTERY_ADC_REFERENCE_MV = 5000; // Calibrate to measured UNO 5V/AVcc if needed.
uint32_t batteryVoltageFilteredMv = 0;
bool batteryVoltageFilterInitialized = false;
const uint8_t BUZZER_PIN = 11; // D11 logic output to the active buzzer module I/O pin

const uint32_t WATCHDOG_TIMEOUT_MS = 850;
const uint8_t ULTRASONIC_TRIG_PIN = 12;
const uint8_t ULTRASONIC_ECHO_PIN = 2;
const uint16_t OBSTACLE_STOP_DISTANCE_CM = 25;
const uint16_t OBSTACLE_RELEASE_DISTANCE_CM = 30;
const uint32_t ULTRASONIC_INTERVAL_MS = 70;
const uint32_t ULTRASONIC_TIMEOUT_US = 25000UL;
const uint32_t ULTRASONIC_FRESH_MS = 400UL;
const uint8_t MAX_FRAME_LENGTH = 79;

enum UltrasonicPhase : uint8_t {
  ULTRASONIC_IDLE,
  ULTRASONIC_WAIT_RISE,
  ULTRASONIC_WAIT_FALL
};

UltrasonicPhase ultrasonicPhase = ULTRASONIC_IDLE;
uint32_t ultrasonicPhaseAtUs = 0;
uint32_t ultrasonicEchoStartUs = 0;
uint32_t lastUltrasonicTriggerAtMs = 0;
uint32_t lastDistanceAtMs = 0;
uint32_t nextObstacleWarningAtMs = 0;
uint16_t ultrasonicDistanceCm = 0;
bool ultrasonicDistanceValid = false;
bool obstacleSafetyEnabled = false;
bool obstacleStopLatched = false;
int16_t requestedLeft = 0;
int16_t requestedRight = 0;
int16_t appliedLeft = 0;
int16_t appliedRight = 0;

char frameBuffer[MAX_FRAME_LENGTH + 1];
uint8_t frameLength = 0;
bool droppingFrame = false;
bool invalidFrame = false;
uint8_t invalidCharacterByte = 0;
bool sessionActive = false;
bool hasLastSequence = false;
uint16_t lastSequence = 0;
uint32_t lastHostFrameAt = 0;

struct BeepNote {
  uint16_t durationMs;
  uint16_t gapMs;
};

const BeepNote CONNECTED_BEEP[] = { { 90, 0 } };
const BeepNote DISCONNECTED_BEEP[] = { { 100, 65 }, { 170, 0 } };
const BeepNote LINK_LOST_BEEP[] = { { 180, 80 }, { 260, 0 } };
const BeepNote ERROR_BEEP[] = { { 65, 65 }, { 65, 65 }, { 140, 0 } };
BeepNote OBSTACLE_WARNING_BEEP = { 60, 0 };

const BeepNote* activeBeepPattern = NULL;
uint8_t activeBeepCount = 0;
uint8_t activeBeepIndex = 0;
uint32_t nextBeepAt = 0;
uint32_t currentBeepOffAt = 0;
bool beepTonePlaying = false;
bool hornActive = false;

void setBuzzerOutput(bool enabled) {
#if ROBOCAR_ACTIVE_BUZZER_MODULE_ENABLED
  // An active buzzer has its own oscillator: hold its logic input ON/OFF.
  // No Timer2/PWM tone generation is required.
  const uint8_t inactiveLevel =
      (ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL == HIGH) ? LOW : HIGH;
  digitalWrite(
      BUZZER_PIN,
      enabled ? ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL : inactiveLevel
  );
#else
  (void)enabled;
#endif
}

void stopBuzzer() {
  hornActive = false;
  activeBeepPattern = NULL;
  activeBeepCount = 0;
  activeBeepIndex = 0;
  beepTonePlaying = false;
  setBuzzerOutput(false);
}

void startBeepPattern(const BeepNote* pattern, uint8_t count) {
  if (hornActive) return;
  activeBeepPattern = pattern;
  activeBeepCount = count;
  activeBeepIndex = 0;
  nextBeepAt = millis();
  currentBeepOffAt = 0;
  beepTonePlaying = false;
}

void playConnectedBeep() {
  startBeepPattern(CONNECTED_BEEP, sizeof(CONNECTED_BEEP) / sizeof(CONNECTED_BEEP[0]));
}

void playDisconnectedBeep() {
  startBeepPattern(DISCONNECTED_BEEP, sizeof(DISCONNECTED_BEEP) / sizeof(DISCONNECTED_BEEP[0]));
}

void playLinkLostBeep() {
  startBeepPattern(LINK_LOST_BEEP, sizeof(LINK_LOST_BEEP) / sizeof(LINK_LOST_BEEP[0]));
}

void setHorn(bool enabled);

void playErrorBeep() {
  setHorn(false);
  startBeepPattern(ERROR_BEEP, sizeof(ERROR_BEEP) / sizeof(ERROR_BEEP[0]));
}

void setHorn(bool enabled) {
  hornActive = enabled;
  if (enabled) {
    activeBeepPattern = NULL;
    activeBeepCount = 0;
    beepTonePlaying = false;
    setBuzzerOutput(true);
  } else {
    setBuzzerOutput(false);
  }
}

void updateBuzzer() {
  if (hornActive) return;
  const uint32_t now = millis();

  // Event tones (connect/disconnect/error) take priority over proximity alerts.
  if (activeBeepPattern != NULL) {
    if (beepTonePlaying && (int32_t)(now - currentBeepOffAt) >= 0) {
      setBuzzerOutput(false);
      beepTonePlaying = false;
    }

    if (beepTonePlaying || (int32_t)(now - nextBeepAt) < 0) return;
    if (activeBeepIndex >= activeBeepCount) {
      activeBeepPattern = NULL;
      activeBeepCount = 0;
      return;
    }

    const BeepNote note = activeBeepPattern[activeBeepIndex++];
    setBuzzerOutput(true);
    beepTonePlaying = true;
    currentBeepOffAt = now + note.durationMs;
    nextBeepAt = currentBeepOffAt + note.gapMs;
    return;
  }

  const bool distanceFresh = ultrasonicDistanceValid &&
      (uint32_t)(now - lastDistanceAtMs) <= ULTRASONIC_FRESH_MS;
  if (!obstacleSafetyEnabled || !distanceFresh || ultrasonicDistanceCm > 100) {
    nextObstacleWarningAtMs = 0;
    return;
  }

  uint16_t intervalMs = 800;
  if (ultrasonicDistanceCm <= OBSTACLE_STOP_DISTANCE_CM) intervalMs = 140;
  else if (ultrasonicDistanceCm <= 40) intervalMs = 230;
  else if (ultrasonicDistanceCm <= 60) intervalMs = 420;

  if (nextObstacleWarningAtMs == 0 || (int32_t)(now - nextObstacleWarningAtMs) >= 0) {
    // Short active-buzzer alert pulse; only scheduled while obstacle safety is ON.
    OBSTACLE_WARNING_BEEP = { 60, 0 };
    startBeepPattern(&OBSTACLE_WARNING_BEEP, 1);
    nextObstacleWarningAtMs = now + intervalMs;
  }
}

void stopMotors() {
  requestedLeft = 0;
  requestedRight = 0;
  appliedLeft = 0;
  appliedRight = 0;
  analogWrite(ENA, 0);
  analogWrite(ENB, 0);
  digitalWrite(IN1, LOW);
  digitalWrite(IN2, LOW);
  digitalWrite(IN3, LOW);
  digitalWrite(IN4, LOW);
}

void setChannel(int16_t value, uint8_t enablePin, uint8_t inputA, uint8_t inputB) {
  const int16_t bounded = constrain(value, -255, 255);

  // Remove drive before changing direction to avoid switching the bridge
  // direction while the previous PWM duty is still applied.
  analogWrite(enablePin, 0);

  if (bounded > 0) {
    digitalWrite(inputA, HIGH);
    digitalWrite(inputB, LOW);
  } else if (bounded < 0) {
    digitalWrite(inputA, LOW);
    digitalWrite(inputB, HIGH);
  } else {
    digitalWrite(inputA, LOW);
    digitalWrite(inputB, LOW);
  }
  analogWrite(enablePin, (uint8_t)abs(bounded));
}

void updateDriveOutputs() {
  if (requestedLeft != appliedLeft) {
    setChannel(requestedLeft, ENA, IN1, IN2);
    appliedLeft = requestedLeft;
  }
  if (requestedRight != appliedRight) {
    setChannel(requestedRight, ENB, IN3, IN4);
    appliedRight = requestedRight;
  }
}

void applyDrive(int16_t left, int16_t right) {
  // A front-only sensor cannot choose a safe alternate route. It only blocks
  // forward commands; reverse remains available for backing away.
  if (obstacleStopLatched && (left > 0 || right > 0)) {
    requestedLeft = 0;
    requestedRight = 0;
  } else {
    requestedLeft = left;
    requestedRight = right;
  }
  updateDriveOutputs();
}

void sendReady() {
  HC05.print(F("rb2,ready,ROBOCAR-UNO,2,bye+distance+safety"));
#if ROBOCAR_VOLTAGE_DIVIDER_ENABLED
  HC05.print(F("+voltage"));
#endif
#if ROBOCAR_ACTIVE_BUZZER_MODULE_ENABLED
  HC05.print(F("+buzzer"));
#endif
  HC05.println();
}

void sendAck(uint16_t sequence) {
  HC05.print(F("rb2,ack,"));
  HC05.println(sequence);
}

void sendPong(uint16_t sequence) {
  HC05.print(F("rb2,pong,"));
  HC05.println(sequence);
}

void sendError(const __FlashStringHelper* code) {
  playErrorBeep();
  HC05.print(F("rb2,err,"));
  HC05.println(code);
}

void sendInvalidCharacterError(uint8_t badByte) {
  // UART corruption is a transport diagnostic, not an audible user error.
  // Keep this response quiet so repeated noise cannot create a buzzer loop.
  HC05.print(F("rb2,err,INVALID_CHARACTER_0x"));
  if (badByte < 0x10) HC05.print('0');
  HC05.println(badByte, HEX);
}

void sendWatchdogStatus() {
  HC05.println(F("rb2,status,ROBOCAR-P6,0,0,tripped"));
}

#if ROBOCAR_VOLTAGE_DIVIDER_ENABLED
uint32_t readBatteryVoltageMillivolts() {
  // Discard the first ADC conversion, then average 32 samples to reduce
  // switching noise from the motor driver and the 5V regulator.
  (void)analogRead(BATTERY_SENSE_PIN);
  uint32_t total = 0;
  for (uint8_t sample = 0; sample < 32; ++sample) {
    total += (uint16_t)analogRead(BATTERY_SENSE_PIN);
  }
  const uint16_t raw = (uint16_t)((total + 16UL) / 32UL);
  if (raw <= 1U || raw >= 1022U) return 0UL;

  const uint32_t adcPinMillivolts =
      ((uint32_t)raw * BATTERY_ADC_REFERENCE_MV + 511UL) / 1023UL;
  const uint32_t dividerNumerator =
      (uint32_t)BATTERY_DIVIDER_TOP_OHMS + BATTERY_DIVIDER_BOTTOM_OHMS;
  return (adcPinMillivolts * dividerNumerator +
          BATTERY_DIVIDER_BOTTOM_OHMS / 2UL) /
         BATTERY_DIVIDER_BOTTOM_OHMS;
}

void sendBatteryVoltageTelemetry() {
  const uint32_t measuredMillivolts = readBatteryVoltageMillivolts();
  if (measuredMillivolts == 0UL) return;

  // Keep the actual averaged voltage for display, but low-pass the SOC input
  // so motor-start voltage sag does not make the battery percentage jump.
  if (!batteryVoltageFilterInitialized) {
    batteryVoltageFilteredMv = measuredMillivolts;
    batteryVoltageFilterInitialized = true;
  } else {
    batteryVoltageFilteredMv =
        (batteryVoltageFilteredMv * 3UL + measuredMillivolts + 2UL) / 4UL;
  }

  HC05.print(F("rb2,voltage,"));
  HC05.print(measuredMillivolts);
  HC05.print(',');
  HC05.println(batteryVoltageFilteredMv);
}
#endif

void updateObstacleInterlockFromDistance() {
  if (!obstacleSafetyEnabled) {
    obstacleStopLatched = false;
    return;
  }

  const bool distanceFresh = ultrasonicDistanceValid &&
      (uint32_t)(millis() - lastDistanceAtMs) <= ULTRASONIC_FRESH_MS;

  // No echo / no valid sample means there is no measured near obstacle.
  // Do not hold a forward lock solely because the sensor reports "-- cm".
  // If a previous close-range latch is cleared by a missing reading, the
  // cancelled drive target remains zero; a fresh operator command is required.
  if (!distanceFresh) {
    obstacleStopLatched = false;
    return;
  }

  if (ultrasonicDistanceCm <= OBSTACLE_STOP_DISTANCE_CM) {
    if (!obstacleStopLatched) {
      obstacleStopLatched = true;
      // Cancel a current forward target only once. Reverse remains available.
      // Clearing/disabling the latch never resumes the cancelled motor target.
      if (requestedLeft > 0 || requestedRight > 0) {
        requestedLeft = 0;
        requestedRight = 0;
        updateDriveOutputs();
      }
    }
  } else if (ultrasonicDistanceCm >= OBSTACLE_RELEASE_DISTANCE_CM) {
    obstacleStopLatched = false;
  }
}

void setObstacleSafetyEnabled(bool enabled) {
  obstacleSafetyEnabled = enabled;
  nextObstacleWarningAtMs = 0;
  if (!enabled) {
    obstacleStopLatched = false;
    if (activeBeepPattern == &OBSTACLE_WARNING_BEEP) {
      activeBeepPattern = NULL;
      activeBeepCount = 0;
      activeBeepIndex = 0;
      beepTonePlaying = false;
      setBuzzerOutput(false);
    }
    return;
  }
  updateObstacleInterlockFromDistance();
}

void publishUltrasonicMeasurement(uint16_t centimeters, bool valid) {
  ultrasonicDistanceValid = valid;
  if (valid) {
    ultrasonicDistanceCm = centimeters;
    lastDistanceAtMs = millis();
  }
  // Re-evaluate on invalid/no-echo samples; no echo clears the proximity latch.
  updateObstacleInterlockFromDistance();
}

void updateUltrasonicSensor() {
  const uint32_t nowUs = micros();
  const uint32_t nowMs = millis();

  if (ultrasonicPhase == ULTRASONIC_IDLE) {
    if ((uint32_t)(nowMs - lastUltrasonicTriggerAtMs) < ULTRASONIC_INTERVAL_MS) return;

    digitalWrite(ULTRASONIC_TRIG_PIN, LOW);
    delayMicroseconds(2);
    digitalWrite(ULTRASONIC_TRIG_PIN, HIGH);
    delayMicroseconds(10);
    digitalWrite(ULTRASONIC_TRIG_PIN, LOW);

    lastUltrasonicTriggerAtMs = nowMs;
    ultrasonicPhaseAtUs = micros();
    ultrasonicPhase = ULTRASONIC_WAIT_RISE;
    return;
  }

  if (ultrasonicPhase == ULTRASONIC_WAIT_RISE) {
    if (digitalRead(ULTRASONIC_ECHO_PIN) == HIGH) {
      ultrasonicEchoStartUs = micros();
      ultrasonicPhase = ULTRASONIC_WAIT_FALL;
    } else if ((uint32_t)(nowUs - ultrasonicPhaseAtUs) >= ULTRASONIC_TIMEOUT_US) {
      publishUltrasonicMeasurement(0, false);
      ultrasonicPhase = ULTRASONIC_IDLE;
    }
    return;
  }

  if (ultrasonicPhase == ULTRASONIC_WAIT_FALL) {
    if (digitalRead(ULTRASONIC_ECHO_PIN) == LOW) {
      const uint32_t echoDurationUs = (uint32_t)(nowUs - ultrasonicEchoStartUs);
      const uint16_t centimeters = (uint16_t)(echoDurationUs / 58UL);
      publishUltrasonicMeasurement(centimeters, centimeters >= 2 && centimeters <= 400);
      ultrasonicPhase = ULTRASONIC_IDLE;
    } else if ((uint32_t)(nowUs - ultrasonicEchoStartUs) >= ULTRASONIC_TIMEOUT_US) {
      publishUltrasonicMeasurement(0, false);
      ultrasonicPhase = ULTRASONIC_IDLE;
    }
  }
}

void sendDistanceTelemetry() {
  const bool fresh = ultrasonicDistanceValid &&
      (uint32_t)(millis() - lastDistanceAtMs) <= ULTRASONIC_FRESH_MS;
  HC05.print(F("rb2,distance,"));
  HC05.print(fresh ? ultrasonicDistanceCm : 0);
  HC05.print(',');
  HC05.println(obstacleStopLatched ? 1 : 0);
}

bool parseUnsigned16(const char* text, uint16_t* value) {
  if (text == NULL || *text == '\0') return false;
  for (const char* p = text; *p; ++p) {
    if (*p < '0' || *p > '9') return false;
  }
  char* end = NULL;
  const unsigned long parsed = strtoul(text, &end, 10);
  if (*end != '\0' || parsed < 1 || parsed > 65535UL) return false;
  *value = (uint16_t)parsed;
  return true;
}

bool parseSignedPwm(const char* text, int16_t* value) {
  if (text == NULL || *text == '\0') return false;
  const char* p = text;
  if (*p == '-') ++p;
  if (*p == '\0') return false;
  for (; *p; ++p) {
    if (*p < '0' || *p > '9') return false;
  }
  char* end = NULL;
  const long parsed = strtol(text, &end, 10);
  if (*end != '\0' || parsed < -255L || parsed > 255L) return false;
  *value = (int16_t)parsed;
  return true;
}

bool isNewSequence(uint16_t candidate) {
  if (!hasLastSequence) return true;

  // Unsigned modular distance handles 65535 -> 1 without relying on
  // implementation-defined conversion of an out-of-range value to int16_t.
  const uint16_t delta = (uint16_t)(candidate - lastSequence);
  return delta > 0 && delta < 0x8000U;
}

void processFrame(char* frame) {
  const size_t frameSize = strlen(frame);
  if (frameSize == 0 || frame[0] == ',' || frame[frameSize - 1] == ',' ||
      strstr(frame, ",,") != NULL) {
    sendError(F("MALFORMED_FRAME"));
    return;
  }

  char* tokens[6] = { NULL, NULL, NULL, NULL, NULL, NULL };
  uint8_t count = 0;
  char* savePointer = NULL;
  for (char* token = strtok_r(frame, ",", &savePointer);
       token != NULL && count < 6;
       token = strtok_r(NULL, ",", &savePointer)) {
    tokens[count++] = token;
  }

  if (count < 2) {
    sendError(F("MALFORMED_FRAME"));
    return;
  }
  if (strcmp(tokens[0], "rb2") != 0) return;

  if (strcmp(tokens[1], "hello") == 0) {
    // Any renegotiation first forces outputs to zero and drops the prior
    // session, including when the requested protocol version is invalid.
    stopMotors();
    sessionActive = false;
    hasLastSequence = false;

    if (count != 3 || strcmp(tokens[2], "2") != 0) {
      sendError(F("VERSION"));
      return;
    }
    sessionActive = true;
    lastHostFrameAt = millis();
    setObstacleSafetyEnabled(false);
    setHorn(false);
    playConnectedBeep();
    sendReady();
    return;
  }

  // STOP is accepted even before HELLO, so a host can always request zero output.
  if (strcmp(tokens[1], "stop") == 0) {
    if (count != 2 && !(count == 3 && strcmp(tokens[2], "alert") == 0)) {
      sendError(F("MALFORMED_STOP"));
      return;
    }
    stopMotors();
    setHorn(false);
    if (count == 3) playErrorBeep();
    if (sessionActive) lastHostFrameAt = millis();
    HC05.println(F("rb2,ack,0"));
    return;
  }

  if (strcmp(tokens[1], "bye") == 0) {
    if (count != 2) {
      sendError(F("MALFORMED_BYE"));
      return;
    }
    stopMotors();
    setObstacleSafetyEnabled(false);
    setHorn(false);
    sessionActive = false;
    hasLastSequence = false;
    playDisconnectedBeep();
    HC05.println(F("rb2,ack,0"));
    return;
  }

  if (!sessionActive) {
    sendError(F("SESSION_REQUIRED"));
    return;
  }

  if (strcmp(tokens[1], "distance") == 0) {
    if (count != 2) {
      sendError(F("MALFORMED_DISTANCE_REQUEST"));
      return;
    }
    lastHostFrameAt = millis();
    sendDistanceTelemetry();
    return;
  }

  if (strcmp(tokens[1], "safety") == 0) {
    if (count != 3 ||
        (strcmp(tokens[2], "on") != 0 && strcmp(tokens[2], "off") != 0)) {
      sendError(F("MALFORMED_SAFETY"));
      return;
    }
    lastHostFrameAt = millis();
    setObstacleSafetyEnabled(strcmp(tokens[2], "on") == 0);
    HC05.println(F("rb2,ack,0"));
    return;
  }

  if (strcmp(tokens[1], "voltage") == 0) {
    if (count != 2) {
      sendError(F("MALFORMED_VOLTAGE_REQUEST"));
      return;
    }
#if ROBOCAR_VOLTAGE_DIVIDER_ENABLED
    lastHostFrameAt = millis();
    sendBatteryVoltageTelemetry();
#else
    sendError(F("VOLTAGE_DISABLED"));
#endif
    return;
  }

  if (strcmp(tokens[1], "cmd") == 0) {
    uint16_t sequence = 0;
    int16_t left = 0;
    int16_t right = 0;
    if (count != 5 ||
        !parseUnsigned16(tokens[2], &sequence) ||
        !parseSignedPwm(tokens[3], &left) ||
        !parseSignedPwm(tokens[4], &right)) {
      sendError(F("MALFORMED_CMD"));
      return;
    }
    if (!isNewSequence(sequence)) {
      sendError(F("STALE_SEQUENCE"));
      return;
    }
    lastSequence = sequence;
    hasLastSequence = true;
    lastHostFrameAt = millis();
    applyDrive(left, right);
    sendAck(sequence);
    return;
  }

  if (strcmp(tokens[1], "horn") == 0) {
    if (count != 3 ||
        (strcmp(tokens[2], "on") != 0 && strcmp(tokens[2], "off") != 0)) {
      sendError(F("MALFORMED_HORN"));
      return;
    }
    lastHostFrameAt = millis();
    setHorn(strcmp(tokens[2], "on") == 0);
    HC05.println(F("rb2,ack,0"));
    return;
  }

  if (strcmp(tokens[1], "ping") == 0) {
    uint16_t sequence = 0;
    if (count != 3 || !parseUnsigned16(tokens[2], &sequence)) {
      sendError(F("MALFORMED_PING"));
      return;
    }
    if (!isNewSequence(sequence)) {
      sendError(F("STALE_SEQUENCE"));
      return;
    }
    lastSequence = sequence;
    hasLastSequence = true;
    lastHostFrameAt = millis();
    sendPong(sequence);
    return;
  }

  sendError(F("UNKNOWN_COMMAND"));
}

void readBluetoothFrames() {
  while (HC05.available() > 0) {
    const char incoming = (char)HC05.read();
    if (incoming == '\r') continue;

    if (incoming == '\n') {
      if (droppingFrame) {
        sendError(F("FRAME_TOO_LONG"));
      } else if (invalidFrame) {
        sendInvalidCharacterError(invalidCharacterByte);
      } else if (frameLength > 0) {
        frameBuffer[frameLength] = '\0';
        processFrame(frameBuffer);
      }
      frameLength = 0;
      droppingFrame = false;
      invalidFrame = false;
      continue;
    }

    if (droppingFrame || invalidFrame) continue;
    // Protocol frames are printable ASCII only. Reject control bytes and
    // non-ASCII data instead of allowing them into strtok/number parsing.
    if ((uint8_t)incoming < 0x20U || (uint8_t)incoming > 0x7EU) {
      if (!invalidFrame) invalidCharacterByte = (uint8_t)incoming;
      invalidFrame = true;
      continue;
    }
    if (frameLength >= MAX_FRAME_LENGTH) {
      droppingFrame = true;
      continue;
    }
    frameBuffer[frameLength++] = incoming;
  }
}

void setup() {
  pinMode(ENA, OUTPUT);
  pinMode(IN1, OUTPUT);
  pinMode(IN2, OUTPUT);
  pinMode(IN3, OUTPUT);
  pinMode(IN4, OUTPUT);
  pinMode(ENB, OUTPUT);
#if ROBOCAR_ACTIVE_BUZZER_MODULE_ENABLED
  // Preload the inactive level before switching the pin to OUTPUT.
  // This prevents the AVR's default LOW output latch from turning on an
  // active-LOW buzzer during setup.
  const uint8_t buzzerInactiveLevel =
      (ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL == HIGH) ? LOW : HIGH;
  digitalWrite(BUZZER_PIN, buzzerInactiveLevel);
  pinMode(BUZZER_PIN, OUTPUT);
  digitalWrite(BUZZER_PIN, buzzerInactiveLevel);
#endif
  pinMode(ULTRASONIC_TRIG_PIN, OUTPUT);
  pinMode(ULTRASONIC_ECHO_PIN, INPUT);
  digitalWrite(ULTRASONIC_TRIG_PIN, LOW);
  stopBuzzer();
  stopMotors();
#if ROBOCAR_VOLTAGE_DIVIDER_ENABLED
  pinMode(BATTERY_SENSE_PIN, INPUT);
  analogReference(DEFAULT);
#endif
  HC05.begin(9600);
}

void loop() {
  readBluetoothFrames();
  updateUltrasonicSensor();
  // Also check freshness continuously in case echo stops without a valid sample.
  updateObstacleInterlockFromDistance();

  if (sessionActive &&
      (uint32_t)(millis() - lastHostFrameAt) > WATCHDOG_TIMEOUT_MS) {
    stopMotors();
    setObstacleSafetyEnabled(false);
    setHorn(false);
    sessionActive = false;
    hasLastSequence = false;
    sendWatchdogStatus();
    playLinkLostBeep();
  }

  updateBuzzer();
}
