import test from 'node:test';
import assert from 'node:assert/strict';
import {
  getHorizontalStickAxis,
  getHorizontalTrackProgress,
  getVerticalStickAxis,
  getVerticalTrackProgress,
} from './pointerGeometry';

const verticalRect = {
  left: 100,
  right: 160,
  top: 20,
  bottom: 220,
  width: 60,
  height: 200,
};

test('vertical track progress maps top->0 and bottom->1 when unrotated', () => {
  assert.equal(getVerticalTrackProgress(verticalRect, 130, 20, false), 0);
  assert.equal(getVerticalTrackProgress(verticalRect, 130, 120, false), 0.5);
  assert.equal(getVerticalTrackProgress(verticalRect, 130, 220, false), 1);
});

test('vertical track progress maps screen right->0 (visual top) and left->1 (visual bottom) when rotated 90deg CW', () => {
  const rotatedRect = {
    left: 40,
    right: 240,
    top: 100,
    bottom: 160,
    width: 200,
    height: 60,
  };
  assert.equal(getVerticalTrackProgress(rotatedRect, 240, 130, true), 0);
  assert.equal(getVerticalTrackProgress(rotatedRect, 140, 130, true), 0.5);
  assert.equal(getVerticalTrackProgress(rotatedRect, 40, 130, true), 1);
});

test('vertical and horizontal stick axes respect 90deg CW rotation', () => {
  const rect = {
    left: 100,
    right: 260,
    top: 200,
    bottom: 280,
    width: 160,
    height: 80,
  };
  // Center is (180, 240). Moving +64 in clientX means visual UP (+1) when rotated 90deg CW.
  assert.equal(getVerticalStickAxis(rect, 244, 240, 64, true), 1);
  assert.equal(getVerticalStickAxis(rect, 116, 240, 64, true), -1);
  // Moving +40 in clientY means visual RIGHT when rotated 90deg CW.
  assert.equal(getHorizontalStickAxis(rect, 180, 280, 40, true), 1);
  assert.equal(getHorizontalTrackProgress(rect, 180, 280, true), 1);
});
