import { useMemo, useState } from "react";
import { seeded } from "../lib/geo";
import { Card, LabShell, Seg } from "./Kit";
import { rs } from "../lib/rs";

const DAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
/** Rahu kaal start slot (two-hour columns) for each weekday. */
const RAHU = [3, 7, 6, 6, 5, 4, 8];
const ACTS = ["Travel", "Business", "Wedding", "Study"] as const;
const hour = (slot: number) => `${String(slot * 2).padStart(2, "0")}:00`;

function build(act: number) {
  const rnd = seeded(act * 131 + 7);
  return DAYS.map((_, d) =>
    Array.from({ length: 12 }, (_, s) => {
      const day = s >= 2 && s <= 10 ? 45 : 15;
      const v = day + rnd() * 50 - (s === RAHU[d] ? 40 : 0) + (s === 5 ? 12 : 0);
      return Math.max(0, Math.min(100, Math.round(v)));
    }),
  );
}

const tint = (v: number) => (v >= 60 ? `color-mix(in srgb, var(--pos) ${Math.round(v * 0.9)}%, var(--chip))` : v <= 28 ? `color-mix(in srgb, var(--neg) ${70 - v}%, var(--chip))` : "var(--chip)");

export function MuhurtaHeat() {
  const [act, setAct] = useState(0);
  const grid = useMemo(() => build(act), [act]);
  const best = useMemo(() => {
    let b = { d: 0, s: 0, v: -1 };
    grid.forEach((row, d) => row.forEach((v, s) => v > b.v && (b = { d, s, v })));
    return b;
  }, [grid]);
  const [sel, setSel] = useState<[number, number] | null>(null);
  const cur = sel ?? [best.d, best.s];
  const v = grid[cur[0]][cur[1]];

  return (
    <LabShell title="Muhurta">
      <Seg value={act} onChange={(n) => { setAct(n); setSel(null); }} small options={ACTS.map((a, i) => ({ value: i, label: a }))} />
      <Card className="dpx-9">
        <div className="dmb-6 flex dpl-29 text-[9.5px] text-muted tnum">
          {[0, 3, 6, 9].map((s) => (
            <span key={s} style={{ width: `${(3 / 12) * 100}%` }}>
              {hour(s)}
            </span>
          ))}
        </div>
        <div className="flex flex-col gap-[3px]">
          {grid.map((row, d) => (
            <div key={DAYS[d]} className="flex items-center dgap-6">
              <span className="w-7 text-[10px] text-muted">{DAYS[d]}</span>
              <div className="grid flex-1 grid-cols-12 gap-[3px]">
                {row.map((val, s) => {
                  const on = cur[0] === d && cur[1] === s;
                  return (
                    <button
                      key={s}
                      type="button"
                      onClick={() => setSel([d, s])}
                      className="dh-29 transition-[border-radius,transform] duration-200"
                      style={{ background: tint(val), borderRadius: rs(on ? 12 : 5), outline: on ? "2px solid var(--ink)" : "none", outlineOffset: 1, transform: on ? "scale(1.12)" : "none" }}
                      aria-label={`${DAYS[d]} ${hour(s)}, ${val}`}
                    />
                  );
                })}
              </div>
            </div>
          ))}
        </div>
      </Card>
      <Card className="flex items-center dgap-13">
        <div className="flex size-16 items-center justify-center rounded-[calc(18px*var(--rs))] text-[19px] font-semibold tnum" style={{ background: tint(v), color: v >= 60 ? "var(--bg)" : "var(--ink)" }}>
          {v}
        </div>
        <div className="min-w-0 flex-1">
          <div className="text-[13.5px] font-semibold">
            {DAYS[cur[0]]}, {hour(cur[1])} to {hour(cur[1] + 1)}
          </div>
          <div className="text-[11px] text-muted">{cur[1] === RAHU[cur[0]] ? "Rahu kaal falls here" : v >= 60 ? "A favourable window" : v <= 28 ? "Better avoided" : "Acceptable"}</div>
        </div>
        <button type="button" onClick={() => setSel([best.d, best.s])} className="press dh-32 r-pill bg-ink dpx-13 text-[11px] font-medium text-paper">
          Best
        </button>
      </Card>
    </LabShell>
  );
}
