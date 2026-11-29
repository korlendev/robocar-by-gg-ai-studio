import test from 'node:test';
import assert from 'node:assert/strict';
import {
  GEAR_SPECS,
  computeCommandedSpeedPercent,
  gearForProfile,
  inferGearFromSpeedPercent,
  shiftGearDown,
  shiftGearUp,
} from './gearbox';

test('shiftGearUp and shiftGearDown clamp cleanly between Gear 1 and Gear 4', () => {
  assert.equal(shiftGearDown(1), 1);
  assert.equal(shiftGearUp(1), 2);
  assert.equal(shiftGearUp(2), 3);
  assert.equal(shiftGearUp(3), 4);
  assert.equal(shiftGearUp(4), 4);
  assert.equal(shiftGearDown(4), 3);
});

test('gear presets map cleanly to progressive speed percentages', () => {
  assert.equal(GEAR_SPECS[1].speedPercent, 25);
  assert.equal(GEAR_SPECS[2].speedPercent, 50);
  assert.equal(GEAR_SPECS[3].speedPercent, 75);
  assert.equal(GEAR_SPECS[4].speedPercent, 100);
});

test('inferGearFromSpeedPercent tracks slider percentage accurately', () => {
  assert.equal(inferGearFromSpeedPercent(25), 1);
  assert.equal(inferGearFromSpeedPercent(35), 1);
  assert.equal(inferGearFromSpeedPercent(50), 2);
  assert.equal(inferGearFromSpeedPercent(75), 3);
  assert.equal(inferGearFromSpeedPercent(100), 4);
});

test('gearForProfile aligns legacy speed profile buttons with gears', () => {
  assert.equal(gearForProfile('precision'), 1);
  assert.equal(gearForProfile('normal'), 2);
  assert.equal(gearForProfile('sport'), 4);
});

test('computeCommandedSpeedPercent reports live PWM percentage and 0 on E-STOP', () => {
  assert.equal(computeCommandedSpeedPercent({ left: 0, right: 0 }, false), 0);
  assert.equal(computeCommandedSpeedPercent({ left: 153, right: 153 }, false), 60);
  assert.equal(computeCommandedSpeedPercent({ left: -255, right: 255 }, false), 100);
  assert.equal(computeCommandedSpeedPercent({ left: 200, right: 200 }, true), 0);
});
