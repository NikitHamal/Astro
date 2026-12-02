import { Extras } from "./Extras";
import { useMemo, useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { Card, Label, Pair, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { ASHT, ASHT_ITEMS, NOW, at, divide, yearsLabel } from "./systems";
import { rs } from "../lib/rs";

/** Planet dock: bar height is the planet's years in the 108-year cycle. */
export function Ashtottari() {
  const now = at(ASHT, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = ASHT.find((s) => s.key === sel)!;
  const subs = useMemo(() => divide(seg, ASHT_ITEMS), [seg]);
  const max = 21;

  return (
    <Shell title="Ashtottari Dasha">
      <Card>
        <div className="flex h-[210px] items-end gap-[3px]">
          {ASHT.map((s) => {
            const on = s.key === sel;
            const run = s.key === now.key;
            return (
              <button
                key={s.key}
                type="button"
                onClick={() => setSel(s.key)}
                className={`press flex min-w-0 flex-1 flex-col items-center justify-between dpb-7 dpt-7 transition-[height,background-color,border-radius] duration-500 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                style={{ height: `${(s.years / max) * 100}%`, minHeight: 64, borderRadius: rs(on ? 22 : 12), outline: run && !on ? "2px solid var(--ink)" : "none", outlineOffset: -2 }}
              >
                <span className="font-grotesk text-[11px] font-bold tnum">{s.years}</span>
                <PixelPlanet planet={s.planet!} size={on ? 30 : 24} className="transition-all" />
              </button>
            );
          })}
        </div>
        <div className="dmt-9 flex dgap-6">
          <Pair k="Planet" v={seg.label} />
          <Pair k="Starts" v={fullDate(seg.start)} />
          <Pair k="Length" v={yearsLabel(seg.end - seg.start)} />
        </div>
      </Card>
      <Label>{seg.label} antars</Label>
      <div key={sel} className="rise">
        <RowCard segs={subs} span={seg.end - seg.start} />
      </div>
      <Extras id="ashtottari" sel={sel} />
    </Shell>
  );
}
