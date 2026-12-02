import { Extras } from "./Extras";
import { Pause, Play } from "lucide-react";
import { useEffect, useState } from "react";
import { Card, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { NARAYANA, NARAYANA_ITEMS, NOW, at, divide, yearsLabel } from "./systems";
import { rs } from "../lib/rs";

/** South Indian layout: sign to row, column. */
export const POS: Record<string, [number, number]> = {
  Pisces: [0, 0], Aries: [0, 1], Taurus: [0, 2], Gemini: [0, 3],
  Cancer: [1, 3], Leo: [2, 3], Virgo: [3, 3], Libra: [3, 2],
  Scorpio: [3, 1], Sagittarius: [3, 0], Capricorn: [2, 0], Aquarius: [1, 0],
};

/** The sign board. Play walks the token through the sequence, one sign at a time. */
export function Narayana() {
  const now = at(NARAYANA, NOW);
  const [i, setI] = useState(NARAYANA.indexOf(now));
  const [play, setPlay] = useState(false);
  const seg = NARAYANA[i];

  useEffect(() => {
    if (!play) return;
    const id = window.setInterval(() => setI((n) => (n + 1) % NARAYANA.length), 900);
    return () => window.clearInterval(id);
  }, [play]);

  return (
    <Shell title="Narayana Dasha">
      <Card className="dp-7">
        <div className="grid grid-cols-4 grid-rows-4 dgap-4">
          {NARAYANA.map((s, n) => {
            const [r, c] = POS[s.label];
            const on = n === i;
            const run = s === now;
            return (
              <button
                key={s.key}
                type="button"
                onClick={() => {
                  setPlay(false);
                  setI(n);
                }}
                className={`press relative flex aspect-square flex-col items-center justify-center transition-[background-color,border-radius] duration-300 ${on ? "bg-ink text-paper" : n < i ? "bg-sunken text-muted" : "bg-chip text-ink"}`}
                style={{ gridRow: r + 1, gridColumn: c + 1, borderRadius: rs(on ? 26 : 14), outline: run && !on ? "2px solid var(--ink)" : "none", outlineOffset: -2 }}
              >
                <span className={`absolute left-2 top-1.5 font-grotesk text-[10px] font-bold ${on ? "text-paper/60" : "text-muted"}`}>{n + 1}</span>
                <span className="text-[11.5px] font-medium">{s.label.slice(0, 3)}</span>
                <span className={`text-[10px] tnum ${on ? "text-paper/70" : "text-muted"}`}>{s.years}y</span>
              </button>
            );
          })}
          <div className="flex flex-col items-center justify-center rounded-[calc(18px*var(--rs))] bg-card dp-7 text-center" style={{ gridRow: "2 / span 2", gridColumn: "2 / span 2" }}>
            <div className="text-[17px] font-semibold leading-6 tracking-[-0.3px]">{seg.label}</div>
            <div className="text-[11px] text-muted tnum">
              {fullDate(seg.start)} - {fullDate(seg.end)}
            </div>
            <div className="dmt-2 text-[11px] font-medium tnum">{yearsLabel(seg.end - seg.start)}</div>
            <button
              type="button"
              onClick={() => setPlay((p) => !p)}
              className="press dmt-7 flex dh-32 items-center dgap-6 r-pill bg-ink dpx-16 text-[11.5px] font-medium text-paper"
            >
              {play ? <Pause size={14} fill="currentColor" /> : <Play size={14} fill="currentColor" />}
              {play ? "Pause" : "Play"}
            </button>
          </div>
        </div>
      </Card>
      <div key={seg.key} className="rise">
        <RowCard segs={divide(seg, NARAYANA_ITEMS)} span={seg.end - seg.start} />
      </div>
      <Extras id="narayana" sel={seg.label} />
    </Shell>
  );
}
