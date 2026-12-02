import { ArrowLeft } from "lucide-react";
import type { ReactNode } from "react";
import { go } from "../lib/nav";
import { joined, rs } from "../lib/rs";

/** Screen chrome shared by every redesigned dasha screen: back, title, optional trailing action. */
export function Shell({ title, trail, children, back = ["dasha", "hub"] }: { title: string; trail?: ReactNode; children: ReactNode; back?: [string, string] }) {
  return (
    <div className="flex min-h-full flex-col dpb-32">
      <header className="sticky top-0 z-20 flex items-center dgap-9 bg-paper dpx-13 dpb-7 pt-[calc(env(safe-area-inset-top)+10px)]">
        <button
          type="button"
          onClick={() => go(back[0], back[1])}
          className="press flex dsz-36 items-center justify-center r-pill bg-chip"
          aria-label="Back"
        >
          <ArrowLeft size={18} />
        </button>
        <h2 className="min-w-0 flex-1 truncate text-[17px] font-semibold tracking-[-0.4px]">{title}</h2>
        {trail}
      </header>
      <div className="flex flex-col dpx-13" style={{ gap: "var(--gap)" }}>
        {children}
      </div>
    </div>
  );
}

export function Card({ children, className = "", pad = true }: { children: ReactNode; className?: string; pad?: boolean }) {
  return <div className={`hair r-card bg-card ${pad ? "dp-13" : ""} ${className}`}>{children}</div>;
}

export function Label({ children, right }: { children: ReactNode; right?: ReactNode }) {
  return (
    <div className="dmb-7 flex items-center justify-between font-grotesk text-[10px] font-medium caps text-muted">
      <span>{children}</span>
      {right}
    </div>
  );
}

/** Connected button group: round outside, tight where segments meet. */
export function Seg<T extends string | number | boolean>({
  value,
  options,
  onChange,
  small = false,
}: {
  value: T;
  options: { value: T; label: ReactNode }[];
  onChange: (v: T) => void;
  small?: boolean;
}) {
  const h = small ? 30 : 38;
  const big = h / 2;
  return (
    <div className="flex gap-[3px]">
      {options.map((o, i) => {
        const on = o.value === value;
        return (
          <button
            key={String(o.value)}
            type="button"
            onClick={() => onChange(o.value)}
            className={`flex flex-1 items-center justify-center dgap-6 dpx-7 text-[11px] font-medium transition-[background-color,border-radius] duration-200 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            style={{
              height: `calc(${h}px * var(--dh))`,
              borderRadius: on ? rs(big) : joined(i, options.length, big),
            }}
          >
            {o.label}
          </button>
        );
      })}
    </div>
  );
}

export function Pair({ k, v }: { k: string; v: ReactNode }) {
  return (
    <div className="min-w-0 flex-1 rounded-xl bg-chip dpx-9 dpy-7">
      <div className="truncate text-[10px] text-muted">{k}</div>
      <div className="truncate text-[12.5px] font-medium tnum">{v}</div>
    </div>
  );
}

export const shortDate = (idx: number) => {
  const m = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
  const i = Math.floor(idx);
  return `${m[((i % 12) + 12) % 12]} ${String(Math.floor(i / 12)).slice(2)}`;
};

export const fullDate = (idx: number) => {
  const m = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
  const i = Math.floor(idx);
  return `${m[((i % 12) + 12) % 12]} ${Math.floor(i / 12)}`;
};
