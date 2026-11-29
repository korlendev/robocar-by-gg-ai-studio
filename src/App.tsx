import { useEffect, useRef, useState } from 'react';
import { BluetoothDeviceModal } from './components/BluetoothDeviceModal';
import { BottomNav } from './components/BottomNav';
import { DriveDashboard } from './components/DriveDashboard';
import { SettingsScreen } from './components/SettingsScreen';
import { TopBar } from './components/TopBar';
import type { AppTab } from './domain/types';
import { TRANSLATIONS } from './i18n/translations';
import { useRobocarController } from './state/useRobocarController';
import {
  resolveDriveShortcut,
  shortcutsToSteering,
  shortcutsToThrottle,
  type DriveShortcutKey,
} from './utils/keyboardShortcuts';

export default function App() {
  const { state, actions } = useRobocarController();
  const [activeTab, setActiveTab] = useState<AppTab>('control');
  const [btModalOpen, setBtModalOpen] = useState(false);
  const pressedShortcutsRef = useRef<Set<DriveShortcutKey>>(new Set());
  const actionsRef = useRef(actions);
  actionsRef.current = actions;

  const t = TRANSLATIONS[state.settings.language];

  // Independent simultaneous PC keyboard drive: W/S (or Up/Down) + A/D (or Left/Right) + Q/E gear + Space E-STOP
  useEffect(() => {
    const pressed = pressedShortcutsRef.current;

    const handleKeyDown = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null;
      if (
        target &&
        (target.tagName === 'INPUT' ||
          target.tagName === 'TEXTAREA' ||
          target.tagName === 'SELECT')
      ) {
        return;
      }

      const shortcut = resolveDriveShortcut(event.code, event.key);
      if (!shortcut) return;

      if (shortcut === 'emergency-stop') {
        event.preventDefault();
        pressed.clear();
        void actionsRef.current.triggerEmergencyStop();
        return;
      }

      if (activeTab !== 'control') return;

      if (['forward', 'reverse', 'left', 'right'].includes(shortcut)) {
        event.preventDefault();
      }

      if (shortcut === 'shift-up') {
        if (!event.repeat) actionsRef.current.shiftUp();
        return;
      }
      if (shortcut === 'shift-down') {
        if (!event.repeat) actionsRef.current.shiftDown();
        return;
      }

      if (!pressed.has(shortcut)) {
        pressed.add(shortcut);
        if (shortcut === 'forward' || shortcut === 'reverse') {
          actionsRef.current.setThrottleAxis(shortcutsToThrottle(pressed));
        } else {
          actionsRef.current.setSteeringAxis(shortcutsToSteering(pressed));
        }
      }
    };

    const handleKeyUp = (event: KeyboardEvent) => {
      const shortcut = resolveDriveShortcut(event.code, event.key);
      if (!shortcut || !pressed.has(shortcut)) return;
      pressed.delete(shortcut);
      if (activeTab !== 'control') return;

      if (shortcut === 'forward' || shortcut === 'reverse') {
        actionsRef.current.setThrottleAxis(shortcutsToThrottle(pressed));
      } else if (shortcut === 'left' || shortcut === 'right') {
        actionsRef.current.setSteeringAxis(shortcutsToSteering(pressed));
      }
    };

    const handleBlur = () => {
      if (pressed.size > 0) {
        pressed.clear();
        void actionsRef.current.triggerEmergencyStop();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    window.addEventListener('keyup', handleKeyUp);
    window.addEventListener('blur', handleBlur);
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
      window.removeEventListener('keyup', handleKeyUp);
      window.removeEventListener('blur', handleBlur);
    };
  }, [activeTab]);

  // Attempt native Screen Orientation landscape lock on first mobile touch/pointer interaction
  useEffect(() => {
    const tryLockLandscape = () => {
      if (typeof window === 'undefined') return;
      if (!window.matchMedia('(max-width: 920px) and (pointer: coarse)').matches) {
        return;
      }
      const orientation = screen.orientation as
        | (ScreenOrientation & { lock?: (mode: string) => Promise<void> })
        | undefined;
      if (orientation && typeof orientation.lock === 'function') {
        void orientation.lock('landscape').catch(() => {});
      }
    };

    tryLockLandscape();
    window.addEventListener('pointerdown', tryLockLandscape, { once: true });
    return () => {
      window.removeEventListener('pointerdown', tryLockLandscape);
    };
  }, []);

  return (
    <div className="robocar-landscape-shell min-h-screen compact-landscape:h-dvh compact-landscape:min-h-0 compact-landscape:overflow-hidden compact-landscape:flex compact-landscape:flex-col bg-[#06080D] text-slate-100 pb-20 compact-landscape:pb-0 md:pb-6">
      <TopBar
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        connectionState={state.connectionState}
        connectedDevice={state.connectedDevice}
        controlMode={state.controlMode}
        onSelectControlMode={actions.setControlMode}
        labels={t}
        onOpenBluetoothSheet={() => setBtModalOpen(true)}
      />

      <main className="mx-auto w-full max-w-none md:max-w-7xl compact-landscape:max-w-none compact-landscape:flex-1 compact-landscape:min-h-0 compact-landscape:flex compact-landscape:flex-col compact-landscape:overflow-y-auto px-2.5 py-2.5 sm:px-5 sm:py-4 compact-landscape:px-2 compact-landscape:py-1">
        {activeTab === 'control' && (
          <DriveDashboard
            connectionState={state.connectionState}
            connectedDevice={state.connectedDevice}
            controlMode={state.controlMode}
            driveVector={state.driveVector}
            command={state.command}
            settings={state.settings}
            isEmergencyStopped={state.isEmergencyStopped}
            labels={t}
            onSelectControlMode={actions.setControlMode}
            onThrottleChange={actions.setThrottleAxis}
            onSteeringChange={actions.setSteeringAxis}
            onSelectGear={actions.selectGear}
            onShiftUp={actions.shiftUp}
            onShiftDown={actions.shiftDown}
            onEmergencyStop={() => void actions.triggerEmergencyStop()}
            onOpenBluetoothSheet={() => setBtModalOpen(true)}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsScreen
            settings={state.settings}
            labels={t.settings}
            controlsLabels={t.controls}
            onLanguageChange={actions.updateLanguage}
            onDefaultControlModeChange={actions.updateDefaultControlMode}
            onTrimChange={actions.updateTrimOffset}
            onResetSettings={actions.resetAllSettings}
          />
        )}
      </main>

      <BottomNav
        activeTab={activeTab}
        labels={t.nav}
        onSelectTab={setActiveTab}
      />

      <BluetoothDeviceModal
        open={btModalOpen}
        connectionState={state.connectionState}
        connectedDevice={state.connectedDevice}
        pairedDevices={state.pairedDevices}
        selectedDeviceId={state.settings.selectedDeviceId}
        isMockTransport={actions.isMockTransport}
        labels={t.bt}
        onClose={() => setBtModalOpen(false)}
        onConnect={(deviceId) => {
          void actions.connectToDevice(deviceId).then(() => {
            setBtModalOpen(false);
          });
        }}
        onDisconnect={() => void actions.disconnectDevice()}
      />
    </div>
  );
}
