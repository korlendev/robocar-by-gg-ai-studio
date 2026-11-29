import { Gamepad2, SlidersHorizontal } from 'lucide-react';
import type { AppTab } from '../domain/types';
import type { Translations } from '../i18n/translations';

interface BottomNavProps {
  activeTab: AppTab;
  labels: Translations['nav'];
  onSelectTab: (tab: AppTab) => void;
}

export function BottomNav({ activeTab, labels, onSelectTab }: BottomNavProps) {
  const tabs: {
    id: AppTab;
    label: string;
    Icon: typeof Gamepad2;
  }[] = [
    { id: 'control', label: labels.control, Icon: Gamepad2 },
    { id: 'settings', label: labels.settings, Icon: SlidersHorizontal },
  ];

  return (
    <nav
      aria-label="Mobile navigation"
      className="fixed bottom-0 left-0 right-0 z-30 border-t border-cyan-500/15 bg-[#06080D]/95 backdrop-blur-md compact-landscape:hidden md:hidden"
    >
      <div className="grid h-16 grid-cols-2 items-center px-2">
        {tabs.map(({ id, label, Icon }) => {
          const isActive = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => onSelectTab(id)}
              aria-current={isActive ? 'page' : undefined}
              className={`flex min-h-[44px] flex-col items-center justify-center gap-1 rounded-xl transition-colors whitespace-nowrap shrink-0 ${
                isActive
                  ? 'text-cyan-300'
                  : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              <Icon className="h-5 w-5" aria-hidden="true" />
              <span className="text-[11px] font-medium tracking-tight">
                {label}
              </span>
            </button>
          );
        })}
      </div>
    </nav>
  );
}
