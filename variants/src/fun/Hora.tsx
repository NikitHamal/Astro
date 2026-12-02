import { useEffect, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const ORDER: PlanetName[] = ["Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars"];
const DAY_LORD: PlanetName[] = ["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn"];
const GOOD: Record<string, string> = {
  Sun: "Authority, government, fathers",
  Moon: "Home, travel, caring work",
  Mars: "Effort, repairs, contests",
  Mercury: "Study, trade, contracts",
  Jupiter: "Teachers, money, ceremony",
  Venus: "Love, art, purchases",
  Saturn: "Slow work, discipline, land",
};
const SUNRISE = 6;
const fmt = (h: number) => `${String(Math.floor(h) % 24).padStart(2, "0")}:00`;

/** Hora clock: the planetary hour you are in right now, a ring counting it down, and the next six beneath. */
export function Hora() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const t = window.setInterval(() => setNow(new Date()), 1000);
    return () => window.clearInterval(t);
  }, []);

  const h = now.getHours() + now.getMinutes() / 60 + now.getSeconds() / 3600;
  const shifted = h < SUNRISE ? h + 24 : h;
  const idx = Math.floor(shifted - SUNRISE);
  const day = (now.getDay() + (h < SUNRISE ? 6 : 0)) % 7;
  const start = ORDER.indexOf(DAY_LORD[day]);
  const lord = (k: number): PlanetName => ORDER[(start + k) % 7];
  const frac = shifted - SUNRISE - idx;
  const left = Math.round((1 - frac) * 3600);
  const mm = String(Math.floor(left / 60)).padStart(2, "0");
  const ss = String(left % 60).padStart(2, "0");
  const R = 78;
  const circ = 2 * Math.PI * R;

  return (
    <LabShell title="Hora">
      <div className="hair r-lg flex flex-col items-center bg-card dp-16">
        <div className="relative">
          <svg width={200} height={200} viewBox="0 0 200 200">
            <circle cx={100} cy={100} r={R} fill="none" stroke="var(--chip)" strokeWidth={10} />
            <circle
              cx={100}
              cy={100}
              r={R}
              fill="none"
              stroke="var(--hero)"
              strokeWidth={10}
              strokeLinecap="round"
              strokeDasharray={circ}
              strokeDashoffset={circ * frac}
              transform="rotate(-90 100 100)"
            />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center" style={{ color: "var(--ink)" }}>
            <PixelPlanet planet={lord(idx)} size={44} />
            <div className="font-grotesk text-[24px] font-semibold tnum leading-tight">{mm}:{ss}</div>
          </div>
        </div>
        <div className="dmt-9 text-[20px] font-semibold tracking-[-0.5px]">{lord(idx)} hora</div>
        <div className="text-[12px] text-muted">{GOOD[lord(idx)]}</div>
      </div>
      <div className="hair r-card overflow-hidden bg-card">
        {Array.from({ length: 6 }, (_, k) => k + 1).map((k) => (
          <div key={k} className="flex items-center dgap-9 border-b border-line last:border-b-0 dpx-13 dpy-9">
            <span className="flex dsz-32 items-center justify-center bg-chip" style={{ borderRadius: rs(11), color: "var(--ink)" }}>
              <PixelPlanet planet={lord(idx + k)} size={22} />
            </span>
            <span className="flex-1 text-[13px] font-medium">{lord(idx + k)}</span>
            <span className="text-[11px] text-muted tnum">{fmt(SUNRISE + idx + k)}</span>
          </div>
        ))}
      </div>
    </LabShell>
  );
}
