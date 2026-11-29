export type DriveShortcutKey =
  | 'forward'
  | 'reverse'
  | 'left'
  | 'right'
  | 'shift-up'
  | 'shift-down'
  | 'emergency-stop';

const CODE_MAP: Record<string, DriveShortcutKey> = {
  KeyW: 'forward',
  ArrowUp: 'forward',
  KeyS: 'reverse',
  ArrowDown: 'reverse',
  KeyA: 'left',
  ArrowLeft: 'left',
  KeyD: 'right',
  ArrowRight: 'right',
  KeyE: 'shift-up',
  BracketRight: 'shift-up',
  KeyQ: 'shift-down',
  BracketLeft: 'shift-down',
  Space: 'emergency-stop',
};

const KEY_FALLBACK_MAP: Record<string, DriveShortcutKey> = {
  w: 'forward',
  ư: 'forward',
  arrowup: 'forward',
  s: 'reverse',
  arrowdown: 'reverse',
  a: 'left',
  ă: 'left',
  â: 'left',
  arrowleft: 'left',
  d: 'right',
  đ: 'right',
  arrowright: 'right',
  e: 'shift-up',
  ê: 'shift-up',
  ']': 'shift-up',
  q: 'shift-down',
  '[': 'shift-down',
  ' ': 'emergency-stop',
};

/**
 * Resolves physical keyboard code first (so WASD works even when Vietnamese Telex/VNI IME
 * or CapsLock is active on PC), falling back to normalized `key` for synthetic events.
 */
export function resolveDriveShortcut(
  code?: string,
  key?: string
): DriveShortcutKey | null {
  if (code && CODE_MAP[code]) {
    return CODE_MAP[code];
  }
  if (key) {
    const normalized = key.toLowerCase();
    if (KEY_FALLBACK_MAP[normalized]) {
      return KEY_FALLBACK_MAP[normalized];
    }
  }
  return null;
}

export function shortcutsToThrottle(active: Set<DriveShortcutKey>): number {
  const up = active.has('forward');
  const down = active.has('reverse');
  if (up && !down) return 1;
  if (down && !up) return -1;
  return 0;
}

export function shortcutsToSteering(active: Set<DriveShortcutKey>): number {
  const left = active.has('left');
  const right = active.has('right');
  if (right && !left) return 1;
  if (left && !right) return -1;
  return 0;
}
