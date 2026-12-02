import { useEffect, useMemo, useRef, useState } from "react";
import { PixelPlanet, type PlanetName } from "./PixelPlanet";
import { PROFILE, START_MONTH, leftLabel, monthLabel, totalMonths } from "../data";

const HEIGHT = 150;
const BASE = 122;
const RISE = 100;
const INSET = 20;
const PLANET = 44;
const STEPS = 180;

/** Eases a value toward its target so the planet glides in on first paint. */
function useGlide(target: number, ms = 900) {
  const [value, setValue] = useState(0);
  const from = useRef(0);
  useEffect(() => {
    const start = performance.now();
    const origin = from.current;
    let raf = 0;
    const tick = (now: number) => {
      const t = Math.min(1, (now - start) / ms);
      const eased = 1 - Math.pow(1 - t, 3);
      const next = origin + (target - origin) * eased;
      from.current = next;
      setValue(next);
      if (t < 1) raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [target, ms]);
  return value;
}

const arcX = (cx: number, r: number, s: number) => cx - r * Math.cos(Math.PI * s);
const arcY = (s: number) => BASE - RISE * Math.sin(Math.PI * s);

type Props = { planet: PlanetName; ratio: number; dark: boolean };

/**
 * Locked timeline card. Same geometry as HomeDashaCard.kt: an arc from the
 * first month of the maha dasha to the last, the graha riding it at the
 * elapsed share, and the big three as a connected row of tiles.
 */
export function TimelineCard({ planet, ratio, dark }: Props) {
  const wrap = useRef<HTMLDivElement>(null);
  const [width, setWidth] = useState(340);
  useEffect(() => {
    const el = wrap.current;
    if (!el) return;
    const ro = new ResizeObserver(() => setWidth(el.clientWidth));
    ro.observe(el);
    setWidth(el.clientWidth);
    return () => ro.disconnect();
  }, []);

  const total = totalMonths(planet);
  const elapsed = Math.round(ratio * total);
  const pct = Math.floor((elapsed / total) * 100);
  const s = useGlide(elapsed / total);

  const card = dark ? "var(--card)" : "var(--ink)";
  const ink = dark ? "var(--ink)" : "var(--bg)";
  const tile = dark ? "color-mix(in srgb, var(--ink) 7%, var(--card))" : "color-mix(in srgb, var(--bg) 12%, var(--ink))";
  const soft = `color-mix(in srgb, ${ink} 62%, transparent)`;
  const dim = `color-mix(in srgb, ${ink} 38%, transparent)`;

  const cx = width / 2;
  const r = cx - INSET;

  const geo = useMemo(() => {
    const xs: number[] = [];
    const ys: number[] = [];
    const len: number[] = [0];
    for (let i = 0; i <= STEPS; i++) {
      xs.push(arcX(cx, r, i / STEPS));
      ys.push(arcY(i / STEPS));
      if (i > 0) len.push(len[i - 1] + Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]));
    }
    const at = (l: number) => {
      const target = Math.min(Math.max(l, 0), len[STEPS]);
      let i = 1;
      while (i < STEPS && len[i] < target) i++;
      const span = Math.max(len[i] - len[i - 1], 0.0001);
      const t = (target - len[i - 1]) / span;
      return [xs[i - 1] + (xs[i] - xs[i - 1]) * t, ys[i - 1] + (ys[i] - ys[i - 1]) * t] as const;
    };
    return { xs, ys, len, at, total: len[STEPS] };
  }, [cx, r]);

  const planetLen = geo.len[Math.min(STEPS, Math.max(0, Math.floor(s * STEPS)))];
  const lineEnd = planetLen - 20;
  let line = "";
  if (lineEnd > 2) {
    line = `M${geo.xs[0]},${geo.ys[0]}`;
    for (let i = 1; i <= STEPS && geo.len[i] < lineEnd; i++) line += `L${geo.xs[i]},${geo.ys[i]}`;
    const [ex, ey] = geo.at(lineEnd);
    line += `L${ex},${ey}`;
  }
  const dots: (readonly [number, number])[] = [];
  for (let l = geo.total - 15; l > planetLen + 24; l -= 9) dots.push(geo.at(l));

  const px = arcX(cx, r, s);
  const py = arcY(s);
  const left = leftLabel(total - elapsed);

  return (
    <section
      className="timeline-card mx-4 p-1.5 pt-5"
      style={{ background: card, color: ink, borderRadius: 28, border: dark ? "1px solid var(--line)" : undefined }}
    >
      <div ref={wrap} className="relative" style={{ height: HEIGHT }}>
        <svg width={width} height={HEIGHT} className="absolute inset-0">
          {line && <path d={line} fill="none" stroke={ink} strokeWidth={3} strokeLinecap="round" />}
          {dots.map(([x, y], i) => (
            <circle key={i} cx={x} cy={y} r={1.7} fill={dim} />
          ))}
          <circle cx={geo.xs[0]} cy={geo.ys[0]} r={5.5} fill={ink} />
          <circle cx={geo.xs[STEPS]} cy={geo.ys[STEPS]} r={4} fill={card} stroke={dim} strokeWidth={2} />
          <PixelPlanet planet={planet} size={PLANET} color={ink} x={px - PLANET / 2} y={py - PLANET / 2} />
        </svg>

        <div className="absolute inset-x-0 top-[57px] flex flex-col items-center">
          <div className="text-[34px] font-medium leading-[40px] tracking-[-0.6px]">{planet}</div>
          <div className="text-[13px] leading-[18px]" style={{ color: soft }}>
            Maha Dasha
          </div>
          <div
            className="mt-0.5 flex h-7 items-center rounded-full px-3.5 text-[15px] font-medium tnum"
            style={{ background: ink, color: card }}
          >
            {pct}%, {left} left
          </div>
        </div>

        <div className="absolute inset-x-0 bottom-0 flex justify-between px-3.5 text-[13px] leading-[18px]" style={{ color: soft }}>
          <span>{monthLabel(START_MONTH)}</span>
          <span>{monthLabel(START_MONTH + total)}</span>
        </div>
      </div>

      <div className="mt-3 flex gap-[3px]">
        {[
          ["Sun", PROFILE.sun],
          ["Moon", PROFILE.moon],
          ["Ascendant", PROFILE.asc],
        ].map(([label, value], i) => (
          <div
            key={label}
            className="min-w-0 flex-1 px-1.5 py-[9px] text-center"
            style={{
              background: tile,
              borderRadius: `${i === 0 ? 22 : 8}px ${i === 2 ? 22 : 8}px ${i === 2 ? 22 : 8}px ${i === 0 ? 22 : 8}px`,
            }}
          >
            <div className="truncate text-[13px] leading-[18px]" style={{ color: soft }}>
              {label}
            </div>
            <div className="truncate text-[15px] font-medium leading-5">{value}</div>
          </div>
        ))}
      </div>
    </section>
  );
}
