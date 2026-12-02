import { useState } from "react";
import { LabShell } from "../lab/Kit";

const NAK: [string, string, string][] = [
  ["Ashwini", "Ketu", "Ashwini Kumaras"], ["Bharani", "Venus", "Yama"], ["Krittika", "Sun", "Agni"],
  ["Rohini", "Moon", "Brahma"], ["Mrigashira", "Mars", "Soma"], ["Ardra", "Rahu", "Rudra"],
  ["Punarvasu", "Jupiter", "Aditi"], ["Pushya", "Saturn", "Brihaspati"], ["Ashlesha", "Mercury", "Nagas"],
  ["Magha", "Ketu", "Pitris"], ["Purva Phalguni", "Venus", "Bhaga"], ["Uttara Phalguni", "Sun", "Aryaman"],
  ["Hasta", "Moon", "Savitar"], ["Chitra", "Mars", "Vishvakarma"], ["Swati", "Rahu", "Vayu"],
  ["Vishakha", "Jupiter", "Indra and Agni"], ["Anuradha", "Saturn", "Mitra"], ["Jyeshtha", "Mercury", "Indra"],
  ["Mula", "Ketu", "Nirriti"], ["Purva Ashadha", "Venus", "Apas"], ["Uttara Ashadha", "Sun", "Vishvadevas"],
  ["Shravana", "Moon", "Vishnu"], ["Dhanishta", "Mars", "Vasus"], ["Shatabhisha", "Rahu", "Varuna"],
  ["Purva Bhadrapada", "Jupiter", "Aja Ekapada"], ["Uttara Bhadrapada", "Saturn", "Ahir Budhnya"], ["Revati", "Mercury", "Pushan"],
];
const SIZE = 320;
const C = SIZE / 2;

const pt = (r: number, deg: number) => [C + r * Math.cos(((deg - 90) * Math.PI) / 180), C + r * Math.sin(((deg - 90) * Math.PI) / 180)];
const arc = (r0: number, r1: number, a0: number, a1: number) => {
  const [x0, y0] = pt(r1, a0), [x1, y1] = pt(r1, a1), [x2, y2] = pt(r0, a1), [x3, y3] = pt(r0, a0);
  return `M${x0} ${y0} A${r1} ${r1} 0 0 1 ${x1} ${y1} L${x2} ${y2} A${r0} ${r0} 0 0 0 ${x3} ${y3}Z`;
};

/** Nakshatra wheel: twenty-seven slices on a turning ring; the tapped star brings its ruler and deity to the centre. */
export function NakshatraWheel() {
  const [i, setI] = useState(3);
  const [n, ruler, deity] = NAK[i];
  const step = 360 / 27;
  return (
    <LabShell title="Nakshatras">
      <div className="hair r-lg bg-card dp-6">
        <svg viewBox={`0 0 ${SIZE} ${SIZE}`} className="block w-full">
          <g style={{ transform: `rotate(${-i * step}deg)`, transformOrigin: `${C}px ${C}px`, transition: "transform 600ms cubic-bezier(0.2,0.8,0.2,1)" }}>
            {NAK.map((_, k) => {
              const a0 = k * step - step / 2, a1 = k * step + step / 2;
              const on = k === i;
              const [tx, ty] = pt(138, k * step);
              return (
                <g key={k} onClick={() => setI(k)} style={{ cursor: "pointer" }}>
                  <path d={arc(on ? 100 : 108, 154, a0 + 0.4, a1 - 0.4)} fill={on ? "var(--ink)" : k % 2 ? "var(--chip)" : "var(--sunken)"} />
                  <text x={tx} y={ty + 3} textAnchor="middle" fontSize={9} fontWeight={600} fill={on ? "var(--bg)" : "var(--muted)"} transform={`rotate(${k * step} ${tx} ${ty})`}>
                    {k + 1}
                  </text>
                </g>
              );
            })}
          </g>
          <polygon points={`${C},${C - 160} ${C - 6},${C - 172} ${C + 6},${C - 172}`} fill="var(--hero)" transform={`translate(0 14)`} />
          <text x={C} y={C - 12} textAnchor="middle" fontSize={20} fontWeight={600} fill="var(--ink)">{n}</text>
          <text x={C} y={C + 8} textAnchor="middle" fontSize={11} fill="var(--muted)">{ruler}</text>
          <text x={C} y={C + 24} textAnchor="middle" fontSize={10} fill="var(--muted)">{deity}</text>
        </svg>
      </div>
      <div className="flex gap-[3px]">
        <button type="button" onClick={() => setI((i + 26) % 27)} className="press h-[44px] flex-1 bg-chip text-[13px] font-medium r-pill">Previous</button>
        <button type="button" onClick={() => setI((i + 1) % 27)} className="press h-[44px] flex-1 bg-ink text-[13px] font-medium text-paper r-pill">Next</button>
      </div>
    </LabShell>
  );
}
