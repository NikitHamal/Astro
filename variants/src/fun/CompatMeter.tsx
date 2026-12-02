import { useState } from "react";
import { SIGNS } from "../data";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const ELEMENT = [0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3]; // fire, earth, air, water
const score = (a: number, b: number) => {
  const d = (b - a + 12) % 12;
  const base = [78, 52, 84, 60, 90, 44, 70, 44, 90, 60, 84, 52][d];
  return Math.min(98, base + (ELEMENT[a] === ELEMENT[b] ? 6 : 0));
};

function Picker({ value, onChange, label }: { value: number; onChange: (v: number) => void; label: string }) {
  return (
    <div className="min-w-0 flex-1">
      <div className="dmb-4 text-[10px] text-muted">{label}</div>
      <div className="noscroll flex gap-[3px] overflow-x-auto">
        {SIGNS.map((s, i) => (
          <button key={s} type="button" onClick={() => onChange(i)} className={`press shrink-0 dpx-9 dpy-7 text-[11px] font-medium ${i === value ? "bg-ink text-paper" : "bg-chip"}`} style={{ borderRadius: i === value ? rs(16) : rs(8) }}>
            {s.slice(0, 3)}
          </button>
        ))}
      </div>
    </div>
  );
}

/** Compatibility meter: pick two moon signs and a ring fills to their rough harmony. */
export function CompatMeter() {
  const [a, setA] = useState(8);
  const [b, setB] = useState(6);
  const v = score(a, b);
  const R = 70;
  const L = 2 * Math.PI * R;
  return (
    <LabShell title="Compatibility">
      <div className="hair r-lg flex flex-col items-center bg-card dp-13">
        <svg viewBox="0 0 180 180" className="w-[200px]">
          <circle cx={90} cy={90} r={R} fill="none" stroke="var(--chip)" strokeWidth={14} />
          <circle cx={90} cy={90} r={R} fill="none" stroke={v > 70 ? "var(--pos)" : v < 55 ? "var(--neg)" : "var(--ink)"} strokeWidth={14} strokeLinecap="round" strokeDasharray={`${(v / 100) * L} ${L}`} transform="rotate(-90 90 90)" style={{ transition: "stroke-dasharray 600ms cubic-bezier(0.2,0,0,1), stroke 300ms" }} />
          <text x={90} y={88} textAnchor="middle" fontSize={36} fontWeight={600} fill="var(--ink)">{v}</text>
          <text x={90} y={110} textAnchor="middle" fontSize={11} fill="var(--muted)">{SIGNS[a].slice(0, 3)} and {SIGNS[b].slice(0, 3)}</text>
        </svg>
      </div>
      <Picker value={a} onChange={setA} label="First moon sign" />
      <Picker value={b} onChange={setB} label="Second moon sign" />
    </LabShell>
  );
}
