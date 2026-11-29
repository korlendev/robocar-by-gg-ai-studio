import type { DifferentialCommand, SpeedProfileId } from './types';

export type GearNumber = 1 | 2 | 3 | 4;

export interface GearSpec {
  gear: GearNumber;
  code: string;
  speedPercent: number;
  profile: SpeedProfileId;
}

export const GEAR_SPECS: Record<GearNumber, GearSpec> = {
  1: { gear: 1, code: 'S1', speedPercent: 25, profile: 'precision' },
  2: { gear: 2, code: 'S2', speedPercent: 50, profile: 'normal' },
  3: { gear: 3, code: 'S3', speedPercent: 75, profile: 'sport' },
  4: { gear: 4, code: 'S4', speedPercent: 100, profile: 'sport' },
};

export const GEAR_ORDER_DESC: GearNumber[] = [4, 3, 2, 1];

export function clampGear(value: number): GearNumber {
  if (value <= 1) return 1;
  if (value === 2) return 2;
  if (value === 3) return 3;
  return 4;
}

export function shiftGearUp(current: GearNumber): GearNumber {
  return clampGear(current + 1);
}

export function shiftGearDown(current: GearNumber): GearNumber {
  return clampGear(current - 1);
}

/**
 * Resolves the closest gear indicator for any manually dialed speed percentage (10..100).
 */
export function inferGearFromSpeedPercent(speedPercent: number): GearNumber {
  if (speedPercent <= 37) return 1;
  if (speedPercent <= 62) return 2;
  if (speedPercent <= 87) return 3;
  return 4;
}

/**
 * Maps a SpeedProfileId preset click to the corresponding gearbox step so
 * profile buttons and gear shifter stay synchronized.
 */
export function gearForProfile(profile: SpeedProfileId): GearNumber {
  switch (profile) {
    case 'precision':
      return 1;
    case 'normal':
      return 2;
    case 'sport':
      return 4;
  }
}

/**
 * Computes real-time software-commanded speedometer output [0..100]%
 * from the active left/right motor PWM setpoints [-255..255].
 */
export function computeCommandedSpeedPercent(
  command: DifferentialCommand,
  isEmergencyStopped: boolean
): number {
  if (isEmergencyStopped) {
    return 0;
  }
  const peak = Math.max(Math.abs(command.left), Math.abs(command.right));
  if (peak <= 0) {
    return 0;
  }
  return Math.min(100, Math.round((peak / 255) * 100));
}
