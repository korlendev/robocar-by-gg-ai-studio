import type { CSSProperties } from 'react';
import type { DifferentialCommand } from '../domain/types';
import type { Translations } from '../i18n/translations';

interface ChassisVectorPreviewProps {
  command: DifferentialCommand;
  isEmergencyStopped: boolean;
  labels: Translations['controls'];
  compact?: boolean;
}

function wheelColor(value: number, isStopped: boolean): string {
  if (isStopped) return '#FF244C';
  if (value > 0) return '#00E5FF';
  if (value < 0) return '#FFB020';
  return '#334155';
}

export function ChassisVectorPreview({
  command,
  isEmergencyStopped,
  labels,
  compact = false,
}: ChassisVectorPreviewProps) {
  const avgDrive = (command.left + command.right) / 2;
  const diffSteer = command.left - command.right; // >0 turning right, <0 turning left
  const maxMag = Math.max(Math.abs(command.left), Math.abs(command.right));

  const isMovingForward = avgDrive > 8;
  const isMovingReverse = avgDrive < -8;
  const isTurningLeft = diffSteer < -15;
  const isTurningRight = diffSteer > 15;

  // Compute road animation speed (faster PWM -> shorter scroll duration)
  const durationSec = maxMag > 0 ? Math.max(0.22, 1.0 - (maxMag / 255) * 0.72) : 0.65;
  const roadStyle = {
    '--road-duration': `${durationSec.toFixed(2)}s`,
  } as CSSProperties;

  // Car body tilt & subtle lane shift
  const tiltDeg = isTurningLeft ? -11 : isTurningRight ? 11 : 0;
  const shiftX = isTurningLeft ? -10 : isTurningRight ? 10 : 0;
  const shiftY = isMovingForward ? -4 : isMovingReverse ? 4 : 0;

  let motionLabel = labels.roadStandby;
  let motionColor = 'text-slate-400';
  if (isEmergencyStopped) {
    motionLabel = labels.roadStopped;
    motionColor = 'text-rose-400';
  } else if (isMovingForward && isTurningLeft) {
    motionLabel = `${labels.roadForward} · ${labels.roadTurnLeft}`;
    motionColor = 'text-cyan-300';
  } else if (isMovingForward && isTurningRight) {
    motionLabel = `${labels.roadForward} · ${labels.roadTurnRight}`;
    motionColor = 'text-cyan-300';
  } else if (isMovingForward) {
    motionLabel = labels.roadForward;
    motionColor = 'text-cyan-300';
  } else if (isMovingReverse) {
    motionLabel = labels.roadReverse;
    motionColor = 'text-amber-300';
  } else if (isTurningLeft) {
    motionLabel = labels.roadTurnLeft;
    motionColor = 'text-indigo-300';
  } else if (isTurningRight) {
    motionLabel = labels.roadTurnRight;
    motionColor = 'text-indigo-300';
  }

  const leftWheel = wheelColor(command.left, isEmergencyStopped);
  const rightWheel = wheelColor(command.right, isEmergencyStopped);

  return (
    <div
      className={`relative flex flex-col overflow-hidden rounded-xl border bg-[#05070C] transition-colors duration-200 compact-landscape:flex-1 compact-landscape:min-h-0 ${
        isEmergencyStopped ? 'border-rose-500/45' : 'border-cyan-500/20'
      }`}
    >
      {/* Simulated Neon Road Surface */}
      <div
        className={`relative mx-auto flex w-full items-center justify-center overflow-hidden ${
          compact
            ? 'h-24'
            : 'h-36 sm:h-44 compact-landscape:h-auto compact-landscape:flex-1 compact-landscape:min-h-[62px]'
        }`}
      >
        {/* Perspective asphalt road bed */}
        <div
          className="pointer-events-none absolute inset-y-0 left-1/2 w-[210px] sm:w-[240px] compact-landscape:w-[168px] -translate-x-1/2 border-x-2 border-cyan-500/35 bg-gradient-to-b from-[#090E18] via-[#0B1220] to-[#080D16]"
          aria-hidden="true"
        >
          {/* Left & Right glowing road edge lines */}
          <div className="absolute inset-y-0 left-2.5 w-px bg-cyan-400/25" />
          <div className="absolute inset-y-0 right-2.5 w-px bg-cyan-400/25" />

          {/* Scrolling dashed center lane markings */}
          <div
            style={roadStyle}
            className={`absolute left-1/2 -top-8 -bottom-8 w-2 -translate-x-1/2 ${
              isMovingForward
                ? 'animate-road-forward'
                : isMovingReverse
                  ? 'animate-road-reverse'
                  : ''
            }`}
          >
            <div
              className="h-full w-full"
              style={{
                backgroundImage:
                  'repeating-linear-gradient(to bottom, rgba(0,229,255,0.7) 0px, rgba(0,229,255,0.7) 16px, transparent 16px, transparent 32px)',
              }}
            />
          </div>
        </div>

        {/* Robot Car Top-Down Neon SVG */}
        <svg
          viewBox="0 0 140 130"
          className={`relative z-10 will-change-transform transition-transform duration-480 ease-[cubic-bezier(0.22,1,0.36,1)] ${
            compact
              ? 'h-20 w-24'
              : 'h-32 w-36 sm:h-40 sm:w-44 compact-landscape:h-[86%] compact-landscape:max-h-[104px] compact-landscape:w-auto'
          }`}
          style={{
            transform: `translate3d(${shiftX}px, ${shiftY}px, 0) rotate(${tiltDeg}deg)`,
          }}
          role="img"
          aria-label={`Road simulation: Left ${command.left}, Right ${command.right}`}
        >
          <defs>
            <linearGradient id="headlightCone" x1="0" y1="1" x2="0" y2="0">
              <stop offset="0%" stopColor="#00E5FF" stopOpacity="0.45" />
              <stop offset="100%" stopColor="#00E5FF" stopOpacity="0" />
            </linearGradient>
            <linearGradient id="chassisBody" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#162236" />
              <stop offset="100%" stopColor="#0A101B" />
            </linearGradient>
          </defs>

          {/* Headlight beams when driving forward (smooth opacity fade) */}
          <g
            style={{ opacity: isMovingForward && !isEmergencyStopped ? 1 : 0 }}
            className="transition-opacity duration-320"
          >
            <polygon points="44,32 32,2 62,2 56,32" fill="url(#headlightCone)" />
            <polygon points="84,32 78,2 108,2 96,32" fill="url(#headlightCone)" />
          </g>

          {/* 4 Wheels (Left Group & Right Group) */}
          <rect
            x="24"
            y="34"
            width="13"
            height="24"
            rx="4"
            fill="#070B12"
            stroke={leftWheel}
            strokeWidth="2.5"
            className="transition-colors duration-320"
          />
          <rect
            x="24"
            y="72"
            width="13"
            height="24"
            rx="4"
            fill="#070B12"
            stroke={leftWheel}
            strokeWidth="2.5"
            className="transition-colors duration-320"
          />
          <rect
            x="103"
            y="34"
            width="13"
            height="24"
            rx="4"
            fill="#070B12"
            stroke={rightWheel}
            strokeWidth="2.5"
            className="transition-colors duration-320"
          />
          <rect
            x="103"
            y="72"
            width="13"
            height="24"
            rx="4"
            fill="#070B12"
            stroke={rightWheel}
            strokeWidth="2.5"
            className="transition-colors duration-320"
          />

          {/* Main Robotic Chassis Shell */}
          <rect
            x="40"
            y="26"
            width="60"
            height="78"
            rx="14"
            fill="url(#chassisBody)"
            stroke={isEmergencyStopped ? '#FF244C' : '#38BDF8'}
            strokeWidth="2"
          />

          {/* Front hood & visor */}
          <path
            d="M47 42 C52 34, 88 34, 93 42 L89 56 L51 56 Z"
            fill="#0B1322"
            stroke="#00E5FF"
            strokeOpacity="0.45"
            strokeWidth="1.2"
          />

          {/* Headlights */}
          <rect
            x="45"
            y="26"
            width="12"
            height="4"
            rx="2"
            fill={isMovingForward ? '#67F3FF' : '#1E293B'}
          />
          <rect
            x="83"
            y="26"
            width="12"
            height="4"
            rx="2"
            fill={isMovingForward ? '#67F3FF' : '#1E293B'}
          />

          {/* Center Electronics Deck Accent */}
          <rect
            x="52"
            y="62"
            width="36"
            height="26"
            rx="6"
            fill="#070B13"
            stroke="#1E293B"
            strokeWidth="1.2"
          />
          <path
            d="M64 78 L70 70 L76 78"
            fill="none"
            stroke={
              isEmergencyStopped
                ? '#FF244C'
                : isMovingReverse
                  ? '#FFB020'
                  : '#00E5FF'
            }
            strokeWidth="2.2"
            strokeLinecap="round"
            strokeLinejoin="round"
          />

          {/* Rear Brake / Reverse Lamps */}
          <rect
            x="45"
            y="100"
            width="14"
            height="4"
            rx="2"
            fill={
              isEmergencyStopped
                ? '#FF244C'
                : isMovingReverse
                  ? '#FFB020'
                  : '#7F1D1D'
            }
          />
          <rect
            x="81"
            y="100"
            width="14"
            height="4"
            rx="2"
            fill={
              isEmergencyStopped
                ? '#FF244C'
                : isMovingReverse
                  ? '#FFB020'
                  : '#7F1D1D'
            }
          />
        </svg>
      </div>

      {/* Motion State Readout Footer */}
      <div className="flex items-center justify-between gap-1.5 border-t border-slate-800/80 bg-[#080C14] px-2.5 py-1.5 compact-landscape:px-2 compact-landscape:py-1 text-[11px] compact-landscape:text-[10px]">
        <span
          className={`min-w-0 truncate font-display font-semibold tracking-wide ${motionColor}`}
        >
          {motionLabel}
        </span>
        <span className="shrink-0 whitespace-nowrap font-mono text-slate-300 tabular-nums">
          L:{command.left} · R:{command.right}
        </span>
      </div>
    </div>
  );
}
