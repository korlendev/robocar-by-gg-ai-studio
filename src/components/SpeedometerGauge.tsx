import { useEffect, useRef } from 'react';
import { computeCommandedSpeedPercent } from '../domain/gearbox';
import type { DifferentialCommand } from '../domain/types';

interface SpeedometerGaugeProps {
  command: DifferentialCommand;
  targetLimitPercent: number;
  activeGear: number;
  isEmergencyStopped: boolean;
  titleLabel: string;
  limitLabel: string;
  gearPrefix: string;
}

const START_DEG = -210;
const SWEEP_DEG = 240;
const CX = 82;
const CY = 62;
const RADIUS = 47;
const CALIBRATED_TICKS = Array.from({ length: 21 }, (_, idx) => idx * 5);

function polarToCartesian(cx: number, cy: number, r: number, angleDeg: number) {
  const rad = (angleDeg * Math.PI) / 180;
  return {
    x: cx + r * Math.cos(rad),
    y: cy + r * Math.sin(rad),
  };
}

function describeArc(
  cx: number,
  cy: number,
  r: number,
  startAngle: number,
  endAngle: number
): string {
  const clampedSweep = Math.max(0.2, endAngle - startAngle);
  const start = polarToCartesian(cx, cy, r, startAngle);
  const end = polarToCartesian(cx, cy, r, startAngle + clampedSweep);
  const largeArc = clampedSweep > 180 ? 1 : 0;
  return `M ${start.x.toFixed(2)} ${start.y.toFixed(2)} A ${r} ${r} 0 ${largeArc} 1 ${end.x.toFixed(2)} ${end.y.toFixed(2)}`;
}

function resolveColor(live: number, stopped: boolean): string {
  if (stopped) return '#FF244C';
  if (live >= 80) return '#FFB020';
  if (live > 0.5) return '#00E5FF';
  return '#38BDF8';
}

export function SpeedometerGauge({
  command,
  targetLimitPercent,
  activeGear,
  isEmergencyStopped,
  titleLabel,
  limitLabel,
  gearPrefix,
}: SpeedometerGaugeProps) {
  const livePercent = computeCommandedSpeedPercent(command, isEmergencyStopped);

  const currentRef = useRef({ live: livePercent, limit: targetLimitPercent });
  const needleRef = useRef<SVGGElement | null>(null);
  const limitMarkerRef = useRef<SVGGElement | null>(null);
  const pivotRef = useRef<SVGCircleElement | null>(null);
  const limitArcRef = useRef<SVGPathElement | null>(null);
  const liveGlowArcRef = useRef<SVGPathElement | null>(null);
  const liveArcRef = useRef<SVGPathElement | null>(null);
  const svgPercentRef = useRef<SVGTextElement | null>(null);
  const sidePercentRef = useRef<HTMLSpanElement | null>(null);

  useEffect(() => {
    const applyVisuals = (liveVal: number, limitVal: number) => {
      const clampedLive = Math.min(100, Math.max(0, liveVal));
      const clampedLimit = Math.min(100, Math.max(0, limitVal));
      const shownPercent = Math.round(clampedLive);

      const limitEndDeg = START_DEG + (clampedLimit / 100) * SWEEP_DEG;
      const limitMarkerDeg = START_DEG + 90 + (clampedLimit / 100) * SWEEP_DEG;
      const liveEndDeg = START_DEG + (clampedLive / 100) * SWEEP_DEG;
      const needleDeg = START_DEG + 90 + (clampedLive / 100) * SWEEP_DEG;
      const color = resolveColor(clampedLive, isEmergencyStopped);

      if (needleRef.current) {
        needleRef.current.style.transform = `rotate(${needleDeg.toFixed(2)}deg)`;
      }
      if (limitMarkerRef.current) {
        limitMarkerRef.current.style.transform = `rotate(${limitMarkerDeg.toFixed(2)}deg)`;
        limitMarkerRef.current.style.opacity = clampedLimit > 0.5 ? '1' : '0';
      }
      if (pivotRef.current) {
        pivotRef.current.setAttribute('stroke', color);
      }

      if (limitArcRef.current) {
        if (clampedLimit > 0.5) {
          limitArcRef.current.setAttribute(
            'd',
            describeArc(CX, CY, RADIUS, START_DEG, limitEndDeg)
          );
          limitArcRef.current.style.opacity = '0.32';
        } else {
          limitArcRef.current.style.opacity = '0';
        }
      }

      const livePath =
        clampedLive > 0.5
          ? describeArc(CX, CY, RADIUS, START_DEG, liveEndDeg)
          : '';

      if (liveGlowArcRef.current) {
        if (clampedLive > 0.5) {
          liveGlowArcRef.current.setAttribute('d', livePath);
          liveGlowArcRef.current.setAttribute('stroke', color);
          liveGlowArcRef.current.style.opacity = '0.24';
        } else {
          liveGlowArcRef.current.style.opacity = '0';
        }
      }

      if (liveArcRef.current) {
        if (clampedLive > 0.5) {
          liveArcRef.current.setAttribute('d', livePath);
          liveArcRef.current.setAttribute('stroke', color);
          liveArcRef.current.style.opacity = '1';
        } else {
          liveArcRef.current.style.opacity = '0';
        }
      }

      if (svgPercentRef.current) {
        svgPercentRef.current.textContent = `${shownPercent}%`;
        svgPercentRef.current.setAttribute(
          'fill',
          isEmergencyStopped ? '#FB7185' : '#F8FAFC'
        );
      }

      if (sidePercentRef.current) {
        sidePercentRef.current.textContent = String(shownPercent);
      }
    };

    const prefersReduced =
      typeof window !== 'undefined' &&
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    if (prefersReduced) {
      currentRef.current = { live: livePercent, limit: targetLimitPercent };
      applyVisuals(livePercent, targetLimitPercent);
      return;
    }

    let rafId = 0;
    let lastTime = performance.now();

    const step = (now: number) => {
      const dt = Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000));
      lastTime = now;
      // Smooth weighted exponential sweep (~380ms settle on GPU refs)
      const factor = 1 - Math.exp(-dt / 0.115);

      const nextLive =
        currentRef.current.live + (livePercent - currentRef.current.live) * factor;
      const nextLimit =
        currentRef.current.limit + (targetLimitPercent - currentRef.current.limit) * factor;

      const liveDone = Math.abs(livePercent - nextLive) < 0.15;
      const limitDone = Math.abs(targetLimitPercent - nextLimit) < 0.15;

      const resolvedLive = liveDone ? livePercent : nextLive;
      const resolvedLimit = limitDone ? targetLimitPercent : nextLimit;

      currentRef.current = { live: resolvedLive, limit: resolvedLimit };
      applyVisuals(resolvedLive, resolvedLimit);

      if (!liveDone || !limitDone) {
        rafId = requestAnimationFrame(step);
      }
    };

    applyVisuals(currentRef.current.live, currentRef.current.limit);
    rafId = requestAnimationFrame(step);
    return () => cancelAnimationFrame(rafId);
  }, [livePercent, targetLimitPercent, isEmergencyStopped]);

  const initialLive = Math.min(100, Math.max(0, currentRef.current.live));
  const initialLimit = Math.min(100, Math.max(0, currentRef.current.limit));
  const initialColor = resolveColor(initialLive, isEmergencyStopped);
  const initialNeedleDeg = START_DEG + 90 + (initialLive / 100) * SWEEP_DEG;
  const initialLimitMarkerDeg = START_DEG + 90 + (initialLimit / 100) * SWEEP_DEG;

  return (
    <section
      role="meter"
      aria-label={titleLabel}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={livePercent}
      data-testid="speedometer-gauge"
      className="flex min-w-0 min-h-0 w-full flex-col justify-between overflow-hidden rounded-2xl border border-cyan-500/20 bg-[#0C111A] px-3 py-2 compact-landscape:px-2 compact-landscape:py-1 transition-colors duration-280"
    >
      <div className="flex w-full min-w-0 shrink-0 items-center justify-between gap-2 text-[11px] compact-landscape:text-[10px] font-semibold tracking-wide text-slate-400">
        <span className="min-w-0 truncate text-slate-200">{titleLabel}</span>
        <div className="flex items-center gap-1.5 shrink-0">
          <span className="font-mono text-[10px] text-cyan-300/90 tabular-nums">
            {limitLabel}: {targetLimitPercent}%
          </span>
          <span
            aria-label={`${gearPrefix} ${activeGear}`}
            className="inline-flex h-5 w-5 compact-landscape:h-4 compact-landscape:w-4 shrink-0 items-center justify-center rounded border border-cyan-400/60 bg-cyan-500/10 font-mono text-[11px] compact-landscape:text-[10px] font-extrabold text-cyan-300 transition-colors duration-280"
          >
            {activeGear}
          </span>
        </div>
      </div>

      <div className="flex flex-1 min-h-0 items-center justify-center gap-4 sm:gap-6 compact-landscape:gap-2">
        <svg
          viewBox="0 0 164 112"
          className="h-[142px] w-[208px] sm:h-[164px] sm:w-[240px] compact-landscape:h-full compact-landscape:max-h-[148px] compact-landscape:min-h-[86px] compact-landscape:w-auto max-w-[62%] sm:max-w-[66%] shrink"
          aria-hidden="true"
        >
          {/* Calibrated Base Track (exact flat butt ends aligned to 0% and 100%) */}
          <path
            d={describeArc(CX, CY, RADIUS, START_DEG, START_DEG + SWEEP_DEG)}
            fill="none"
            stroke="#162033"
            strokeWidth="7"
            strokeLinecap="butt"
          />

          {/* Selected Gear / Speed Cap Arc (exact stop at limit %) */}
          <path
            ref={limitArcRef}
            d={describeArc(
              CX,
              CY,
              RADIUS,
              START_DEG,
              START_DEG + (Math.max(0.5, initialLimit) / 100) * SWEEP_DEG
            )}
            fill="none"
            stroke="#38BDF8"
            style={{ opacity: initialLimit > 0.5 ? 0.32 : 0 }}
            strokeWidth="7"
            strokeLinecap="butt"
          />

          {/* Lightweight Double-Stroke Halo */}
          <path
            ref={liveGlowArcRef}
            d={describeArc(
              CX,
              CY,
              RADIUS,
              START_DEG,
              START_DEG + (Math.max(0.5, initialLive) / 100) * SWEEP_DEG
            )}
            fill="none"
            stroke={initialColor}
            style={{ opacity: initialLive > 0.5 ? 0.24 : 0 }}
            strokeWidth="11"
            strokeLinecap="butt"
          />

          {/* Live Output Speed Arc (stops dead-on needle angle) */}
          <path
            ref={liveArcRef}
            d={describeArc(
              CX,
              CY,
              RADIUS,
              START_DEG,
              START_DEG + (Math.max(0.5, initialLive) / 100) * SWEEP_DEG
            )}
            fill="none"
            stroke={initialColor}
            style={{ opacity: initialLive > 0.5 ? 1 : 0 }}
            strokeWidth="7"
            strokeLinecap="butt"
          />

          {/* Calibrated 0..100% Scale: Major 10% ticks + Minor 5% ticks */}
          {CALIBRATED_TICKS.map((tickVal) => {
            const isMajor = tickVal % 10 === 0;
            const isQuarter = tickVal % 25 === 0;
            const isRedline = tickVal >= 80;
            const ang = START_DEG + (tickVal / 100) * SWEEP_DEG;
            const outer = polarToCartesian(CX, CY, RADIUS - 5, ang);
            const inner = polarToCartesian(
              CX,
              CY,
              isMajor ? RADIUS - 11.5 : isQuarter ? RADIUS - 10 : RADIUS - 8.2,
              ang
            );
            const lbl = polarToCartesian(CX, CY, RADIUS - 18.5, ang);
            const isWithinLimit = tickVal <= targetLimitPercent;

            const tickStroke = isRedline
              ? isWithinLimit
                ? '#FBBF24'
                : '#78350F'
              : isWithinLimit
                ? '#67F3FF'
                : '#334155';

            return (
              <g key={tickVal}>
                <line
                  x1={outer.x}
                  y1={outer.y}
                  x2={inner.x}
                  y2={inner.y}
                  stroke={tickStroke}
                  strokeWidth={isMajor ? '1.5' : '0.95'}
                  strokeLinecap="round"
                />
                {isMajor && (
                  <text
                    x={lbl.x}
                    y={lbl.y + 2}
                    textAnchor="middle"
                    fontSize="5.8"
                    fontWeight={tickVal === 50 || tickVal === 0 || tickVal === 100 ? '700' : '600'}
                    fontFamily="monospace"
                    fill={
                      isRedline
                        ? '#FBBF24'
                        : isWithinLimit
                          ? '#94A3B8'
                          : '#475569'
                    }
                  >
                    {tickVal}
                  </text>
                )}
              </g>
            );
          })}

          {/* Exact Gear Limit Boundary Marker on Outer Track */}
          <g
            ref={limitMarkerRef}
            style={{
              transform: `rotate(${initialLimitMarkerDeg.toFixed(2)}deg)`,
              transformOrigin: `${CX}px ${CY}px`,
              opacity: initialLimit > 0.5 ? 1 : 0,
              willChange: 'transform',
            }}
          >
            <line
              x1={CX}
              y1={CY - (RADIUS + 4.5)}
              x2={CX}
              y2={CY - (RADIUS - 4.5)}
              stroke="#67F3FF"
              strokeWidth="1.8"
              strokeLinecap="round"
            />
          </g>

          {/* GPU-Composited Sweeping Analog Needle */}
          <g
            ref={needleRef}
            style={{
              transform: `rotate(${initialNeedleDeg.toFixed(2)}deg)`,
              transformOrigin: `${CX}px ${CY}px`,
              willChange: 'transform',
            }}
          >
            <line
              x1={CX}
              y1={CY + 7}
              x2={CX}
              y2={CY - (RADIUS - 5.5)}
              stroke={isEmergencyStopped ? '#FF244C' : '#F8FAFC'}
              strokeWidth="2.2"
              strokeLinecap="round"
            />
          </g>
          <circle
            ref={pivotRef}
            cx={CX}
            cy={CY}
            r="4.5"
            fill="#0F172A"
            stroke={initialColor}
            strokeWidth="2"
          />

          {/* Digital Live % Readout centered cleanly below dial */}
          <text
            ref={svgPercentRef}
            x={CX}
            y={99}
            textAnchor="middle"
            fontSize="15.5"
            fontWeight="800"
            fontFamily="monospace"
            fill={isEmergencyStopped ? '#FB7185' : '#F8FAFC'}
          >
            {Math.round(initialLive)}%
          </text>
        </svg>

        {/* Compact Side Digital Telemetry */}
        <div className="flex shrink-0 flex-col justify-center gap-1 compact-landscape:gap-0.5 border-l border-slate-800/80 pl-3 sm:pl-4 compact-landscape:pl-2">
          <div className="font-mono text-lg sm:text-xl compact-landscape:text-base font-black leading-none tabular-nums text-slate-50">
            <span ref={sidePercentRef}>{Math.round(initialLive)}</span>
            <span className="ml-0.5 text-xs font-bold text-cyan-400">%</span>
          </div>
          <div className="font-mono text-[10px] sm:text-[11px] compact-landscape:text-[9px] font-semibold text-cyan-300/90 tabular-nums whitespace-nowrap">
            {gearPrefix} {activeGear} · {targetLimitPercent}%
          </div>
          <div className="font-mono text-[10px] compact-landscape:text-[8.5px] tracking-tight text-slate-400 tabular-nums whitespace-nowrap">
            L:{command.left} · R:{command.right}
          </div>
        </div>
      </div>
    </section>
  );
}
