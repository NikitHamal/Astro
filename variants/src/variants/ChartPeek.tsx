import { useState } from "react";
import { PLACEMENTS, SIGNS, houseSign } from "../data";
import { Section } from "./ui";

const S = 300;
const M = S / 2;
const Q = S / 4;

/** Anchor point of each house in a North Indian chart, house 1 at the top diamond. */
const ANCHORS: [number, number][] = [
  [M, Q * 0.9], [Q, Q * 0.45], [Q * 0.45, Q], [Q * 0.9, M], [Q * 0.45, Q * 3],
  [Q, Q * 3.55], [M, Q * 3.1], [Q * 3, Q * 3.55], [Q * 3.55, Q * 3], [Q * 3.1, M],
  [Q * 3.55, Q], [Q * 3, Q * 0.45],
];

/** H. Chart peek: the birth chart inline, any house opens its placements. */
export function ChartPeek() {
  const [house, setHouse] = useState(1);
  const inHouse = PLACEMENTS.filter((p) => p.house === house);
  const ascIdx = SIGNS.indexOf("Pisces");

  return (
    <div className="flex flex-col dgap-16 dpb-25">
      <section className="dpx-13">
        <div className="hair r-lg bg-card dp-9">
          <svg viewBox={`0 0 ${S} ${S}`} className="mx-auto block w-full max-w-[340px]">
            <rect x={1} y={1} width={S - 2} height={S - 2} fill="none" stroke="var(--line)" strokeWidth={1.5} />
            <path d={`M1 1L${S - 1} ${S - 1}M${S - 1} 1L1 ${S - 1}M${M} 1L${S - 1} ${M}L${M} ${S - 1}L1 ${M}Z`} fill="none" stroke="var(--line)" strokeWidth={1.5} />
            {ANCHORS.map(([x, y], i) => {
              const h = i + 1;
              const here = PLACEMENTS.filter((p) => p.house === h);
              const on = h === house;
              const signNo = ((ascIdx + i) % 12) + 1;
              return (
                <g key={h} onClick={() => setHouse(h)} className="cursor-pointer">
                  <circle cx={x} cy={y} r={on ? 24 : 0} fill="var(--ink)" />
                  <text x={x} y={y - (here.length ? 8 : 0)} textAnchor="middle" fontSize={10} fill={on ? "var(--bg)" : "var(--muted)"} fontFamily="Space Grotesk">
                    {signNo}
                  </text>
                  {here.length > 0 && (
                    <text x={x} y={y + 6} textAnchor="middle" fontSize={11} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"} fontFamily="Space Grotesk">
                      {here.map((p) => p.abbr).join(" ")}
                    </text>
                  )}
                </g>
              );
            })}
          </svg>
        </div>
      </section>

      <Section title={`House ${house}, ${houseSign(house)}`}>
        <div className="hair r-card overflow-hidden bg-card">
          {inHouse.length === 0 ? (
            <div className="dpx-13 dpy-11 text-[11.5px] text-body">Empty</div>
          ) : (
            inHouse.map((p, i) => (
              <div key={p.planet} className={`flex items-center dgap-9 dpx-13 dpy-9 ${i < inHouse.length - 1 ? "border-b border-line" : ""}`}>
                <span className="flex size-8 items-center justify-center rounded-full bg-chip font-grotesk text-[10px] font-bold">{p.abbr}</span>
                <span className="flex-1 text-[11.5px] font-medium">{p.planet}{p.retro ? " (R)" : ""}</span>
                <span className="text-[11px] text-body tnum">{p.deg.toFixed(1)}°</span>
              </div>
            ))
          )}
        </div>
      </Section>

      <div className="noscroll flex dgap-6 overflow-x-auto dpx-13">
        {Array.from({ length: 12 }, (_, i) => i + 1).map((h) => (
          <button
            key={h}
            type="button"
            onClick={() => setHouse(h)}
            className={`press flex dsz-32 shrink-0 items-center justify-center r-pill text-[11px] font-medium tnum ${h === house ? "bg-ink text-paper" : "bg-chip text-ink"}`}
          >
            {h}
          </button>
        ))}
      </div>
    </div>
  );
}
