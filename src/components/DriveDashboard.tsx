import {
  AlertOctagon,
  Bluetooth,
  BluetoothConnected,
  OctagonX,
} from 'lucide-react';
import { GEAR_SPECS, type GearNumber } from '../domain/gearbox';
import type {
  BluetoothDeviceInfo,
  ConnectionState,
  ControlMode,
  DifferentialCommand,
  DriveSettings,
  DriveVector,
} from '../domain/types';
import type { Translations } from '../i18n/translations';
import { ChassisVectorPreview } from './ChassisVectorPreview';
import { GearShifter } from './GearShifter';
import { SpeedometerGauge } from './SpeedometerGauge';
import { SteeringDeck, ThrottleDeck } from './SplitDriveControls';

interface DriveDashboardProps {
  connectionState: ConnectionState;
  connectedDevice: BluetoothDeviceInfo | null;
  controlMode: ControlMode;
  driveVector: DriveVector;
  command: DifferentialCommand;
  settings: DriveSettings;
  isEmergencyStopped: boolean;
  labels: Translations;
  onSelectControlMode: (mode: ControlMode) => void;
  onThrottleChange: (y: number) => void;
  onSteeringChange: (x: number) => void;
  onSelectGear: (gear: GearNumber) => void;
  onShiftUp: () => void;
  onShiftDown: () => void;
  onEmergencyStop: () => void;
  onOpenBluetoothSheet: () => void;
}

function NeonChannelBar({
  label,
  value,
}: {
  label: string;
  value: number;
}) {
  const ratio = Math.min(100, (Math.abs(value) / 255) * 100);
  const directionText = value > 0 ? 'FWD' : value < 0 ? 'REV' : 'IDLE';

  return (
    <div className="space-y-0.5 sm:space-y-1">
      <div className="flex items-center justify-between text-[11px] sm:text-xs">
        <span className="font-medium text-slate-300">{label}</span>
        <div className="flex items-center gap-2 font-mono tabular-nums">
          <span
            className={
              value > 0
                ? 'text-cyan-300'
                : value < 0
                  ? 'text-amber-300'
                  : 'text-slate-500'
            }
          >
            {directionText}
          </span>
          <span className="w-10 text-right font-semibold text-slate-100">
            {value > 0 ? `+${value}` : value}
          </span>
        </div>
      </div>
      <div
        className="relative h-1.5 sm:h-2 w-full overflow-hidden rounded-full border border-slate-800 bg-[#070A10]"
        aria-hidden="true"
      >
        <div className="pointer-events-none absolute left-1/4 top-0 bottom-0 w-px bg-slate-800/80" />
        <div className="pointer-events-none absolute left-3/4 top-0 bottom-0 w-px bg-slate-800/80" />
        <div className="pointer-events-none absolute left-1/2 top-0 bottom-0 w-px bg-slate-600" />
        <div
          style={{
            transformOrigin: 'left center',
            transform: `scaleX(${value > 0 ? ratio / 100 : 0})`,
          }}
          className="absolute left-1/2 right-0 top-0 bottom-0 bg-cyan-400 shadow-[0_0_10px_rgba(0,229,255,0.75)] will-change-transform transition-transform duration-320 ease-[cubic-bezier(0.22,1,0.36,1)]"
        />
        <div
          style={{
            transformOrigin: 'right center',
            transform: `scaleX(${value < 0 ? ratio / 100 : 0})`,
          }}
          className="absolute left-0 right-1/2 top-0 bottom-0 bg-amber-400 shadow-[0_0_10px_rgba(251,191,36,0.7)] will-change-transform transition-transform duration-320 ease-[cubic-bezier(0.22,1,0.36,1)]"
        />
      </div>
    </div>
  );
}

export function DriveDashboard({
  connectionState,
  connectedDevice,
  controlMode,
  driveVector,
  command,
  settings,
  isEmergencyStopped,
  labels,
  onSelectControlMode,
  onThrottleChange,
  onSteeringChange,
  onSelectGear,
  onShiftUp,
  onShiftDown,
  onEmergencyStop,
  onOpenBluetoothSheet,
}: DriveDashboardProps) {
  const isConnected = connectionState === 'connected';
  const effectiveCeiling = Math.round((settings.speedPercent / 100) * 255);

  const gearSpeeds: Record<GearNumber, number> = {
    1: settings.profileCaps.precision,
    2: settings.profileCaps.normal,
    3: GEAR_SPECS[3].speedPercent,
    4: settings.profileCaps.sport,
  };

  const trimSummary =
    settings.trimOffset === 0
      ? labels.statusLabels.centered
      : settings.trimOffset > 0
        ? `R -${settings.trimOffset}%`
        : `L -${Math.abs(settings.trimOffset)}%`;

  return (
    <div className="animate-panel-enter space-y-2.5 sm:space-y-3 compact-landscape:space-y-0 compact-landscape:flex compact-landscape:flex-1 compact-landscape:min-h-0 compact-landscape:flex-col compact-landscape:gap-1.5">
      {/* Top Link & Mode Header Strip (hidden on compact landscape phone where TopBar holds BT & Mode) */}
      <section
        aria-label="Robot link status"
        className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-cyan-500/20 bg-[#0C111A] px-3 py-2 sm:px-4 sm:py-2.5 compact-landscape:hidden"
      >
        <div className="flex items-center gap-2.5 min-w-0">
          {isConnected ? (
            <BluetoothConnected
              className="h-4 w-4 sm:h-5 sm:w-5 shrink-0 text-emerald-400"
              aria-hidden="true"
            />
          ) : (
            <Bluetooth
              className="h-4 w-4 sm:h-5 sm:w-5 shrink-0 text-cyan-400"
              aria-hidden="true"
            />
          )}
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-1.5 text-xs sm:text-sm font-semibold text-slate-100">
              <span>
                {isConnected && connectedDevice
                  ? connectedDevice.name
                  : connectionState === 'connecting'
                    ? labels.bt.connecting
                    : labels.bt.notConnected}
              </span>
              <span className="text-slate-600" aria-hidden="true">
                ·
              </span>
              <span
                className={`text-[11px] sm:text-xs font-medium transition-colors duration-200 ${
                  isEmergencyStopped
                    ? 'text-rose-400'
                    : isConnected
                      ? 'text-emerald-400'
                      : 'text-amber-300'
                }`}
              >
                {isEmergencyStopped
                  ? labels.bt.stopLatched
                  : isConnected
                    ? labels.bt.rfcommReady
                    : labels.bt.localPreview}
              </span>
            </div>
            <p className="hidden sm:block compact-landscape:hidden text-[11px] text-slate-400">
              <span>
                {labels.controls.gearPrefix} {settings.activeGear} (
                {settings.speedPercent}%)
              </span>
              <span className="mx-1.5" aria-hidden="true">
                ·
              </span>
              <span>
                {labels.statusLabels.trim}: {trimSummary}
              </span>
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <div
            role="tablist"
            aria-label="Split control style"
            className="inline-flex rounded-xl border border-slate-800 bg-[#070A10] p-0.5 sm:p-1"
          >
            <button
              type="button"
              role="tab"
              aria-selected={controlMode === 'split-pads'}
              onClick={() => onSelectControlMode('split-pads')}
              className={`min-h-[30px] sm:min-h-[34px] rounded-lg px-2.5 sm:px-3 py-1 text-[11px] sm:text-xs font-semibold transition-all duration-200 whitespace-nowrap shrink-0 ${
                controlMode === 'split-pads'
                  ? 'bg-cyan-400 text-slate-950 shadow-[0_0_16px_-4px_rgba(0,229,255,0.65)]'
                  : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              {labels.controls.splitPads}
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={controlMode === 'split-sticks'}
              onClick={() => onSelectControlMode('split-sticks')}
              className={`min-h-[30px] sm:min-h-[34px] rounded-lg px-2.5 sm:px-3 py-1 text-[11px] sm:text-xs font-semibold transition-all duration-200 whitespace-nowrap shrink-0 ${
                controlMode === 'split-sticks'
                  ? 'bg-cyan-400 text-slate-950 shadow-[0_0_16px_-4px_rgba(0,229,255,0.65)]'
                  : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              {labels.controls.splitSticks}
            </button>
          </div>

          <button
            type="button"
            onClick={onOpenBluetoothSheet}
            className="min-h-[32px] sm:min-h-[38px] rounded-xl border border-cyan-500/30 bg-[#101826] px-3 py-1.5 text-[11px] sm:text-xs font-semibold text-cyan-200 transition-colors duration-200 hover:border-cyan-400/60 hover:bg-[#142033] whitespace-nowrap shrink-0"
          >
            {isConnected ? labels.bt.manageLink : labels.bt.selectDevice}
          </button>
        </div>
      </section>

      {/* Split Cockpit Grid: Always horizontal 3-column layout in compact-landscape (including all Android phones) & md+ */}
      <div className="grid grid-cols-12 items-stretch gap-2.5 sm:gap-3 compact-landscape:flex-1 compact-landscape:min-h-0 compact-landscape:gap-1.5">
        {/* LEFT SIDE: Forward / Reverse Throttle */}
        <div className="order-1 col-span-3 flex min-w-0 min-h-0 flex-col [&>section]:flex-1 [&>section]:min-h-0">
          <ThrottleDeck
            mode={controlMode}
            throttleY={driveVector.y}
            labels={labels.controls}
            onThrottleChange={onThrottleChange}
          />
        </div>

        {/* CENTER CONSOLE: Road Simulation (Top) + BIGGER Speedometer (Below) + Emergency STOP */}
        <div className="order-2 col-span-5 flex min-w-0 min-h-0 flex-col justify-between gap-2 sm:gap-2.5 compact-landscape:gap-1.5">
          {/* Top: Animated Road Simulation */}
          <section
            aria-label="Road simulation"
            className="flex flex-1 compact-landscape:flex-[0.92] min-h-0 flex-col justify-between rounded-2xl border border-slate-800/90 bg-[#0C111A] p-2.5 sm:p-3 compact-landscape:p-1.5"
          >
            <div className="mb-1.5 compact-landscape:mb-1 flex shrink-0 items-center justify-between gap-2">
              <h1 className="font-display text-xs sm:text-sm compact-landscape:text-[10px] font-semibold text-slate-50 truncate">
                {labels.controls.channelSetpoints}
              </h1>
              <span className="font-mono text-[11px] compact-landscape:text-[9px] text-cyan-300 tabular-nums shrink-0">
                Max ±{effectiveCeiling}
              </span>
            </div>

            <ChassisVectorPreview
              command={command}
              isEmergencyStopped={isEmergencyStopped}
              labels={labels.controls}
            />

            <div className="mt-2 grid shrink-0 grid-cols-2 gap-3 compact-landscape:hidden">
              <NeonChannelBar
                label={labels.controls.leftGroup}
                value={command.left}
              />
              <NeonChannelBar
                label={labels.controls.rightGroup}
                value={command.right}
              />
            </div>
          </section>

          {/* Bottom-Center: Larger Live Automotive Speedometer (%) */}
          <div className="flex min-h-0 compact-landscape:flex-[1.35] [&>section]:flex-1 [&>section]:min-h-0">
            <SpeedometerGauge
              command={command}
              targetLimitPercent={settings.speedPercent}
              activeGear={settings.activeGear}
              isEmergencyStopped={isEmergencyStopped}
              titleLabel={labels.controls.speedometerTitle}
              limitLabel={labels.controls.limitLabel}
              gearPrefix={labels.controls.gearPrefix}
            />
          </div>

          {/* Emergency STOP — Tactile beveled high-contrast robotics kill switch */}
          <button
            type="button"
            onClick={onEmergencyStop}
            className="flex shrink-0 min-h-[46px] sm:min-h-[50px] compact-landscape:min-h-[34px] w-full items-center justify-center gap-2 rounded-2xl compact-landscape:rounded-xl border-2 border-rose-300/75 bg-gradient-to-b from-rose-500 to-rose-700 px-4 py-2 compact-landscape:py-1 text-sm sm:text-base compact-landscape:text-xs font-extrabold tracking-wider text-white shadow-[0_4px_0_0_rgba(76,5,25,0.95),0_0_24px_-4px_rgba(244,63,94,0.75)] will-change-transform transition-[transform,filter,box-shadow] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] active:translate-y-[3px] active:scale-[0.988] active:shadow-[0_1px_0_0_rgba(76,5,25,0.95)] hover:brightness-110 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-rose-300"
          >
            {isEmergencyStopped ? (
              <OctagonX className="h-4 w-4 sm:h-5 sm:w-5 compact-landscape:h-3.5 compact-landscape:w-3.5 shrink-0" aria-hidden="true" />
            ) : (
              <AlertOctagon className="h-4 w-4 sm:h-5 sm:w-5 compact-landscape:h-3.5 compact-landscape:w-3.5 shrink-0" aria-hidden="true" />
            )}
            <span>{labels.controls.emergencyStop}</span>
          </button>
        </div>

        {/* RIGHT SIDE: Steering (Left / Right) + Right-Hand Real Drag Gear Shifter */}
        <div className="order-3 col-span-4 flex min-w-0 min-h-0 items-stretch gap-2 compact-landscape:gap-1.5">
          <div className="flex flex-1 min-w-0 min-h-0 flex-col [&>section]:flex-1 [&>section]:min-h-0">
            <SteeringDeck
              mode={controlMode}
              steeringX={driveVector.x}
              labels={labels.controls}
              onSteeringChange={onSteeringChange}
            />
          </div>
          <div className="w-[86px] sm:w-[98px] compact-landscape:w-[70px] shrink-0 min-h-0 flex flex-col [&>section]:flex-1 [&>section]:min-h-0">
            <GearShifter
              activeGear={settings.activeGear}
              gearSpeeds={gearSpeeds}
              titleLabel={labels.controls.gearboxTitle}
              shiftUpLabel={labels.controls.shiftUp}
              shiftDownLabel={labels.controls.shiftDown}
              gearPrefix={labels.controls.gearPrefix}
              onSelectGear={onSelectGear}
              onShiftUp={onShiftUp}
              onShiftDown={onShiftDown}
            />
          </div>
        </div>
      </div>

      {/* Subtle developer credit footer */}
      <div className="flex items-center justify-end px-1 text-[11px] font-mono text-slate-500 compact-landscape:hidden">
        <span>{labels.settings.devCredit}</span>
      </div>
    </div>
  );
}
