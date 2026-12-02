import { Check, ChevronDown, Plus, Save, Share2, Star, X } from "lucide-react";
import { useState } from "react";
import { Card, Label, LabShell, Seg } from "./Kit";

function Wavy({ value }: { value: number }) {
  const W = 300;
  const wave = (to: number) => {
    let d = `M0,12`;
    for (let x = 0; x <= to; x += 2) d += `L${x},${12 + Math.sin(x / 7.6) * 5}`;
    return d;
  };
  const x = (value / 100) * W;
  return (
    <svg viewBox={`0 0 ${W} 24`} className="block w-full">
      <line x1={x + 6} x2={W} y1={12} y2={12} stroke="var(--chip)" strokeWidth={4} strokeLinecap="round" />
      <path d={wave(x)} fill="none" stroke="var(--ink)" strokeWidth={4} strokeLinecap="round" strokeDasharray="24 24" className="wave" />
      <path d={wave(x)} fill="none" stroke="var(--ink)" strokeWidth={4} strokeLinecap="round" opacity={0} />
    </svg>
  );
}

/** M3E slider: the handle is a bar with a gap either side, the track splits around it. */
function GapSlider({ value, onChange }: { value: number; onChange: (v: number) => void }) {
  return (
    <div className="relative h-12">
      <div className="absolute inset-x-0 top-1/2 flex h-4 -translate-y-1/2 items-center">
        <div className="h-full rounded-l-full rounded-r-[4px] bg-ink" style={{ width: `calc(${value}% - 8px)` }} />
        <div className="mx-1 h-12 w-1 shrink-0 rounded-full bg-ink" />
        <div className="h-full flex-1 rounded-l-[4px] rounded-r-full bg-chip" />
      </div>
      <input type="range" min={0} max={100} value={value} onChange={(e) => onChange(Number(e.target.value))} className="absolute inset-0 opacity-0" aria-label="Slider" />
    </div>
  );
}

export function KitShelf() {
  const [group, setGroup] = useState("day");
  const [chips, setChips] = useState<string[]>(["Moon"]);
  const [split, setSplit] = useState(false);
  const [fab, setFab] = useState(false);
  const [prog, setProg] = useState(62);
  const [vol, setVol] = useState(40);
  const [on, setOn] = useState(true);
  const [stars, setStars] = useState(3);

  return (
    <LabShell title="Components">
      <Label>Connected button group</Label>
      <Seg
        value={group}
        onChange={setGroup}
        options={[
          { value: "day", label: "Day" },
          { value: "week", label: "Week" },
          { value: "month", label: "Month" },
          { value: "year", label: "Year" },
        ]}
      />

      <Label>Filter chips</Label>
      <div className="flex flex-wrap gap-1.5">
        {["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus"].map((c) => {
          const sel = chips.includes(c);
          return (
            <button
              key={c}
              type="button"
              onClick={() => setChips((p) => (sel ? p.filter((x) => x !== c) : [...p, c]))}
              className={`press flex h-10 items-center gap-1.5 text-[14px] font-medium transition-[background-color,padding,border-radius] duration-200 ${sel ? "bg-ink pl-3 pr-4 text-paper" : "bg-chip px-4"}`}
              style={{ borderRadius: sel ? 14 : 20 }}
            >
              {sel && <Check size={15} strokeWidth={2.6} />}
              {c}
            </button>
          );
        })}
      </div>

      <Label>Split button</Label>
      <div className="relative">
        <div className="flex gap-[3px]">
          <button type="button" className="press flex h-12 flex-1 items-center justify-center gap-2 bg-ink text-[15px] font-medium text-paper" style={{ borderRadius: "24px 6px 6px 24px" }}>
            <Save size={18} /> Save chart
          </button>
          <button type="button" onClick={() => setSplit((s) => !s)} className="press flex h-12 w-14 items-center justify-center bg-ink text-paper transition-[border-radius] duration-200" style={{ borderRadius: split ? 24 : "6px 24px 24px 6px" }} aria-label="More">
            <ChevronDown size={20} className="transition-transform duration-200" style={{ transform: split ? "rotate(180deg)" : "none" }} />
          </button>
        </div>
        {split && (
          <div className="rise hair r-md absolute left-0 right-0 top-14 z-10 overflow-hidden bg-card">
            {["Save as PDF", "Save as image", "Duplicate"].map((t) => (
              <button key={t} type="button" onClick={() => setSplit(false)} className="press block w-full border-b border-line px-4 py-3 text-left text-[14px] last:border-0">
                {t}
              </button>
            ))}
          </div>
        )}
      </div>

      <Label>FAB menu</Label>
      <Card className="flex h-[210px] flex-col items-end justify-end gap-2">
        {fab &&
          [[Share2, "Share"], [Star, "Favourite"], [Save, "Save"]].map(([Icon, label], i) => {
            const I = Icon as typeof Save;
            return (
              <button key={label as string} type="button" className="rise press flex h-12 items-center gap-2 rounded-full bg-chip pl-4 pr-5 text-[14px] font-medium" style={{ animationDelay: `${(2 - i) * 40}ms` }}>
                <I size={18} /> {label as string}
              </button>
            );
          })}
        <button type="button" onClick={() => setFab((f) => !f)} className="press flex size-14 items-center justify-center bg-ink text-paper transition-[border-radius] duration-300" style={{ borderRadius: fab ? 28 : 18 }} aria-label="Actions">
          {fab ? <X size={24} /> : <Plus size={24} />}
        </button>
      </Card>

      <Label>Progress</Label>
      <Card className="flex flex-col gap-3">
        <Wavy value={prog} />
        <GapSlider value={prog} onChange={setProg} />
        <div className="flex items-center gap-4">
          <div className="morph size-12 bg-ink" />
          <div className="morph size-9 bg-muted" style={{ animationDelay: "-0.8s" }} />
          <div className="morph size-6 bg-chip" style={{ animationDelay: "-1.6s" }} />
        </div>
      </Card>

      <Label>Slider, switch, rating</Label>
      <Card className="flex flex-col gap-2">
        <GapSlider value={vol} onChange={setVol} />
        <div className="flex items-center justify-between">
          <span className="text-[15px] font-medium">Notifications</span>
          <button type="button" onClick={() => setOn((o) => !o)} className={`relative h-8 w-14 rounded-full transition-colors ${on ? "bg-ink" : "bg-chip"}`} aria-pressed={on}>
            <span className="absolute top-1 flex size-6 items-center justify-center rounded-full transition-all duration-300" style={{ left: on ? 28 : 4, background: on ? "var(--bg)" : "var(--muted)", color: on ? "var(--ink)" : "var(--bg)" }}>
              {on && <Check size={14} strokeWidth={3} />}
            </span>
          </button>
        </div>
        <div className="flex gap-1">
          {[1, 2, 3, 4, 5].map((n) => (
            <button key={n} type="button" onClick={() => setStars(n)} className="press flex size-11 items-center justify-center rounded-2xl bg-chip" aria-label={`${n} stars`}>
              <Star size={20} fill={n <= stars ? "currentColor" : "none"} />
            </button>
          ))}
        </div>
      </Card>
    </LabShell>
  );
}
