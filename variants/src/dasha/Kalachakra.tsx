import { Extras } from "./Extras";
import { Sparkles } from "lucide-react";
import { useMemo, useState } from "react";
import { Card, Label, Pair, Seg, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { APASAVYA, APASAVYA_ITEMS, NOW, SAVYA, SAVYA_ITEMS, at, divide, yearsLabel } from "./systems";
import { rs } from "../lib/rs";

/** Snake path through a 3 x 3 board: row, column for each step. */
const PATH: [number, number][] = [[0, 0], [0, 1], [0, 2], [1, 2], [1, 1], [1, 0], [2, 0], [2, 1], [2, 2]];

export function Kalachakra() {
  const [mode, setMode] = useState<"savya" | "apasavya">("savya");
  const segs = mode === "savya" ? SAVYA : APASAVYA;
  const items = mode === "savya" ? SAVYA_ITEMS : APASAVYA_ITEMS;
  const now = at(segs, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = segs.find((s) => s.key === sel) ?? now;
  const subs = useMemo(() => divide(seg, items), [seg, items]);

  const pick = (m: "savya" | "apasavya") => {
    setMode(m);
    setSel(at(m === "savya" ? SAVYA : APASAVYA, NOW).key);
  };
  const line = PATH.map(([r, c]) => `${(c + 0.5) * 100},${(r + 0.5) * 100}`).join(" ");

  return (
    <Shell title="Kalachakra Dasha">
      <Seg
        value={mode}
        onChange={pick}
        options={[
          { value: "savya", label: "Savya" },
          { value: "apasavya", label: "Apasavya" },
        ]}
      />
      <Card className="dp-7">
        <div className="relative">
          <svg viewBox="0 0 300 300" preserveAspectRatio="none" className="absolute inset-0 size-full">
            <polyline points={line} fill="none" stroke="var(--line)" strokeWidth={3} strokeLinejoin="round" vectorEffect="non-scaling-stroke" />
          </svg>
          <div className="relative grid grid-cols-3 grid-rows-3">
            {segs.map((s, i) => {
              const [r, c] = PATH[i];
              const on = s.key === seg.key;
              const run = s.key === now.key;
              return (
                <div key={s.key} className="aspect-square dp-6" style={{ gridRow: r + 1, gridColumn: c + 1 }}>
                  <button
                    type="button"
                    onClick={() => setSel(s.key)}
                    className={`press relative flex size-full flex-col items-center justify-center transition-[background-color,border-radius] duration-300 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                    style={{ borderRadius: rs(on ? 28 : 16), outline: run && !on ? "2px solid var(--ink)" : "none", outlineOffset: -2 }}
                  >
                    <span className={`absolute left-2.5 top-1.5 font-grotesk text-[10px] font-bold ${on ? "text-paper/60" : "text-muted"}`}>{i + 1}</span>
                    <span className="text-[11.5px] font-medium">{s.label.slice(0, 3)}</span>
                    <span className={`text-[10px] tnum ${on ? "text-paper/70" : "text-muted"}`}>{s.years}y</span>
                    {run && <Sparkles size={13} className="absolute right-2 top-2" fill="currentColor" />}
                  </button>
                </div>
              );
            })}
          </div>
        </div>
        <div className="dmt-4 flex dgap-6 dp-7">
          <Pair k="Sign" v={seg.label} />
          <Pair k="Starts" v={fullDate(seg.start)} />
          <Pair k="Length" v={yearsLabel(seg.end - seg.start)} />
        </div>
      </Card>
      <Label>{seg.label} antars</Label>
      <div key={`${mode}-${seg.key}`} className="rise">
        <RowCard segs={subs} span={seg.end - seg.start} />
      </div>
      <Extras id="kalachakra" sel={seg.label} />
    </Shell>
  );
}
