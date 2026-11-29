import { Languages, RotateCcw, SlidersHorizontal } from 'lucide-react';
import type { ControlMode, DriveSettings } from '../domain/types';
import type { AppLanguage, Translations } from '../i18n/translations';

interface SettingsScreenProps {
  settings: DriveSettings;
  labels: Translations['settings'];
  controlsLabels: Translations['controls'];
  onLanguageChange: (language: AppLanguage) => void;
  onDefaultControlModeChange: (mode: ControlMode) => void;
  onTrimChange: (trimOffset: number) => void;
  onResetSettings: () => void;
}

export function SettingsScreen({
  settings,
  labels,
  controlsLabels,
  onLanguageChange,
  onDefaultControlModeChange,
  onTrimChange,
  onResetSettings,
}: SettingsScreenProps) {
  return (
    <div className="animate-panel-enter mx-auto max-w-4xl space-y-3 sm:space-y-4 compact-landscape:space-y-2.5">
      <div className="grid grid-cols-1 gap-3 sm:gap-4 compact-landscape:grid-cols-12 compact-landscape:gap-2.5 md:grid-cols-12">
        {/* Card 1: Language & Default Control Style */}
        <section
          aria-label="Language and control mode settings"
          className="rounded-2xl border border-cyan-500/20 bg-[#0C111A] p-4 sm:p-5 compact-landscape:p-3 compact-landscape:col-span-6 md:col-span-6"
        >
          <div className="flex items-center gap-2">
            <SlidersHorizontal
              className="h-4 w-4 text-cyan-400"
              aria-hidden="true"
            />
            <h1 className="font-display text-base sm:text-lg compact-landscape:text-sm font-semibold text-slate-50">
              {labels.title}
            </h1>
          </div>

          <div className="mt-4 compact-landscape:mt-2.5 space-y-4 compact-landscape:space-y-2.5">
            {/* Language Switcher: Tiếng Việt / English */}
            <div>
              <div className="flex items-center gap-2 text-xs font-medium text-slate-300">
                <Languages
                  className="h-3.5 w-3.5 text-cyan-400"
                  aria-hidden="true"
                />
                <span>{labels.languageLabel}</span>
              </div>
              <div className="mt-2 grid grid-cols-2 gap-2.5">
                {(
                  [
                    ['vi', labels.languageVi],
                    ['en', labels.languageEn],
                  ] as const
                ).map(([langCode, langText]) => {
                  const active = settings.language === langCode;
                  return (
                    <button
                      key={langCode}
                      type="button"
                      onClick={() => onLanguageChange(langCode)}
                      aria-pressed={active}
                      className={`min-h-[42px] compact-landscape:min-h-[34px] rounded-xl border-2 px-3 py-1.5 text-xs font-bold will-change-transform transition-[transform,border-color,background-color,color,box-shadow] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-[0.98] ${
                        active
                          ? 'translate-y-[1px] border-cyan-400 bg-cyan-500/20 text-cyan-100 shadow-[0_0_16px_-6px_rgba(0,229,255,0.6)]'
                          : 'border-slate-800 bg-[#070A10] text-slate-400 shadow-[0_3px_0_0_rgba(2,6,23,0.9)] hover:border-slate-700 hover:text-slate-200'
                      }`}
                    >
                      {langText}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Default Control Mode */}
            <div className="border-t border-slate-800/80 pt-3.5 compact-landscape:pt-2.5">
              <span className="block text-xs font-medium text-slate-300">
                {labels.defaultInterface}
              </span>
              <div className="mt-2 grid grid-cols-2 gap-2.5">
                {(['split-pads', 'split-sticks'] as const).map((mode) => {
                  const active = settings.defaultControlMode === mode;
                  return (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => onDefaultControlModeChange(mode)}
                      aria-pressed={active}
                      className={`min-h-[42px] compact-landscape:min-h-[34px] rounded-xl border-2 px-3 py-1.5 text-xs font-bold will-change-transform transition-[transform,border-color,background-color,color] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-[0.98] ${
                        active
                          ? 'translate-y-[1px] border-cyan-400 bg-cyan-500/20 text-cyan-100'
                          : 'border-slate-800 bg-[#070A10] text-slate-400 shadow-[0_3px_0_0_rgba(2,6,23,0.9)] hover:border-slate-700 hover:text-slate-200'
                      }`}
                    >
                      {mode === 'split-pads'
                        ? controlsLabels.splitPads
                        : controlsLabels.splitSticks}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </section>

        {/* Card 2: Steering Trim Calibration & Reset */}
        <section
          aria-label="Steering trim calibration and reset"
          className="flex flex-col justify-between rounded-2xl border border-slate-800/90 bg-[#0C111A] p-4 sm:p-5 compact-landscape:p-3 compact-landscape:col-span-6 md:col-span-6"
        >
          <div>
            <div className="flex items-center justify-between gap-2">
              <label
                htmlFor="trim-offset-slider"
                className="text-xs sm:text-sm font-semibold text-slate-100"
              >
                {labels.trimLabel}
              </label>
              <span className="font-mono text-xs font-semibold text-cyan-300 tabular-nums">
                {settings.trimOffset === 0
                  ? labels.trimBalanced
                  : settings.trimOffset > 0
                    ? `+${settings.trimOffset} (${labels.trimBiasLeft})`
                    : `${settings.trimOffset} (${labels.trimBiasRight})`}
              </span>
            </div>

            <input
              id="trim-offset-slider"
              type="range"
              min={-30}
              max={30}
              step={1}
              value={settings.trimOffset}
              onChange={(e) => onTrimChange(Number(e.target.value))}
              className="robocar-slider mt-3 w-full"
            />

            <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-500">
              <span>{labels.trimLeftEnd}</span>
              <button
                type="button"
                onClick={() => onTrimChange(0)}
                className="font-semibold text-cyan-400 transition-colors duration-150 hover:text-cyan-300"
              >
                {labels.centerTrim}
              </button>
              <span>{labels.trimRightEnd}</span>
            </div>

            <p className="mt-2 text-xs compact-landscape:text-[11px] text-slate-400">
              {labels.trimDesc}
            </p>
          </div>

          <div className="mt-4 compact-landscape:mt-2.5 flex flex-wrap items-center justify-between gap-3 border-t border-slate-800/80 pt-3.5 compact-landscape:pt-2.5">
            <span className="font-mono text-xs font-semibold text-cyan-300">
              {labels.devCredit}
            </span>

            <button
              type="button"
              onClick={onResetSettings}
              className="inline-flex min-h-[40px] compact-landscape:min-h-[34px] items-center gap-2 rounded-xl border-2 border-slate-700 bg-[#151D2B] px-3.5 py-1.5 text-xs font-bold text-slate-200 shadow-[0_3px_0_0_rgba(2,6,23,0.9)] will-change-transform transition-[transform,border-color,background-color] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] active:translate-y-[2px] active:scale-[0.98] hover:border-slate-600 hover:bg-[#1D283B]"
            >
              <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
              <span>{labels.resetPrefs}</span>
            </button>
          </div>
        </section>
      </div>
    </div>
  );
}
