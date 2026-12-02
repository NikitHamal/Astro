import { ArrowLeft } from "lucide-react";
import type { ReactNode } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { arc, polar } from "../lib/geo";
import { go } from "../lib/nav";
import { joined, rs } from "../lib/rs";
import { fullDate } from "../dasha/Kit";
import { NOW, yearsLabel, type Seg } from "../dasha/systems";

export { Card, Label, Pair, Seg as SegTabs, fullDate } from "../dasha/Kit";

/** Screen chrome for the second-generation dasha screens. */
export function Frame({ title, children, trail }: { title: string; children: ReactNode; trail?: ReactNode }) {
  return (
    <div className="flex min-h-full flex-col dpb-32">
      <header className="sticky top-0 z-20 flex items-center dgap-9 bg-paper dpx-13 dpb-7 pt-[calc(env(safe-area-inset-top)+10px)]">
        <button type="button" onClick={() => go("dasha2", "hub")} className="press flex dsz-36 items-center justify-center r-pill bg-chip" aria-label="Back">
          <ArrowLeft size={18} />
        </button>
        <h2 className="min-w-0 flex-1 truncate text-[17px] font-semibold tracking-[-0.4px]">{title}</h2>
        {trail}
      </header>
      <div className="flex flex-col dpx-13" style={{ gap: "var(--gap)" }}>
        {children}
      </div>
    </div>
  );
}

export const running = (s: { start: number; end: number }, t = NOW) => t >= s.start && t < s.end;
export const progress = (s: { start: number; end: number }, t = NOW) => Math.min(1, Math.max(0, (t - s.start) / (s.end - s.start)));

/** Badge for a period: pixel planet when it has one, otherwise two letters. */
export function Badge({ seg, size = 28, inv = false }: { seg: Pick<Seg, "label" | "planet">; size?: number; inv?: boolean }) {
  if (seg.planet) return <PixelPlanet planet={seg.planet} size={size} />;
  return (
    <span
      className={`flex shrink-0 items-center justify-center font-grotesk text-[10px] font-bold ${inv ? "bg-paper text-ink" : "bg-chip text-ink"}`}
      style={{ width: size, height: size, borderRadius: rs(size / 3) }}
    >
      {seg.label.slice(0, 2)}
    </span>
  );
}

/** One rung: badge, name, dates, a fill that shows how far through it we are. */
export function Rung({ seg, t = NOW, depth = 0, onClick, open, trail }: { seg: Seg; t?: number; depth?: number; onClick?: () => void; open?: boolean; trail?: ReactNode }) {
  const run = running(seg, t);
  const past = seg.end <= t;
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={!onClick}
      className={`press relative flex w-full items-center dgap-9 overflow-hidden dpr-13 dpy-9 text-left ${run ? "bg-ink text-paper" : open ? "bg-chip" : ""}`}
      style={{ paddingLeft: `calc(${13 + depth * 14}px * var(--d))`, opacity: past && !open ? 0.55 : 1 }}
    >
      <Badge seg={seg} size={depth > 0 ? 22 : 28} inv={run} />
      <span className="min-w-0 flex-1">
        <span className="block truncate text-[12.5px] font-medium leading-4">{seg.label}</span>
        <span className={`block text-[10px] tnum ${run ? "text-paper/70" : "text-muted"}`}>
          {fullDate(seg.start)} - {fullDate(seg.end)}
        </span>
      </span>
      {trail ?? <span className={`text-[10.5px] tnum ${run ? "text-paper/80" : "text-muted"}`}>{yearsLabel(seg.end - seg.start)}</span>}
      {run && <span className="absolute bottom-0 left-0 h-[3px] bg-paper/80" style={{ width: `${progress(seg, t) * 100}%` }} />}
    </button>
  );
}

export function RungList({ children }: { children: ReactNode }) {
  return <div className="hair r-card overflow-hidden bg-card divide-y divide-line">{children}</div>;
}

export type DockItem = { key: string; label: string; weight: number; planet?: Seg["planet"]; sub?: string };

/** The graha dock idea for any system: bar height is weight, the chosen bar inks, the running one is outlined. */
export function Dock({ items, sel, cur, onSel, height = 92 }: { items: DockItem[]; sel: string; cur?: string; onSel: (k: string) => void; height?: number }) {
  const max = Math.max(...items.map((i) => i.weight));
  return (
    <div className="noscroll -mx-[1px] flex overflow-x-auto" style={{ gap: 3 }}>
      {items.map((it, i) => {
        const on = it.key === sel;
        const h = 28 + (height - 28) * (it.weight / max);
        return (
          <button
            key={it.key}
            type="button"
            onClick={() => onSel(it.key)}
            className="press flex min-w-[52px] flex-1 flex-col items-center justify-end"
            style={{ height: height + 56 }}
          >
            <span className="dmb-4 text-[9.5px] text-muted tnum">{it.sub}</span>
            <span
              className={`flex w-full flex-col items-center justify-start dgap-4 dpt-6 transition-[height,background-color,border-radius] duration-300 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
              style={{
                height: h,
                borderRadius: on ? rs(18) : joined(i, items.length, 18),
                outline: it.key === cur && !on ? "2px solid var(--ink)" : "none",
                outlineOffset: -2,
              }}
            >
              {it.planet ? <PixelPlanet planet={it.planet} size={22} /> : null}
            </span>
            <span className={`dmt-4 max-w-full truncate text-[10.5px] ${on ? "font-semibold" : "font-medium text-body"}`}>{it.label}</span>
          </button>
        );
      })}
    </div>
  );
}

export type WheelItem = { key: string; label: string; weight: number; sub?: string };

/** A sky wheel: weighted slices, a needle you drag, the slice under it is chosen. */
export function Wheel({ items, sel, cur, onSel, center, size = 320, inner = 84, drag = true }: { items: WheelItem[]; sel: string; cur?: string; onSel: (k: string) => void; center?: ReactNode; size?: number; inner?: number; drag?: boolean }) {
  const C = size / 2;
  const R = C - 10;
  const total = items.reduce((n, i) => n + i.weight, 0);
  let acc = 0;
  const slices = items.map((it) => {
    const a0 = (acc / total) * 360;
    acc += it.weight;
    return { it, a0, a1: (acc / total) * 360 };
  });
  const chosen = slices.find((s) => s.it.key === sel) ?? slices[0];
  const needle = (chosen.a0 + chosen.a1) / 2;

  const pick = (e: React.PointerEvent<SVGSVGElement>) => {
    const r = e.currentTarget.getBoundingClientRect();
    const x = e.clientX - r.left - r.width / 2;
    const y = e.clientY - r.top - r.height / 2;
    const deg = ((Math.atan2(y, x) * 180) / Math.PI + 90 + 360) % 360;
    const hit = slices.find((s) => deg >= s.a0 && deg < s.a1);
    if (hit && hit.it.key !== sel) onSel(hit.it.key);
  };

  const [nx, ny] = polar(C, C, R + 2, needle);
  const [mx, my] = polar(C, C, inner - 6, needle);
  return (
    <div className="relative mx-auto w-full" style={{ maxWidth: size }}>
      <svg
        viewBox={`0 0 ${size} ${size}`}
        className="block w-full touch-none select-none"
        onPointerDown={(e) => {
          if (!drag) return;
          e.currentTarget.setPointerCapture(e.pointerId);
          pick(e);
        }}
        onPointerMove={(e) => {
          if (drag && e.buttons) pick(e);
        }}
      >
        {slices.map(({ it, a0, a1 }) => {
          const on = it.key === sel;
          const run = it.key === cur;
          const mid = (a0 + a1) / 2;
          const wide = a1 - a0 > 20;
          const [lx, ly] = polar(C, C, (R + inner) / 2 + (on ? 6 : 0), mid);
          return (
            <g key={it.key} onClick={() => onSel(it.key)} className="cursor-pointer">
              <path
                d={arc(C, C, inner, on ? R + 6 : R, a0 + 0.7, a1 - 0.7)}
                fill={on ? "var(--ink)" : "var(--chip)"}
                stroke={run && !on ? "var(--ink)" : "none"}
                strokeWidth={2}
                style={{ transition: "fill 240ms" }}
              />
              <text x={lx} y={wide && it.sub ? ly - 5 : ly} textAnchor="middle" dominantBaseline="middle" fontSize={wide ? 11 : 9.5} fontWeight={500} fill={on ? "var(--bg)" : "var(--ink)"}>
                {wide ? it.label.slice(0, 7) : it.label.slice(0, 2)}
              </text>
              {wide && it.sub && (
                <text x={lx} y={ly + 9} textAnchor="middle" dominantBaseline="middle" fontSize={9} fill={on ? "var(--bg)" : "var(--muted)"} opacity={0.85}>
                  {it.sub}
                </text>
              )}
            </g>
          );
        })}
        <line x1={mx} y1={my} x2={nx} y2={ny} stroke="var(--ink)" strokeWidth={2} strokeLinecap="round" style={{ transition: "all 300ms cubic-bezier(0.2,0,0,1)" }} />
        <circle cx={nx} cy={ny} r={5} fill="var(--bg)" stroke="var(--ink)" strokeWidth={2} style={{ transition: "all 300ms cubic-bezier(0.2,0,0,1)" }} />
      </svg>
      <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
        <div className="flex flex-col items-center text-center" style={{ width: `${((inner * 2 - 24) / size) * 100}%` }}>
          {center}
        </div>
      </div>
    </div>
  );
}

/** A thin scrubber with a label on each end. */
export function Scrub({ min, max, value, onChange, left, right }: { min: number; max: number; value: number; onChange: (v: number) => void; left: string; right: string }) {
  return (
    <div>
      <input type="range" min={min} max={max} step={1} value={value} onChange={(e) => onChange(Number(e.target.value))} className="block w-full accent-[var(--ink)]" />
      <div className="flex justify-between text-[10px] text-muted tnum">
        <span>{left}</span>
        <span>{right}</span>
      </div>
    </div>
  );
}

/** Stat pair row used under visualisations. */
export function Facts({ items }: { items: [string, string][] }) {
  return (
    <div className="flex dgap-6">
      {items.map(([k, v]) => (
        <div key={k} className="min-w-0 flex-1 rounded-xl bg-chip dpx-9 dpy-7">
          <div className="truncate text-[10px] text-muted">{k}</div>
          <div className="truncate text-[12.5px] font-medium tnum">{v}</div>
        </div>
      ))}
    </div>
  );
}
