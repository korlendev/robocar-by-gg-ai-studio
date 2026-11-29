import { Bluetooth, BluetoothConnected, Loader2 } from 'lucide-react';
import type {
  AppTab,
  BluetoothDeviceInfo,
  ConnectionState,
  ControlMode,
} from '../domain/types';
import type { Translations } from '../i18n/translations';

interface TopBarProps {
  activeTab: AppTab;
  onSelectTab: (tab: AppTab) => void;
  connectionState: ConnectionState;
  connectedDevice: BluetoothDeviceInfo | null;
  controlMode: ControlMode;
  onSelectControlMode: (mode: ControlMode) => void;
  labels: Translations;
  onOpenBluetoothSheet: () => void;
}

export function TopBar({
  activeTab,
  onSelectTab,
  connectionState,
  connectedDevice,
  controlMode,
  onSelectControlMode,
  labels,
  onOpenBluetoothSheet,
}: TopBarProps) {
  const isConnected = connectionState === 'connected';
  const isConnecting = connectionState === 'connecting';

  const navItems: { id: AppTab; label: string }[] = [
    { id: 'control', label: labels.nav.control },
    { id: 'settings', label: labels.nav.settings },
  ];

  return (
    <header className="sticky top-0 z-30 shrink-0 border-b border-cyan-500/15 bg-[#06080D]/90 backdrop-blur-md">
      <div className="mx-auto flex h-14 compact-landscape:h-9 max-w-none md:max-w-7xl compact-landscape:max-w-none items-center justify-between gap-2 sm:gap-5 compact-landscape:gap-1.5 px-3 sm:px-6 compact-landscape:px-2">
        <div className="flex items-baseline gap-1.5 compact-landscape:gap-1 whitespace-nowrap shrink-0">
          <span className="font-display text-base sm:text-lg compact-landscape:text-[13px] font-bold tracking-tight text-slate-50">
            ROBOCAR <span className="text-cyan-400">Controller</span>
          </span>
          <span className="rounded border border-cyan-500/35 bg-cyan-500/10 px-1.5 compact-landscape:px-1 py-0.5 font-mono text-[10px] compact-landscape:text-[9px] font-bold leading-none text-cyan-300">
            v1.0
          </span>
        </div>

        <nav
          aria-label="Primary navigation"
          className="hidden compact-landscape:flex md:flex items-center gap-4 lg:gap-7 compact-landscape:gap-2.5"
        >
          {navItems.map((item) => {
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectTab(item.id)}
                aria-current={isActive ? 'page' : undefined}
                className={`min-h-[40px] compact-landscape:min-h-[30px] px-1 text-xs sm:text-sm compact-landscape:text-[11px] font-semibold transition-colors duration-300 whitespace-nowrap shrink-0 border-b-2 ${
                  isActive
                    ? 'border-cyan-400 text-cyan-200'
                    : 'border-transparent text-slate-400 hover:text-slate-200'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </nav>

        <div className="flex items-center gap-1.5 sm:gap-2 compact-landscape:gap-1 shrink-0">
          {activeTab === 'control' && (
            <div
              role="tablist"
              aria-label="Compact split control style"
              className="hidden compact-landscape:inline-flex rounded-lg border border-slate-800 bg-[#070A10] p-0.5"
            >
              <button
                type="button"
                role="tab"
                aria-selected={controlMode === 'split-pads'}
                onClick={() => onSelectControlMode('split-pads')}
                className={`min-h-[24px] rounded-md px-1.5 py-0.5 text-[10px] font-semibold will-change-transform transition-[transform,background-color,color] duration-280 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-[0.97] whitespace-nowrap shrink-0 ${
                  controlMode === 'split-pads'
                    ? 'bg-cyan-400 text-slate-950'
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
                className={`min-h-[24px] rounded-md px-1.5 py-0.5 text-[10px] font-semibold will-change-transform transition-[transform,background-color,color] duration-280 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-[0.97] whitespace-nowrap shrink-0 ${
                  controlMode === 'split-sticks'
                    ? 'bg-cyan-400 text-slate-950'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                {labels.controls.splitSticks}
              </button>
            </div>
          )}

          {/* Red / Green Bluetooth Link LED Button (blinks continuously red when disconnected) */}
          <button
            type="button"
            onClick={onOpenBluetoothSheet}
            data-testid="bt-status-indicator"
            aria-label={
              isConnected
                ? labels.bt.ledConnected
                : isConnecting
                  ? labels.bt.connecting
                  : labels.bt.ledDisconnected
            }
            className={`inline-flex min-h-[38px] compact-landscape:min-h-[28px] items-center gap-1.5 compact-landscape:gap-1 rounded-xl compact-landscape:rounded-lg border px-2.5 compact-landscape:px-1.5 py-1 compact-landscape:py-0.5 text-[11px] compact-landscape:text-[10px] font-bold will-change-transform transition-[transform,background-color,border-color,color] duration-280 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-[0.97] whitespace-nowrap shrink-0 ${
              isConnected
                ? 'border-emerald-400/60 bg-emerald-500/15 text-emerald-300 shadow-[0_0_16px_-4px_rgba(16,245,160,0.55)]'
                : isConnecting
                  ? 'border-amber-400/60 bg-amber-500/15 text-amber-300'
                  : 'border-rose-500/65 bg-rose-500/15 text-rose-300 shadow-[0_0_16px_-4px_rgba(244,63,94,0.55)]'
            }`}
          >
            <span
              aria-hidden="true"
              className={`h-2.5 w-2.5 compact-landscape:h-2 compact-landscape:w-2 rounded-full ${
                isConnected
                  ? 'bg-emerald-400 shadow-[0_0_8px_#10F5A0]'
                  : isConnecting
                    ? 'bg-amber-400 animate-pulse shadow-[0_0_8px_#FFB020]'
                    : 'bg-rose-500 shadow-[0_0_10px_#FF244C] animate-bt-blink-red'
              }`}
            />
            <span>
              {isConnected
                ? labels.bt.ledConnected
                : isConnecting
                  ? labels.bt.connecting
                  : labels.bt.ledDisconnected}
            </span>
          </button>

          <button
            type="button"
            onClick={onOpenBluetoothSheet}
            aria-label={
              isConnected && connectedDevice
                ? `Bluetooth connected to ${connectedDevice.name}`
                : 'Open Bluetooth Classic device selector'
            }
            className={`inline-flex min-h-[38px] compact-landscape:min-h-[28px] items-center gap-2 compact-landscape:gap-1 rounded-xl compact-landscape:rounded-lg px-3.5 compact-landscape:px-2 py-1.5 compact-landscape:py-0.5 text-xs compact-landscape:text-[10px] font-bold will-change-transform transition-[transform,background-color,border-color,color] duration-280 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-[0.97] whitespace-nowrap shrink-0 ${
              isConnected
                ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-400/45 shadow-[0_0_16px_-6px_rgba(16,245,160,0.45)] hover:bg-emerald-500/20'
                : isConnecting
                  ? 'bg-amber-500/15 text-amber-300 border border-amber-400/45'
                  : 'bg-cyan-400 text-slate-950 shadow-[0_0_20px_-4px_rgba(0,229,255,0.6)] hover:bg-cyan-300'
            }`}
          >
            {isConnecting ? (
              <Loader2 className="h-4 w-4 compact-landscape:h-3.5 compact-landscape:w-3.5 animate-spin" aria-hidden="true" />
            ) : isConnected ? (
              <BluetoothConnected className="h-4 w-4 compact-landscape:h-3.5 compact-landscape:w-3.5" aria-hidden="true" />
            ) : (
              <Bluetooth className="h-4 w-4 compact-landscape:h-3.5 compact-landscape:w-3.5" aria-hidden="true" />
            )}
            <span className="max-w-[96px] truncate">
              {isConnecting
                ? labels.bt.connecting
                : isConnected && connectedDevice
                  ? connectedDevice.name
                  : labels.bt.connectBtn}
            </span>
          </button>
        </div>
      </div>
    </header>
  );
}
