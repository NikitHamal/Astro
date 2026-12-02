import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";

const HORA: PlanetName[] = ["Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars"];

/** Sun arc: drag the sun from dawn to dusk; the hora lord for that hour shows under the arc. */
export function SunArc() {
  const [m, setM] = useState(12 * 60);
  const rise = 6 * 60 + 12;
  const set = 17 * 60 + 48;
  const f = Math.min(1, Math.max(0, (m - rise) / (set - rise)));
  const a = Math.PI * (1 - f);
  const x = 160 + 130 * Math.cos(a);
  const y = 150 - 120 * Math.sin(a);
  const up = m >= rise && m <= set;
  const hour = Math.max(0, Math.floor((m - rise) / 60));
  const lord = HORA[(4 + hour * 5) % 7]; // Thursday: Jupiter first
  const hh = String(Math.floor(m / 60)).padStart(2, "0");
  const mm = String(m % 60).padStart(2, "0");
  return (
    <LabShell title="Sun arc">
      <div className="hair r-lg bg-card dp-13">
        <svg viewBox="0 0 320 180" className="block w-full">
          <path d="M30,150 A130,120 0 0 1 290,150" fill="none" stroke="var(--line)" strokeWidth={2} strokeDasharray="3 6" />
          <line x1={10} y1={150} x2={310} y2={150} stroke="var(--line)" />
          <path d={`M30,150 A130,120 0 0 1 ${x},${y}`} fill="none" stroke="var(--ink)" strokeWidth={2.5} opacity={up ? 1 : 0} />
          <g opacity={up ? 1 : 0.3}><PixelPlanet planet="Sun" size={30} x={x - 15} y={y - 15} /></g>
          <text x={30} y={170} fontSize={10} fill="var(--muted)" textAnchor="middle">06:12</text>
          <text x={290} y={170} fontSize={10} fill="var(--muted)" textAnchor="middle">17:48</text>
        </svg>
        <div className="flex items-center justify-between">
          <div className="text-[26px] font-semibold tracking-[-0.8px] tnum">{hh}:{mm}</div>
          <div className="flex items-center dgap-7">
            <PixelPlanet planet={lord} size={26} />
            <span className="text-[13px] font-medium">{lord} hora</span>
          </div>
        </div>
        <input type="range" min={0} max={1439} value={m} onChange={(e) => setM(Number(e.target.value))} className="dmt-9 block w-full accent-[var(--ink)]" />
      </div>
    </LabShell>
  );
}
