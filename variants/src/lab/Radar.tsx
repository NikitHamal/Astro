import { useEffect, useRef, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { rs } from "../lib/rs";
import { Card, Label, LabShell } from "./Kit";

const AXES = ["Sthana", "Dig", "Kala", "Chesta", "Naisargika", "Drik"];
const NEED = [1, 1, 1, 1, 0.6, 0.5]; // rupas required, scaled so 1 = the threshold ring
const PLANETS: PlanetName[] = ["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn"];
const DATA: Record<string, number[]> = {
  Sun: [1.2, 0.9, 0.8, 0.3, 1.2, 0.5],
  Moon: [0.8, 0.4, 1.3, 0.7, 0.9, 1.1],
  Mars: [1.1, 0.7, 0.6, 1.2, 0.8, 0.4],
  Mercury: [0.9, 1.3, 1, 0.9, 0.6, 0.9],
  Jupiter: [1.4, 0.8, 1.1, 0.6, 1, 1.3],
  Venus: [0.7, 1.1, 0.9, 1.3, 0.7, 0.8],
  Saturn: [0.5, 0.6, 0.7, 1.4, 1.4, 0.3],
};
const C = 110;
const R = 84;
const pt = (i: number, v: number) => {
  const a = (i / 6) * Math.PI * 2 - Math.PI / 2;
  return [C + Math.cos(a) * R * Math.min(1.5, v) * 0.72, C + Math.sin(a) * R * Math.min(1.5, v) * 0.72] as const;
};
const poly = (vals: number[]) => vals.map((v, i) => pt(i, v).join(",")).join(" ");
const sum = (v: number[]) => v.reduce((a, b) => a + b, 0);

/** Eases the polygon from the previous planet to the next instead of snapping. */
function useTween(target: number[]) {
  const [v, setV] = useState(target);
  const cur = useRef(target);
  useEffect(() => {
    const from = cur.current;
    const t0 = performance.now();
    let raf = 0;
    const tick = (now: number) => {
      const p = Math.min(1, (now - t0) / 520);
      const e = 1 - Math.pow(1 - p, 3);
      cur.current = target.map((x, i) => from[i] + (x - from[i]) * e);
      setV(cur.current);
      if (p < 1) raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [target]);
  return v;
}

export function Radar() {
  const [sel, setSel] = useState<PlanetName>("Jupiter");
  const vals = useTween(DATA[sel]);
  const total = sum(DATA[sel]);
  const ranked = [...PLANETS].sort((a, b) => sum(DATA[b]) - sum(DATA[a]));

  return (
    <LabShell title="Strength">
      <div className="flex gap-[3px]">
        {PLANETS.map((p) => {
          const on = p === sel;
          return (
            <button key={p} type="button" onClick={() => setSel(p)} className={`press flex flex-1 items-center justify-center dpy-8 transition-[background-color,border-radius] duration-200 ${on ? "bg-ink" : "bg-chip"}`} style={{ borderRadius: rs(on ? 14 : 8) }} aria-label={p}>
              <PixelPlanet planet={p} size={22} />
            </button>
          );
        })}
      </div>

      <Card className="relative">
        <Label right={<span className="normal-case tracking-normal tnum">{total.toFixed(1)} rupas</span>}>{sel} shadbala</Label>
        <svg viewBox="0 0 220 220" className="mx-auto block w-full max-w-[300px]" aria-hidden>
          {[0.5, 1, 1.5].map((k) => (
            <polygon key={k} points={poly(Array(6).fill(k))} fill="none" stroke={k === 1 ? "var(--ink)" : "var(--line)"} strokeWidth={k === 1 ? 1 : 1} strokeDasharray={k === 1 ? "3 3" : undefined} />
          ))}
          {AXES.map((_, i) => (
            <line key={i} x1={C} y1={C} x2={pt(i, 1.5)[0]} y2={pt(i, 1.5)[1]} stroke="var(--line)" />
          ))}
          <polygon points={poly(vals)} fill="var(--ink)" fillOpacity="0.1" stroke="var(--ink)" strokeWidth="2" strokeLinejoin="round" />
          {vals.map((v, i) => (
            <circle key={i} cx={pt(i, v)[0]} cy={pt(i, v)[1]} r="3.6" fill={v >= NEED[i] ? "var(--pos)" : "var(--neg)"} />
          ))}
          {AXES.map((a, i) => {
            const [x, y] = pt(i, 1.68);
            return (
              <text key={a} x={x} y={y} textAnchor="middle" dominantBaseline="middle" fontSize="8.5" fill="var(--muted)">
                {a}
              </text>
            );
          })}
        </svg>
      </Card>

      <div className="flex flex-col gap-[3px]">
        {AXES.map((a, i) => {
          const v = DATA[sel][i];
          const ok = v >= NEED[i];
          return (
            <div key={a} className="hair flex items-center dgap-9 bg-card dpx-10 dpy-8" style={{ borderRadius: rs(i === 0 ? 14 : i === 5 ? 14 : 5) }}>
              <span className="w-[68px] text-[12px] font-medium">{a}</span>
              <span className="relative h-[6px] flex-1 overflow-hidden bg-chip" style={{ borderRadius: rs(3) }}>
                <span className="absolute inset-y-0 left-0 transition-[width] duration-500" style={{ width: `${Math.min(100, (v / 1.5) * 100)}%`, background: ok ? "var(--pos)" : "var(--neg)", borderRadius: rs(3) }} />
                <span className="absolute inset-y-0 w-px bg-ink" style={{ left: `${(NEED[i] / 1.5) * 100}%` }} />
              </span>
              <span className="w-8 text-right text-[11.5px] font-semibold tnum" style={{ color: ok ? "var(--pos)" : "var(--neg)" }}>{v.toFixed(1)}</span>
            </div>
          );
        })}
      </div>

      <div>
        <Label>Ranked</Label>
        <div className="flex flex-col gap-[3px]">
          {ranked.map((p, i) => (
            <button key={p} type="button" onClick={() => setSel(p)} className={`press flex items-center dgap-9 dpx-10 dpy-7 text-left transition-colors duration-200 ${p === sel ? "bg-ink text-paper" : "bg-chip"}`} style={{ borderRadius: rs(i === 0 ? 12 : i === 6 ? 12 : 5) }}>
              <span className="w-4 text-[11px] opacity-60 tnum">{i + 1}</span>
              <PixelPlanet planet={p} size={18} />
              <span className="flex-1 text-[12.5px] font-medium">{p}</span>
              <span className="text-[12px] font-semibold tnum">{sum(DATA[p]).toFixed(1)}</span>
            </button>
          ))}
        </div>
      </div>
    </LabShell>
  );
}
