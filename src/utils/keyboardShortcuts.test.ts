import assert from 'node:assert/strict';
import test from 'node:test';
import {
  resolveDriveShortcut,
  shortcutsToSteering,
  shortcutsToThrottle,
  type DriveShortcutKey,
} from './keyboardShortcuts.ts';

test('resolves physical WASD codes even when Vietnamese Telex/IME alters event.key', () => {
  assert.equal(resolveDriveShortcut('KeyW', 'ư'), 'forward');
  assert.equal(resolveDriveShortcut('KeyS', 'Process'), 'reverse');
  assert.equal(resolveDriveShortcut('KeyA', 'â'), 'left');
  assert.equal(resolveDriveShortcut('KeyD', 'đ'), 'right');
  assert.equal(resolveDriveShortcut('KeyE', 'ê'), 'shift-up');
  assert.equal(resolveDriveShortcut('KeyQ', 'Q'), 'shift-down');
  assert.equal(resolveDriveShortcut('Space', ' '), 'emergency-stop');
});

test('falls back cleanly to event.key when code is omitted', () => {
  assert.equal(resolveDriveShortcut('', 'W'), 'forward');
  assert.equal(resolveDriveShortcut('', 's'), 'reverse');
  assert.equal(resolveDriveShortcut(undefined, 'a'), 'left');
  assert.equal(resolveDriveShortcut(undefined, 'D'), 'right');
  assert.equal(resolveDriveShortcut(undefined, 'ArrowUp'), 'forward');
  assert.equal(resolveDriveShortcut(undefined, 'ArrowRight'), 'right');
  assert.equal(resolveDriveShortcut('', 'x'), null);
});

test('computes independent throttle and steering axes cleanly when multiple keys held', () => {
  const held = new Set<DriveShortcutKey>(['forward', 'right']);
  assert.equal(shortcutsToThrottle(held), 1);
  assert.equal(shortcutsToSteering(held), 1);

  held.add('reverse');
  assert.equal(shortcutsToThrottle(held), 0); // opposing keys cancel safely
  assert.equal(shortcutsToSteering(held), 1);
});
