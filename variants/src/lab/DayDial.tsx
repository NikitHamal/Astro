import { useState } from "react";
import { arc, polar } from "../lib/geo";
import { PANCHANG } from "../data";
import { Card, LabShell } from "./Kit";

const S = 320;
const C = S / 2;
const deg = (h: number) => (h / 24) * 360;

const BANDS = [
  { label: "Brahma Muhurta", from: 4.6, to: 5.4, tone: "var(--pos)" },
  { label: "Gulika", from: 9.25, to: 10.68, tone: "var(--warn)" },
  { label: "Abhijit", from: 11.8, to: 12.6, tone: "var(--pos)" },
  { label: "Rahu Kaal", from: 13.93, to: 15.37, tone: "var(--neg)" },
];
const clock = (h: number) => `${String(Math.floor(h)).padStart(2, "0")}:${String(Math.round((h % 1) * 60)).padStart(2, "0")}`;

/** The day as a 24-hour ring. Sunrise sits at the left; the hand follows the slider. */
export function DayDial() {
  const [h, setH] = useState(13.2);
  const hit = BANDS.find((b) => h >= b.from && h < b.to);
  const [hx, hy] = polar(C, C, 112, deg(h));
  const rise = 6.2;
  const set = 17.8;
  const day = h >= rise && h < set;

  return (
    <LabShell title="Day dial">
      <Card className="dp-7">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          <circle cx={C} cy={C} r={130} fill="none" stroke="var(--chip)" strokeWidth={30} />
          <path d={arc(C, C, 115, 145, deg(rise), deg(set))} fill="var(--sunken)" />
          {BANDS.map((b) => (
            <path key={b.label} d={arc(C, C, 115, 145, deg(b.from), deg(b.to))} fill={b.tone} opacity={hit?.label === b.label ? 1 : 0.55} style={{ transition: "opacity 200ms" }} />
          ))}
          {[0, 6, 12, 18].map((t) => {
            const [x, y] = polar(C, C, 158, deg(t));
            return (
              <text key={t} x={x} y={y} textAnchor="middle" dominantBaseline="middle" fontSize={10} fill="var(--muted)" className="tnum">
                {String(t).padStart(2, "0")}
              </text>
            );
          })}
          <line x1={C} y1={C} x2={hx} y2={hy} stroke="var(--ink)" strokeWidth={3} strokeLinecap="round" />
          <circle cx={hx} cy={hy} r={9} fill="var(--ink)" />
          <circle cx={C} cy={C} r={5} fill="var(--ink)" />
          <text x={C} y={C - 46} textAnchor="middle" fontSize={30} fontWeight={600} fill="var(--ink)" className="tnum">
            {clock(h)}
          </text>
          <text x={C} y={C + 52} textAnchor="middle" fontSize={13} fill="var(--muted)">
            {hit ? hit.label : day ? "Daylight" : "Night"}
          </text>
        </svg>
        <input type="range" min={0} max={23.99} step={0.05} value={h} onChange={(e) => setH(Number(e.target.value))} className="dpx-7" aria-label="Time of day" />
      </Card>
      <Card pad={false} className="overflow-hidden">
        {BANDS.map((b, i) => (
          <button key={b.label} type="button" onClick={() => setH((b.from + b.to) / 2)} className={`press flex w-full items-center dgap-9 dpx-13 dpy-9 text-left ${i < BANDS.length - 1 ? "border-b border-line" : ""}`}>
            <span className="h-8 w-1.5 rounded-full" style={{ background: b.tone }} />
            <span className="flex-1 text-[12.5px] font-medium">{b.label}</span>
            <span className="text-[11px] text-muted tnum">
              {clock(b.from)} - {clock(b.to)}
            </span>
          </button>
        ))}
      </Card>
      <div className="flex dgap-6">
        {[
          ["Tithi", PANCHANG.tithi],
          ["Nakshatra", PANCHANG.nakshatra],
          ["Yoga", PANCHANG.yoga],
        ].map(([k, v]) => (
          <div key={k} className="min-w-0 flex-1 rounded-xl bg-chip dpx-9 dpy-7">
            <div className="text-[10px] text-muted">{k}</div>
            <div className="truncate text-[11.5px] font-medium">{v}</div>
          </div>
        ))}
      </div>
    </LabShell>
  );
}
