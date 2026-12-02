import { useMemo, useState } from "react";
import { PLACEMENTS, SIGNS } from "../data";
import { arc, polar } from "../lib/geo";
import { Card, LabShell } from "./Kit";

const PERIOD: Record<string, number> = {
  Sun: 365.25, Moon: 27.32, Mars: 686.98, Mercury: 87.97, Jupiter: 4332.6, Venus: 224.7, Saturn: 10759, Rahu: -6798, Ketu: -6798,
};
const S = 320;
const C = S / 2;
const PRESETS: [string, number][] = [["-5y", -1826], ["-1y", -365], ["Today", 0], ["+1y", 365], ["+5y", 1826], ["+10y", 3652]];
const norm = (d: number) => ((d % 360) + 360) % 360;

/** Move the sky through time. Fast movers blur past; slow ones announce a sign change. */
export function TransitMachine() {
  const [days, setDays] = useState(0);
  const base = useMemo(() => PLACEMENTS.map((p) => ({ p, lon: SIGNS.indexOf(p.sign) * 30 + p.deg })), []);
  const now = base.map(({ p, lon }) => ({ p, lon: norm(lon + (360 * days) / PERIOD[p.planet]), moved: Math.floor(norm(lon + (360 * days) / PERIOD[p.planet]) / 30) !== Math.floor(lon / 30) }));
  const when = new Date(Date.UTC(2026, 11, 2) + days * 86400000);
  const label = when.toLocaleDateString("en-GB", { day: "2-digit", month: "short", year: "numeric", timeZone: "UTC" });

  return (
    <LabShell title="Time machine">
      <Card className="dp-7">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          {SIGNS.map((s, i) => {
            const [lx, ly] = polar(C, C, 134, i * 30 + 15);
            return (
              <g key={s}>
                <path d={arc(C, C, 112, 150, i * 30 + 0.6, i * 30 + 29.4)} fill="var(--chip)" />
                <text x={lx} y={ly} textAnchor="middle" dominantBaseline="middle" fontSize={9} fontWeight={600} fill="var(--muted)">
                  {s.slice(0, 3).toUpperCase()}
                </text>
              </g>
            );
          })}
          {now.map(({ p, lon, moved }, i) => {
            const [x, y] = polar(C, C, 98 - (i % 3) * 26, lon);
            return (
              <g key={p.planet} style={{ transition: "transform 120ms linear" }}>
                <circle cx={x} cy={y} r={13} fill={moved ? "var(--ink)" : "var(--card)"} stroke="var(--ink)" strokeWidth={1.6} />
                <text x={x} y={y} textAnchor="middle" dominantBaseline="middle" fontSize={10} fontWeight={700} fill={moved ? "var(--bg)" : "var(--ink)"}>
                  {p.abbr}
                </text>
              </g>
            );
          })}
          <text x={C} y={C - 4} textAnchor="middle" fontSize={16} fontWeight={600} fill="var(--ink)">
            {label.split(" ")[2]}
          </text>
          <text x={C} y={C + 14} textAnchor="middle" fontSize={11} fill="var(--muted)">
            {label.slice(0, 6)}
          </text>
        </svg>
        <input type="range" min={-3652} max={3652} step={1} value={days} onChange={(e) => setDays(Number(e.target.value))} className="dmt-4 dpx-7" aria-label="Days from today" />
      </Card>
      <div className="flex dgap-4">
        {PRESETS.map(([t, d]) => (
          <button key={t} type="button" onClick={() => setDays(d)} className={`press dh-32 flex-1 r-pill text-[10px] font-medium ${days === d ? "bg-ink text-paper" : "bg-chip"}`}>
            {t}
          </button>
        ))}
      </div>
      <Card pad={false} className="overflow-hidden">
        {now.filter((x) => x.moved).length === 0 && <div className="dpx-13 dpy-9 text-[11.5px] text-muted">No planet has changed sign</div>}
        {now
          .filter((x) => x.moved)
          .map(({ p, lon }, i, arr) => (
            <div key={p.planet} className={`flex items-center justify-between dpx-13 dpy-7 text-[11.5px] ${i < arr.length - 1 ? "border-b border-line" : ""}`}>
              <span className="font-medium">{p.planet}</span>
              <span className="text-muted">
                {p.sign} to <span className="font-medium text-ink">{SIGNS[Math.floor(lon / 30)]}</span>
              </span>
            </div>
          ))}
      </Card>
    </LabShell>
  );
}
