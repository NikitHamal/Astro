import { useEffect, useRef, useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

type Pattern = { id: string; name: string; steps: [string, number][] };

const PATTERNS: Pattern[] = [
  { id: "box", name: "Sama vritti", steps: [["Inhale", 4], ["Hold", 4], ["Exhale", 4], ["Hold", 4]] },
  { id: "478", name: "Chandra", steps: [["Inhale", 4], ["Hold", 7], ["Exhale", 8]] },
  { id: "nadi", name: "Nadi shodhana", steps: [["Inhale", 4], ["Hold", 2], ["Exhale", 6], ["Hold", 2]] },
];

/** Breath: a ring that swells, holds and settles at the pace of the chosen pranayama. */
export function Breath() {
  const [pi, setPi] = useState(0);
  const [on, setOn] = useState(false);
  const [step, setStep] = useState(0);
  const [left, setLeft] = useState(0);
  const [rounds, setRounds] = useState(0);
  const timer = useRef<number | null>(null);
  const pat = PATTERNS[pi];

  useEffect(() => {
    if (!on) return;
    setStep(0);
    setLeft(pat.steps[0][1]);
    let s = 0;
    let t = pat.steps[0][1];
    timer.current = window.setInterval(() => {
      t -= 1;
      if (t <= 0) {
        s = (s + 1) % pat.steps.length;
        if (s === 0) setRounds((r) => r + 1);
        t = pat.steps[s][1];
        setStep(s);
      }
      setLeft(t);
    }, 1000);
    return () => {
      if (timer.current) window.clearInterval(timer.current);
    };
  }, [on, pat]);

  const [name, secs] = pat.steps[step];
  const grow = !on ? 0.4 : name === "Inhale" ? 1 : name === "Exhale" ? 0.4 : step > 0 && pat.steps[step - 1][0] === "Inhale" ? 1 : 0.4;
  const dur = on && (name === "Inhale" || name === "Exhale") ? secs : 0.6;

  return (
    <LabShell title="Breath">
      <div className="flex gap-[3px]">
        {PATTERNS.map((p, i) => (
          <button
            key={p.id}
            type="button"
            onClick={() => {
              setOn(false);
              setPi(i);
              setRounds(0);
            }}
            className={`press h-[38px] flex-1 text-[11.5px] font-medium ${i === pi ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            style={{ borderRadius: rs(i === pi ? 19 : 10) }}
          >
            {p.name}
          </button>
        ))}
      </div>
      <div className="hair r-lg relative flex h-[300px] items-center justify-center overflow-hidden bg-card">
        {[1, 0.78, 0.56].map((k, i) => (
          <div
            key={k}
            className="absolute rounded-full"
            style={{
              width: 250,
              height: 250,
              background: `color-mix(in srgb, var(--hero) ${28 - i * 8}%, transparent)`,
              transform: `scale(${0.35 + (grow - 0.4) * k * 1.1 + (1 - k) * 0.1})`,
              transition: `transform ${dur}s ease-in-out`,
            }}
          />
        ))}
        <div className="relative text-center">
          <div className="text-[26px] font-semibold tracking-[-0.6px]">{on ? name : "Ready"}</div>
          <div className="font-grotesk text-[40px] font-semibold tnum leading-none">{on ? left : "0"}</div>
        </div>
      </div>
      <button
        type="button"
        onClick={() => setOn((v) => !v)}
        className="press flex h-[48px] w-full items-center justify-center bg-ink text-[13px] font-medium text-paper"
        style={{ borderRadius: rs(24) }}
      >
        {on ? "Stop" : "Begin"}
      </button>
      <div className="text-center text-[10.5px] text-muted tnum">Rounds: {rounds}</div>
    </LabShell>
  );
}
