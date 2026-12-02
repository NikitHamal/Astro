import { Extras } from "./Extras";
import { useState } from "react";
import { PLACEMENTS } from "../data";
import { polar } from "../lib/geo";
import { Card, Label, Shell } from "./Kit";
import { CHARA, NOW, SIGN_NAMES, at } from "./systems";

/** Jaimini sign aspects. Movable signs see fixed ones but the next; fixed see movable but the previous; duals see duals. */
export function aspects(i: number): number[] {
  const kind = i % 3;
  const out: number[] = [];
  for (let j = 0; j < 12; j++) {
    if (j === i) continue;
    const jk = j % 3;
    if (kind === 0 && jk === 1 && j !== (i + 1) % 12) out.push(j);
    if (kind === 1 && jk === 0 && j !== (i + 11) % 12) out.push(j);
    if (kind === 2 && jk === 2) out.push(j);
  }
  return out;
}

const S = 320;
const C = S / 2;
const R = 112;
const KIND = ["Movable", "Fixed", "Dual"];

export function Drig() {
  const now = at(CHARA, NOW);
  const [sel, setSel] = useState(SIGN_NAMES.indexOf(now.label));
  const sees = aspects(sel);
  const seenBy = [...Array(12).keys()].filter((j) => aspects(j).includes(sel));
  const occupants = (i: number) => PLACEMENTS.filter((p) => SIGN_NAMES.indexOf(p.sign) === i).map((p) => p.abbr);

  return (
    <Shell title="Drig Dasha">
      <div className="noscroll -mx-4 flex dgap-6 overflow-x-auto dpx-13">
        {CHARA.map((s) => {
          const on = SIGN_NAMES.indexOf(s.label) === sel;
          return (
            <button
              key={s.key}
              type="button"
              onClick={() => setSel(SIGN_NAMES.indexOf(s.label))}
              className={`press shrink-0 r-pill dpx-11 dpy-7 text-[11px] font-medium ${on ? "bg-ink text-paper" : s === now ? "bg-chip outline outline-2 -outline-offset-2 outline-ink" : "bg-chip"}`}
            >
              {s.label.slice(0, 3)} <span className="opacity-60 tnum">{s.years}</span>
            </button>
          );
        })}
      </div>
      <Card className="dp-7">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          <circle cx={C} cy={C} r={R} fill="none" stroke="var(--line)" />
          {sees.map((j) => {
            const [x1, y1] = polar(C, C, R, sel * 30);
            const [x2, y2] = polar(C, C, R, j * 30);
            return <path key={j} d={`M${x1},${y1}Q${C},${C} ${x2},${y2}`} fill="none" stroke="var(--ink)" strokeWidth={1.6} className="rise" />;
          })}
          {SIGN_NAMES.map((n, i) => {
            const [x, y] = polar(C, C, R, i * 30);
            const [lx, ly] = polar(C, C, R + 28, i * 30);
            const on = i === sel;
            const hit = sees.includes(i);
            const occ = occupants(i).join(" ");
            return (
              <g key={n} onClick={() => setSel(i)} className="cursor-pointer">
                <circle cx={x} cy={y} r={on ? 17 : 13} fill={on ? "var(--ink)" : hit ? "var(--card)" : "var(--chip)"} stroke={hit ? "var(--ink)" : "none"} strokeWidth={2} style={{ transition: "r 250ms" }} />
                <text x={x} y={y} textAnchor="middle" dominantBaseline="middle" fontSize={on ? 11 : 10} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"}>
                  {n.slice(0, 2)}
                </text>
                <text x={lx} y={ly} textAnchor="middle" dominantBaseline="middle" fontSize={9} fill="var(--muted)">
                  {occ}
                </text>
              </g>
            );
          })}
          <text x={C} y={C - 6} textAnchor="middle" fontSize={20} fontWeight={600} fill="var(--ink)">
            {SIGN_NAMES[sel]}
          </text>
          <text x={C} y={C + 14} textAnchor="middle" fontSize={12} fill="var(--muted)">
            {KIND[sel % 3]}
          </text>
        </svg>
      </Card>
      <div className="flex dgap-6">
        {[
          ["Sees", sees],
          ["Seen by", seenBy],
        ].map(([k, list]) => (
          <div key={k as string} className="min-w-0 flex-1 rounded-2xl bg-chip dp-9">
            <Label>{k as string}</Label>
            <div className="flex flex-wrap dgap-4">
              {(list as number[]).map((j) => (
                <button key={j} type="button" onClick={() => setSel(j)} className="press r-pill bg-card dpx-7 dpy-4 text-[10px] font-medium">
                  {SIGN_NAMES[j].slice(0, 3)}
                </button>
              ))}
            </div>
          </div>
        ))}
      </div>
      <Extras id="drig" sel={SIGN_NAMES[sel]} />
    </Shell>
  );
}
