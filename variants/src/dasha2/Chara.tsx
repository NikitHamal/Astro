import { useMemo, useState } from "react";
import { Extras } from "../dasha/Extras";
import { CHARA, CHARA_ITEMS, SIGN_NAMES, divide, yearsLabel } from "../dasha/systems";
import { arc, polar } from "../lib/geo";
import { Dock, Facts, Frame, Label, Rung, RungList, fullDate } from "./kit";
import { NOW, at } from "./data";

const S = 320;
const C = S / 2;

/** Chara: the true zodiac, thirty degrees a sign. Each spoke grows with the years its sign rules. */
export function Chara2() {
  const now = at(CHARA, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = CHARA.find((s) => s.key === sel)!;
  const subs = useMemo(() => divide(seg, CHARA_ITEMS), [seg]);
  const max = 12;

  return (
    <Frame title="Chara">
      <div className="hair r-lg bg-card dp-9">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          {[0.25, 0.5, 0.75, 1].map((f) => (
            <circle key={f} cx={C} cy={C} r={52 + 98 * f} fill="none" stroke="var(--line)" strokeDasharray={f === 1 ? "" : "2 4"} />
          ))}
          {SIGN_NAMES.map((name, i) => {
            const s = CHARA.find((x) => x.key === name)!;
            const on = name === sel;
            const run = name === now.key;
            const r1 = 52 + 98 * (s.years / max);
            const [lx, ly] = polar(C, C, 162 - 2, i * 30 + 15);
            return (
              <g key={name} onClick={() => setSel(name)} className="cursor-pointer">
                <path d={arc(C, C, 52, r1, i * 30 + 1.5, i * 30 + 28.5)} fill={on ? "var(--ink)" : "var(--chip)"} stroke={run && !on ? "var(--ink)" : "none"} strokeWidth={2} style={{ transition: "fill 240ms" }} />
                <text x={lx} y={ly} textAnchor="middle" dominantBaseline="middle" fontSize={9.5} fontWeight={on ? 700 : 500} fill={on ? "var(--ink)" : "var(--muted)"}>
                  {name.slice(0, 3)}
                </text>
              </g>
            );
          })}
          <text x={C} y={C - 4} textAnchor="middle" fontSize={15} fontWeight={600} fill="var(--ink)">{seg.label}</text>
          <text x={C} y={C + 13} textAnchor="middle" fontSize={10} fill="var(--muted)">{seg.years}y</text>
        </svg>
      </div>
      <Facts items={[["Starts", fullDate(seg.start)], ["Ends", fullDate(seg.end)], ["Length", yearsLabel(seg.end - seg.start)]]} />
      <Label>{seg.label} antars</Label>
      <div key={sel} className="rise flex flex-col" style={{ gap: "var(--gap)" }}>
        <Dock items={subs.map((s) => ({ key: s.key, label: s.label.slice(0, 4), weight: s.end - s.start, sub: yearsLabel(s.end - s.start) }))} sel={at(subs, NOW).key} onSel={() => {}} height={56} />
        <RungList>
          {subs.map((s) => (
            <Rung key={s.key} seg={s} />
          ))}
        </RungList>
      </div>
      <Extras id="chara" sel={sel} />
    </Frame>
  );
}
