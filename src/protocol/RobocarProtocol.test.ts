import test from 'node:test';
import assert from 'node:assert/strict';
import {
  DraftAsciiProtocolCodec,
  nextSequence,
} from './RobocarProtocol';

const codec = new DraftAsciiProtocolCodec();

test('encodes handshake, drive, ping, and stop frames cleanly', () => {
  assert.equal(codec.encode({ type: 'handshake', protocolVersion: 1 }), 'HELLO,1\n');
  assert.equal(
    codec.encode({ type: 'drive', seq: 42, command: { left: 120, right: -90 } }),
    'CMD,42,120,-90\n'
  );
  assert.equal(codec.encode({ type: 'ping', seq: 7 }), 'PING,7\n');
  assert.equal(codec.encode({ type: 'stop' }), 'STOP\n');
});

test('decodes valid READY, ACK, PONG, and STAT frames', () => {
  assert.deepEqual(codec.decodeLine('READY,ROBOCAR,1\r\n'), {
    type: 'ready',
    deviceRole: 'ROBOCAR',
    protocolVersion: 1,
  });
  assert.deepEqual(codec.decodeLine('ACK,42\n'), {
    type: 'ack',
    seq: 42,
  });
  assert.deepEqual(codec.decodeLine('PONG,7\n'), {
    type: 'pong',
    seq: 7,
  });
  assert.deepEqual(codec.decodeLine('STAT,0.1.0,150,-150,OK\n'), {
    type: 'status',
    firmwareVersion: '0.1.0',
    left: 150,
    right: -150,
    watchdogOk: true,
  });
});

test('rejects out-of-range PWM or malformed frames safely', () => {
  assert.deepEqual(codec.decodeLine('STAT,0.1.0,300,0,OK\n'), {
    type: 'error',
    code: 'PWM_OUT_OF_RANGE',
  });
  assert.deepEqual(codec.decodeLine('ACK,abc\n'), {
    type: 'error',
    code: 'INVALID_SEQ',
  });
  assert.deepEqual(codec.decodeLine('X'.repeat(60)), {
    type: 'error',
    code: 'FRAME_TOO_LONG',
  });
});

test('sequence wraps around cleanly after 65535', () => {
  assert.equal(nextSequence(65534), 65535);
  assert.equal(nextSequence(65535), 1);
  assert.equal(nextSequence(0), 1);
});
