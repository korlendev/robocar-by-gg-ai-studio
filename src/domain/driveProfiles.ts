import type { DriveSettings, SpeedProfileConfig, SpeedProfileId } from './types';

export const SPEED_PROFILES: Record<SpeedProfileId, SpeedProfileConfig> = {
  precision: {
    id: 'precision',
    label: 'Precision',
    description: 'Low-speed bench calibration & tight maneuvering cap',
    defaultCapPercent: 25,
  },
  normal: {
    id: 'normal',
    label: 'Normal',
    description: 'Balanced indoor floor speed & predictable steering',
    defaultCapPercent: 50,
  },
  sport: {
    id: 'sport',
    label: 'Sport',
    description: 'Full output ceiling for open-floor runs',
    defaultCapPercent: 100,
  },
};

export const SPEED_PROFILE_ORDER: SpeedProfileId[] = [
  'precision',
  'normal',
  'sport',
];

export const DEFAULT_DRIVE_SETTINGS: DriveSettings = {
  language: 'vi',
  defaultControlMode: 'split-pads',
  activeProfile: 'normal',
  activeGear: 2,
  speedPercent: 50,
  profileCaps: {
    precision: 25,
    normal: 50,
    sport: 100,
  },
  trimOffset: 0,
  selectedDeviceId: 'hc05-robocar',
  autoReconnectOnLaunch: false,
};
