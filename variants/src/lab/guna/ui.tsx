import type { LucideIcon } from "lucide-react";
import { useEffect, useState, type ReactNode } from "react";
import { rs } from "../../lib/rs";
import { Card } from "../Kit";

export type Tone = "pos" | "warn" | "neg";
export const toneOf = (v: number): Tone => (v >= 0.66 ? "pos" : v >= 0.33 ? "warn" : "neg");
export const wash = (t: Tone) => `var(--${t}-wash)`;
export const col = (t: Tone) => `var(--${t})`;

/** Count a number up from zero so the score lands rather than appears. */
export function useCount(target: number, ms = 1000) {
  const [v, setV] = useState(0);
  useEffect(() => {
    const t0 = performance.now();
    let raf = 0;
    const tick = (now: number) => {
      const p = Math.min(1, (now - t0) / ms);
      setV(target * (1 - Math.pow(1 - p, 3)));
      if (p < 1) raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [target, ms]);
  return v;
}

export function Chip({ tone, children }: { tone: Tone | "ink"; children: ReactNode }) {
  return (
    <span
      className="flex dh-22 shrink-0 items-center r-pill dpx-9 text-[10.5px] font-medium"
      style={tone === "ink" ? { background: "var(--ink)", color: "var(--bg)" } : { background: wash(tone), color: col(tone) }}
    >
      {children}
    </span>
  );
}

export function Sect({ icon: Icon, title, right, children, tone }: { icon: LucideIcon; title: string; right?: ReactNode; children?: ReactNode; tone?: Tone }) {
  return (
    <Card>
      <div className="flex items-center dgap-9">
        <span className="flex dsz-32 shrink-0 items-center justify-center" style={{ borderRadius: rs(12), background: tone ? wash(tone) : "var(--chip)", color: tone ? col(tone) : "var(--ink)" }}>
          <Icon size={16} strokeWidth={1.9} />
        </span>
        <span className="min-w-0 flex-1 truncate text-[13px] font-semibold">{title}</span>
        {right}
      </div>
      {children && <div className="dmt-9">{children}</div>}
    </Card>
  );
}

