import type { AppLanguage } from '../i18n/translations';
import type { GearNumber } from './gearbox';

export type AppTab = 'control' | 'settings';

export type ConnectionState =
  | 'disconnected'
  | 'connecting'
  | 'connected'
  | 'error';

export type ControlMode = 'split-pads' | 'split-sticks';

export type SpeedProfileId = 'precision' | 'normal' | 'sport';

export type ThrottleDirection = 'idle' | 'forward' | 'backward';
export type SteeringDirection = 'idle' | 'left' | 'right';

export type DpadDirection =
  | 'idle'
  | 'forward'
  | 'backward'
  | 'left'
  | 'right'
  | 'forward-left'
  | 'forward-right'
  | 'backward-left'
  | 'backward-right';

export interface SpeedProfileConfig {
  id: SpeedProfileId;
  label: string;
  description: string;
  defaultCapPercent: number;
}

export interface BluetoothDeviceInfo {
  id: string;
  name: string;
  address: string;
  bonded: boolean;
  sppSupported: boolean;
  lastSeenLabel: string;
}

export interface DriveVector {
  /** Normalized steering axis [-1.0 (left) .. +1.0 (right)] */
  x: number;
  /** Normalized throttle axis [-1.0 (reverse) .. +1.0 (forward)] */
  y: number;
}

export interface DifferentialCommand {
  /** Signed command setpoint for Left motor group [-255 .. +255] */
  left: number;
  /** Signed command setpoint for Right motor group [-255 .. +255] */
  right: number;
}

export interface DriveSettings {
  language: AppLanguage;
  defaultControlMode: ControlMode;
  activeProfile: SpeedProfileId;
  activeGear: GearNumber;
  speedPercent: number;
  profileCaps: Record<SpeedProfileId, number>;
  /** Software trim offset in [-30 .. +30]; positive biases right, negative biases left */
  trimOffset: number;
  selectedDeviceId: string | null;
  autoReconnectOnLaunch: boolean;
}

export type LogCategory = 'link' | 'command' | 'protocol' | 'safety' | 'error';

export interface LogEntry {
  id: string;
  timestampMs: number;
  category: LogCategory;
  summary: string;
  detail?: string;
}

export interface DiagnosticMetrics {
  transportName: string;
  protocolLabel: string;
  firmwareLabel: string;
  watchdogState: 'standby' | 'armed' | 'tripped';
  framesSent: number;
  framesReceived: number;
  protocolErrors: number;
  lastAckAtMs: number | null;
  lastRoundTripMs: number | null;
}
