import { useCallback, useRef, useState } from 'react';
import {
  GEAR_ORDER_DESC,
  GEAR_SPECS,
  type GearNumber,
} from '../domain/gearbox';
import {
  getVerticalTrackProgress,
  isCssRotatedLandscape,
} from '../utils/pointerGeometry';

interface GearShifterProps {
  activeGear: GearNumber;
  gearSpeeds: Record<GearNumber, number>;
  titleLabel: string;
  shiftUpLabel: string;
  shiftDownLabel: string;
  gearPrefix: string;
  onSelectGear: (gear: GearNumber) => void;
  onShiftUp: () => void;
  onShiftDown: () => void;
}

function gearToProgress(gear: GearNumber): number {
  // Proportional 0% (bottom=1.0) -> 25% (Gear 1=0.75) -> 50% (Gear 2=0.50) -> 75% (Gear 3=0.25) -> 100% (Gear 4=0.0)
  return (4 - gear) / 4;
}

function progressToGear(progress: number): GearNumber {
  const clamped = Math.min(1, Math.max(0, progress));
  const percent = (1 - clamped) * 100;
  if (percent <= 37.5) return 1;
  if (percent <= 62.5) return 2;
  if (percent <= 87.5) return 3;
  return 4;
}

export function GearShifter({
  activeGear,
  gearSpeeds,
  titleLabel,
  gearPrefix,
  onSelectGear,
  onShiftUp,
  onShiftDown,
}: GearShifterProps) {
  const railRef = useRef<HTMLDivElement | null>(null);
  const pointerIdRef = useRef<number | null>(null);
  const [draggingProgress, setDraggingProgress] = useState<number | null>(null);

  const updateFromPointer = useCallback(
    (clientX: number, clientY: number) => {
      const el = railRef.current;
      if (!el) return;
      const rect = el.getBoundingClientRect();
      const progress = getVerticalTrackProgress(
        rect,
        clientX,
        clientY,
        isCssRotatedLandscape()
      );
      setDraggingProgress(progress);
      const nextGear = progressToGear(progress);
      if (nextGear !== activeGear) {
        onSelectGear(nextGear);
      }
    },
    [activeGear, onSelectGear]
  );

  const releaseLever = useCallback(() => {
    pointerIdRef.current = null;
    setDraggingProgress(null);
  }, []);

  const leverProgress = draggingProgress ?? gearToProgress(activeGear);
  const fillRatio = Math.min(1, Math.max(0, 1 - leverProgress));
  const isSportGear = activeGear === 4;

  return (
    <section
      aria-label={titleLabel}
      data-testid="car-gear-shifter"
      className="flex h-full min-h-0 flex-col justify-between rounded-2xl border border-indigo-400/25 bg-[#0C111A] p-2.5 sm:p-3 compact-landscape:p-1.5"
    >
      {/* Compact Header */}
      <div className="flex shrink-0 flex-col items-center gap-0.5 text-center">
        <span className="font-display text-xs sm:text-sm compact-landscape:text-[11px] font-bold tracking-wide text-slate-100">
          {titleLabel}
        </span>
        <span
          data-testid="active-gear-readout"
          className="font-mono text-[11px] compact-landscape:text-[10px] font-bold text-cyan-300 tabular-nums"
        >
          {gearSpeeds[activeGear]}%
        </span>
      </div>

      {/* Calibrated 0..100% Vertical Drag Lever (25/50/75/100) + Enclosed Square Gear Boxes (4, 3, 2, 1) */}
      <div className="my-1.5 compact-landscape:my-1 flex flex-1 min-h-0 items-stretch justify-center gap-2 compact-landscape:gap-1 select-none">
        {/* Draggable Car Gear Lever Rail */}
        <div
          ref={railRef}
          data-testid="gear-lever-rail"
          role="slider"
          tabIndex={0}
          aria-label={titleLabel}
          aria-orientation="vertical"
          aria-valuemin={1}
          aria-valuemax={4}
          aria-valuenow={activeGear}
          onPointerDown={(e) => {
            e.preventDefault();
            pointerIdRef.current = e.pointerId;
            e.currentTarget.setPointerCapture(e.pointerId);
            updateFromPointer(e.clientX, e.clientY);
          }}
          onPointerMove={(e) => {
            if (pointerIdRef.current !== e.pointerId) return;
            updateFromPointer(e.clientX, e.clientY);
          }}
          onPointerUp={(e) => {
            if (pointerIdRef.current === e.pointerId) releaseLever();
          }}
          onPointerCancel={releaseLever}
          onKeyDown={(e) => {
            if (e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') {
              e.preventDefault();
              onShiftUp();
            } else if (e.key === 'ArrowDown' || e.key === 's' || e.key === 'S') {
              e.preventDefault();
              onShiftDown();
            }
          }}
          className="relative flex w-11 sm:w-12 compact-landscape:w-9 shrink-0 cursor-grab active:cursor-grabbing flex-col items-center justify-center rounded-xl border-2 border-slate-800 bg-[#05080F] py-4 compact-landscape:py-3 shadow-inner touch-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400"
        >
          {/* Central Mechanical Shift Track (0% bottom -> 100% top) */}
          <div className="relative h-full w-2.5 rounded-full border border-slate-800 bg-[#0A101C]">
            {/* 0% Base Notch */}
            <div
              style={{ top: '100%' }}
              className="pointer-events-none absolute left-1/2 h-0.5 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full bg-slate-800"
            />
            {/* Gated Quarter Notches (100%, 75%, 50%, 25%) */}
            {GEAR_ORDER_DESC.map((g) => (
              <div
                key={g}
                style={{ top: `${gearToProgress(g) * 100}%` }}
                className={`pointer-events-none absolute left-1/2 h-0.5 w-6 -translate-x-1/2 -translate-y-1/2 rounded-full transition-colors duration-260 ${
                  activeGear === g
                    ? g === 4
                      ? 'bg-amber-400'
                      : 'bg-cyan-400'
                    : 'bg-slate-700'
                }`}
              />
            ))}

            {/* Active Power Trace from 0% Base up to Knob (exact 25/50/75/100% fill) */}
            <div
              style={{
                transformOrigin: 'bottom center',
                transform: `scaleY(${fillRatio})`,
              }}
              className={`pointer-events-none absolute inset-0 rounded-full will-change-transform transition-[transform,background-color] ${
                draggingProgress !== null
                  ? 'duration-0'
                  : 'duration-360 ease-[cubic-bezier(0.22,1,0.36,1)]'
              } ${
                isSportGear
                  ? 'bg-amber-400/75 shadow-[0_0_10px_rgba(251,191,36,0.75)]'
                  : 'bg-cyan-400/75 shadow-[0_0_10px_rgba(0,229,255,0.75)]'
              }`}
            />

            {/* Tactile 3D Shifter Knob (GPU translate3d along 100% track height) */}
            <div
              style={{
                transform: `translate3d(0, ${leverProgress * 100}%, 0)`,
              }}
              className={`pointer-events-none absolute inset-0 will-change-transform transition-transform ${
                draggingProgress !== null
                  ? 'duration-0'
                  : 'duration-360 ease-[cubic-bezier(0.22,1,0.36,1)]'
              }`}
            >
              <div
                className={`absolute top-0 left-1/2 flex h-7 w-9 sm:h-8 sm:w-10 compact-landscape:h-6 compact-landscape:w-8 -translate-x-1/2 -translate-y-1/2 flex-col items-center justify-center gap-0.5 rounded-xl border-2 shadow-lg transition-[transform,border-color,background-color] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] ${
                  draggingProgress !== null ? 'scale-105' : 'scale-100'
                } ${
                  isSportGear
                    ? 'border-amber-300 bg-gradient-to-b from-amber-400 to-amber-600 text-slate-950 shadow-[0_0_16px_rgba(251,191,36,0.8)]'
                    : 'border-cyan-300 bg-gradient-to-b from-cyan-400 to-cyan-600 text-slate-950 shadow-[0_0_16px_rgba(0,229,255,0.8)]'
                }`}
              >
                <span className="font-mono text-xs font-black leading-none">
                  {activeGear}
                </span>
                <span className="h-0.5 w-4 rounded-full bg-slate-950/60" />
              </div>
            </div>
          </div>
        </div>

        {/* Bare Numbers inside Enclosed Square Boxes aligned at exact 100/75/50/25% positions */}
        <div className="relative flex w-8 sm:w-9 compact-landscape:w-6 flex-col py-4 compact-landscape:py-3">
          <div className="relative h-full w-full">
            {GEAR_ORDER_DESC.map((gearNum) => {
              const isSelected = activeGear === gearNum;
              const speedPct = gearSpeeds[gearNum] ?? GEAR_SPECS[gearNum].speedPercent;
              return (
                <button
                  key={gearNum}
                  type="button"
                  onClick={() => onSelectGear(gearNum)}
                  aria-pressed={isSelected}
                  aria-label={`${gearPrefix} ${gearNum} (${speedPct}%)`}
                  title={`${speedPct}%`}
                  style={{ top: `${gearToProgress(gearNum) * 100}%` }}
                  className={`absolute left-0 flex h-8 w-8 sm:h-9 sm:w-9 compact-landscape:h-6 compact-landscape:w-6 -translate-y-1/2 items-center justify-center rounded-lg border-2 font-mono text-sm compact-landscape:text-[11px] font-black will-change-transform transition-[transform,background-color,border-color,color] duration-320 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400 ${
                    isSelected
                      ? gearNum === 4
                        ? 'scale-105 border-amber-300 bg-amber-400 text-slate-950 shadow-[0_0_14px_rgba(251,191,36,0.75)]'
                        : 'scale-105 border-cyan-300 bg-cyan-400 text-slate-950 shadow-[0_0_14px_rgba(0,229,255,0.75)]'
                      : 'border-slate-700/90 bg-[#060911] text-slate-400 hover:border-cyan-400/55 hover:text-slate-100'
                  }`}
                >
                  {gearNum}
                </button>
              );
            })}
            <span
              aria-hidden="true"
              style={{ top: '100%' }}
              className="pointer-events-none absolute left-1/2 -translate-x-1/2 -translate-y-1/2 font-mono text-[9px] font-semibold text-slate-600"
            >
              0%
            </span>
          </div>
        </div>
      </div>
    </section>
  );
}
