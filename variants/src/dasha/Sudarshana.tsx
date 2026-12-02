import { Extras } from "./Extras";
import { useState } from "react";
import { PLACEMENTS } from "../data";
import { arc, polar } from "../lib/geo";
import { Card, Shell } from "./Kit";
import { BIRTH, NOW, SIGN_NAMES } from "./systems";

const RINGS = [
  { name: "Lagna", base: 11, r0: 112, r1: 150 },
  { name: "Moon", base: 6, r0: 74, r1: 110 },
  { name: "Sun", base: 8, r0: 36, r1: 72 },
];
const S = 320;
const C = S / 2;
const GOOD = ["Jupiter", "Venus", "Mercury", "Moon"];

const occupants = (sign: number) => PLACEMENTS.filter((p) => SIGN_NAMES.indexOf(p.sign) === sign);

/** Three wheels read at once; one age moves a spoke across all of them. */
export function Sudarshana() {
  const [age, setAge] = useState(Math.floor((NOW - BIRTH) / 12));
  const h = age % 12;

  const reading = RINGS.map((r) => {
    const sign = (r.base + h) % 12;
    const occ = occupants(sign);
    const good = occ.filter((p) => GOOD.includes(p.planet)).length;
    const bad = occ.length - good;
    const net = good - bad;
    return { ...r, sign, occ, net, verdict: occ.length === 0 ? "Neutral" : net > 0 ? "Supportive" : net < 0 ? "Testing" : "Mixed" };
  });
  const score = reading.reduce((n, r) => n + r.net, 0);

  return (
    <Shell title="Sudarshana Chakra">
      <Card className="dp-7">
        <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
          {RINGS.map((r) =>
            Array.from({ length: 12 }, (_, i) => {
              const a0 = i * 30;
              const on = i === h;
              const sign = (r.base + i) % 12;
              const [x, y] = polar(C, C, (r.r0 + r.r1) / 2, a0 + 15);
              const occ = occupants(sign);
              return (
                <g key={`${r.name}-${i}`}>
                  <path d={arc(C, C, r.r0, r.r1, a0 + 0.6, a0 + 29.4)} fill={on ? "var(--ink)" : "var(--chip)"} style={{ transition: "fill 250ms" }} />
                  <text x={x} y={occ.length ? y - 4 : y} textAnchor="middle" dominantBaseline="middle" fontSize={r.r1 > 100 ? 10 : 9} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"}>
                    {SIGN_NAMES[sign].slice(0, 3)}
                  </text>
                  {occ.length > 0 && (
                    <text x={x} y={y + 7} textAnchor="middle" dominantBaseline="middle" fontSize={8} fill={on ? "var(--bg)" : "var(--muted)"}>
                      {occ.map((p) => p.abbr).join("").slice(0, 6)}
                    </text>
                  )}
                </g>
              );
            }),
          )}
          <text x={C} y={C - 2} textAnchor="middle" dominantBaseline="middle" fontSize={22} fontWeight={600} fill="var(--ink)" className="tnum">
            {age}
          </text>
          <text x={C} y={C + 15} textAnchor="middle" fontSize={9} fill="var(--muted)">
            AGE
          </text>
        </svg>
        <div className="flex items-center dgap-7 dpx-7 dpb-7">
          <button type="button" onClick={() => setAge((a) => Math.max(0, a - 1))} className="press dsz-36 r-pill bg-chip text-[15.5px]" aria-label="Younger">
            -
          </button>
          <input type="range" min={0} max={95} value={age} onChange={(e) => setAge(Number(e.target.value))} aria-label="Age" />
          <button type="button" onClick={() => setAge((a) => Math.min(95, a + 1))} className="press dsz-36 r-pill bg-chip text-[15.5px]" aria-label="Older">
            +
          </button>
        </div>
      </Card>

      <Card pad={false} className="overflow-hidden">
        {reading.map((r, i) => (
          <div key={r.name} className={`flex items-center dgap-9 dpx-13 dpy-9 ${i < 2 ? "border-b border-line" : ""}`}>
            <div className="w-14 text-[11px] text-muted">{r.name}</div>
            <div className="min-w-0 flex-1">
              <div className="text-[12.5px] font-medium">
                House {h + 1}, {SIGN_NAMES[r.sign]}
              </div>
              <div className="truncate text-[10px] text-muted">{r.occ.length ? r.occ.map((p) => p.planet).join(", ") : "Empty"}</div>
            </div>
            <span
              className="r-pill dpx-7 dpy-4 text-[10px] font-medium"
              style={{
                background: r.net > 0 ? "var(--pos-wash)" : r.net < 0 ? "var(--neg-wash)" : "var(--chip)",
                color: r.net > 0 ? "var(--pos)" : r.net < 0 ? "var(--neg)" : "var(--ink)",
              }}
            >
              {r.verdict}
            </span>
          </div>
        ))}
      </Card>
      <div className="rounded-2xl dp-13 text-[12.5px] font-medium" style={{ background: score > 0 ? "var(--pos-wash)" : score < 0 ? "var(--neg-wash)" : "var(--chip)" }}>
        {score > 0 ? "A supportive year" : score < 0 ? "A testing year" : "A steady year"}
      </div>
      <Extras id="sudarshana" sel={String(age)} />
    </Shell>
  );
}
