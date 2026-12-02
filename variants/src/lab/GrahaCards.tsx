import { useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { PLACEMENTS } from "../data";
import { LabShell } from "./Kit";

const DIGNITY: Record<string, string> = {
  Sun: "Friendly", Moon: "Own", Mars: "Exalted", Mercury: "Debilitated", Jupiter: "Neutral",
  Venus: "Friendly", Saturn: "Own", Rahu: "Neutral", Ketu: "Friendly",
};

/** Nine collectible cards. Tap one to turn it over. */
export function GrahaCards() {
  const [flipped, setFlipped] = useState<Set<string>>(new Set());
  const toggle = (k: string) =>
    setFlipped((prev) => {
      const next = new Set(prev);
      if (next.has(k)) next.delete(k);
      else next.add(k);
      return next;
    });

  return (
    <LabShell
      title="Graha cards"
      trail={
        <button type="button" onClick={() => setFlipped(flipped.size ? new Set() : new Set(PLACEMENTS.map((p) => p.planet)))} className="press h-10 rounded-full bg-chip px-4 text-[13px] font-medium">
          {flipped.size ? "Reset" : "Flip all"}
        </button>
      }
    >
      <div className="grid grid-cols-3 gap-2">
        {PLACEMENTS.map((p, i) => {
          const on = flipped.has(p.planet);
          return (
            <button key={p.planet} type="button" onClick={() => toggle(p.planet)} className="press aspect-[3/4] [perspective:700px]" aria-label={p.planet}>
              <div className="flip relative size-full" style={{ transform: on ? "rotateY(180deg)" : "none" }}>
                <div className="face hair absolute inset-0 flex flex-col items-center justify-between rounded-[22px] bg-card p-3">
                  <span className="self-start font-grotesk text-[11px] font-bold text-muted">{String(i + 1).padStart(2, "0")}</span>
                  <PixelPlanet planet={p.planet} size={56} />
                  <span className="text-[14px] font-semibold">{p.planet}</span>
                </div>
                <div className="face absolute inset-0 flex flex-col justify-between rounded-[22px] bg-ink p-3 text-left text-paper" style={{ transform: "rotateY(180deg)" }}>
                  <div>
                    <div className="text-[13px] font-semibold">{p.sign}</div>
                    <div className="text-[11px] text-paper/65 tnum">
                      {p.deg.toFixed(1)}° {p.retro ? "R" : ""}
                    </div>
                  </div>
                  <div className="text-[11px] leading-4 text-paper/80">
                    House {p.house}
                    <br />
                    {DIGNITY[p.planet]}
                    <br />
                    <span className="text-paper/60">{p.nakshatra}</span>
                  </div>
                </div>
              </div>
            </button>
          );
        })}
      </div>
    </LabShell>
  );
}
