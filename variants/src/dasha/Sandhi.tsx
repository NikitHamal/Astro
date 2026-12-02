import { Extras } from "./Extras";
import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { START_MONTH, subPeriods, totalMonths } from "../data";
import { Card, Label, Shell, fullDate } from "./Kit";
import { NOW } from "./systems";

type Event = { t: number; level: "Maha" | "Antar"; from: PlanetName; to: PlanetName; win: number };

const maha = { planet: "Saturn" as PlanetName, start: START_MONTH, end: START_MONTH + totalMonths("Saturn") };
const antars = subPeriods(maha);
const EVENTS: Event[] = [
  ...antars.slice(0, -1).map((a, i) => ({ t: a.end, level: "Antar" as const, from: a.planet, to: antars[i + 1].planet, win: 1.5 })),
  { t: maha.end, level: "Maha" as const, from: "Saturn" as PlanetName, to: "Mercury" as PlanetName, win: 6 },
];

const LO = NOW - 12;
const HI = NOW + 84;
const days = (months: number) => Math.round(months * 30);
const when = (m: number) => (Math.abs(m) >= 2 ? `${Math.round(Math.abs(m))} months` : `${days(Math.abs(m))} days`);

/** Sandhi radar: junctions between periods, each with a window either side where the change is felt. */
export function Sandhi() {
  const [t, setT] = useState(NOW);
  const upcoming = EVENTS.filter((e) => e.t > t - e.win).slice(0, 5);
  const active = EVENTS.find((e) => Math.abs(e.t - t) <= e.win);
  const next = EVENTS.find((e) => e.t >= t) ?? EVENTS[EVENTS.length - 1];
  const pct = (m: number) => ((m - LO) / (HI - LO)) * 100;
  const strength = active ? 1 - Math.abs(active.t - t) / active.win : 0;

  return (
    <Shell title="Dasha Sandhi">
      <Card pad={false} className="overflow-hidden">
        <div className="dp-13 transition-colors duration-300" style={{ background: active ? "var(--neg-wash)" : "transparent" }}>
          <div className="flex items-center dgap-9">
            <div className="flex dgap-4">
              <PixelPlanet planet={(active ?? next).from} size={31} />
              <PixelPlanet planet={(active ?? next).to} size={31} />
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-[13.5px] font-semibold leading-5">
                {(active ?? next).from} to {(active ?? next).to}
              </div>
              <div className="text-[11px] text-body tnum">
                {(active ?? next).level} sandhi, {fullDate((active ?? next).t)}
              </div>
            </div>
          </div>
          <div className="dmt-9 text-[23.5px] font-semibold leading-7 tracking-[-0.6px] tnum">
            {active ? (active.t >= t ? `In ${when(active.t - t)}` : `${when(t - active.t)} past`) : `In ${when(next.t - t)}`}
          </div>
          <div className="dmt-9 h-2 overflow-hidden rounded-full bg-chip">
            <div className="h-full rounded-full transition-[width] duration-300" style={{ width: `${strength * 100}%`, background: "var(--neg)" }} />
          </div>
        </div>
      </Card>

      <div>
        <Label right={<span className="normal-case tracking-normal tnum">{fullDate(t)}</span>}>Time travel</Label>
        <div className="hair r-card relative dh-47 overflow-hidden bg-card">
          {EVENTS.filter((e) => e.t > LO && e.t < HI).map((e) => (
            <div key={e.t} className="absolute inset-y-0" style={{ left: `${pct(e.t - e.win)}%`, width: `${(e.win * 2 * 100) / (HI - LO)}%`, background: e.level === "Maha" ? "var(--neg-wash)" : "var(--warn-wash)" }}>
              <div className="absolute inset-y-0 left-1/2 w-0.5" style={{ background: e.level === "Maha" ? "var(--neg)" : "var(--warn)" }} />
            </div>
          ))}
          <div className="absolute inset-y-0 w-0.5 bg-ink" style={{ left: `${pct(t)}%` }} />
        </div>
        <input type="range" min={LO} max={HI} step={0.25} value={t} onChange={(e) => setT(Number(e.target.value))} aria-label="Time travel" />
      </div>

      <Label>Ahead</Label>
      <Card pad={false} className="overflow-hidden">
        {upcoming.map((e, i) => (
          <button
            key={e.t}
            type="button"
            onClick={() => setT(e.t - e.win * 0.4)}
            className={`press flex w-full items-center dgap-9 dpx-13 dpy-9 text-left ${i < upcoming.length - 1 ? "border-b border-line" : ""}`}
          >
            <div className="flex -space-x-1.5">
              <PixelPlanet planet={e.from} size={23} />
              <PixelPlanet planet={e.to} size={23} />
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-[11.5px] font-medium">
                {e.from} to {e.to}
              </div>
              <div className="text-[10px] text-muted tnum">{fullDate(e.t)}</div>
            </div>
            <span className="r-pill dpx-7 dpy-4 text-[10px] font-medium" style={{ background: e.level === "Maha" ? "var(--neg-wash)" : "var(--warn-wash)", color: e.level === "Maha" ? "var(--neg)" : "var(--warn)" }}>
              {e.level}
            </span>
          </button>
        ))}
      </Card>
      <Extras id="sandhi" sel={""} />
    </Shell>
  );
}
