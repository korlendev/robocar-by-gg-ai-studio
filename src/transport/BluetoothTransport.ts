import type { BluetoothDeviceInfo, ConnectionState } from '../domain/types';

export type TransportEvent =
  | { type: 'state'; state: ConnectionState; device: BluetoothDeviceInfo | null; reason?: string }
  | { type: 'line'; line: string }
  | { type: 'error'; message: string };

export type TransportListener = (event: TransportEvent) => void;

/**
 * Replaceable transport abstraction separating the app from the underlying
 * Bluetooth Classic RFCOMM/SPP implementation.
 *
 * Swap MockBluetoothTransport with a Capacitor/Native Android RFCOMM plugin
 * bridge without changing UI, ViewModel, or drive logic.
 */
export interface BluetoothTransport {
  readonly transportName: string;
  readonly isMock: boolean;
  getState(): ConnectionState;
  getConnectedDevice(): BluetoothDeviceInfo | null;
  getPairedDevices(): Promise<BluetoothDeviceInfo[]>;
  connect(deviceId: string): Promise<void>;
  disconnect(reason?: string): Promise<void>;
  send(frame: string): Promise<void>;
  subscribe(listener: TransportListener): () => void;
  dispose(): void;
}
