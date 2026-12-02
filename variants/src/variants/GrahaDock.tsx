import { ArrowUpRight } from "lucide-react";
import { useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { FEATURES, PLACEMENTS } from "../data";
import { Badge, Eyebrow, Section } from "./ui";

/** C. Graha dock: nine planets as a scroller, the chosen one opened beneath. */
export function GrahaDock() {
  const [sel, setSel] = useState(6);
  const p = PLACEMENTS[sel];
  const core = FEATURES.filter((f) => f.group === "Core");

  return (
    <div className="flex flex-col gap-5 pb-8">
      <Section title="Grahas">
        <div className="noscroll -mx-4 flex gap-2 overflow-x-auto px-4">
          {PLACEMENTS.map((x, i) => {
            const on = i === sel;
            return (
              <button
                key={x.planet}
                type="button"
                onClick={() => setSel(i)}
                className={`press flex w-[84px] shrink-0 flex-col items-center gap-1 r-card py-3 ${on ? "bg-ink text-paper" : "hair bg-card text-ink"}`}
              >
                <PixelPlanet planet={x.planet} size={36} />
                <span className="text-[13px] font-medium">{x.planet}</span>
                <span className={`text-[11px] ${on ? "text-paper/70" : "text-muted"}`}>
                  {x.sign.slice(0, 3)} {Math.floor(x.deg)}°{x.retro ? " R" : ""}
                </span>
              </button>
            );
          })}
        </div>
      </Section>

      <section className="px-4">
        <div key={p.planet} className="rise hair r-lg bg-card p-4">
          <div className="flex items-center justify-between">
            <div className="text-[22px] font-semibold tracking-[-0.3px]">{p.planet}</div>
            <button type="button" className="press flex size-10 items-center justify-center rounded-full bg-chip" aria-label={`Open ${p.planet}`}>
              <ArrowUpRight size={18} />
            </button>
          </div>
          <div className="mt-3 grid grid-cols-3 gap-[3px]">
            {[
              ["Sign", p.sign],
              ["House", `${p.house}`],
              ["Star", p.nakshatra],
            ].map(([k, v], i) => (
              <div
                key={k}
                className="min-w-0 bg-chip px-2.5 py-2.5"
                style={{ borderRadius: `${i === 0 ? 18 : 8}px ${i === 2 ? 18 : 8}px ${i === 2 ? 18 : 8}px ${i === 0 ? 18 : 8}px` }}
              >
                <Eyebrow>{k}</Eyebrow>
                <div className="mt-0.5 truncate text-[14px] font-medium">{v}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <Section title="Core">
        <div className="grid grid-cols-3 gap-[var(--gap)]">
          {core.map((f) => (
            <button key={f.id} type="button" className="press hair r-card flex flex-col items-start gap-3 bg-card p-3 text-left">
              <Badge icon={f.icon} size={34} />
              <span className="text-[12.5px] font-medium leading-4">{f.title}</span>
            </button>
          ))}
        </div>
      </Section>
    </div>
  );
}
