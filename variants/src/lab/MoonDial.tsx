import { useState } from "react";
import { Card, LabShell } from "./Kit";

const TITHI = ["Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami", "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami", "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi"];
const NAK = ["Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"];

const tithiName = (d: number) => (d === 14 ? "Purnima" : d === 29 ? "Amavasya" : TITHI[d % 15]);

/** A moon path for a day of the lunar month: lit limb as a half circle, terminator as an ellipse. */
function Moon({ day, size }: { day: number; size: number }) {
  const p = (day + 0.5) / 30;
  const pp = p < 0.5 ? p : 1 - p;
  const flip = p >= 0.5;
  const cos = Math.cos(pp * 2 * Math.PI);
  const r = 50;
  const rx = Math.abs(cos) * r;
  const lit = `M0,${-r}A${r},${r} 0 0 1 0,${r}A${rx},${r} 0 0 ${cos > 0 ? 0 : 1} 0,${-r}Z`;
  return (
    <svg viewBox="-56 -56 112 112" width={size} height={size} aria-hidden>
      <circle r={r} fill="var(--chip)" stroke="var(--line)" />
      <path d={lit} fill="var(--ink)" transform={flip ? "scale(-1,1)" : undefined} style={{ transition: "d 400ms" }} />
    </svg>
  );
}

export function MoonDial() {
  const [day, setDay] = useState(7);
  const waxing = day < 15;
  const lit = Math.round((1 - Math.cos(((day + 0.5) / 30) * 2 * Math.PI)) * 50);

  return (
    <LabShell title="Tithi">
      <Card className="flex flex-col items-center dpy-22">
        <Moon day={day} size={200} />
        <div className="dmt-14 text-[23px] font-semibold tracking-[-0.5px]">{tithiName(day)}</div>
        <div className="text-[13px] text-muted">
          {waxing ? "Shukla paksha" : "Krishna paksha"}, {lit}% lit
        </div>
        <div className="dmt-14 flex w-full dgap-6">
          <div className="flex-1 rounded-xl bg-chip dpx-10 dpy-8">
            <div className="text-[11px] text-muted">Nakshatra</div>
            <div className="truncate text-[14px] font-medium">{NAK[(day + 16) % 27]}</div>
          </div>
          <div className="flex-1 rounded-xl bg-chip dpx-10 dpy-8">
            <div className="text-[11px] text-muted">Day</div>
            <div className="text-[14px] font-medium tnum">{day + 1} of 30</div>
          </div>
        </div>
        <input type="range" min={0} max={29} value={day} onChange={(e) => setDay(Number(e.target.value))} className="dmt-10" aria-label="Lunar day" />
      </Card>
      <div className="noscroll -mx-4 flex dgap-6 overflow-x-auto dpx-14">
        {Array.from({ length: 30 }, (_, d) => (
          <button
            key={d}
            type="button"
            onClick={() => setDay(d)}
            className={`press flex shrink-0 flex-col items-center dgap-4 rounded-2xl dpx-8 dpy-8 transition-colors ${d === day ? "bg-ink text-paper" : "bg-chip"}`}
            aria-label={`Day ${d + 1}`}
          >
            <span className={d === day ? "rounded-full bg-paper" : ""}>
              <Moon day={d} size={30} />
            </span>
            <span className="text-[10px] tnum">{d + 1}</span>
          </button>
        ))}
      </div>
    </LabShell>
  );
}
