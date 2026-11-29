import { DEFAULT_DRIVE_SETTINGS } from '../domain/driveProfiles';
import { clamp } from '../domain/driveMixer';
import { clampGear, inferGearFromSpeedPercent } from '../domain/gearbox';
import type { DriveSettings, SpeedProfileId } from '../domain/types';

const STORAGE_KEY = 'robocar_controller_settings_v2';
const LEGACY_STORAGE_KEY = 'robocar_controller_settings_v1';

function isValidProfile(value: unknown): value is SpeedProfileId {
  return value === 'precision' || value === 'normal' || value === 'sport';
}

export function loadDriveSettings(): DriveSettings {
  try {
    if (typeof window === 'undefined' || !window.localStorage) {
      return { ...DEFAULT_DRIVE_SETTINGS };
    }
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      const legacyRaw = window.localStorage.getItem(LEGACY_STORAGE_KEY);
      if (!legacyRaw) {
        return { ...DEFAULT_DRIVE_SETTINGS };
      }
      const legacyParsed = JSON.parse(legacyRaw) as Partial<DriveSettings>;
      return {
        ...DEFAULT_DRIVE_SETTINGS,
        profileCaps: { ...DEFAULT_DRIVE_SETTINGS.profileCaps },
        language: legacyParsed.language === 'en' ? 'en' : 'vi',
        defaultControlMode:
          legacyParsed.defaultControlMode === 'split-sticks'
            ? 'split-sticks'
            : 'split-pads',
        trimOffset: clamp(
          typeof legacyParsed.trimOffset === 'number'
            ? legacyParsed.trimOffset
            : DEFAULT_DRIVE_SETTINGS.trimOffset,
          -30,
          30
        ),
        selectedDeviceId:
          typeof legacyParsed.selectedDeviceId === 'string'
            ? legacyParsed.selectedDeviceId
            : DEFAULT_DRIVE_SETTINGS.selectedDeviceId,
        autoReconnectOnLaunch: Boolean(legacyParsed.autoReconnectOnLaunch),
      };
    }
    const parsed = JSON.parse(raw) as Partial<DriveSettings>;
    const speedPercent = clamp(
      typeof parsed.speedPercent === 'number'
        ? parsed.speedPercent
        : DEFAULT_DRIVE_SETTINGS.speedPercent,
      10,
      100
    );
    return {
      language: parsed.language === 'en' ? 'en' : 'vi',
      defaultControlMode:
        parsed.defaultControlMode === 'split-sticks'
          ? 'split-sticks'
          : 'split-pads',
      activeProfile: isValidProfile(parsed.activeProfile)
        ? parsed.activeProfile
        : DEFAULT_DRIVE_SETTINGS.activeProfile,
      activeGear:
        typeof parsed.activeGear === 'number'
          ? clampGear(parsed.activeGear)
          : inferGearFromSpeedPercent(speedPercent),
      speedPercent,
      profileCaps: {
        precision: clamp(
          parsed.profileCaps?.precision ??
            DEFAULT_DRIVE_SETTINGS.profileCaps.precision,
          20,
          100
        ),
        normal: clamp(
          parsed.profileCaps?.normal ??
            DEFAULT_DRIVE_SETTINGS.profileCaps.normal,
          20,
          100
        ),
        sport: clamp(
          parsed.profileCaps?.sport ?? DEFAULT_DRIVE_SETTINGS.profileCaps.sport,
          20,
          100
        ),
      },
      trimOffset: clamp(
        typeof parsed.trimOffset === 'number'
          ? parsed.trimOffset
          : DEFAULT_DRIVE_SETTINGS.trimOffset,
        -30,
        30
      ),
      selectedDeviceId:
        typeof parsed.selectedDeviceId === 'string'
          ? parsed.selectedDeviceId
          : DEFAULT_DRIVE_SETTINGS.selectedDeviceId,
      autoReconnectOnLaunch: Boolean(parsed.autoReconnectOnLaunch),
    };
  } catch {
    return { ...DEFAULT_DRIVE_SETTINGS };
  }
}

export function saveDriveSettings(settings: DriveSettings): void {
  try {
    if (typeof window === 'undefined' || !window.localStorage) {
      return;
    }
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(settings));
  } catch {
    // Ignore storage quota or private browsing errors cleanly
  }
}

export function resetDriveSettings(): DriveSettings {
  const defaults = {
    ...DEFAULT_DRIVE_SETTINGS,
    profileCaps: { ...DEFAULT_DRIVE_SETTINGS.profileCaps },
  };
  saveDriveSettings(defaults);
  return defaults;
}
