import { useState } from "react";
import { SIGNS } from "../data";
import { LabShell } from "../lab/Kit";
import { arc, polar } from "../lib/geo";

const S = 320;
const C = S / 2;

/** Lagna horizon: drag through the day and the zodiac wheel turns; whichever sign sits on the eastern horizon is the lagna. */
export function LagnaHorizon() {
  const [min, setMin] = useState(6 * 60 + 12);
  const sunrise = 6 * 60 + 12;
  // Lagna advances one sign roughly every two hours; at sunrise it matches the sun sign (Sagittarius).
  const shift = ((min - sunrise) / 120) % 12;
  const idx = (((8 + Math.floor(shift)) % 12) + 12) % 12;
  const rot = -(8 * 30 + ((min - sunrise) / 120) * 30) + 90;
  const hh = String(Math.floor(min / 60)).padStart(2, "0");
  const mm = String(min % 60).padStart(2, "0");

  return (
    <LabShell title="Lagna horizon">
      <div className="hair r-lg bg-card dp-9">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          <g style={{ transform: `rotate(${rot}deg)`, transformOrigin: `${C}px ${C}px`, transition: "transform 180ms linear" }}>
            {SIGNS.map((s, i) => {
              const on = i === idx;
              const [lx, ly] = polar(C, C, 122, i * 30 + 15);
              return (
                <g key={s}>
                  <path d={arc(C, C, 96, 148, i * 30 + 0.8, i * 30 + 29.2)} fill={on ? "var(--ink)" : "var(--chip)"} />
                  <g transform={`rotate(${-rot} ${lx} ${ly})`}>
                    <text x={lx} y={ly} textAnchor="middle" dominantBaseline="middle" fontSize={10} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"}>{s.slice(0, 3)}</text>
                  </g>
                </g>
              );
            })}
          </g>
          <line x1={0} y1={C} x2={S} y2={C} stroke="var(--line)" strokeDasharray="3 5" />
          <path d={`M${C - 156},${C - 7}L${C - 156},${C + 7}L${C - 144},${C}Z`} fill="var(--ink)" />
          <text x={C} y={C - 2} textAnchor="middle" fontSize={26} fontWeight={600} fill="var(--ink)" className="tnum">{hh}:{mm}</text>
          <text x={C} y={C + 18} textAnchor="middle" fontSize={11} fill="var(--muted)">rising {SIGNS[idx]}</text>
        </svg>
        <input type="range" min={0} max={1439} value={min} onChange={(e) => setMin(Number(e.target.value))} className="dmt-9 block w-full accent-[var(--ink)]" />
        <div className="flex justify-between text-[10px] text-muted tnum"><span>00:00</span><span>12:00</span><span>24:00</span></div>
      </div>
    </LabShell>
  );
}
