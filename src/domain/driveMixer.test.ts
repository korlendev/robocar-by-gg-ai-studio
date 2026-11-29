import test from 'node:test';
import assert from 'node:assert/strict';
import {
  directionToVector,
  mixDifferentialDrive,
  mixSplitAxes,
} from './driveMixer';

test('idle vector returns strict zero on both channels regardless of trim', () => {
  const result = mixDifferentialDrive(
    { x: 0.02, y: -0.03 },
    {
      speedPercent: 100,
      profileCapPercent: 100,
      trimOffset: 15,
    }
  );
  assert.deepEqual(result, { left: 0, right: 0 });
});

test('full forward at 100% speed and 100% cap drives both channels at +255', () => {
  const result = mixDifferentialDrive(directionToVector('forward'), {
    speedPercent: 100,
    profileCapPercent: 100,
    trimOffset: 0,
  });
  assert.deepEqual(result, { left: 255, right: 255 });
});

test('full backward at 50% speed drives both channels symmetrically negative', () => {
  const result = mixDifferentialDrive(directionToVector('backward'), {
    speedPercent: 50,
    profileCapPercent: 100,
    trimOffset: 0,
  });
  assert.deepEqual(result, { left: -128, right: -128 });
});

test('spin left drives left channel reverse and right channel forward', () => {
  const result = mixDifferentialDrive(directionToVector('left'), {
    speedPercent: 80,
    profileCapPercent: 100,
    trimOffset: 0,
  });
  assert.equal(result.left, -204);
  assert.equal(result.right, 204);
});

test('spin right drives left channel forward and right channel reverse', () => {
  const result = mixDifferentialDrive(directionToVector('right'), {
    speedPercent: 80,
    profileCapPercent: 100,
    trimOffset: 0,
  });
  assert.equal(result.left, 204);
  assert.equal(result.right, -204);
});

test('profile cap limits maximum output magnitude', () => {
  const result = mixDifferentialDrive(directionToVector('forward'), {
    speedPercent: 100,
    profileCapPercent: 45,
    trimOffset: 0,
  });
  assert.deepEqual(result, { left: 115, right: 115 });
});

test('positive trim attenuates right channel proportionally without affecting left', () => {
  const result = mixDifferentialDrive(directionToVector('forward'), {
    speedPercent: 100,
    profileCapPercent: 100,
    trimOffset: 20,
  });
  assert.equal(result.left, 255);
  assert.equal(result.right, 204);
});

test('negative trim attenuates left channel proportionally without affecting right', () => {
  const result = mixDifferentialDrive(directionToVector('forward'), {
    speedPercent: 100,
    profileCapPercent: 100,
    trimOffset: -10,
  });
  assert.equal(result.left, 230);
  assert.equal(result.right, 255);
});

test('split axes combine forward throttle with proportional right steering cleanly', () => {
  const result = mixSplitAxes(1, 0.5, {
    speedPercent: 100,
    profileCapPercent: 100,
    trimOffset: 0,
    deadzone: 0,
  });
  assert.equal(result.left, 255);
  assert.equal(result.right, 128);
});

test('split axes combine forward throttle with full left turn into pivot turn', () => {
  const result = mixSplitAxes(1, -1, {
    speedPercent: 100,
    profileCapPercent: 100,
    trimOffset: 0,
  });
  assert.equal(result.left, 0);
  assert.equal(result.right, 255);
});
