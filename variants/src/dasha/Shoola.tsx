import { Extras } from "./Extras";
import { useMemo, useState } from "react";
import { Card, Label, Pair, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { BIRTH, NOW, SHOOLA, SHOOLA_ITEMS, SHOOLA_SIGNS, divide } from "./systems";
import { rs } from "../lib/rs";

const AGE = Math.floor((NOW - BIRTH) / 12);

/** A life as 108 squares, nine per sign, one per year. Afflicted signs are marked in red. */
export function Shoola() {
  const [sel, setSel] = useState(Math.floor(AGE / 9));
  const seg = SHOOLA[sel];
  const subs = useMemo(() => divide(seg, SHOOLA_ITEMS), [seg]);
  const next = SHOOLA.find((s) => SHOOLA_SIGNS.includes(s.label) && s.start > NOW);

  return (
    <Shell title="Shoola Dasha">
      <Card>
        <div className="flex flex-col gap-[3px]">
          {SHOOLA.map((s, row) => {
            const bad = SHOOLA_SIGNS.includes(s.label);
            const on = row === sel;
            return (
              <button key={s.key} type="button" onClick={() => setSel(row)} className="press flex items-center dgap-7 text-left">
                <span className={`w-9 shrink-0 text-[10px] ${on ? "font-semibold text-ink" : "text-muted"}`}>{s.label.slice(0, 3)}</span>
                <span className="grid flex-1 grid-cols-9 gap-[3px]">
                  {Array.from({ length: 9 }, (_, k) => {
                    const age = row * 9 + k;
                    const past = age < AGE;
                    const here = age === AGE;
                    const bg = past ? (bad ? "var(--neg)" : "var(--ink)") : bad ? "var(--neg-wash)" : "var(--chip)";
                    return (
                      <span
                        key={k}
                        className="aspect-[1.25] transition-[border-radius] duration-300"
                        style={{
                          background: here ? "var(--card)" : bg,
                          border: here ? "3px solid var(--ink)" : "none",
                          borderRadius: rs(on ? 9 : 5),
                          opacity: on || sel === -1 ? 1 : 0.85,
                        }}
                      />
                    );
                  })}
                </span>
              </button>
            );
          })}
        </div>
        <div className="dmt-9 flex dgap-6">
          <Pair k="Age" v={AGE} />
          <Pair k="Next shoola" v={next ? `${next.label.slice(0, 3)}, age ${Math.floor((next.start - BIRTH) / 12)}` : "None"} />
        </div>
      </Card>
      <Label right={<span className="normal-case tracking-normal tnum">{fullDate(seg.start)}</span>}>{seg.label} antars</Label>
      <div key={seg.key} className="rise">
        <RowCard segs={subs} span={seg.end - seg.start} />
      </div>
      <Extras id="shoola" sel={seg.label} />
    </Shell>
  );
}
