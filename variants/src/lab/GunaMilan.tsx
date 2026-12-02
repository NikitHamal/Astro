import { ArrowLeftRight } from "lucide-react";
import { useState } from "react";
import { seeded } from "../lib/geo";
import { PROFILES, TONES } from "../profiles";
import { Card, LabShell } from "./Kit";

const KOOTAS: [string, number][] = [["Varna", 1], ["Vashya", 2], ["Tara", 3], ["Yoni", 4], ["Graha Maitri", 5], ["Gana", 6], ["Bhakoot", 7], ["Nadi", 8]];
const verdict = (n: number) => (n >= 33 ? "Excellent" : n >= 25 ? "Good" : n >= 18 ? "Fair" : "Low");

function scores(a: number, b: number) {
  const rnd = seeded((a + 1) * 97 + (b + 1) * 31 + Math.min(a, b) * 7);
  return KOOTAS.map(([, max]) => Math.min(max, Math.round(rnd() * max * 1.15)));
}

function Pick({ value, onChange, other }: { value: number; onChange: (n: number) => void; other: number }) {
  return (
    <div className="noscroll flex gap-1.5 overflow-x-auto">
      {PROFILES.map((p, i) => (
        <button
          key={p.id}
          type="button"
          disabled={i === other}
          onClick={() => onChange(i)}
          className={`press flex shrink-0 items-center gap-2 rounded-full py-1 pl-1 pr-3 text-[13px] font-medium transition-colors disabled:opacity-35 ${i === value ? "bg-ink text-paper" : "bg-chip"}`}
        >
          <span className="flex size-7 items-center justify-center rounded-full text-[11px] font-semibold" style={{ background: i === value ? "var(--bg)" : TONES[i].bg, color: i === value ? "var(--ink)" : TONES[i].fg }}>
            {p.initials}
          </span>
          {p.name.split(" ")[0]}
        </button>
      ))}
    </div>
  );
}

export function GunaMilan() {
  const [a, setA] = useState(0);
  const [b, setB] = useState(1);
  const sc = scores(a, b);
  const total = sc.reduce((n, x) => n + x, 0);
  const R = 70;
  const L = 2 * Math.PI * R;

  return (
    <LabShell title="Guna Milan">
      <Card className="flex flex-col gap-2.5">
        <Pick value={a} onChange={setA} other={b} />
        <div className="flex items-center gap-2">
          <div className="h-px flex-1 bg-line" />
          <button
            type="button"
            onClick={() => {
              setA(b);
              setB(a);
            }}
            className="press flex size-10 items-center justify-center rounded-full bg-chip"
            aria-label="Swap"
          >
            <ArrowLeftRight size={16} className="rotate-90" />
          </button>
          <div className="h-px flex-1 bg-line" />
        </div>
        <Pick value={b} onChange={setB} other={a} />
      </Card>

      <Card className="flex flex-col items-center py-6">
        <div className="relative">
          <svg viewBox="-90 -90 180 180" width={210} height={210} className="-rotate-90">
            <circle r={R} fill="none" stroke="var(--chip)" strokeWidth={16} />
            <circle r={R} fill="none" stroke="var(--ink)" strokeWidth={16} strokeLinecap="round" strokeDasharray={`${(total / 36) * L} ${L}`} style={{ transition: "stroke-dasharray 700ms cubic-bezier(0.2,0,0,1)" }} />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center">
            <div className="text-[44px] font-semibold leading-none tracking-[-1px] tnum">{total}</div>
            <div className="text-[14px] text-muted">of 36</div>
          </div>
        </div>
        <div className="mt-3 rounded-full bg-ink px-4 py-1.5 text-[14px] font-medium text-paper">{verdict(total)}</div>
      </Card>

      <Card pad={false} className="overflow-hidden">
        {KOOTAS.map(([name, max], i) => (
          <div key={name} className={`px-4 py-2.5 ${i < KOOTAS.length - 1 ? "border-b border-line" : ""}`}>
            <div className="mb-1.5 flex justify-between text-[14px]">
              <span className="font-medium">{name}</span>
              <span className="text-muted tnum">
                {sc[i]} / {max}
              </span>
            </div>
            <div className="h-1.5 overflow-hidden rounded-full bg-chip">
              <div className="h-full rounded-full transition-[width] duration-700" style={{ width: `${(sc[i] / max) * 100}%`, background: sc[i] / max >= 0.6 ? "var(--pos)" : sc[i] / max >= 0.3 ? "var(--warn)" : "var(--neg)" }} />
            </div>
          </div>
        ))}
      </Card>
    </LabShell>
  );
}
