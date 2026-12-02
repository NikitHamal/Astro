import { ArrowLeft } from "lucide-react";
import type { ReactNode } from "react";
import { go } from "../lib/nav";

/** Screen chrome shared by every redesigned dasha screen: back, title, optional trailing action. */
export function Shell({ title, trail, children, back = ["dasha", "hub"] }: { title: string; trail?: ReactNode; children: ReactNode; back?: [string, string] }) {
  return (
    <div className="flex min-h-full flex-col pb-10">
      <header className="sticky top-0 z-20 flex items-center gap-3 bg-paper px-4 pb-2 pt-[calc(env(safe-area-inset-top)+10px)]">
        <button
          type="button"
          onClick={() => go(back[0], back[1])}
          className="press flex size-11 items-center justify-center rounded-full bg-chip"
          aria-label="Back"
        >
          <ArrowLeft size={20} />
        </button>
        <h2 className="min-w-0 flex-1 truncate text-[22px] font-semibold tracking-[-0.4px]">{title}</h2>
        {trail}
      </header>
      <div className="flex flex-col px-4" style={{ gap: "var(--gap)" }}>
        {children}
      </div>
    </div>
  );
}

export function Card({ children, className = "", pad = true }: { children: ReactNode; className?: string; pad?: boolean }) {
  return <div className={`hair r-card bg-card ${pad ? "p-4" : ""} ${className}`}>{children}</div>;
}

export function Label({ children, right }: { children: ReactNode; right?: ReactNode }) {
  return (
    <div className="mb-2 flex items-center justify-between font-grotesk text-[11px] font-medium caps text-muted">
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
  const h = small ? 36 : 44;
  const big = h / 2;
  return (
    <div className="flex gap-[3px]">
      {options.map((o, i) => {
        const on = o.value === value;
        const first = i === 0;
        const last = i === options.length - 1;
        return (
          <button
            key={String(o.value)}
            type="button"
            onClick={() => onChange(o.value)}
            className={`flex flex-1 items-center justify-center gap-1.5 px-2 text-[13px] font-medium transition-[background-color,border-radius] duration-200 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            style={{
              height: h,
              borderRadius: on ? big : `${first ? big : 8}px ${last ? big : 8}px ${last ? big : 8}px ${first ? big : 8}px`,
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
    <div className="min-w-0 flex-1 rounded-xl bg-chip px-3 py-2">
      <div className="truncate text-[12px] text-muted">{k}</div>
      <div className="truncate text-[15px] font-medium tnum">{v}</div>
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
