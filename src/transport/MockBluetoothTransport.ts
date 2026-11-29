import type { BluetoothDeviceInfo, ConnectionState } from '../domain/types';
import type {
  BluetoothTransport,
  TransportEvent,
  TransportListener,
} from './BluetoothTransport';

const PAIRED_DEVICES: BluetoothDeviceInfo[] = [
  {
    id: 'hc05-robocar',
    name: 'HC-05-ROBOCAR',
    address: '98:D3:31:F6:42:1A',
    bonded: true,
    sppSupported: true,
    lastSeenLabel: 'Paired · SPP Ready',
  },
  {
    id: 'hc05-bench',
    name: 'HC-05-BENCH-02',
    address: '00:21:13:05:B8:9C',
    bonded: true,
    sppSupported: true,
    lastSeenLabel: 'Paired · Bench Unit',
  },
  {
    id: 'linvor-car',
    name: 'LINVOR-CHASSIS',
    address: '20:16:08:12:7E:04',
    bonded: true,
    sppSupported: true,
    lastSeenLabel: 'Paired · Legacy UART',
  },
];

/**
 * Browser-safe mock Bluetooth Classic RFCOMM/SPP transport.
 * Simulates HC-05 pairing discovery, socket latency, ACK/PONG replies,
 * and controllable fault injection for UI/safety verification.
 */
export class MockBluetoothTransport implements BluetoothTransport {
  readonly transportName = 'MockTransport (HC-05 SPP Simulation)';
  readonly isMock = true;

  private state: ConnectionState = 'disconnected';
  private connectedDevice: BluetoothDeviceInfo | null = null;
  private listeners = new Set<TransportListener>();
  private injectMalformedNextReply = false;
  private pendingTimers = new Set<ReturnType<typeof setTimeout>>();

  getState(): ConnectionState {
    return this.state;
  }

  getConnectedDevice(): BluetoothDeviceInfo | null {
    return this.connectedDevice;
  }

  async getPairedDevices(): Promise<BluetoothDeviceInfo[]> {
    return [...PAIRED_DEVICES];
  }

  subscribe(listener: TransportListener): () => void {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  }

  async connect(deviceId: string): Promise<void> {
    const device = PAIRED_DEVICES.find((d) => d.id === deviceId);
    if (!device) {
      this.emit({
        type: 'error',
        message: `Paired device "${deviceId}" not found.`,
      });
      throw new Error(`Device ${deviceId} not found`);
    }

    if (this.state === 'connected' && this.connectedDevice?.id === deviceId) {
      return;
    }

    this.clearTimers();
    this.state = 'connecting';
    this.connectedDevice = device;
    this.emit({
      type: 'state',
      state: 'connecting',
      device,
      reason: `Opening RFCOMM SPP channel to ${device.name}...`,
    });

    await new Promise<void>((resolve) => {
      const timer = setTimeout(() => {
        this.pendingTimers.delete(timer);
        this.state = 'connected';
        this.connectedDevice = device;
        this.emit({
          type: 'state',
          state: 'connected',
          device,
          reason: `RFCOMM SPP socket open (${device.address})`,
        });
        resolve();
      }, 280);
      this.pendingTimers.add(timer);
    });
  }

  async disconnect(reason: string = 'Disconnected by user'): Promise<void> {
    this.clearTimers();
    const previous = this.connectedDevice;
    this.state = 'disconnected';
    this.connectedDevice = null;
    this.emit({
      type: 'state',
      state: 'disconnected',
      device: previous,
      reason,
    });
  }

  async send(frame: string): Promise<void> {
    if (this.state !== 'connected') {
      throw new Error('Cannot send frame while Bluetooth transport is disconnected.');
    }

    const clean = frame.replace(/\r/g, '').trim();
    const parts = clean.split(',');
    const verb = parts[0];

    const replyDelay = verb === 'STOP' ? 12 : 24;
    const timer = setTimeout(() => {
      this.pendingTimers.delete(timer);
      if (this.state !== 'connected') {
        return;
      }

      if (this.injectMalformedNextReply) {
        this.injectMalformedNextReply = false;
        this.emit({ type: 'line', line: 'ERR,SIMULATED_FRAME_CORRUPTION\n' });
        return;
      }

      if (verb === 'HELLO') {
        this.emit({ type: 'line', line: 'READY,ROBOCAR,1\n' });
      } else if (verb === 'CMD' && parts[1]) {
        this.emit({ type: 'line', line: `ACK,${parts[1]}\n` });
      } else if (verb === 'PING' && parts[1]) {
        this.emit({ type: 'line', line: `PONG,${parts[1]}\n` });
      } else if (verb === 'STOP') {
        this.emit({ type: 'line', line: 'STAT,mock-v0.3,0,0,OK\n' });
      }
    }, replyDelay);
    this.pendingTimers.add(timer);
  }

  /** Test helper to simulate an unexpected RFCOMM link loss */
  async simulateLinkDrop(): Promise<void> {
    if (this.state !== 'connected') {
      return;
    }
    this.clearTimers();
    const previous = this.connectedDevice;
    this.state = 'disconnected';
    this.connectedDevice = null;
    this.emit({
      type: 'error',
      message: 'RFCOMM socket closed unexpectedly (simulated link drop).',
    });
    this.emit({
      type: 'state',
      state: 'disconnected',
      device: previous,
      reason: 'Link lost — safety STOP enforced',
    });
  }

  /** Test helper to simulate a malformed frame or protocol error from firmware */
  queueSimulatedProtocolError(): void {
    this.injectMalformedNextReply = true;
  }

  dispose(): void {
    this.clearTimers();
    this.listeners.clear();
  }

  private clearTimers(): void {
    for (const timer of this.pendingTimers) {
      clearTimeout(timer);
    }
    this.pendingTimers.clear();
  }

  private emit(event: TransportEvent): void {
    for (const listener of this.listeners) {
      listener(event);
    }
  }
}
