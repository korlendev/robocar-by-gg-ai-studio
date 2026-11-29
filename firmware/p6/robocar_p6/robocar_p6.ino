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

const uint32_t WATCHDOG_TIMEOUT_MS = 1250;
const uint8_t MAX_FRAME_LENGTH = 79;

char frameBuffer[MAX_FRAME_LENGTH + 1];
uint8_t frameLength = 0;
bool droppingFrame = false;
bool invalidFrame = false;
bool sessionActive = false;
bool hasLastSequence = false;
uint16_t lastSequence = 0;
uint32_t lastHostFrameAt = 0;

void stopMotors() {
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

void applyDrive(int16_t left, int16_t right) {
  // Logical left channel = L298N channel A; logical right channel = channel B.
  // Physical side assignment must match the assembled chassis.
  setChannel(left, ENA, IN1, IN2);
  setChannel(right, ENB, IN3, IN4);
}

void sendReady() {
  HC05.println(F("rb2,ready,ROBOCAR-UNO,2"));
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
  HC05.print(F("rb2,err,"));
  HC05.println(code);
}

void sendWatchdogStatus() {
  HC05.println(F("rb2,status,ROBOCAR-P6,0,0,tripped"));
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
    sendReady();
    return;
  }

  // STOP is accepted even before HELLO, so a host can always request zero output.
  if (strcmp(tokens[1], "stop") == 0) {
    if (count != 2) {
      sendError(F("MALFORMED_STOP"));
      return;
    }
    stopMotors();
    if (sessionActive) lastHostFrameAt = millis();
    HC05.println(F("rb2,ack,0"));
    return;
  }

  if (!sessionActive) {
    sendError(F("SESSION_REQUIRED"));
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
        sendError(F("INVALID_CHARACTER"));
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
  stopMotors();
  HC05.begin(9600);
}

void loop() {
  readBluetoothFrames();

  if (sessionActive &&
      (uint32_t)(millis() - lastHostFrameAt) > WATCHDOG_TIMEOUT_MS) {
    stopMotors();
    sessionActive = false;
    hasLastSequence = false;
    sendWatchdogStatus();
  }
}
