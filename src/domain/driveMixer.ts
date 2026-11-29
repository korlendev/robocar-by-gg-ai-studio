import type {
  DifferentialCommand,
  DpadDirection,
  DriveVector,
} from './types';

export const MAX_COMMAND_MAGNITUDE = 255;
export const DEFAULT_JOYSTICK_DEADZONE = 0.08;

export function clamp(value: number, min: number, max: number): number {
  if (Number.isNaN(value)) {
    return min;
  }
  return Math.min(max, Math.max(min, value));
}

export function applyDeadzone(
  vector: DriveVector,
  deadzone: number = DEFAULT_JOYSTICK_DEADZONE
): DriveVector {
  const safeDeadzone = clamp(deadzone, 0, 0.5);
  const magnitude = Math.hypot(vector.x, vector.y);
  if (magnitude <= safeDeadzone) {
    return { x: 0, y: 0 };
  }
  if (magnitude > 1) {
    return {
      x: vector.x / magnitude,
      y: vector.y / magnitude,
    };
  }
  const scaled = (magnitude - safeDeadzone) / (1 - safeDeadzone);
  const ratio = scaled / magnitude;
  return {
    x: clamp(vector.x * ratio, -1, 1),
    y: clamp(vector.y * ratio, -1, 1),
  };
}

export function directionToVector(direction: DpadDirection): DriveVector {
  switch (direction) {
    case 'forward':
      return { x: 0, y: 1 };
    case 'backward':
      return { x: 0, y: -1 };
    case 'left':
      return { x: -1, y: 0 };
    case 'right':
      return { x: 1, y: 0 };
    case 'forward-left':
      return { x: -0.65, y: 0.75 };
    case 'forward-right':
      return { x: 0.65, y: 0.75 };
    case 'backward-left':
      return { x: -0.65, y: -0.75 };
    case 'backward-right':
      return { x: 0.65, y: -0.75 };
    case 'idle':
    default:
      return { x: 0, y: 0 };
  }
}

export interface MixOptions {
  /** User speed slider [0..100] */
  speedPercent: number;
  /** Profile speed ceiling [10..100] */
  profileCapPercent: number;
  /** Software trim [-30..+30]. Negative trims left down, positive trims right down */
  trimOffset: number;
  /** Optional joystick deadzone [0..0.5] */
  deadzone?: number;
}

/**
 * Pure differential-drive mixer mapping normalized (x, y) input to
 * left/right signed PWM setpoints in [-255 .. +255].
 *
 * Uses proportional attenuation for software trim so stationary/zero commands
 * always remain strictly 0 on both channels.
 */
export function mixDifferentialDrive(
  rawVector: DriveVector,
  options: MixOptions
): DifferentialCommand {
  const vector = applyDeadzone(
    rawVector,
    options.deadzone ?? DEFAULT_JOYSTICK_DEADZONE
  );

  if (vector.x === 0 && vector.y === 0) {
    return { left: 0, right: 0 };
  }

  const speedFactor = clamp(options.speedPercent, 0, 100) / 100;
  const capFactor = clamp(options.profileCapPercent, 10, 100) / 100;
  const effectiveScale = speedFactor * capFactor;

  if (effectiveScale === 0) {
    return { left: 0, right: 0 };
  }

  const rawLeft = clamp(vector.y + vector.x, -1, 1);
  const rawRight = clamp(vector.y - vector.x, -1, 1);

  const clampedTrim = clamp(options.trimOffset, -30, 30);
  const leftTrimScale = clampedTrim < 0 ? 1 - Math.abs(clampedTrim) / 100 : 1;
  const rightTrimScale = clampedTrim > 0 ? 1 - clampedTrim / 100 : 1;

  const rawScaledLeft = rawLeft * effectiveScale * leftTrimScale * MAX_COMMAND_MAGNITUDE;
  const rawScaledRight = rawRight * effectiveScale * rightTrimScale * MAX_COMMAND_MAGNITUDE;

  const left = Math.sign(rawScaledLeft) * Math.round(Math.abs(rawScaledLeft));
  const right = Math.sign(rawScaledRight) * Math.round(Math.abs(rawScaledRight));

  return {
    left: clamp(left === 0 ? 0 : left, -MAX_COMMAND_MAGNITUDE, MAX_COMMAND_MAGNITUDE),
    right: clamp(right === 0 ? 0 : right, -MAX_COMMAND_MAGNITUDE, MAX_COMMAND_MAGNITUDE),
  };
}

export function applyAxisDeadzone(
  value: number,
  deadzone: number = DEFAULT_JOYSTICK_DEADZONE
): number {
  const safeDeadzone = clamp(deadzone, 0, 0.5);
  const clamped = clamp(value, -1, 1);
  const absVal = Math.abs(clamped);
  if (absVal <= safeDeadzone) {
    return 0;
  }
  const scaled = (absVal - safeDeadzone) / (1 - safeDeadzone);
  return Math.sign(clamped) * clamp(scaled, 0, 1);
}

/**
 * Pure split-axis mixer for independent Left (throttleY) and Right (steeringX) controls.
 * Preserves full throttle authority while blending steering smoothly.
 */
export function mixSplitAxes(
  rawThrottleY: number,
  rawSteeringX: number,
  options: MixOptions
): DifferentialCommand {
  const deadzone = options.deadzone ?? DEFAULT_JOYSTICK_DEADZONE;
  const y = applyAxisDeadzone(rawThrottleY, deadzone);
  const x = applyAxisDeadzone(rawSteeringX, deadzone);

  if (x === 0 && y === 0) {
    return { left: 0, right: 0 };
  }

  const speedFactor = clamp(options.speedPercent, 0, 100) / 100;
  const capFactor = clamp(options.profileCapPercent, 10, 100) / 100;
  const effectiveScale = speedFactor * capFactor;
  if (effectiveScale === 0) {
    return { left: 0, right: 0 };
  }

  const rawLeft = clamp(y + x, -1, 1);
  const rawRight = clamp(y - x, -1, 1);

  const clampedTrim = clamp(options.trimOffset, -30, 30);
  const leftTrimScale = clampedTrim < 0 ? 1 - Math.abs(clampedTrim) / 100 : 1;
  const rightTrimScale = clampedTrim > 0 ? 1 - clampedTrim / 100 : 1;

  const rawScaledLeft = rawLeft * effectiveScale * leftTrimScale * MAX_COMMAND_MAGNITUDE;
  const rawScaledRight = rawRight * effectiveScale * rightTrimScale * MAX_COMMAND_MAGNITUDE;

  const left = Math.sign(rawScaledLeft) * Math.round(Math.abs(rawScaledLeft));
  const right = Math.sign(rawScaledRight) * Math.round(Math.abs(rawScaledRight));

  return {
    left: clamp(left === 0 ? 0 : left, -MAX_COMMAND_MAGNITUDE, MAX_COMMAND_MAGNITUDE),
    right: clamp(right === 0 ? 0 : right, -MAX_COMMAND_MAGNITUDE, MAX_COMMAND_MAGNITUDE),
  };
}
