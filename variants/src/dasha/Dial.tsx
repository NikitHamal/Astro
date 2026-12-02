import type { ReactNode } from "react";
import { arc, polar } from "../lib/geo";

export type DialItem = { key: string; label: string; weight: number; sub?: string };

type Props = {
  items: DialItem[];
  sel: string;
  cur?: string;
  onSel: (key: string) => void;
  center?: ReactNode;
  /** Rotate so the selected slice sits under the pointer at twelve o'clock. */
  spin?: boolean;
};

const S = 320;
const C = S / 2;
const R1 = 150;
const R0 = 88;

/** A donut dial. Slice width follows weight; the selected slice is inked, the running one outlined. */
export function Dial({ items, sel, cur, onSel, center, spin = true }: Props) {
  const total = items.reduce((n, i) => n + i.weight, 0);
  let acc = 0;
  const slices = items.map((it) => {
    const a0 = (acc / total) * 360;
    acc += it.weight;
    return { it, a0, a1: (acc / total) * 360 };
  });
  const chosen = slices.find((s) => s.it.key === sel);
  const rot = spin && chosen ? -((chosen.a0 + chosen.a1) / 2) : 0;
  const ease = "transform 700ms cubic-bezier(0.2, 0, 0, 1)";

  return (
    <div className="relative mx-auto w-full max-w-[340px]">
      <svg viewBox={`0 0 ${S} ${S}`} className="block w-full">
        <g style={{ transform: `rotate(${rot}deg)`, transformOrigin: `${C}px ${C}px`, transition: ease }}>
          {slices.map(({ it, a0, a1 }) => {
            const on = it.key === sel;
            const run = it.key === cur;
            const mid = (a0 + a1) / 2;
            const [lx, ly] = polar(C, C, (R0 + R1) / 2 + (on ? 2 : 0), mid);
            const wide = a1 - a0 > 24;
            return (
              <g key={it.key} onClick={() => onSel(it.key)} className="cursor-pointer">
                <path
                  d={arc(C, C, R0, R1, a0 + 0.8, a1 - 0.8)}
                  fill={on ? "var(--ink)" : "var(--chip)"}
                  stroke={run && !on ? "var(--ink)" : "none"}
                  strokeWidth={2}
                  style={{ transition: "fill 300ms" }}
                />
                <g style={{ transform: `rotate(${-rot}deg)`, transformOrigin: `${lx}px ${ly}px`, transition: ease }}>
                  <text
                    x={lx}
                    y={wide && it.sub ? ly - 5 : ly}
                    textAnchor="middle"
                    dominantBaseline="middle"
                    fontSize={wide ? 11 : 10}
                    fontWeight={500}
                    fill={on ? "var(--bg)" : "var(--ink)"}
                  >
                    {wide ? it.label.slice(0, 7) : it.label.slice(0, 2)}
                  </text>
                  {wide && it.sub && (
                    <text x={lx} y={ly + 9} textAnchor="middle" dominantBaseline="middle" fontSize={9} fill={on ? "var(--bg)" : "var(--muted)"} opacity={0.8}>
                      {it.sub}
                    </text>
                  )}
                </g>
              </g>
            );
          })}
        </g>
        <path d={`M${C - 8},${C - R1 - 8}L${C + 8},${C - R1 - 8}L${C},${C - R1 + 4}Z`} fill="var(--ink)" />
      </svg>
      <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
        <div className="flex w-[40%] flex-col items-center text-center">{center}</div>
      </div>
    </div>
  );
}
