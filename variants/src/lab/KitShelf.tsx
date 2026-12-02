import { Check, ChevronDown, Plus, Save, Share2, Star, X } from "lucide-react";
import { useState } from "react";
import { Card, Label, LabShell, Seg } from "./Kit";
import { rs } from "../lib/rs";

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
    <div className="relative dh-44">
      <div className="absolute inset-x-0 top-1/2 flex h-4 -translate-y-1/2 items-center">
        <div className="h-full rounded-l-full rounded-r-[calc(4px*var(--rs))] bg-ink" style={{ width: `calc(${value}% - 8px)` }} />
        <div className="dmx-4 dh-44 w-1 shrink-0 rounded-full bg-ink" />
        <div className="h-full flex-1 rounded-l-[calc(4px*var(--rs))] rounded-r-full bg-chip" />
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
      <div className="flex flex-wrap dgap-6">
        {["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus"].map((c) => {
          const sel = chips.includes(c);
          return (
            <button
              key={c}
              type="button"
              onClick={() => setChips((p) => (sel ? p.filter((x) => x !== c) : [...p, c]))}
              className={`press flex dh-36 items-center dgap-6 text-[13px] font-medium transition-[background-color,padding,border-radius] duration-200 ${sel ? "bg-ink dpl-10 dpr-14 text-paper" : "bg-chip dpx-14"}`}
              style={{ borderRadius: rs(sel ? 14 : 20) }}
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
          <button type="button" className="press flex dh-44 flex-1 items-center justify-center dgap-8 bg-ink text-[14px] font-medium text-paper" style={{ borderRadius: "24px 6px 6px 24px" }}>
            <Save size={18} /> Save chart
          </button>
          <button type="button" onClick={() => setSplit((s) => !s)} className="press flex dh-44 w-14 items-center justify-center bg-ink text-paper transition-[border-radius] duration-200" style={{ borderRadius: split ? rs(24) : `${rs(6)} ${rs(24)} ${rs(24)} ${rs(6)}` }} aria-label="More">
            <ChevronDown size={20} className="transition-transform duration-200" style={{ transform: split ? "rotate(180deg)" : "none" }} />
          </button>
        </div>
        {split && (
          <div className="rise hair r-md absolute left-0 right-0 top-14 z-10 overflow-hidden bg-card">
            {["Save as PDF", "Save as image", "Duplicate"].map((t) => (
              <button key={t} type="button" onClick={() => setSplit(false)} className="press block w-full border-b border-line dpx-14 dpy-10 text-left text-[13px] last:border-0">
                {t}
              </button>
            ))}
          </div>
        )}
      </div>

      <Label>FAB menu</Label>
      <Card className="flex h-[210px] flex-col items-end justify-end dgap-8">
        {fab &&
          [[Share2, "Share"], [Star, "Favourite"], [Save, "Save"]].map(([Icon, label], i) => {
            const I = Icon as typeof Save;
            return (
              <button key={label as string} type="button" className="rise press flex dh-44 items-center dgap-8 r-pill bg-chip dpl-14 dpr-18 text-[13px] font-medium" style={{ animationDelay: `${(2 - i) * 40}ms` }}>
                <I size={18} /> {label as string}
              </button>
            );
          })}
        <button type="button" onClick={() => setFab((f) => !f)} className="press flex dsz-52 items-center justify-center bg-ink text-paper transition-[border-radius] duration-300" style={{ borderRadius: rs(fab ? 28 : 18) }} aria-label="Actions">
          {fab ? <X size={24} /> : <Plus size={24} />}
        </button>
      </Card>

      <Label>Progress</Label>
      <Card className="flex flex-col dgap-10">
        <Wavy value={prog} />
        <GapSlider value={prog} onChange={setProg} />
        <div className="flex items-center dgap-14">
          <div className="morph dsz-44 bg-ink" />
          <div className="morph dsz-32 bg-muted" style={{ animationDelay: "-0.8s" }} />
          <div className="morph size-6 bg-chip" style={{ animationDelay: "-1.6s" }} />
        </div>
      </Card>

      <Label>Slider, switch, rating</Label>
      <Card className="flex flex-col dgap-8">
        <GapSlider value={vol} onChange={setVol} />
        <div className="flex items-center justify-between">
          <span className="text-[14px] font-medium">Notifications</span>
          <button type="button" onClick={() => setOn((o) => !o)} className={`relative h-8 w-14 r-pill transition-colors ${on ? "bg-ink" : "bg-chip"}`} aria-pressed={on}>
            <span className="absolute top-1 flex size-6 items-center justify-center rounded-full transition-all duration-300" style={{ left: on ? 28 : 4, background: on ? "var(--bg)" : "var(--muted)", color: on ? "var(--ink)" : "var(--bg)" }}>
              {on && <Check size={14} strokeWidth={3} />}
            </span>
          </button>
        </div>
        <div className="flex dgap-4">
          {[1, 2, 3, 4, 5].map((n) => (
            <button key={n} type="button" onClick={() => setStars(n)} className="press flex dsz-40 items-center justify-center rounded-2xl bg-chip" aria-label={`${n} stars`}>
              <Star size={20} fill={n <= stars ? "currentColor" : "none"} />
            </button>
          ))}
        </div>
      </Card>
    </LabShell>
  );
}
