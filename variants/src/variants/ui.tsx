import { ChevronRight } from "lucide-react";
import type { ReactNode } from "react";
import type { PlanetName } from "../components/PixelPlanet";
import type { Feature } from "../data";
import { rs } from "../lib/rs";

export type VariantProps = { planet: PlanetName; dark: boolean };

/** The tracked caps label that opens a section. */
export function Eyebrow({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={`font-grotesk text-[10px] font-medium caps text-muted ${className ?? ""}`}>{children}</div>;
}

export function Section({ title, right, children }: { title: string; right?: ReactNode; children: ReactNode }) {
  return (
    <section className="dpx-13">
      <div className="dmb-7 flex items-center justify-between">
        <Eyebrow>{title}</Eyebrow>
        {right}
      </div>
      {children}
    </section>
  );
}

/** Icon in a squircle, the same badge the Android tiles use. */
export function Badge({ icon: Icon, size = 40, inverted = false }: { icon: Feature["icon"]; size?: number; inverted?: boolean }) {
  return (
    <span
      className={`flex shrink-0 items-center justify-center ${inverted ? "bg-paper text-ink" : "bg-chip text-ink"}`}
      style={{ width: size, height: size, borderRadius: rs(size * 0.36) }}
    >
      <Icon size={size * 0.5} strokeWidth={1.8} />
    </span>
  );
}

export function FeatureRow({ feature, last }: { feature: Feature; last?: boolean }) {
  return (
    <button
      type="button"
      className={`press flex w-full items-center dgap-9 dpx-11 dpy-9 text-left ${last ? "" : "border-b border-line"}`}
    >
      <Badge icon={feature.icon} size={32} />
      <span className="flex-1 text-[11.5px] font-medium text-ink">{feature.title}</span>
      <ChevronRight size={14} className="text-muted" />
    </button>
  );
}

export function Meter({ value, tone = "ink" }: { value: number; tone?: "ink" | "pos" | "warn" | "neg" }) {
  const fill = tone === "ink" ? "var(--ink)" : `var(--${tone})`;
  return (
    <div className="h-1.5 w-full overflow-hidden rounded-full bg-chip">
      <div className="h-full rounded-full transition-[width] duration-700" style={{ width: `${value}%`, background: fill }} />
    </div>
  );
}

export const verdict = (v: number): "pos" | "warn" | "neg" => (v >= 66 ? "pos" : v >= 33 ? "warn" : "neg");
