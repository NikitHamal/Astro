import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const NAK = ["Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada"];
const TITHI = ["Saptami", "Ashtami", "Navami", "Dashami", "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima", "Pratipada"];
const DAYS = ["Thursday", "Friday", "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday"];

/** Tear-off calendar: tap the sheet and it flips away to the next day. */
export function TearCalendar() {
  const [day, setDay] = useState(0);
  const [tear, setTear] = useState(false);
  const flip = (dir: 1 | -1) => {
    if (tear) return;
    setTear(true);
    window.setTimeout(() => { setDay((d) => Math.max(0, d + dir)); setTear(false); }, 420);
  };
  const sheet = (d: number) => (
    <div className="absolute inset-0 flex flex-col items-center justify-center bg-card" style={{ borderRadius: rs(26), border: "1px solid var(--line)" }}>
      <div className="font-grotesk text-[11px] font-medium caps text-muted">{DAYS[d % 7]}</div>
      <div className="text-[96px] font-semibold leading-none tracking-[-5px] tnum">{18 + d}</div>
      <div className="dmt-7 text-[14px] font-medium">{TITHI[d % 10]}</div>
      <div className="text-[12px] text-muted">{NAK[d % 10]}</div>
    </div>
  );
  return (
    <LabShell title="Calendar">
      <div className="relative mx-auto h-[300px] w-full max-w-[300px]" style={{ perspective: 900 }}>
        {sheet(day + 1)}
        <div className="absolute inset-0 transition-transform duration-[420ms]" style={{ transformOrigin: "top center", transform: tear ? "rotateX(-95deg)" : "none", transitionTimingFunction: "cubic-bezier(0.4,0,0.9,0.4)", opacity: tear ? 0.2 : 1, backfaceVisibility: "hidden" }}>
          {sheet(day)}
        </div>
      </div>
      <div className="flex gap-[3px]">
        <button type="button" onClick={() => flip(-1)} className="press flex dh-44 flex-1 items-center justify-center bg-chip text-[13px] font-medium" style={{ borderRadius: `${rs(22)} ${rs(8)} ${rs(8)} ${rs(22)}` }}>Back</button>
        <button type="button" onClick={() => flip(1)} className="press flex dh-44 flex-1 items-center justify-center bg-ink text-[13px] font-medium text-paper" style={{ borderRadius: `${rs(8)} ${rs(22)} ${rs(22)} ${rs(8)}` }}>Tear off</button>
      </div>
    </LabShell>
  );
}
