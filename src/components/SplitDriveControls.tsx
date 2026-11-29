import { useCallback, useRef, useState } from 'react';
import type { ControlMode } from '../domain/types';
import type { Translations } from '../i18n/translations';
import {
  getHorizontalStickAxis,
  getVerticalStickAxis,
  isCssRotatedLandscape,
} from '../utils/pointerGeometry';

interface ThrottleDeckProps {
  mode: ControlMode;
  throttleY: number;
  labels: Translations['controls'];
  onThrottleChange: (y: number) => void;
}

interface SteeringDeckProps {
  mode: ControlMode;
  steeringX: number;
  labels: Translations['controls'];
  onSteeringChange: (x: number) => void;
}

const STICK_HALF_TRAVEL = 60;

function ForwardThrusterIcon({ active }: { active: boolean }) {
  return (
    <svg
      viewBox="0 0 48 48"
      className={`h-8 w-8 sm:h-10 sm:w-10 will-change-transform transition-transform duration-320 ease-[cubic-bezier(0.22,1,0.36,1)] ${
        active ? 'scale-110 -translate-y-0.5' : ''
      }`}
      aria-hidden="true"
    >
      <path
        d="M10 34 L24 19 L38 34"
        fill="none"
        stroke={active ? '#67F3FF' : '#22D3EE'}
        strokeOpacity={active ? 1 : 0.6}
        strokeWidth="4.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M12 22 L24 9 L36 22"
        fill="none"
        stroke={active ? '#FFFFFF' : '#00E5FF'}
        strokeWidth="4.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <line
        x1="24"
        y1="32"
        x2="24"
        y2="42"
        stroke={active ? '#67F3FF' : '#0891B2'}
        strokeWidth="3.5"
        strokeLinecap="round"
      />
    </svg>
  );
}

function ReverseThrusterIcon({ active }: { active: boolean }) {
  return (
    <svg
      viewBox="0 0 48 48"
      className={`h-8 w-8 sm:h-10 sm:w-10 will-change-transform transition-transform duration-320 ease-[cubic-bezier(0.22,1,0.36,1)] ${
        active ? 'scale-110 translate-y-0.5' : ''
      }`}
      aria-hidden="true"
    >
      <line
        x1="24"
        y1="6"
        x2="24"
        y2="16"
        stroke={active ? '#FDE68A' : '#B45309'}
        strokeWidth="3.5"
        strokeLinecap="round"
      />
      <path
        d="M10 14 L24 29 L38 14"
        fill="none"
        stroke={active ? '#FDE68A' : '#F59E0B'}
        strokeOpacity={active ? 1 : 0.65}
        strokeWidth="4.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M12 26 L24 39 L36 26"
        fill="none"
        stroke={active ? '#FFFFFF' : '#FBBF24'}
        strokeWidth="4.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

function TurnLeftVectorIcon({ active }: { active: boolean }) {
  return (
    <svg
      viewBox="0 0 48 48"
      className={`h-8 w-8 sm:h-10 sm:w-10 will-change-transform transition-transform duration-320 ease-[cubic-bezier(0.22,1,0.36,1)] ${
        active ? 'scale-110 -translate-x-0.5' : ''
      }`}
      aria-hidden="true"
    >
      <path
        d="M36 37 C36 24, 28 19, 14 19"
        fill="none"
        stroke={active ? '#C7D2FE' : '#6366F1'}
        strokeWidth="4.5"
        strokeLinecap="round"
      />
      <path
        d="M22 10 L11 19 L22 28"
        fill="none"
        stroke={active ? '#FFFFFF' : '#A5B4FC'}
        strokeWidth="4.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M32 13 L25 19 L32 25"
        fill="none"
        stroke={active ? '#A5B4FC' : '#6366F1'}
        strokeOpacity={active ? 1 : 0.55}
        strokeWidth="3.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

function TurnRightVectorIcon({ active }: { active: boolean }) {
  return (
    <svg
      viewBox="0 0 48 48"
      className={`h-8 w-8 sm:h-10 sm:w-10 will-change-transform transition-transform duration-320 ease-[cubic-bezier(0.22,1,0.36,1)] ${
        active ? 'scale-110 translate-x-0.5' : ''
      }`}
      aria-hidden="true"
    >
      <path
        d="M12 37 C12 24, 20 19, 34 19"
        fill="none"
        stroke={active ? '#C7D2FE' : '#6366F1'}
        strokeWidth="4.5"
        strokeLinecap="round"
      />
      <path
        d="M26 10 L37 19 L26 28"
        fill="none"
        stroke={active ? '#FFFFFF' : '#A5B4FC'}
        strokeWidth="4.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M16 13 L23 19 L16 25"
        fill="none"
        stroke={active ? '#A5B4FC' : '#6366F1'}
        strokeOpacity={active ? 1 : 0.55}
        strokeWidth="3.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function ThrottleDeck({
  mode,
  throttleY,
  labels,
  onThrottleChange,
}: ThrottleDeckProps) {
  const trackRef = useRef<HTMLDivElement | null>(null);
  const pointerIdRef = useRef<number | null>(null);
  const [dragging, setDragging] = useState(false);

  const updateStickFromPointer = useCallback(
    (clientX: number, clientY: number) => {
      const el = trackRef.current;
      if (!el) return;
      const rect = el.getBoundingClientRect();
      const axis = getVerticalStickAxis(
        rect,
        clientX,
        clientY,
        STICK_HALF_TRAVEL,
        isCssRotatedLandscape()
      );
      onThrottleChange(Number(axis.toFixed(3)));
    },
    [onThrottleChange]
  );

  const releaseStick = useCallback(() => {
    pointerIdRef.current = null;
    setDragging(false);
    onThrottleChange(0);
  }, [onThrottleChange]);

  const isForward = throttleY > 0.05;
  const isReverse = throttleY < -0.05;
  const knobOffsetPx = -throttleY * STICK_HALF_TRAVEL;

  return (
    <section
      aria-label="Throttle control (Forward and Reverse)"
      className="flex flex-col justify-between rounded-2xl border border-cyan-500/25 bg-[#0C111A] p-3 sm:p-4 compact-landscape:p-2.5"
    >
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="font-display text-sm sm:text-base compact-landscape:text-xs font-bold text-slate-50">
            {labels.throttleTitle}
          </h2>
          <p className="text-[11px] text-slate-400 compact-landscape:hidden">
            {labels.throttleSub}
          </p>
        </div>
        <span
          className={`font-mono text-xs font-bold tabular-nums transition-colors duration-150 ${
            isForward
              ? 'text-cyan-300'
              : isReverse
                ? 'text-amber-300'
                : 'text-slate-500'
          }`}
        >
          {Math.round(throttleY * 100)}%
        </span>
      </div>

      <div className="my-2 sm:my-3 compact-landscape:my-1 flex flex-1 min-h-0 items-center justify-center">
        {mode === 'split-pads' ? (
          <div className="flex h-full min-h-0 w-full max-w-[230px] flex-col gap-2 sm:gap-2.5 compact-landscape:gap-1.5 select-none touch-none">
            <button
              type="button"
              aria-label="Forward"
              aria-pressed={isForward}
              onPointerDown={(e) => {
                e.preventDefault();
                e.currentTarget.setPointerCapture(e.pointerId);
                onThrottleChange(1);
              }}
              onPointerUp={() => onThrottleChange(0)}
              onPointerCancel={() => onThrottleChange(0)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onThrottleChange(1);
                }
              }}
              onKeyUp={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onThrottleChange(0);
                }
              }}
              className={`relative flex flex-1 min-h-[74px] sm:min-h-[96px] compact-landscape:min-h-[54px] w-full flex-col items-center justify-center gap-1 rounded-2xl compact-landscape:rounded-xl border-2 will-change-transform transition-[transform,border-color,background-color,color,box-shadow] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400 ${
                isForward
                  ? 'translate-y-[3px] scale-[0.988] border-cyan-300 bg-gradient-to-b from-cyan-400/35 to-cyan-500/15 text-white shadow-[0_1px_0_0_rgba(14,116,144,0.8),0_0_26px_-2px_rgba(0,229,255,0.75)]'
                  : 'border-cyan-500/35 bg-gradient-to-b from-[#132136] to-[#0C1422] text-cyan-100 shadow-[0_4px_0_0_rgba(14,116,144,0.75)] hover:border-cyan-400/70 hover:from-[#172943]'
              }`}
            >
              <kbd
                aria-hidden="true"
                className={`hidden lg:inline-flex compact-landscape:hidden absolute top-2 right-2.5 h-6 w-6 items-center justify-center rounded-md border font-mono text-[11px] font-extrabold transition-colors duration-150 ${
                  isForward
                    ? 'border-cyan-200 bg-cyan-300 text-slate-950'
                    : 'border-cyan-500/35 bg-[#08101C] text-cyan-300/80'
                }`}
              >
                W
              </kbd>
              <ForwardThrusterIcon active={isForward} />
              <span className="font-display text-xs sm:text-sm font-bold tracking-wider">
                {labels.forward}
              </span>
            </button>

            <button
              type="button"
              aria-label="Reverse"
              aria-pressed={isReverse}
              onPointerDown={(e) => {
                e.preventDefault();
                e.currentTarget.setPointerCapture(e.pointerId);
                onThrottleChange(-1);
              }}
              onPointerUp={() => onThrottleChange(0)}
              onPointerCancel={() => onThrottleChange(0)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onThrottleChange(-1);
                }
              }}
              onKeyUp={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onThrottleChange(0);
                }
              }}
              className={`relative flex flex-1 min-h-[74px] sm:min-h-[96px] compact-landscape:min-h-[54px] w-full flex-col items-center justify-center gap-1 rounded-2xl compact-landscape:rounded-xl border-2 will-change-transform transition-[transform,border-color,background-color,color,box-shadow] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-amber-400 ${
                isReverse
                  ? 'translate-y-[3px] scale-[0.988] border-amber-300 bg-gradient-to-b from-amber-400/35 to-amber-500/15 text-white shadow-[0_1px_0_0_rgba(146,64,14,0.8),0_0_26px_-2px_rgba(251,191,36,0.7)]'
                  : 'border-amber-500/30 bg-gradient-to-b from-[#1A1A26] to-[#10121B] text-amber-100 shadow-[0_4px_0_0_rgba(146,64,14,0.7)] hover:border-amber-400/65 hover:from-[#23202E]'
              }`}
            >
              <kbd
                aria-hidden="true"
                className={`hidden lg:inline-flex compact-landscape:hidden absolute top-2 right-2.5 h-6 w-6 items-center justify-center rounded-md border font-mono text-[11px] font-extrabold transition-colors duration-150 ${
                  isReverse
                    ? 'border-amber-200 bg-amber-300 text-slate-950'
                    : 'border-amber-500/35 bg-[#121019] text-amber-300/80'
                }`}
              >
                S
              </kbd>
              <ReverseThrusterIcon active={isReverse} />
              <span className="font-display text-xs sm:text-sm font-bold tracking-wider">
                {labels.reverse}
              </span>
            </button>
          </div>
        ) : (
          <div className="flex flex-col items-center gap-1.5 select-none">
            <span className="font-display text-[11px] font-bold tracking-wider text-cyan-300">
              {labels.forward}
            </span>
            <div
              ref={trackRef}
              data-testid="throttle-stick"
              role="slider"
              tabIndex={0}
              aria-label="Proportional throttle stick"
              aria-orientation="vertical"
              aria-valuemin={-100}
              aria-valuemax={100}
              aria-valuenow={Math.round(throttleY * 100)}
              onPointerDown={(e) => {
                e.preventDefault();
                pointerIdRef.current = e.pointerId;
                e.currentTarget.setPointerCapture(e.pointerId);
                setDragging(true);
                updateStickFromPointer(e.clientX, e.clientY);
              }}
              onPointerMove={(e) => {
                if (!dragging || pointerIdRef.current !== e.pointerId) return;
                updateStickFromPointer(e.clientX, e.clientY);
              }}
              onPointerUp={(e) => {
                if (pointerIdRef.current === e.pointerId) releaseStick();
              }}
              onPointerCancel={releaseStick}
              onBlur={releaseStick}
              className="relative flex h-[170px] compact-landscape:h-[138px] w-20 compact-landscape:w-16 cursor-grab active:cursor-grabbing items-center justify-center rounded-full border-2 border-cyan-500/35 bg-[#070B12] shadow-inner touch-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400"
            >
              <div className="pointer-events-none absolute left-3 right-3 top-1/2 h-px bg-slate-700" />
              <div
                style={{
                  height: `${STICK_HALF_TRAVEL}px`,
                  bottom: '50%',
                  transformOrigin: 'bottom center',
                  transform: `scaleY(${throttleY > 0 ? Math.min(1, throttleY) : 0})`,
                }}
                className={`pointer-events-none absolute w-2.5 rounded-full bg-cyan-400 shadow-[0_0_14px_rgba(0,229,255,0.85)] will-change-transform transition-transform ${
                  dragging ? 'duration-0' : 'duration-320 ease-[cubic-bezier(0.22,1,0.36,1)]'
                }`}
              />
              <div
                style={{
                  height: `${STICK_HALF_TRAVEL}px`,
                  top: '50%',
                  transformOrigin: 'top center',
                  transform: `scaleY(${throttleY < 0 ? Math.min(1, Math.abs(throttleY)) : 0})`,
                }}
                className={`pointer-events-none absolute w-2.5 rounded-full bg-amber-400 shadow-[0_0_14px_rgba(251,191,36,0.8)] will-change-transform transition-transform ${
                  dragging ? 'duration-0' : 'duration-320 ease-[cubic-bezier(0.22,1,0.36,1)]'
                }`}
              />
              <div
                style={{
                  transform: `translate3d(0, ${knobOffsetPx}px, 0)`,
                }}
                className={`pointer-events-none flex h-12 w-16 items-center justify-center rounded-full border-2 will-change-transform transition-[transform,border-color,background-color,box-shadow] ${
                  dragging
                    ? 'duration-0 border-cyan-300 bg-cyan-500/35 shadow-[0_0_22px_rgba(0,229,255,0.75)]'
                    : 'duration-340 ease-[cubic-bezier(0.22,1,0.36,1)] border-cyan-400/60 bg-[#142033]'
                }`}
              >
                <div
                  className={`h-1.5 w-7 rounded-full ${
                    isReverse ? 'bg-amber-300' : 'bg-cyan-300'
                  }`}
                />
              </div>
            </div>
            <span className="font-display text-[11px] font-bold tracking-wider text-amber-300">
              {labels.reverse}
            </span>
          </div>
        )}
      </div>

      <p className="hidden lg:block text-center text-[11px] text-slate-500">
        {labels.keysThrottle}
      </p>
    </section>
  );
}

export function SteeringDeck({
  mode,
  steeringX,
  labels,
  onSteeringChange,
}: SteeringDeckProps) {
  const trackRef = useRef<HTMLDivElement | null>(null);
  const pointerIdRef = useRef<number | null>(null);
  const [dragging, setDragging] = useState(false);

  const updateStickFromPointer = useCallback(
    (clientX: number, clientY: number) => {
      const el = trackRef.current;
      if (!el) return;
      const rect = el.getBoundingClientRect();
      const axis = getHorizontalStickAxis(
        rect,
        clientX,
        clientY,
        STICK_HALF_TRAVEL,
        isCssRotatedLandscape()
      );
      onSteeringChange(Number(axis.toFixed(3)));
    },
    [onSteeringChange]
  );

  const releaseStick = useCallback(() => {
    pointerIdRef.current = null;
    setDragging(false);
    onSteeringChange(0);
  }, [onSteeringChange]);

  const isLeft = steeringX < -0.05;
  const isRight = steeringX > 0.05;
  const effectiveHalfTravel = trackRef.current
    ? Math.max(24, Math.min(STICK_HALF_TRAVEL, trackRef.current.clientWidth / 2 - 24))
    : STICK_HALF_TRAVEL;
  const knobOffsetPx = steeringX * effectiveHalfTravel;

  return (
    <section
      aria-label="Steering control (Left and Right)"
      className="flex flex-col justify-between rounded-2xl border border-indigo-400/25 bg-[#0C111A] p-3 sm:p-4 compact-landscape:p-2.5"
    >
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="font-display text-sm sm:text-base compact-landscape:text-xs font-bold text-slate-50">
            {labels.steeringTitle}
          </h2>
          <p className="text-[11px] text-slate-400 compact-landscape:hidden">
            {labels.steeringSub}
          </p>
        </div>
        <span
          className={`font-mono text-xs font-bold tabular-nums transition-colors duration-150 ${
            isLeft || isRight ? 'text-indigo-300' : 'text-slate-500'
          }`}
        >
          {steeringX > 0
            ? `+${Math.round(steeringX * 100)}%`
            : `${Math.round(steeringX * 100)}%`}
        </span>
      </div>

      <div className="my-2 sm:my-3 compact-landscape:my-1 flex flex-1 min-h-0 items-center justify-center">
        {mode === 'split-pads' ? (
          <div className="grid h-full min-h-0 w-full max-w-[260px] grid-cols-2 gap-2 compact-landscape:gap-1.5 select-none touch-none">
            <button
              type="button"
              aria-label="Turn Left"
              aria-pressed={isLeft}
              onPointerDown={(e) => {
                e.preventDefault();
                e.currentTarget.setPointerCapture(e.pointerId);
                onSteeringChange(-1);
              }}
              onPointerUp={() => onSteeringChange(0)}
              onPointerCancel={() => onSteeringChange(0)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onSteeringChange(-1);
                }
              }}
              onKeyUp={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onSteeringChange(0);
                }
              }}
              className={`relative flex h-full min-h-[112px] sm:min-h-[144px] compact-landscape:min-h-[84px] w-full flex-col items-center justify-center gap-1.5 rounded-2xl compact-landscape:rounded-xl border-2 will-change-transform transition-[transform,border-color,background-color,color,box-shadow] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400 ${
                isLeft
                  ? 'translate-y-[3px] scale-[0.988] border-indigo-300 bg-gradient-to-b from-indigo-500/40 to-indigo-600/20 text-white shadow-[0_1px_0_0_rgba(55,48,163,0.85),0_0_26px_-2px_rgba(129,140,248,0.75)]'
                  : 'border-indigo-400/35 bg-gradient-to-b from-[#151D33] to-[#0D1322] text-indigo-100 shadow-[0_4px_0_0_rgba(55,48,163,0.75)] hover:border-indigo-400/70 hover:from-[#1B2542]'
              }`}
            >
              <kbd
                aria-hidden="true"
                className={`hidden lg:inline-flex compact-landscape:hidden absolute top-2 left-2.5 h-6 w-6 items-center justify-center rounded-md border font-mono text-[11px] font-extrabold transition-colors duration-150 ${
                  isLeft
                    ? 'border-indigo-200 bg-indigo-300 text-slate-950'
                    : 'border-indigo-400/35 bg-[#090F1E] text-indigo-300/80'
                }`}
              >
                A
              </kbd>
              <TurnLeftVectorIcon active={isLeft} />
              <span className="font-display text-xs sm:text-sm font-bold tracking-wider">
                {labels.left}
              </span>
            </button>

            <button
              type="button"
              aria-label="Turn Right"
              aria-pressed={isRight}
              onPointerDown={(e) => {
                e.preventDefault();
                e.currentTarget.setPointerCapture(e.pointerId);
                onSteeringChange(1);
              }}
              onPointerUp={() => onSteeringChange(0)}
              onPointerCancel={() => onSteeringChange(0)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onSteeringChange(1);
                }
              }}
              onKeyUp={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  onSteeringChange(0);
                }
              }}
              className={`relative flex h-full min-h-[112px] sm:min-h-[144px] compact-landscape:min-h-[84px] w-full flex-col items-center justify-center gap-1.5 rounded-2xl compact-landscape:rounded-xl border-2 will-change-transform transition-[transform,border-color,background-color,color,box-shadow] duration-260 ease-[cubic-bezier(0.22,1,0.36,1)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400 ${
                isRight
                  ? 'translate-y-[3px] scale-[0.988] border-indigo-300 bg-gradient-to-b from-indigo-500/40 to-indigo-600/20 text-white shadow-[0_1px_0_0_rgba(55,48,163,0.85),0_0_26px_-2px_rgba(129,140,248,0.75)]'
                  : 'border-indigo-400/35 bg-gradient-to-b from-[#151D33] to-[#0D1322] text-indigo-100 shadow-[0_4px_0_0_rgba(55,48,163,0.75)] hover:border-indigo-400/70 hover:from-[#1B2542]'
              }`}
            >
              <kbd
                aria-hidden="true"
                className={`hidden lg:inline-flex compact-landscape:hidden absolute top-2 right-2.5 h-6 w-6 items-center justify-center rounded-md border font-mono text-[11px] font-extrabold transition-colors duration-150 ${
                  isRight
                    ? 'border-indigo-200 bg-indigo-300 text-slate-950'
                    : 'border-indigo-400/35 bg-[#090F1E] text-indigo-300/80'
                }`}
              >
                D
              </kbd>
              <TurnRightVectorIcon active={isRight} />
              <span className="font-display text-xs sm:text-sm font-bold tracking-wider">
                {labels.right}
              </span>
            </button>
          </div>
        ) : (
          <div className="flex w-full flex-col items-center gap-2 select-none">
            <div
              ref={trackRef}
              data-testid="steering-stick"
              role="slider"
              tabIndex={0}
              aria-label="Proportional steering stick"
              aria-orientation="horizontal"
              aria-valuemin={-100}
              aria-valuemax={100}
              aria-valuenow={Math.round(steeringX * 100)}
              onPointerDown={(e) => {
                e.preventDefault();
                pointerIdRef.current = e.pointerId;
                e.currentTarget.setPointerCapture(e.pointerId);
                setDragging(true);
                updateStickFromPointer(e.clientX, e.clientY);
              }}
              onPointerMove={(e) => {
                if (!dragging || pointerIdRef.current !== e.pointerId) return;
                updateStickFromPointer(e.clientX, e.clientY);
              }}
              onPointerUp={(e) => {
                if (pointerIdRef.current === e.pointerId) releaseStick();
              }}
              onPointerCancel={releaseStick}
              onBlur={releaseStick}
              className="relative flex h-20 compact-landscape:h-14 w-full max-w-[166px] sm:max-w-[186px] cursor-grab active:cursor-grabbing items-center justify-center rounded-full border-2 border-indigo-400/35 bg-[#070B12] shadow-inner touch-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400"
            >
              <div className="pointer-events-none absolute top-3 bottom-3 left-1/2 w-px bg-slate-700" />
              <div
                style={{
                  width: `${effectiveHalfTravel}px`,
                  left: '50%',
                  transformOrigin: 'left center',
                  transform: `scaleX(${steeringX > 0 ? Math.min(1, steeringX) : 0})`,
                }}
                className={`pointer-events-none absolute h-2.5 rounded-full bg-indigo-400 shadow-[0_0_14px_rgba(129,140,248,0.85)] will-change-transform transition-transform ${
                  dragging ? 'duration-0' : 'duration-320 ease-[cubic-bezier(0.22,1,0.36,1)]'
                }`}
              />
              <div
                style={{
                  width: `${effectiveHalfTravel}px`,
                  right: '50%',
                  transformOrigin: 'right center',
                  transform: `scaleX(${steeringX < 0 ? Math.min(1, Math.abs(steeringX)) : 0})`,
                }}
                className={`pointer-events-none absolute h-2.5 rounded-full bg-indigo-400 shadow-[0_0_14px_rgba(129,140,248,0.85)] will-change-transform transition-transform ${
                  dragging ? 'duration-0' : 'duration-320 ease-[cubic-bezier(0.22,1,0.36,1)]'
                }`}
              />
              <div
                style={{
                  transform: `translate3d(${knobOffsetPx}px, 0, 0)`,
                }}
                className={`pointer-events-none flex h-16 w-12 compact-landscape:h-11 compact-landscape:w-10 items-center justify-center rounded-full border-2 will-change-transform transition-[transform,border-color,background-color,box-shadow] ${
                  dragging
                    ? 'duration-0 border-indigo-300 bg-indigo-500/35 shadow-[0_0_22px_rgba(129,140,248,0.75)]'
                    : 'duration-340 ease-[cubic-bezier(0.22,1,0.36,1)] border-indigo-400/60 bg-[#151E33]'
                }`}
              >
                <div className="h-7 compact-landscape:h-5 w-1.5 rounded-full bg-indigo-300" />
              </div>
            </div>
            <div className="flex w-full max-w-[166px] sm:max-w-[186px] justify-between px-1 font-display text-[11px] font-bold tracking-wider text-indigo-300">
              <span>{labels.left}</span>
              <span>{labels.right}</span>
            </div>
          </div>
        )}
      </div>

      <p className="hidden lg:block text-center text-[11px] text-slate-500">
        {labels.keysSteering}
      </p>
    </section>
  );
}
