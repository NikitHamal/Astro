import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const RASHI = ["Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya", "Tula", "Vrischika", "Dhanu", "Makara", "Kumbha", "Meena"];
const READ: [string, string, string][] = [
  ["Yes", "pos-wash", "The signs agree. Act within the week."],
  ["Yes, slowly", "pos-wash", "It works if you give it a full cycle of the moon."],
  ["Wait", "warn-wash", "Not yet. Ask again after the next new moon."],
  ["Ask differently", "warn-wash", "The question is two questions. Split it."],
  ["Not this way", "neg-wash", "The goal stands, the route does not. Change the route."],
];

const reading = (n: number) => {
  const pada = ((n - 1) % 4) + 1;
  const rashi = RASHI[Math.floor(((n - 1) % 108) / 9)];
  const r = READ[(n * 7 + pada * 3) % READ.length];
  return { pada, rashi, tone: r[1], head: r[0], text: r[2] };
};

/** Prashna: pick a number from 1 to 108; it maps to a pada and rashi and the answer unfolds under it. */
export function Prashna() {
  const [n, setN] = useState<number | null>(null);
  const rd = n ? reading(n) : null;
  return (
    <LabShell title="Prashna">
      <div className="grid grid-cols-12 gap-[3px]">
        {Array.from({ length: 108 }, (_, i) => i + 1).map((v) => (
          <button
            key={v}
            type="button"
            onClick={() => setN(v)}
            className={`press flex aspect-square items-center justify-center text-[8.5px] font-medium tnum ${n === v ? "bg-ink text-paper" : "bg-chip text-body"}`}
            style={{ borderRadius: rs(n === v ? 12 : 5) }}
          >
            {v}
          </button>
        ))}
      </div>
      {rd && n ? (
        <div key={n} className="rise r-card dp-16" style={{ background: `var(--${rd.tone})` }}>
          <div className="font-grotesk text-[10px] font-medium caps text-muted">
            {n} · {rd.rashi} · pada {rd.pada}
          </div>
          <div className="dmt-4 text-[28px] font-semibold leading-tight tracking-[-0.8px]">{rd.head}</div>
          <div className="dmt-4 text-[13px] leading-relaxed text-body">{rd.text}</div>
        </div>
      ) : (
        <div className="hair r-card bg-card dp-16 text-center text-[13px] text-muted">Hold the question, then touch a number</div>
      )}
    </LabShell>
  );
}
