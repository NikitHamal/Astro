import { RotateCcw } from "lucide-react";
import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { rs } from "../lib/rs";
import { Card, LabShell } from "./Kit";

const MANTRAS: { name: string; planet: PlanetName; text: string }[] = [
  { name: "Surya", planet: "Sun", text: "Om Suryaya Namah" },
  { name: "Chandra", planet: "Moon", text: "Om Chandraya Namah" },
  { name: "Mangala", planet: "Mars", text: "Om Angarakaya Namah" },
  { name: "Budha", planet: "Mercury", text: "Om Budhaya Namah" },
  { name: "Guru", planet: "Jupiter", text: "Om Gurave Namah" },
  { name: "Shukra", planet: "Venus", text: "Om Shukraya Namah" },
  { name: "Shani", planet: "Saturn", text: "Om Sham Shanaishcharaya Namah" },
];
const BEADS = 108;
const R = 112;

export function Japa() {
  const [m, setM] = useState(4);
  const [n, setN] = useState(0);
  const mantra = MANTRAS[m];
  const bead = n % BEADS;
  const rounds = Math.floor(n / BEADS);

  const tap = () => {
    setN((x) => x + 1);
    navigator.vibrate?.(bead === BEADS - 1 ? [30, 40, 60] : 8);
  };

  return (
    <LabShell
      title="Japa"
      trail={
        <button type="button" onClick={() => setN(0)} aria-label="Reset" className="press flex dsz-36 items-center justify-center r-pill bg-chip">
          <RotateCcw size={16} />
        </button>
      }
    >
      <div className="noscroll flex gap-[3px] overflow-x-auto">
        {MANTRAS.map((x, i) => {
          const on = i === m;
          return (
            <button key={x.name} type="button" onClick={() => { setM(i); setN(0); }} className={`press flex shrink-0 items-center dgap-6 dpx-10 dh-34 text-[11.5px] font-medium transition-[background-color,border-radius] duration-200 ${on ? "bg-ink text-paper" : "bg-chip"}`} style={{ borderRadius: rs(on ? 14 : 8) }}>
              <PixelPlanet planet={x.planet} size={16} />
              {x.name}
            </button>
          );
        })}
      </div>

      <Card className="flex flex-col items-center dgap-10 dpy-14">
        <button type="button" onClick={tap} aria-label="Count a bead" className="relative size-[272px] max-w-full select-none" style={{ touchAction: "manipulation" }}>
          <svg viewBox="-136 -136 272 272" className="absolute inset-0 size-full" aria-hidden>
            <g style={{ transform: `rotate(${-bead * (360 / BEADS)}deg)`, transition: "transform 380ms cubic-bezier(0.2,0,0,1)" }}>
              {Array.from({ length: BEADS }, (_, i) => {
                const a = (i / BEADS) * Math.PI * 2 - Math.PI / 2;
                const done = i < bead;
                const now = i === bead;
                return (
                  <circle key={i} cx={Math.cos(a) * R} cy={Math.sin(a) * R} r={now ? 6.5 : i % 27 === 0 ? 4.6 : 3.2} fill={now ? "var(--ink)" : done ? "var(--ink)" : "var(--line)"} fillOpacity={done ? 0.55 : 1} style={{ transition: "r 200ms, fill 200ms" }} />
                );
              })}
            </g>
            <path d="M-6 -134 L6 -134 L0 -123 Z" fill="var(--ink)" />
          </svg>
          <span className="absolute inset-0 flex flex-col items-center justify-center">
            <span key={n} className="rise font-grotesk text-[56px] font-semibold leading-[56px] tracking-[-2px] tnum">{bead}</span>
            <span className="dmt-3 text-[11px] text-muted tnum">of {BEADS}</span>
            <span className="dmt-8"><PixelPlanet planet={mantra.planet} size={28} /></span>
          </span>
        </button>
        <div className="text-center">
          <div className="text-[14px] font-semibold">{mantra.text}</div>
          <div className="text-[11px] text-muted tnum">{rounds} {rounds === 1 ? "round" : "rounds"}, {n} total</div>
        </div>
      </Card>
    </LabShell>
  );
}
