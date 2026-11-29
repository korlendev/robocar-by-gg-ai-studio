import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  directionToVector,
  mixDifferentialDrive,
  mixSplitAxes,
} from '../domain/driveMixer';
import {
  GEAR_SPECS,
  gearForProfile,
  inferGearFromSpeedPercent,
  shiftGearDown,
  shiftGearUp,
  type GearNumber,
} from '../domain/gearbox';
import type { AppLanguage } from '../i18n/translations';
import type {
  BluetoothDeviceInfo,
  ConnectionState,
  ControlMode,
  DiagnosticMetrics,
  DifferentialCommand,
  DpadDirection,
  DriveSettings,
  DriveVector,
  LogCategory,
  LogEntry,
  SpeedProfileId,
} from '../domain/types';
import {
  DraftAsciiProtocolCodec,
  nextSequence,
  type ProtocolCodec,
} from '../protocol/RobocarProtocol';
import {
  loadDriveSettings,
  resetDriveSettings,
  saveDriveSettings,
} from '../storage/settingsStorage';
import type { BluetoothTransport } from '../transport/BluetoothTransport';
import { MockBluetoothTransport } from '../transport/MockBluetoothTransport';

const MAX_LOG_ENTRIES = 120;

export interface RobocarControllerState {
  connectionState: ConnectionState;
  connectedDevice: BluetoothDeviceInfo | null;
  pairedDevices: BluetoothDeviceInfo[];
  controlMode: ControlMode;
  activeDirection: DpadDirection;
  driveVector: DriveVector;
  command: DifferentialCommand;
  settings: DriveSettings;
  diagnostics: DiagnosticMetrics;
  logs: LogEntry[];
  isEmergencyStopped: boolean;
  activeMotorTest: 'left' | 'right' | null;
  lastError: string | null;
}

export function useRobocarController(
  providedTransport?: BluetoothTransport,
  providedCodec?: ProtocolCodec
) {
  const transport = useMemo(
    () => providedTransport ?? new MockBluetoothTransport(),
    [providedTransport]
  );
  const codec = useMemo(
    () => providedCodec ?? new DraftAsciiProtocolCodec(),
    [providedCodec]
  );

  const initialSettings = useMemo(() => loadDriveSettings(), []);

  const [connectionState, setConnectionState] = useState<ConnectionState>('disconnected');
  const [connectedDevice, setConnectedDevice] = useState<BluetoothDeviceInfo | null>(null);
  const [pairedDevices, setPairedDevices] = useState<BluetoothDeviceInfo[]>([]);
  const [controlMode, setControlMode] = useState<ControlMode>(
    initialSettings.defaultControlMode
  );
  const [activeDirection, setActiveDirection] = useState<DpadDirection>('idle');
  const [driveVector, setDriveVector] = useState<DriveVector>({ x: 0, y: 0 });
  const [command, setCommand] = useState<DifferentialCommand>({ left: 0, right: 0 });
  const [settings, setSettings] = useState<DriveSettings>(initialSettings);
  const [isEmergencyStopped, setIsEmergencyStopped] = useState(false);
  const [activeMotorTest, setActiveMotorTest] = useState<'left' | 'right' | null>(null);
  const [lastError, setLastError] = useState<string | null>(null);
  const [logs, setLogs] = useState<LogEntry[]>(() => [
    {
      id: 'init-1',
      timestampMs: Date.now(),
      category: 'safety',
      summary: 'Controller initialized in STOP state',
      detail: 'Transport ready. Select a paired HC-05 device to connect.',
    },
  ]);

  const [diagnostics, setDiagnostics] = useState<DiagnosticMetrics>({
    transportName: transport.transportName,
    protocolLabel: codec.label,
    firmwareLabel: 'Awaiting handshake',
    watchdogState: 'standby',
    framesSent: 0,
    framesReceived: 0,
    protocolErrors: 0,
    lastAckAtMs: null,
    lastRoundTripMs: null,
  });

  const seqRef = useRef(0);
  const pendingSeqTimestampsRef = useRef<Map<number, number>>(new Map());
  const motorTestTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const settingsRef = useRef(settings);
  settingsRef.current = settings;
  const throttleRef = useRef(0);
  const steeringRef = useRef(0);

  const appendLog = useCallback(
    (category: LogCategory, summary: string, detail?: string) => {
      const entry: LogEntry = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        timestampMs: Date.now(),
        category,
        summary,
        detail,
      };
      setLogs((prev) => [entry, ...prev].slice(0, MAX_LOG_ENTRIES));
    },
    []
  );

  const sendRawFrame = useCallback(
    async (frame: string, seq?: number): Promise<boolean> => {
      if (transport.getState() !== 'connected') {
        return false;
      }
      try {
        if (seq !== undefined) {
          pendingSeqTimestampsRef.current.set(seq, Date.now());
        }
        await transport.send(frame);
        setDiagnostics((prev) => ({
          ...prev,
          framesSent: prev.framesSent + 1,
        }));
        return true;
      } catch (err) {
        const message = err instanceof Error ? err.message : 'Frame send failed';
        setLastError(message);
        appendLog('error', 'Transport write failed', message);
        return false;
      }
    },
    [appendLog, transport]
  );

  // Persist settings whenever updated
  useEffect(() => {
    saveDriveSettings(settings);
  }, [settings]);

  // Load paired devices & subscribe to transport events
  useEffect(() => {
    let active = true;
    transport.getPairedDevices().then((devices) => {
      if (active) {
        setPairedDevices(devices);
      }
    });

    const unsubscribe = transport.subscribe((event) => {
      if (!active) return;

      if (event.type === 'state') {
        setConnectionState(event.state);
        setConnectedDevice(event.state === 'disconnected' ? null : event.device);

        if (event.state === 'connected') {
          // Safety invariant: always clear drive output on connect/reconnect
          throttleRef.current = 0;
          steeringRef.current = 0;
          setActiveDirection('idle');
          setDriveVector({ x: 0, y: 0 });
          setCommand({ left: 0, right: 0 });
          setIsEmergencyStopped(false);
          setLastError(null);
          appendLog(
            'link',
            `Connected to ${event.device?.name ?? 'HC-05'}`,
            event.reason
          );
          setDiagnostics((prev) => ({
            ...prev,
            watchdogState: 'armed',
            firmwareLabel: 'Negotiating...',
          }));

          const handshakeFrame = codec.encode({
            type: 'handshake',
            protocolVersion: codec.protocolVersion,
          });
          void sendRawFrame(handshakeFrame);
        } else if (event.state === 'connecting') {
          appendLog(
            'link',
            `Connecting to ${event.device?.name ?? 'device'}`,
            event.reason
          );
        } else if (event.state === 'disconnected') {
          if (motorTestTimerRef.current) {
            clearTimeout(motorTestTimerRef.current);
            motorTestTimerRef.current = null;
          }
          throttleRef.current = 0;
          steeringRef.current = 0;
          setActiveMotorTest(null);
          setActiveDirection('idle');
          setDriveVector({ x: 0, y: 0 });
          setCommand({ left: 0, right: 0 });
          setDiagnostics((prev) => ({
            ...prev,
            watchdogState: 'standby',
            firmwareLabel: 'Awaiting handshake',
          }));
          appendLog('link', 'Bluetooth disconnected', event.reason);
        }
      } else if (event.type === 'error') {
        setLastError(event.message);
        appendLog('error', 'Bluetooth transport error', event.message);
      } else if (event.type === 'line') {
        const parsed = codec.decodeLine(event.line);
        setDiagnostics((prev) => ({
          ...prev,
          framesReceived: prev.framesReceived + 1,
        }));

        if (parsed.type === 'ready') {
          setDiagnostics((prev) => ({
            ...prev,
            firmwareLabel: `${parsed.deviceRole} · Proto v${parsed.protocolVersion}`,
            watchdogState: 'armed',
            lastAckAtMs: Date.now(),
          }));
          appendLog(
            'protocol',
            `Handshake complete (${parsed.deviceRole})`,
            `Protocol v${parsed.protocolVersion}`
          );
        } else if (parsed.type === 'ack' || parsed.type === 'pong') {
          const sentAt = pendingSeqTimestampsRef.current.get(parsed.seq);
          pendingSeqTimestampsRef.current.delete(parsed.seq);
          const rtt = sentAt ? Math.max(1, Date.now() - sentAt) : null;
          setDiagnostics((prev) => ({
            ...prev,
            lastAckAtMs: Date.now(),
            lastRoundTripMs: rtt ?? prev.lastRoundTripMs,
            watchdogState: 'armed',
          }));
        } else if (parsed.type === 'status') {
          setDiagnostics((prev) => ({
            ...prev,
            firmwareLabel: parsed.firmwareVersion,
            watchdogState: parsed.watchdogOk ? 'armed' : 'tripped',
            lastAckAtMs: Date.now(),
          }));
        } else if (parsed.type === 'error') {
          setDiagnostics((prev) => ({
            ...prev,
            protocolErrors: prev.protocolErrors + 1,
          }));
          setLastError(`Protocol error: ${parsed.code}`);
          appendLog('error', `Protocol error (${parsed.code})`, event.line.trim());
        }
      }
    });

    return () => {
      active = false;
      unsubscribe();
      if (motorTestTimerRef.current) {
        clearTimeout(motorTestTimerRef.current);
      }
      transport.dispose();
    };
  }, [appendLog, codec, sendRawFrame, transport]);

  const dispatchDriveVector = useCallback(
    (vector: DriveVector, directionLabel?: DpadDirection) => {
      setIsEmergencyStopped(false);
      setDriveVector(vector);
      if (directionLabel !== undefined) {
        setActiveDirection(directionLabel);
      }

      const currentSettings = settingsRef.current;
      const nextCommand = mixDifferentialDrive(vector, {
        speedPercent: currentSettings.speedPercent,
        profileCapPercent: 100,
        trimOffset: currentSettings.trimOffset,
      });

      setCommand(nextCommand);

      if (transport.getState() === 'connected') {
        const seq = nextSequence(seqRef.current);
        seqRef.current = seq;
        const frame = codec.encode({
          type: 'drive',
          seq,
          command: nextCommand,
        });
        void sendRawFrame(frame, seq);
        if (nextCommand.left !== 0 || nextCommand.right !== 0) {
          appendLog(
            'command',
            `Drive L:${nextCommand.left} R:${nextCommand.right}`,
            `Seq #${seq} · Pending shared protocol`
          );
        }
      }
    },
    [appendLog, codec, sendRawFrame, transport]
  );

  const dispatchSplitAxes = useCallback(
    (throttleY: number, steeringX: number, overrideSettings?: DriveSettings) => {
      throttleRef.current = throttleY;
      steeringRef.current = steeringX;
      setIsEmergencyStopped(false);
      setDriveVector({ x: steeringX, y: throttleY });

      const currentSettings = overrideSettings ?? settingsRef.current;
      const nextCommand = mixSplitAxes(throttleY, steeringX, {
        speedPercent: currentSettings.speedPercent,
        profileCapPercent: 100,
        trimOffset: currentSettings.trimOffset,
      });

      setCommand(nextCommand);

      if (transport.getState() === 'connected') {
        const seq = nextSequence(seqRef.current);
        seqRef.current = seq;
        const frame = codec.encode({
          type: 'drive',
          seq,
          command: nextCommand,
        });
        void sendRawFrame(frame, seq);
        if (nextCommand.left !== 0 || nextCommand.right !== 0) {
          appendLog(
            'command',
            `Drive L:${nextCommand.left} R:${nextCommand.right}`,
            `Seq #${seq} · Pending shared protocol`
          );
        }
      }
    },
    [appendLog, codec, sendRawFrame, transport]
  );

  const setThrottleAxis = useCallback(
    (throttleY: number) => {
      dispatchSplitAxes(throttleY, steeringRef.current);
    },
    [dispatchSplitAxes]
  );

  const setSteeringAxis = useCallback(
    (steeringX: number) => {
      dispatchSplitAxes(throttleRef.current, steeringX);
    },
    [dispatchSplitAxes]
  );

  const setDpadDirection = useCallback(
    (direction: DpadDirection) => {
      const vec = directionToVector(direction);
      throttleRef.current = vec.y;
      steeringRef.current = vec.x;
      dispatchDriveVector(vec, direction);
    },
    [dispatchDriveVector]
  );

  const setJoystickVector = useCallback(
    (vector: DriveVector) => {
      throttleRef.current = vector.y;
      steeringRef.current = vector.x;
      dispatchDriveVector(vector, 'idle');
    },
    [dispatchDriveVector]
  );

  const triggerEmergencyStop = useCallback(async () => {
    if (motorTestTimerRef.current) {
      clearTimeout(motorTestTimerRef.current);
      motorTestTimerRef.current = null;
    }
    throttleRef.current = 0;
    steeringRef.current = 0;
    setActiveMotorTest(null);
    setActiveDirection('idle');
    setDriveVector({ x: 0, y: 0 });
    setCommand({ left: 0, right: 0 });
    setIsEmergencyStopped(true);

    const stopFrame = codec.encode({ type: 'stop' });
    appendLog('safety', 'Emergency STOP triggered', 'L:0 R:0 enforced');
    if (transport.getState() === 'connected') {
      await sendRawFrame(stopFrame);
    }
  }, [appendLog, codec, sendRawFrame, transport]);

  const connectToDevice = useCallback(
    async (deviceId: string) => {
      setLastError(null);
      setSettings((prev) => ({ ...prev, selectedDeviceId: deviceId }));
      try {
        await transport.connect(deviceId);
      } catch (err) {
        const message = err instanceof Error ? err.message : 'Connection failed';
        setLastError(message);
        appendLog('error', 'Failed to connect', message);
      }
    },
    [appendLog, transport]
  );

  const disconnectDevice = useCallback(async () => {
    await triggerEmergencyStop();
    await transport.disconnect('Disconnected by operator');
  }, [transport, triggerEmergencyStop]);

  const sendPing = useCallback(async () => {
    if (transport.getState() !== 'connected') {
      appendLog('error', 'Ping skipped', 'Bluetooth not connected');
      return;
    }
    const seq = nextSequence(seqRef.current);
    seqRef.current = seq;
    const frame = codec.encode({ type: 'ping', seq });
    appendLog('protocol', `Sent heartbeat PING #${seq}`);
    await sendRawFrame(frame, seq);
  }, [appendLog, codec, sendRawFrame, transport]);

  const runMotorGroupTest = useCallback(
    async (group: 'left' | 'right') => {
      if (transport.getState() !== 'connected') {
        appendLog('error', 'Motor group test blocked', 'Connect Bluetooth first');
        return;
      }
      if (motorTestTimerRef.current) {
        clearTimeout(motorTestTimerRef.current);
      }

      const testPwm = 75;
      const testCommand: DifferentialCommand =
        group === 'left' ? { left: testPwm, right: 0 } : { left: 0, right: testPwm };

      setActiveMotorTest(group);
      setCommand(testCommand);
      setIsEmergencyStopped(false);

      const seq = nextSequence(seqRef.current);
      seqRef.current = seq;
      const frame = codec.encode({ type: 'drive', seq, command: testCommand });
      appendLog(
        'safety',
        `Bench test pulse: ${group === 'left' ? 'Left' : 'Right'} group`,
        `Setpoint L:${testCommand.left} R:${testCommand.right} (450 ms)`
      );
      await sendRawFrame(frame, seq);

      motorTestTimerRef.current = setTimeout(() => {
        motorTestTimerRef.current = null;
        setActiveMotorTest(null);
        setCommand({ left: 0, right: 0 });
        const stopFrame = codec.encode({ type: 'stop' });
        void sendRawFrame(stopFrame);
        appendLog('safety', 'Bench test pulse completed (STOP)');
      }, 450);
    },
    [appendLog, codec, sendRawFrame, transport]
  );

  const updateSpeedPercent = useCallback(
    (speedPercent: number) => {
      const clamped = Math.max(10, Math.min(100, Math.round(speedPercent)));
      const nextGear = inferGearFromSpeedPercent(clamped);
      const nextProfile = GEAR_SPECS[nextGear].profile;
      const updatedSettings: DriveSettings = {
        ...settingsRef.current,
        speedPercent: clamped,
        activeGear: nextGear,
        activeProfile: nextProfile,
      };
      settingsRef.current = updatedSettings;
      setSettings(updatedSettings);
      if (throttleRef.current !== 0 || steeringRef.current !== 0) {
        dispatchSplitAxes(throttleRef.current, steeringRef.current, updatedSettings);
      }
    },
    [dispatchSplitAxes]
  );

  const selectGear = useCallback(
    (gear: GearNumber) => {
      const spec = GEAR_SPECS[gear];
      const nextSpeed =
        gear === 1
          ? settingsRef.current.profileCaps.precision
          : gear === 2
            ? settingsRef.current.profileCaps.normal
            : gear === 4
              ? settingsRef.current.profileCaps.sport
              : spec.speedPercent;
      const updatedSettings: DriveSettings = {
        ...settingsRef.current,
        activeGear: gear,
        activeProfile: spec.profile,
        speedPercent: nextSpeed,
      };
      settingsRef.current = updatedSettings;
      setSettings(updatedSettings);
      appendLog('command', `Shifted to Gear ${gear} (${nextSpeed}%)`);
      if (throttleRef.current !== 0 || steeringRef.current !== 0) {
        dispatchSplitAxes(throttleRef.current, steeringRef.current, updatedSettings);
      }
    },
    [appendLog, dispatchSplitAxes]
  );

  const shiftUp = useCallback(() => {
    selectGear(shiftGearUp(settingsRef.current.activeGear));
  }, [selectGear]);

  const shiftDown = useCallback(() => {
    selectGear(shiftGearDown(settingsRef.current.activeGear));
  }, [selectGear]);

  const selectSpeedProfile = useCallback(
    (profile: SpeedProfileId) => {
      const gear = gearForProfile(profile);
      const nextSpeed = settingsRef.current.profileCaps[profile];
      const updatedSettings: DriveSettings = {
        ...settingsRef.current,
        activeProfile: profile,
        activeGear: gear,
        speedPercent: nextSpeed,
      };
      settingsRef.current = updatedSettings;
      setSettings(updatedSettings);
      appendLog('command', `Speed preset ${profile} (${nextSpeed}%)`);
      if (throttleRef.current !== 0 || steeringRef.current !== 0) {
        dispatchSplitAxes(throttleRef.current, steeringRef.current, updatedSettings);
      }
    },
    [appendLog, dispatchSplitAxes]
  );

  const updateProfileCap = useCallback(
    (profile: SpeedProfileId, capPercent: number) => {
      setSettings((prev) => ({
        ...prev,
        profileCaps: {
          ...prev.profileCaps,
          [profile]: Math.max(20, Math.min(100, Math.round(capPercent))),
        },
      }));
    },
    []
  );

  const updateTrimOffset = useCallback((trimOffset: number) => {
    setSettings((prev) => ({
      ...prev,
      trimOffset: Math.max(-30, Math.min(30, Math.round(trimOffset))),
    }));
  }, []);

  const updateDefaultControlMode = useCallback((mode: ControlMode) => {
    setSettings((prev) => ({ ...prev, defaultControlMode: mode }));
    setControlMode(mode);
  }, []);

  const updateLanguage = useCallback((language: AppLanguage) => {
    setSettings((prev) => ({ ...prev, language }));
  }, []);

  const updateAutoReconnect = useCallback((enabled: boolean) => {
    setSettings((prev) => ({ ...prev, autoReconnectOnLaunch: enabled }));
  }, []);

  const resetAllSettings = useCallback(() => {
    const defaults = resetDriveSettings();
    setSettings(defaults);
    setControlMode(defaults.defaultControlMode);
    appendLog('safety', 'Preferences reset to defaults');
  }, [appendLog]);

  const clearLogs = useCallback(() => {
    setLogs([]);
  }, []);

  const simulateLinkDrop = useCallback(async () => {
    if (transport instanceof MockBluetoothTransport) {
      await transport.simulateLinkDrop();
    }
  }, [transport]);

  const simulateProtocolError = useCallback(async () => {
    if (transport instanceof MockBluetoothTransport) {
      transport.queueSimulatedProtocolError();
      await sendPing();
    }
  }, [sendPing, transport]);

  const actions = useMemo(
    () => ({
      setControlMode,
      setThrottleAxis,
      setSteeringAxis,
      setDpadDirection,
      setJoystickVector,
      triggerEmergencyStop,
      connectToDevice,
      disconnectDevice,
      sendPing,
      runMotorGroupTest,
      updateSpeedPercent,
      selectGear,
      shiftUp,
      shiftDown,
      selectSpeedProfile,
      updateProfileCap,
      updateTrimOffset,
      updateDefaultControlMode,
      updateLanguage,
      updateAutoReconnect,
      resetAllSettings,
      clearLogs,
      simulateLinkDrop,
      simulateProtocolError,
      isMockTransport: transport.isMock,
    }),
    [
      clearLogs,
      connectToDevice,
      disconnectDevice,
      resetAllSettings,
      runMotorGroupTest,
      selectGear,
      selectSpeedProfile,
      sendPing,
      setDpadDirection,
      setJoystickVector,
      setSteeringAxis,
      setThrottleAxis,
      shiftDown,
      shiftUp,
      simulateLinkDrop,
      simulateProtocolError,
      transport.isMock,
      triggerEmergencyStop,
      updateAutoReconnect,
      updateDefaultControlMode,
      updateLanguage,
      updateProfileCap,
      updateSpeedPercent,
      updateTrimOffset,
    ]
  );

  return {
    state: {
      connectionState,
      connectedDevice,
      pairedDevices,
      controlMode,
      activeDirection,
      driveVector,
      command,
      settings,
      diagnostics,
      logs,
      isEmergencyStopped,
      activeMotorTest,
      lastError,
    } satisfies RobocarControllerState,
    actions,
  };
}
