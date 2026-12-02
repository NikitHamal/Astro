import { useState } from "react";
import { Extras } from "../dasha/Extras";
import { CHARA, SIGN_NAMES } from "../dasha/systems";
import { polar } from "../lib/geo";
import { Frame, Label, Rung, RungList } from "./kit";
import { NOW, at } from "./data";

const S = 320;
const C = S / 2;
const R = 122;

/** Jaimini sign aspects: movable aspect fixed (not the next), fixed aspect movable (not the previous), dual aspect dual. */
export const aspects = (i: number): number[] => {
  const k = i % 3;
  return Array.from({ length: 12 }, (_, j) => j).filter((j) => {
    if (j === i) return false;
    const m = j % 3;
    if (k === 0) return m === 1 && j !== (i + 1) % 12;
    if (k === 1) return m === 0 && j !== (i + 11) % 12;
    return m === 2;
  });
};

/** Drig: the twelve signs on a ring; tap one and its aspects light up as chords. */
export function Drig2() {
  const now = at(CHARA, NOW);
  const [sel, setSel] = useState(SIGN_NAMES.indexOf(now.key));
  const hits = aspects(sel);
  const [sx, sy] = polar(C, C, R, sel * 30 + 15);

  return (
    <Frame title="Drig">
      <div className="hair r-lg bg-card dp-9">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          <circle cx={C} cy={C} r={R} fill="none" stroke="var(--line)" />
          {hits.map((j) => {
            const [x, y] = polar(C, C, R, j * 30 + 15);
            return <path key={`${sel}-${j}`} d={`M${sx},${sy}Q${C},${C} ${x},${y}`} fill="none" stroke="var(--ink)" strokeWidth={1.6} className="rise" />;
          })}
          {SIGN_NAMES.map((name, i) => {
            const [x, y] = polar(C, C, R, i * 30 + 15);
            const on = i === sel;
            const hit = hits.includes(i);
            const run = name === now.key;
            return (
              <g key={name} onClick={() => setSel(i)} className="cursor-pointer">
                <circle cx={x} cy={y} r={on ? 21 : 17} fill={on ? "var(--ink)" : hit ? "var(--chip)" : "var(--card)"} stroke={run ? "var(--ink)" : "var(--line)"} strokeWidth={run ? 2.2 : 1.2} style={{ transition: "r 200ms" }} />
                <text x={x} y={y} textAnchor="middle" dominantBaseline="middle" fontSize={9.5} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"}>{name.slice(0, 3)}</text>
              </g>
            );
          })}
          <text x={C} y={C - 2} textAnchor="middle" fontSize={15} fontWeight={600} fill="var(--ink)">{SIGN_NAMES[sel]}</text>
          <text x={C} y={C + 14} textAnchor="middle" fontSize={10} fill="var(--muted)">{hits.length} aspects</text>
        </svg>
      </div>
      <Label>Aspects</Label>
      <div className="flex flex-wrap gap-[3px]">
        {hits.map((j) => (
          <button key={j} type="button" onClick={() => setSel(j)} className="press r-pill bg-chip dpx-13 dpy-7 text-[12px] font-medium">
            {SIGN_NAMES[j]}
          </button>
        ))}
      </div>
      <RungList>
        <Rung seg={CHARA.find((s) => s.key === SIGN_NAMES[sel])!} />
      </RungList>
      <Extras id="drig" sel={SIGN_NAMES[sel]} />
    </Frame>
  );
}
