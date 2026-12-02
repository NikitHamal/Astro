import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const THEMES: [string, number][] = [
  ["Self and body", 1], ["Family and speech", 2], ["Siblings and courage", 3], ["Home and mother", 4],
  ["Children and intellect", 5], ["Enemies and service", 6], ["Marriage and partners", 7], ["Longevity and secrets", 8],
  ["Fortune and father", 9], ["Career and status", 10], ["Gains and friends", 11], ["Loss and liberation", 12],
];

// Centres of the twelve houses on a North Indian diamond (viewBox 0..200).
const POS: [number, number][] = [
  [100, 48], [50, 22], [22, 50], [50, 100], [22, 150], [50, 178], [100, 152], [150, 178], [178, 150], [150, 100], [178, 50], [150, 22],
];
const PATHS = [
  "100,100 50,50 100,0 150,50",
  "0,0 100,0 50,50",
  "0,0 50,50 0,100",
  "50,50 100,100 50,150 0,100",
  "0,100 50,150 0,200",
  "0,200 50,150 100,200",
  "50,150 100,100 150,150 100,200",
  "100,200 150,150 200,200",
  "200,200 150,150 200,100",
  "150,50 200,100 150,150 100,100",
  "200,100 150,50 200,0",
  "200,0 150,50 100,0",
];

const draw = () => THEMES[Math.floor(Math.random() * THEMES.length)];

/** House quiz: a theme appears, tap its house on the chart. Wrong taps cost a life, right ones build a streak. */
export function HouseQuiz() {
  const [q, setQ] = useState(draw);
  const [score, setScore] = useState(0);
  const [lives, setLives] = useState(3);
  const [flash, setFlash] = useState<{ h: number; ok: boolean } | null>(null);

  const pick = (h: number) => {
    if (lives === 0 || flash) return;
    const ok = h === q[1];
    setFlash({ h: ok ? h : q[1], ok });
    if (ok) setScore((s) => s + 1);
    else setLives((l) => l - 1);
    window.setTimeout(() => {
      setFlash(null);
      setQ(draw());
    }, 650);
  };
  const reset = () => {
    setScore(0);
    setLives(3);
    setQ(draw());
  };

  return (
    <LabShell title="House quiz">
      <div className="hair r-card bg-card dp-13 text-center">
        <div className="font-grotesk text-[10px] font-medium caps text-muted">Find the house of</div>
        <div key={q[0] + score + lives} className="rise dmt-4 text-[22px] font-semibold tracking-[-0.5px]">{q[0]}</div>
      </div>
      <div className="hair r-lg bg-card dp-9">
        <svg viewBox="-2 -2 204 204" className="block w-full">
          {PATHS.map((pts, i) => {
            const h = i + 1;
            const f = flash && flash.h === h ? (flash.ok ? "var(--pos-wash)" : "var(--neg-wash)") : "transparent";
            return (
              <g key={h} onClick={() => pick(h)} style={{ cursor: "pointer" }}>
                <polygon points={pts} fill={f} stroke="var(--ink)" strokeWidth={1} style={{ transition: "fill 200ms" }} />
                <text x={POS[i][0]} y={POS[i][1] + 4} textAnchor="middle" fontSize={11} fontWeight={600} fill="var(--muted)">
                  {flash ? h : ""}
                </text>
              </g>
            );
          })}
        </svg>
      </div>
      <div className="flex items-center justify-between">
        <div className="flex dgap-6">
          {[0, 1, 2].map((i) => (
            <span key={i} className="block dsz-14" style={{ borderRadius: rs(5), background: i < lives ? "var(--ink)" : "var(--chip)", width: 14, height: 14 }} />
          ))}
        </div>
        <div className="font-grotesk text-[20px] font-semibold tnum">{score}</div>
      </div>
      {lives === 0 && (
        <button type="button" onClick={reset} className="press h-[46px] w-full bg-ink text-[13px] font-medium text-paper" style={{ borderRadius: rs(23) }}>
          Again, {score} right
        </button>
      )}
    </LabShell>
  );
}
