import { Cloud, CloudRain, CloudSun, Sun, Wind, type LucideIcon } from "lucide-react";
import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

type Day = { d: string; n: number; Icon: LucideIcon; tone: string; line: string; areas: [string, number][] };
const DAYS: Day[] = [
  { d: "Thu", n: 18, Icon: Sun, tone: "Clear", line: "Moon trines Jupiter. Ask, apply, begin.", areas: [["Career", 82], ["Love", 66], ["Money", 71], ["Health", 88]] },
  { d: "Fri", n: 19, Icon: CloudSun, tone: "Fair", line: "Venus day. Soft talks land well.", areas: [["Career", 61], ["Love", 90], ["Money", 58], ["Health", 74]] },
  { d: "Sat", n: 20, Icon: Cloud, tone: "Heavy", line: "Saturn hora dominates. Finish old tasks.", areas: [["Career", 54], ["Love", 47], ["Money", 63], ["Health", 59]] },
  { d: "Sun", n: 21, Icon: Sun, tone: "Clear", line: "Sun strong. Be seen, lead the room.", areas: [["Career", 86], ["Love", 60], ["Money", 69], ["Health", 80]] },
  { d: "Mon", n: 22, Icon: Wind, tone: "Restless", line: "Moon in Ketu star. Travel light.", areas: [["Career", 57], ["Love", 52], ["Money", 49], ["Health", 64]] },
  { d: "Tue", n: 23, Icon: CloudRain, tone: "Stormy", line: "Mars squares Saturn. Hold your tongue.", areas: [["Career", 44], ["Love", 38], ["Money", 52], ["Health", 55]] },
  { d: "Wed", n: 24, Icon: CloudSun, tone: "Fair", line: "Mercury clears the air. Sign and send.", areas: [["Career", 73], ["Love", 68], ["Money", 77], ["Health", 70]] },
];

/** Cosmic weather: the week as a forecast. Tap a day for its life-area readings. */
export function CosmicWeather() {
  const [i, setI] = useState(0);
  const day = DAYS[i];
  return (
    <LabShell title="Cosmic weather">
      <div className="hair r-lg bg-card dp-13">
        <div className="flex items-center justify-between">
          <div>
            <div className="text-[34px] font-semibold leading-none tracking-[-1.5px] tnum">{day.n}</div>
            <div className="dmt-4 text-[12px] text-muted">{day.d}, {day.tone}</div>
          </div>
          <day.Icon size={46} strokeWidth={1.4} />
        </div>
        <div className="dmt-9 text-[13px] leading-5 text-body">{day.line}</div>
        <div className="dmt-13 flex flex-col dgap-9">
          {day.areas.map(([k, v]) => (
            <div key={k} className="flex items-center dgap-9">
              <span className="w-[54px] text-[11px] text-muted">{k}</span>
              <span className="h-[8px] flex-1 overflow-hidden rounded-full bg-chip">
                <span className="block h-full rounded-full" style={{ width: `${v}%`, background: v > 70 ? "var(--pos)" : v < 50 ? "var(--neg)" : "var(--ink)", transition: "width 500ms cubic-bezier(0.2,0,0,1)" }} />
              </span>
              <span className="w-6 text-right text-[11px] tnum">{v}</span>
            </div>
          ))}
        </div>
      </div>
      <div className="flex gap-[3px]">
        {DAYS.map((x, n) => (
          <button key={x.d} type="button" onClick={() => setI(n)} className={`press flex flex-1 flex-col items-center dgap-4 dpy-9 ${n === i ? "bg-ink text-paper" : "bg-chip"}`} style={{ borderRadius: n === i ? rs(20) : rs(8) }}>
            <span className="text-[10px] opacity-70">{x.d}</span>
            <x.Icon size={16} />
            <span className="text-[11px] font-medium tnum">{Math.round(x.areas.reduce((s, a) => s + a[1], 0) / 4)}</span>
          </button>
        ))}
      </div>
    </LabShell>
  );
}
