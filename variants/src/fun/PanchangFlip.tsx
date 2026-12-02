import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const LIMBS = [
  { k: "Tithi", v: "Shukla Saptami", n: "Lunar day", d: "Ruled by the Sun. Good for steady work and travel.", pct: 62 },
  { k: "Vara", v: "Thursday", n: "Weekday", d: "Ruled by Jupiter. Study, teachers and blessings.", pct: 100 },
  { k: "Nakshatra", v: "Anuradha", n: "Lunar mansion", d: "Ruled by Saturn. Friendship, devotion, steady effort.", pct: 41 },
  { k: "Yoga", v: "Siddha", n: "Sun and Moon sum", d: "Accomplishment. Begin what you mean to finish.", pct: 78 },
  { k: "Karana", v: "Vanija", n: "Half tithi", d: "Trade and exchange. Fair for deals and purchases.", pct: 23 },
];

/** Panchanga as five flip cards: front is the value, back is what it means for the day. */
export function PanchangFlip() {
  const [up, setUp] = useState<number[]>([]);
  const toggle = (i: number) => setUp((u) => (u.includes(i) ? u.filter((x) => x !== i) : [...u, i]));
  return (
    <LabShell title="Panchanga">
      <div className="flex flex-col dgap-7">
        {LIMBS.map((l, i) => {
          const on = up.includes(i);
          return (
            <button key={l.k} type="button" onClick={() => toggle(i)} className="press relative h-[92px]" style={{ perspective: 800 }}>
              <span className="relative block size-full transition-transform duration-500" style={{ transformStyle: "preserve-3d", transform: on ? "rotateX(180deg)" : "none" }}>
                <span className="hair absolute inset-0 flex flex-col justify-between bg-card dp-13 text-left" style={{ backfaceVisibility: "hidden", borderRadius: rs(22) }}>
                  <span className="text-[10px] font-medium caps text-muted font-grotesk">{l.k}</span>
                  <span className="flex items-end justify-between">
                    <span className="text-[21px] font-semibold tracking-[-0.6px]">{l.v}</span>
                    <span className="text-[10.5px] text-muted">{l.n}</span>
                  </span>
                </span>
                <span className="absolute inset-0 flex flex-col justify-between bg-ink dp-13 text-left text-paper" style={{ backfaceVisibility: "hidden", transform: "rotateX(180deg)", borderRadius: rs(22) }}>
                  <span className="text-[12.5px] leading-[18px]">{l.d}</span>
                  <span className="h-[5px] w-full overflow-hidden rounded-full bg-paper/25">
                    <span className="block h-full rounded-full bg-paper" style={{ width: `${l.pct}%` }} />
                  </span>
                </span>
              </span>
            </button>
          );
        })}
      </div>
    </LabShell>
  );
}
