import { ChevronRight } from "lucide-react";
import { PixelPlanet } from "../components/PixelPlanet";
import { Card, fullDate } from "./Kit";
import { NOW, yearsLabel, type Seg } from "./systems";

/** One period: planet, name, dates, length, and its share of the parent as a bar. Running periods invert. */
export function SegRow({ seg, span, onClick, last }: { seg: Seg; span: number; onClick?: () => void; last?: boolean }) {
  const run = NOW >= seg.start && NOW < seg.end;
  const share = ((seg.end - seg.start) / span) * 100;
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={!onClick}
      className={`press flex w-full items-center dgap-10 dpx-14 dpy-10 text-left ${run ? "bg-ink text-paper" : ""} ${last ? "" : "border-b border-line"}`}
    >
      {seg.planet ? (
        <PixelPlanet planet={seg.planet} size={30} />
      ) : (
        <span className={`flex size-[30px] items-center justify-center rounded-lg font-grotesk text-[11px] font-bold ${run ? "bg-paper text-ink" : "bg-chip"}`}>
          {seg.label.slice(0, 2)}
        </span>
      )}
      <div className="min-w-0 flex-1">
        <div className="flex items-baseline justify-between dgap-8">
          <span className="truncate text-[14px] font-medium">{seg.label}</span>
          <span className={`text-[11px] tnum ${run ? "text-paper/70" : "text-muted"}`}>{yearsLabel(seg.end - seg.start)}</span>
        </div>
        <div className={`text-[11px] tnum ${run ? "text-paper/70" : "text-muted"}`}>
          {fullDate(seg.start)} - {fullDate(seg.end)}
        </div>
        <div className={`dmt-6 h-1 overflow-hidden rounded-full ${run ? "bg-paper/25" : "bg-chip"}`}>
          <div className="h-full rounded-full" style={{ width: `${Math.max(share, 2)}%`, background: run ? "var(--bg)" : "var(--muted)" }} />
        </div>
      </div>
      {onClick && <ChevronRight size={16} className={run ? "text-paper/70" : "text-muted"} />}
    </button>
  );
}

export function RowCard({ segs, span, onPick }: { segs: Seg[]; span: number; onPick?: (s: Seg) => void }) {
  return (
    <Card pad={false} className="overflow-hidden">
      {segs.map((s, i) => (
        <SegRow key={s.key} seg={s} span={span} last={i === segs.length - 1} onClick={onPick ? () => onPick(s) : undefined} />
      ))}
    </Card>
  );
}
