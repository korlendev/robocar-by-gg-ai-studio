import {
  Bluetooth,
  BluetoothConnected,
  CheckCircle2,
  Loader2,
  PowerOff,
  X,
} from 'lucide-react';
import type { BluetoothDeviceInfo, ConnectionState } from '../domain/types';
import type { Translations } from '../i18n/translations';

interface BluetoothDeviceModalProps {
  open: boolean;
  connectionState: ConnectionState;
  connectedDevice: BluetoothDeviceInfo | null;
  pairedDevices: BluetoothDeviceInfo[];
  selectedDeviceId: string | null;
  isMockTransport: boolean;
  labels: Translations['bt'];
  onClose: () => void;
  onConnect: (deviceId: string) => void;
  onDisconnect: () => void;
}

export function BluetoothDeviceModal({
  open,
  connectionState,
  connectedDevice,
  pairedDevices,
  selectedDeviceId,
  isMockTransport,
  labels,
  onClose,
  onConnect,
  onDisconnect,
}: BluetoothDeviceModalProps) {
  if (!open) {
    return null;
  }

  const isConnecting = connectionState === 'connecting';
  const isConnected = connectionState === 'connected';

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 backdrop-blur-sm sm:items-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="bt-modal-title"
    >
      <div className="animate-modal-enter max-h-[92vh] w-full max-w-md overflow-y-auto rounded-t-2xl sm:rounded-2xl border border-cyan-500/25 bg-[#0C111A] p-5 shadow-2xl">
        <div className="flex items-start justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <h2
              id="bt-modal-title"
              className="font-display text-lg font-semibold text-slate-50"
            >
              {labels.modalTitle}
            </h2>
            <p className="mt-1 text-xs text-slate-400">
              {isMockTransport ? labels.modalSubtitleMock : labels.modalSubtitleReal}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Bluetooth device selector"
            className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl border border-slate-800 text-slate-400 hover:bg-slate-800 hover:text-slate-100"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        <div className="mt-4 space-y-2.5">
          {pairedDevices.map((device) => {
            const isActiveDevice =
              isConnected && connectedDevice?.id === device.id;
            const isPreferred = selectedDeviceId === device.id;

            return (
              <div
                key={device.id}
                className={`flex items-center justify-between gap-3 rounded-xl border p-3.5 transition-colors ${
                  isActiveDevice
                    ? 'border-emerald-400/50 bg-emerald-500/10'
                    : isPreferred
                      ? 'border-cyan-500/25 bg-[#101826]'
                      : 'border-slate-800 bg-[#080C14]'
                }`}
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    {isActiveDevice ? (
                      <BluetoothConnected
                        className="h-4 w-4 shrink-0 text-emerald-400"
                        aria-hidden="true"
                      />
                    ) : (
                      <Bluetooth
                        className="h-4 w-4 shrink-0 text-cyan-400"
                        aria-hidden="true"
                      />
                    )}
                    <span className="truncate text-sm font-semibold text-slate-100">
                      {device.name}
                    </span>
                  </div>
                  <div className="mt-1 flex items-center gap-1.5 font-mono text-[11px] text-slate-400 whitespace-nowrap overflow-hidden">
                    <span>{device.address}</span>
                    <span aria-hidden="true">·</span>
                    <span className="truncate font-sans">{device.lastSeenLabel}</span>
                  </div>
                </div>

                {isActiveDevice ? (
                  <button
                    type="button"
                    onClick={onDisconnect}
                    className="inline-flex min-h-[40px] shrink-0 items-center gap-1.5 rounded-xl border border-rose-500/45 bg-rose-500/15 px-3 py-2 text-xs font-semibold text-rose-300 hover:bg-rose-500/25"
                  >
                    <PowerOff className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>{labels.disconnect}</span>
                  </button>
                ) : (
                  <button
                    type="button"
                    disabled={isConnecting}
                    onClick={() => onConnect(device.id)}
                    className="inline-flex min-h-[40px] shrink-0 items-center gap-1.5 rounded-xl bg-cyan-400 px-3.5 py-2 text-xs font-semibold text-slate-950 hover:bg-cyan-300 disabled:opacity-50"
                  >
                    {isConnecting && selectedDeviceId === device.id ? (
                      <>
                        <Loader2
                          className="h-3.5 w-3.5 animate-spin"
                          aria-hidden="true"
                        />
                        <span>{labels.pairing}</span>
                      </>
                    ) : (
                      <>
                        <CheckCircle2 className="h-3.5 w-3.5" aria-hidden="true" />
                        <span>{labels.connect}</span>
                      </>
                    )}
                  </button>
                )}
              </div>
            );
          })}
        </div>

        <div className="mt-4 border-t border-slate-800 pt-3 text-xs text-slate-400">
          {labels.safetyRule}
        </div>
      </div>
    </div>
  );
}
