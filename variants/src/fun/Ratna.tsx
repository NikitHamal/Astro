import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

type Gem = { n: PlanetName; gem: string; hex: string; metal: string; finger: string; day: string; carat: string };
const GEMS: Gem[] = [
  { n: "Sun", gem: "Ruby", hex: "#b3202f", metal: "Gold", finger: "Ring", day: "Sunday", carat: "3 to 5" },
  { n: "Moon", gem: "Pearl", hex: "#e8e2d6", metal: "Silver", finger: "Little", day: "Monday", carat: "4 to 6" },
  { n: "Mars", gem: "Red coral", hex: "#d4472f", metal: "Copper", finger: "Ring", day: "Tuesday", carat: "6 to 9" },
  { n: "Mercury", gem: "Emerald", hex: "#1f8f5f", metal: "Gold", finger: "Little", day: "Wednesday", carat: "3 to 6" },
  { n: "Jupiter", gem: "Yellow sapphire", hex: "#e3b02a", metal: "Gold", finger: "Index", day: "Thursday", carat: "3 to 6" },
  { n: "Venus", gem: "Diamond", hex: "#d9e6ec", metal: "Platinum", finger: "Middle", day: "Friday", carat: "0.5 to 1" },
  { n: "Saturn", gem: "Blue sapphire", hex: "#244a9e", metal: "Iron", finger: "Middle", day: "Saturday", carat: "3 to 5" },
  { n: "Rahu", gem: "Hessonite", hex: "#c0661c", metal: "Silver", finger: "Middle", day: "Saturday", carat: "5 to 8" },
  { n: "Ketu", gem: "Cat's eye", hex: "#7a8a2e", metal: "Silver", finger: "Ring", day: "Tuesday", carat: "3 to 5" },
];

/** Ratna: a faceted stone for each graha that turns slowly, with metal, finger, day and weight beneath. */
export function Ratna() {
  const [i, setI] = useState(0);
  const g = GEMS[i];
  return (
    <LabShell title="Ratna">
      <div className="hair r-lg flex h-[240px] items-center justify-center bg-card">
        <svg key={g.n} viewBox="-60 -60 120 120" width={190} height={190} className="rise" style={{ animation: "gem 6s ease-in-out infinite" }}>
          <polygon points="0,-46 34,-18 22,38 -22,38 -34,-18" fill={g.hex} />
          <polygon points="0,-46 34,-18 0,-4" fill="#fff" opacity={0.35} />
          <polygon points="0,-46 -34,-18 0,-4" fill="#fff" opacity={0.15} />
          <polygon points="0,-4 34,-18 22,38" fill="#000" opacity={0.12} />
          <polygon points="0,-4 -34,-18 -22,38" fill="#000" opacity={0.22} />
          <polygon points="0,-4 22,38 -22,38" fill="#000" opacity={0.05} />
          <polyline points="-34,-18 0,-4 34,-18" fill="none" stroke="#fff" strokeOpacity={0.6} strokeWidth={0.8} />
        </svg>
      </div>
      <div className="flex gap-[3px] overflow-x-auto">
        {GEMS.map((x, k) => (
          <button
            key={x.n}
            type="button"
            onClick={() => setI(k)}
            className={`press flex h-[58px] w-[48px] shrink-0 items-center justify-center ${k === i ? "bg-ink" : "bg-chip"}`}
            style={{ borderRadius: rs(k === i ? 24 : 12) }}
            aria-label={x.n}
          >
            <PixelPlanet planet={x.n} size={30} />
          </button>
        ))}
      </div>
      <div className="hair r-card bg-card dp-13">
        <div className="text-[20px] font-semibold tracking-[-0.5px]">{g.gem}</div>
        <div className="text-[11px] text-muted">{g.n}</div>
        <div className="dmt-9 grid grid-cols-2 gap-[3px]">
          {[["Metal", g.metal], ["Finger", g.finger], ["Day", g.day], ["Carat", g.carat]].map(([k, v]) => (
            <div key={k} className="bg-chip dp-9 r-sm">
              <div className="text-[10px] text-muted">{k}</div>
              <div className="text-[13px] font-medium">{v}</div>
            </div>
          ))}
        </div>
      </div>
    </LabShell>
  );
}
