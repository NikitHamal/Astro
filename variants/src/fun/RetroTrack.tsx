import { useEffect, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { PLACEMENTS } from "../data";
import { LabShell } from "../lab/Kit";

const SPEED: Record<string, number> = { Sun: 0.96, Moon: 13.2, Mars: 0.52, Mercury: 1.4, Jupiter: 0.2, Venus: 1.1, Saturn: 0.09, Rahu: 0.05, Ketu: 0.05 };

/** Retro track: nine grahas on a racetrack, pace is daily motion; retrograde runners go backwards. */
export function RetroTrack() {
  const [t, setT] = useState(0);
  useEffect(() => {
    const id = window.setInterval(() => setT((v) => v + 1), 60);
    return () => window.clearInterval(id);
  }, []);
  const max = 13.2;
  return (
    <LabShell title="Retro track">
      <div className="flex flex-col gap-[3px]">
        {PLACEMENTS.map((p, i) => {
          const speed = SPEED[p.planet];
          const dir = p.retro ? -1 : 1;
          const pos = ((((t * speed * dir * 0.55) % 100) + 100) % 100);
          return (
            <div key={p.planet} className="hair relative flex h-[46px] items-center overflow-hidden bg-card" style={{ borderRadius: i === 0 ? "calc(20px * var(--rs)) calc(20px * var(--rs)) calc(7px * var(--rs)) calc(7px * var(--rs))" : i === 8 ? "calc(7px * var(--rs)) calc(7px * var(--rs)) calc(20px * var(--rs)) calc(20px * var(--rs))" : "calc(7px * var(--rs))" }}>
              <div className="absolute inset-y-0 left-0 bg-chip" style={{ width: `${(speed / max) * 100}%`, opacity: 0.8 }} />
              <div className="absolute top-1/2 -translate-y-1/2" style={{ left: `calc(${pos}% - ${(pos / 100) * 28}px)` }}>
                <PixelPlanet planet={p.planet as PlanetName} size={28} />
              </div>
              <span className="relative ml-3 text-[11px] font-medium">{p.planet}</span>
              <span className="relative ml-auto mr-3 text-[10px] text-muted tnum">{p.retro ? "R " : ""}{speed.toFixed(2)} deg</span>
            </div>
          );
        })}
      </div>
    </LabShell>
  );
}
