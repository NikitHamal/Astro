import { useState } from "react";
import { Extras } from "../dasha/Extras";
import { BIRTH, SIGN_NAMES } from "../dasha/systems";
import { arc, polar } from "../lib/geo";
import { Card, Frame, Rung, RungList, Scrub } from "./kit";
import { NOW } from "./data";

const S = 320;
const C = S / 2;
const RINGS = [
  { name: "Lagna", start: 11, r0: 50, r1: 78 },
  { name: "Moon", start: 6, r0: 82, r1: 110 },
  { name: "Sun", start: 8, r0: 114, r1: 142 },
];

/** Sudarshana: three wheels turn together; the sign under the top spoke is the year's sign for each. */
export function Sudarshana2() {
  const [age, setAge] = useState(Math.floor((NOW - BIRTH) / 12));
  const yr = (start: number) => (start + age) % 12;
  const segs = RINGS.map((r) => ({ key: r.name, label: `${r.name}: ${SIGN_NAMES[yr(r.start)]}`, years: 1, start: BIRTH + age * 12, end: BIRTH + age * 12 + 12, planet: undefined }));

  return (
    <Frame title="Sudarshana">
      <Card>
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          {RINGS.map((ring) => {
            const rot = -(yr(ring.start) * 30 + 15);
            return (
              <g key={ring.name} style={{ transform: `rotate(${rot}deg)`, transformOrigin: `${C}px ${C}px`, transition: "transform 600ms cubic-bezier(0.2,0,0,1)" }}>
                {SIGN_NAMES.map((n, i) => {
                  const idx = (ring.start + i) % 12;
                  const [lx, ly] = polar(C, C, (ring.r0 + ring.r1) / 2, i * 30 + 15);
                  const on = i === age % 12;
                  return (
                    <g key={n}>
                      <path d={arc(C, C, ring.r0, ring.r1, i * 30 + 0.8, i * 30 + 29.2)} fill={on ? "var(--ink)" : "var(--chip)"} style={{ transition: "fill 300ms" }} />
                      <g transform={`rotate(${-rot} ${lx} ${ly})`} style={{ transition: "transform 600ms cubic-bezier(0.2,0,0,1)" }}>
                        <text x={lx} y={ly} textAnchor="middle" dominantBaseline="middle" fontSize={9} fontWeight={500} fill={on ? "var(--bg)" : "var(--ink)"}>
                          {SIGN_NAMES[idx].slice(0, 3)}
                        </text>
                      </g>
                    </g>
                  );
                })}
              </g>
            );
          })}
          <line x1={C} y1={C - 150} x2={C} y2={C - 46} stroke="var(--ink)" strokeWidth={2} />
          <path d={`M${C - 7},${C - 156}L${C + 7},${C - 156}L${C},${C - 144}Z`} fill="var(--ink)" />
          <text x={C} y={C - 2} textAnchor="middle" fontSize={22} fontWeight={600} fill="var(--ink)">{age}</text>
          <text x={C} y={C + 14} textAnchor="middle" fontSize={10} fill="var(--muted)">age</text>
        </svg>
        <div className="dmt-7">
          <Scrub min={0} max={119} value={age} onChange={setAge} left="0" right="120" />
        </div>
      </Card>
      <RungList>
        {segs.map((s) => (
          <Rung key={s.key} seg={s} t={BIRTH + age * 12 + 1} trail={<span className="text-[10.5px] text-muted">{["Self", "Mind", "Vitality"][segs.indexOf(s)]}</span>} />
        ))}
      </RungList>
      <Extras id="sudarshana" sel={String(age)} />
    </Frame>
  );
}
