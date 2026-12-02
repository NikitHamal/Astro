import { useState } from "react";
import { PLACEMENTS, houseSign } from "../data";
import { POS } from "../dasha/Narayana";
import { Card, LabShell, Seg } from "./Kit";
import { rs } from "../lib/rs";

const A: [number, number] = [0, 0];
const B: [number, number] = [300, 0];
const Cc: [number, number] = [300, 300];
const D: [number, number] = [0, 300];
const T: [number, number] = [150, 0];
const R: [number, number] = [300, 150];
const Bm: [number, number] = [150, 300];
const L: [number, number] = [0, 150];
const O: [number, number] = [150, 150];
const P1: [number, number] = [75, 75];
const P2: [number, number] = [225, 75];
const P3: [number, number] = [225, 225];
const P4: [number, number] = [75, 225];

/** North Indian houses 1 to 12, as polygons. */
const NORTH: [number, number][][] = [
  [O, P1, T, P2], [T, A, P1], [A, L, P1], [O, P1, L, P4], [L, D, P4], [D, Bm, P4],
  [O, P4, Bm, P3], [Bm, Cc, P3], [Cc, R, P3], [O, P3, R, P2], [R, B, P2], [B, T, P2],
];
const centroid = (pts: [number, number][]) => [pts.reduce((n, p) => n + p[0], 0) / pts.length, pts.reduce((n, p) => n + p[1], 0) / pts.length] as const;
const SIGN_ORDER = ["Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"];
const inHouse = (h: number) => PLACEMENTS.filter((p) => p.house === h);

export function ChartStudio() {
  const [style, setStyle] = useState<"north" | "south">("north");
  const [sel, setSel] = useState(1);
  const occ = inHouse(sel);

  return (
    <LabShell title="Chart studio">
      <Seg
        value={style}
        onChange={setStyle}
        options={[
          { value: "north", label: "North Indian" },
          { value: "south", label: "South Indian" },
        ]}
      />
      <Card className="dp-9">
        {style === "north" ? (
          <svg viewBox="-4 -4 308 308" className="mx-auto block w-full max-w-[340px]">
            {NORTH.map((poly, i) => {
              const h = i + 1;
              const [cx, cy] = centroid(poly);
              const on = h === sel;
              const ps = inHouse(h);
              const signNo = SIGN_ORDER.indexOf(houseSign(h)) + 1;
              return (
                <g key={h} onClick={() => setSel(h)} className="cursor-pointer">
                  <polygon points={poly.map((p) => p.join(",")).join(" ")} fill={on ? "var(--ink)" : "var(--chip)"} stroke="var(--card)" strokeWidth={3} strokeLinejoin="round" style={{ transition: "fill 250ms" }} />
                  <text x={cx} y={cy - (ps.length ? 10 : 0)} textAnchor="middle" dominantBaseline="middle" fontSize={12} fontWeight={700} fill={on ? "var(--bg)" : "var(--muted)"}>
                    {signNo}
                  </text>
                  {ps.length > 0 && (
                    <text x={cx} y={cy + 8} textAnchor="middle" dominantBaseline="middle" fontSize={11} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"}>
                      {ps.map((p) => p.abbr).join(" ")}
                    </text>
                  )}
                </g>
              );
            })}
          </svg>
        ) : (
          <div className="grid grid-cols-4 grid-rows-4 dgap-4">
            {SIGN_ORDER.map((sign) => {
              const [r, c] = POS[sign];
              const h = ((SIGN_ORDER.indexOf(sign) - SIGN_ORDER.indexOf("Pisces") + 12) % 12) + 1;
              const on = h === sel;
              const ps = inHouse(h);
              return (
                <button
                  key={sign}
                  type="button"
                  onClick={() => setSel(h)}
                  className={`press relative flex aspect-square flex-col items-center justify-center transition-[background-color,border-radius] duration-300 ${on ? "bg-ink text-paper" : "bg-chip"}`}
                  style={{ gridRow: r + 1, gridColumn: c + 1, borderRadius: rs(on ? 24 : 12) }}
                >
                  <span className={`absolute left-2 top-1.5 text-[9.5px] ${on ? "text-paper/60" : "text-muted"}`}>{sign.slice(0, 3)}</span>
                  <span className="dpx-4 text-center text-[10px] font-semibold leading-4">{ps.map((p) => p.abbr).join(" ")}</span>
                  {h === 1 && <span className={`absolute bottom-1.5 right-2 text-[9.5px] font-bold ${on ? "text-paper" : "text-ink"}`}>Asc</span>}
                </button>
              );
            })}
            <div className="flex items-center justify-center rounded-[calc(16px*var(--rs))] bg-card text-center text-[12.5px] font-semibold" style={{ gridRow: "2 / span 2", gridColumn: "2 / span 2" }}>
              Rashi
            </div>
          </div>
        )}
      </Card>
      <Card className="flex flex-col dgap-4">
        <div className="text-[13.5px] font-semibold">
          House {sel}, {houseSign(sel)}
        </div>
        {occ.length === 0 && <div className="text-[11.5px] text-muted">Empty</div>}
        {occ.map((p) => (
          <div key={p.planet} className="flex justify-between text-[11.5px]">
            <span className="font-medium">{p.planet}{p.retro ? " (R)" : ""}</span>
            <span className="text-muted">{p.nakshatra}</span>
          </div>
        ))}
      </Card>
    </LabShell>
  );
}
