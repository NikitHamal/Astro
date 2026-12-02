import { ArrowUpRight } from "lucide-react";
import { useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { FEATURES, PLACEMENTS } from "../data";
import { Badge, Eyebrow, Section } from "./ui";
import { rs } from "../lib/rs";

/** C. Graha dock: nine planets as a scroller, the chosen one opened beneath. */
export function GrahaDock() {
  const [sel, setSel] = useState(6);
  const p = PLACEMENTS[sel];
  const core = FEATURES.filter((f) => f.group === "Core");

  return (
    <div className="flex flex-col dgap-18 dpb-28">
      <Section title="Grahas">
        <div className="noscroll -mx-4 flex dgap-8 overflow-x-auto dpx-14">
          {PLACEMENTS.map((x, i) => {
            const on = i === sel;
            return (
              <button
                key={x.planet}
                type="button"
                onClick={() => setSel(i)}
                className={`press flex w-[84px] shrink-0 flex-col items-center dgap-4 r-card dpy-10 ${on ? "bg-ink text-paper" : "hair bg-card text-ink"}`}
              >
                <PixelPlanet planet={x.planet} size={36} />
                <span className="text-[12px] font-medium">{x.planet}</span>
                <span className={`text-[10px] ${on ? "text-paper/70" : "text-muted"}`}>
                  {x.sign.slice(0, 3)} {Math.floor(x.deg)}°{x.retro ? " R" : ""}
                </span>
              </button>
            );
          })}
        </div>
      </Section>

      <section className="dpx-14">
        <div key={p.planet} className="rise hair r-lg bg-card dp-14">
          <div className="flex items-center justify-between">
            <div className="text-[19px] font-semibold tracking-[-0.3px]">{p.planet}</div>
            <button type="button" className="press flex dsz-36 items-center justify-center r-pill bg-chip" aria-label={`Open ${p.planet}`}>
              <ArrowUpRight size={18} />
            </button>
          </div>
          <div className="dmt-10 grid grid-cols-3 gap-[3px]">
            {[
              ["Sign", p.sign],
              ["House", `${p.house}`],
              ["Star", p.nakshatra],
            ].map(([k, v], i) => (
              <div
                key={k}
                className="min-w-0 bg-chip dpx-8 dpy-8"
                style={{ borderRadius: `${rs(i === 0 ? 18 : 8)} ${rs(i === 2 ? 18 : 8)} ${rs(i === 2 ? 18 : 8)} ${rs(i === 0 ? 18 : 8)}` }}
              >
                <Eyebrow>{k}</Eyebrow>
                <div className="dmt-2 truncate text-[13px] font-medium">{v}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <Section title="Core">
        <div className="grid grid-cols-3 gap-[var(--gap)]">
          {core.map((f) => (
            <button key={f.id} type="button" className="press hair r-card flex flex-col items-start dgap-10 bg-card dp-10 text-left">
              <Badge icon={f.icon} size={34} />
              <span className="text-[11.5px] font-medium leading-4">{f.title}</span>
            </button>
          ))}
        </div>
      </Section>
    </div>
  );
}
