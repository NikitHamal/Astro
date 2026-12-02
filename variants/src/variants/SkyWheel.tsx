import { useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { PLACEMENTS, SIGNS, TRANSITS } from "../data";
import { Section } from "./ui";

const SIZE = 340;
const C = SIZE / 2;
const R_OUT = 160;
const R_IN = 112;
const R_PLANET = 136;

/** Sign 0 sits at the left, signs run anticlockwise, as in a chart wheel. */
const angle = (lon: number) => Math.PI - (lon / 360) * Math.PI * 2;
const pt = (r: number, lon: number) => [C + r * Math.cos(angle(lon)), C - r * Math.sin(angle(lon))] as const;

/** E. Sky wheel: the sky as it stands, with the next four ingresses. */
export function SkyWheel() {
  const [sel, setSel] = useState<number | null>(null);
  const chosen = sel === null ? null : PLACEMENTS[sel];

  return (
    <div className="flex flex-col dgap-18 dpb-28">
      <section className="dpx-14">
        <div className="hair r-lg bg-card dp-8">
          <svg viewBox={`0 0 ${SIZE} ${SIZE}`} className="mx-auto block w-full max-w-[360px]">
            <circle cx={C} cy={C} r={R_OUT} fill="none" stroke="var(--line)" strokeWidth={1} />
            <circle cx={C} cy={C} r={R_IN} fill="none" stroke="var(--line)" strokeWidth={1} />
            {SIGNS.map((s, i) => {
              const [x1, y1] = pt(R_IN, i * 30);
              const [x2, y2] = pt(R_OUT, i * 30);
              const [lx, ly] = pt(R_OUT + 0, i * 30 + 15);
              return (
                <g key={s}>
                  <line x1={x1} y1={y1} x2={x2} y2={y2} stroke="var(--line)" />
                  <text
                    x={lx}
                    y={ly}
                    fontSize={9}
                    textAnchor="middle"
                    dominantBaseline="middle"
                    fill="var(--muted)"
                    fontFamily="Space Grotesk"
                  >
                    {s.slice(0, 3).toUpperCase()}
                  </text>
                </g>
              );
            })}
            {PLACEMENTS.map((p, i) => {
              const lon = SIGNS.indexOf(p.sign) * 30 + p.deg;
              const [x, y] = pt(R_PLANET - (i % 2) * 22 - 10, lon);
              const on = sel === i;
              return (
                <g key={p.planet} onClick={() => setSel(on ? null : i)} className="cursor-pointer">
                  {on && <circle cx={x} cy={y} r={17} fill="var(--ink)" />}
                  <PixelPlanet planet={p.planet} size={28} x={x - 14} y={y - 14} color={on ? "var(--bg)" : "var(--ink)"} />
                </g>
              );
            })}
            <text x={C} y={C - 6} textAnchor="middle" fontSize={22} fontWeight={600} fill="var(--ink)" fontFamily="Poppins">
              {chosen ? chosen.planet : "Sky"}
            </text>
            <text x={C} y={C + 18} textAnchor="middle" fontSize={13} fill="var(--muted)" fontFamily="Poppins">
              {chosen ? `${chosen.sign} ${Math.floor(chosen.deg)}°` : "Thursday"}
            </text>
          </svg>
        </div>
      </section>

      <Section title="Ingresses">
        <div className="hair r-card overflow-hidden bg-card">
          {TRANSITS.map((t, i) => (
            <div key={t.planet + t.on} className={`flex items-center dgap-10 dpx-14 dpy-10 ${i < TRANSITS.length - 1 ? "border-b border-line" : ""}`}>
              <PixelPlanet planet={t.planet} size={28} />
              <span className="flex-1 text-[13px] font-medium">{t.planet} to {t.to}</span>
              <span className="text-[12px] text-body tnum">{t.on}</span>
            </div>
          ))}
        </div>
      </Section>
    </div>
  );
}
