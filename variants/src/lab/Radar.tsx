import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { polar } from "../lib/geo";
import { Card, LabShell, Seg } from "./Kit";

const PLANETS: PlanetName[] = ["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn"];
const SETS = {
  shadbala: { name: "Shadbala", v: [0.92, 1.15, 1.31, 0.78, 1.05, 1.2, 0.88], max: 1.5, need: 1 },
  ashtaka: { name: "Ashtakavarga", v: [0.7, 0.55, 0.62, 0.74, 0.5, 0.68, 0.6], max: 1, need: 0.5 },
  dig: { name: "Dig bala", v: [0.8, 0.35, 0.9, 0.6, 0.45, 0.7, 0.3], max: 1, need: 0.5 },
} as const;
type Key = keyof typeof SETS;

const S = 320;
const C = S / 2;
const R = 112;

export function Radar() {
  const [key, setKey] = useState<Key>("shadbala");
  const [sel, setSel] = useState(0);
  const set = SETS[key];
  const pts = set.v.map((v, i) => polar(C, C, (v / set.max) * R, (i * 360) / 7));
  const need = polar(C, C, (set.need / set.max) * R, 0);
  const needRing = Math.hypot(need[0] - C, need[1] - C);

  return (
    <LabShell title="Strength radar">
      <Seg value={key} onChange={setKey} small options={(Object.keys(SETS) as Key[]).map((k) => ({ value: k, label: SETS[k].name }))} />
      <Card className="dp-7">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          {[0.25, 0.5, 0.75, 1].map((f) => (
            <polygon key={f} points={PLANETS.map((_, i) => polar(C, C, R * f, (i * 360) / 7).join(",")).join(" ")} fill="none" stroke="var(--line)" />
          ))}
          <circle cx={C} cy={C} r={needRing} fill="none" stroke="var(--muted)" strokeDasharray="3 4" />
          {PLANETS.map((_, i) => {
            const [x, y] = polar(C, C, R, (i * 360) / 7);
            return <line key={i} x1={C} y1={C} x2={x} y2={y} stroke="var(--line)" />;
          })}
          <polygon points={pts.map((p) => p.join(",")).join(" ")} fill="var(--ink)" fillOpacity={0.14} stroke="var(--ink)" strokeWidth={2} strokeLinejoin="round" style={{ transition: "all 500ms" }} />
          {PLANETS.map((p, i) => {
            const [lx, ly] = polar(C, C, R + 26, (i * 360) / 7);
            const on = i === sel;
            return (
              <g key={p} onClick={() => setSel(i)} className="cursor-pointer">
                <circle cx={pts[i][0]} cy={pts[i][1]} r={on ? 7 : 5} fill={on ? "var(--ink)" : "var(--card)"} stroke="var(--ink)" strokeWidth={2} style={{ transition: "all 300ms" }} />
                <PixelPlanet planet={p} size={on ? 28 : 22} color="var(--ink)" x={lx - (on ? 14 : 11)} y={ly - (on ? 14 : 11)} />
              </g>
            );
          })}
        </svg>
      </Card>
      <Card className="flex items-center dgap-13">
        <PixelPlanet planet={PLANETS[sel]} size={40} />
        <div className="flex-1">
          <div className="text-[13.5px] font-semibold">{PLANETS[sel]}</div>
          <div className="text-[11px] text-muted">Needs {set.need.toFixed(2)}</div>
        </div>
        <div className="text-[21.5px] font-semibold tracking-[-0.5px] tnum" style={{ color: set.v[sel] >= set.need ? "var(--pos)" : "var(--neg)" }}>
          {set.v[sel].toFixed(2)}
        </div>
      </Card>
    </LabShell>
  );
}
