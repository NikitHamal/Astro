import { useState } from "react";
import { LabShell } from "../lab/Kit";

/** Eclipse: slide the Moon across the Sun. The covered share and the corona respond as it passes. */
export function Eclipse() {
  const [p, setP] = useState(-100);
  const x = p;
  const R = 62;
  const d = Math.min(2 * R, Math.abs(x));
  const cover = Math.max(0, 1 - d / (2 * R));
  const label = cover > 0.97 ? "Total" : cover > 0.05 ? `${Math.round(cover * 100)} percent covered` : "Clear";
  return (
    <LabShell title="Eclipse">
      <div className="hair r-lg overflow-hidden bg-ink dp-9" style={{ background: `color-mix(in srgb, var(--ink) ${70 + cover * 28}%, var(--bg))` }}>
        <svg viewBox="0 0 320 220" className="block w-full">
          <circle cx={160} cy={110} r={R + 8 + cover * 16} fill="var(--bg)" opacity={0.1 + cover * 0.25} style={{ transition: "all 120ms" }} />
          <circle cx={160} cy={110} r={R} fill="var(--bg)" />
          <circle cx={160 + x} cy={110} r={R - 2} fill="var(--ink)" stroke="var(--muted)" strokeWidth={1} style={{ transition: "cx 80ms linear" }} />
        </svg>
      </div>
      <div className="text-center text-[17px] font-semibold tracking-[-0.4px]">{label}</div>
      <input type="range" min={-200} max={200} value={p} onChange={(e) => setP(Number(e.target.value))} className="block w-full accent-[var(--ink)]" />
    </LabShell>
  );
}
