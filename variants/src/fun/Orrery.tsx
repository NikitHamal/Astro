import { useEffect, useRef, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

// Sidereal periods in days, orbits drawn evenly spaced so every graha stays tappable.
const BODIES: { n: PlanetName; days: number }[] = [
  { n: "Moon", days: 27.32 },
  { n: "Mercury", days: 88 },
  { n: "Venus", days: 225 },
  { n: "Sun", days: 365.25 },
  { n: "Mars", days: 687 },
  { n: "Jupiter", days: 4333 },
  { n: "Saturn", days: 10759 },
];
const SPEEDS = [1, 30, 365, 3650];

/** Orrery: the grahas circle the chart at their true relative pace. Pick a speed, tap a body to follow it. */
export function Orrery() {
  const [t, setT] = useState(0);
  const [speed, setSpeed] = useState(1);
  const [pick, setPick] = useState<PlanetName>("Jupiter");
  const last = useRef<number | null>(null);

  useEffect(() => {
    let raf = 0;
    const tick = (now: number) => {
      if (last.current !== null) setT((v) => v + ((now - last.current!) / 1000) * SPEEDS[speed]);
      last.current = now;
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [speed]);

  const body = BODIES.find((b) => b.n === pick)!;
  const turns = t / body.days;
  const years = t / 365.25;

  return (
    <LabShell title="Orrery">
      <div className="hair r-lg bg-card dp-6">
        <svg viewBox="-160 -160 320 320" className="block w-full">
          {BODIES.map((b, i) => (
            <circle key={b.n} r={26 + i * 18} fill="none" stroke={b.n === pick ? "var(--ink)" : "var(--line)"} strokeWidth={b.n === pick ? 1.2 : 1} />
          ))}
          <circle r={9} fill="var(--hero)" />
          {BODIES.map((b, i) => {
            const r = 26 + i * 18;
            const a = (t / b.days) * Math.PI * 2 - Math.PI / 2;
            const sel = b.n === pick;
            return (
              <g key={b.n} transform={`translate(${Math.cos(a) * r} ${Math.sin(a) * r})`} onClick={() => setPick(b.n)} style={{ cursor: "pointer" }}>
                <circle r={16} fill="transparent" />
                <g style={{ pointerEvents: "none" }} color="var(--ink)">
                  <PixelPlanet planet={b.n} size={sel ? 24 : 18} x={sel ? -12 : -9} y={sel ? -12 : -9} />
                </g>
              </g>
            );
          })}
        </svg>
      </div>
      <div className="flex gap-[3px]">
        {["1 d/s", "1 m/s", "1 y/s", "10 y/s"].map((l, i) => (
          <button
            key={l}
            type="button"
            onClick={() => setSpeed(i)}
            className={`press h-[38px] flex-1 text-[11.5px] font-medium tnum ${i === speed ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            style={{ borderRadius: rs(i === speed ? 19 : 10) }}
          >
            {l}
          </button>
        ))}
      </div>
      <div className="grid grid-cols-2 gap-[3px]">
        <div className="hair r-md bg-card dp-11">
          <div className="text-[10.5px] text-muted">{pick} laps</div>
          <div className="font-grotesk text-[22px] font-semibold tnum">{turns.toFixed(2)}</div>
        </div>
        <div className="hair r-md bg-card dp-11">
          <div className="text-[10.5px] text-muted">Years passed</div>
          <div className="font-grotesk text-[22px] font-semibold tnum">{years.toFixed(1)}</div>
        </div>
      </div>
    </LabShell>
  );
}
