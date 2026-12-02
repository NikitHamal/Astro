import { useEffect, useRef, useState } from "react";
import { rs } from "../lib/rs";
import { DECK } from "./deck";
import { Card, Label, LabShell } from "./Kit";

const TITHI = ["Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami", "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami", "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi"];
const tithiName = (d: number) => (d === 14 ? "Purnima" : d === 29 ? "Amavasya" : TITHI[d % 15]);
const NOTE: Record<number, string> = {
  3: "Ganesha day. Begin things, clear obstacles.",
  7: "Durga day. Strength and resolve.",
  10: "Ekadashi. Fast lightly, keep the mind clear.",
  12: "Pradosh. Evening worship of Shiva.",
  14: "The full or new moon. Peak of the cycle, turn inward.",
};
const note = (d: number) => NOTE[d % 15] ?? "An ordinary day. Steady work suits it.";
const illum = (d: number) => (1 - Math.cos(((d + 0.5) / 30) * Math.PI * 2)) / 2;

/** Lit limb as a half circle, terminator as an ellipse; mirrored while waning. */
function Moon({ day, size, ring = false }: { day: number; size: number; ring?: boolean }) {
  const p = (day + 0.5) / 30;
  const cos = Math.cos((p < 0.5 ? p : 1 - p) * 2 * Math.PI);
  const r = 50;
  const lit = `M0,${-r}A${r},${r} 0 0 1 0,${r}A${Math.abs(cos) * r},${r} 0 0 ${cos > 0 ? 0 : 1} 0,${-r}Z`;
  return (
    <svg viewBox="-56 -56 112 112" width={size} height={size} aria-hidden>
      <circle r={r} fill="var(--chip)" stroke={ring ? "var(--ink)" : "var(--line)"} strokeWidth={ring ? 4 : 1.5} />
      <path d={lit} fill="var(--ink)" transform={p >= 0.5 ? "scale(-1,1)" : undefined} />
    </svg>
  );
}

export function MoonDial() {
  const [day, setDay] = useState(11);
  const rail = useRef<HTMLDivElement>(null);
  useEffect(() => {
    const el = rail.current?.children[day] as HTMLElement | undefined;
    el?.scrollIntoView({ inline: "center", block: "nearest", behavior: "smooth" });
  }, [day]);
  const waxing = day < 15;
  const nak = DECK[Math.floor((((day + 0.5) / 29.53) * 27 + 3) % 27)][0];
  const f = illum(day);
  const pts = Array.from({ length: 30 }, (_, i) => `${(i / 29) * 300},${60 - illum(i) * 52}`).join(" ");

  return (
    <LabShell title="Tithi">
      <Card className="flex flex-col items-center dgap-9 text-center">
        <div key={day} className="rise">
          <Moon day={day} size={148} />
        </div>
        <div>
          <div className="text-[22px] font-semibold tracking-[-0.6px]">{tithiName(day)}</div>
          <div className="text-[11.5px] text-muted">{waxing ? "Shukla" : "Krishna"} paksha, day {(day % 15) + 1}</div>
        </div>
        <div className="flex w-full gap-[3px]">
          {[["Lit", `${Math.round(f * 100)}%`], ["Moon in", nak], ["Phase", waxing ? "Waxing" : "Waning"]].map(([k, v], i) => (
            <div key={k} className="min-w-0 flex-1 bg-chip dpx-8 dpy-8" style={{ borderRadius: i === 0 ? `${rs(12)} ${rs(4)} ${rs(4)} ${rs(12)}` : i === 2 ? `${rs(4)} ${rs(12)} ${rs(12)} ${rs(4)}` : rs(4) }}>
              <div className="text-[10px] text-muted">{k}</div>
              <div className="truncate text-[12.5px] font-semibold tnum">{v}</div>
            </div>
          ))}
        </div>
      </Card>

      <div>
        <Label>Lunar month</Label>
        <div ref={rail} className="noscroll flex gap-[3px] overflow-x-auto dpb-3" style={{ scrollSnapType: "x proximity" }}>
          {Array.from({ length: 30 }, (_, i) => {
            const on = i === day;
            return (
              <button
                key={i}
                type="button"
                onClick={() => setDay(i)}
                className={`press flex shrink-0 flex-col items-center dgap-4 dpx-7 dpy-8 transition-[background-color] duration-200 ${on ? "bg-ink text-paper" : "bg-chip"}`}
                style={{ borderRadius: rs(on ? 14 : 8), scrollSnapAlign: "center", width: 48 }}
              >
                <span className="rounded-full" style={{ background: on ? "var(--bg)" : "transparent" }}>
                  <Moon day={i} size={30} />
                </span>
                <span className="text-[10px] font-medium tnum">{i + 1}</span>
              </button>
            );
          })}
        </div>
      </div>

      <Card>
        <Label right={<span className="normal-case tracking-normal tnum">Day {day + 1} of 30</span>}>Light across the month</Label>
        <svg viewBox="0 0 300 64" className="w-full" aria-hidden>
          <polyline points={pts} fill="none" stroke="var(--line)" strokeWidth="2" strokeLinejoin="round" />
          <line x1={(day / 29) * 300} x2={(day / 29) * 300} y1="0" y2="64" stroke="var(--ink)" strokeWidth="1.2" style={{ transition: "all 300ms cubic-bezier(0.2,0,0,1)" }} />
          <circle cx={(day / 29) * 300} cy={60 - f * 52} r="4.5" fill="var(--ink)" style={{ transition: "all 300ms cubic-bezier(0.2,0,0,1)" }} />
        </svg>
      </Card>

      <div className="bg-ink dp-12 text-[12.5px] leading-[19px] text-paper" style={{ borderRadius: rs(14) }}>
        {note(day)}
      </div>
    </LabShell>
  );
}
