import { RotateCcw } from "lucide-react";
import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { polar } from "../lib/geo";
import { Card, LabShell } from "./Kit";

const MANTRAS: { planet: PlanetName; text: string }[] = [
  { planet: "Sun", text: "Om Hraam Hreem Hraum Sah Suryaya Namah" },
  { planet: "Moon", text: "Om Shraam Shreem Shraum Sah Chandraya Namah" },
  { planet: "Mars", text: "Om Kraam Kreem Kraum Sah Bhaumaya Namah" },
  { planet: "Mercury", text: "Om Braam Breem Braum Sah Budhaya Namah" },
  { planet: "Jupiter", text: "Om Graam Greem Graum Sah Gurave Namah" },
  { planet: "Venus", text: "Om Draam Dreem Draum Sah Shukraya Namah" },
  { planet: "Saturn", text: "Om Praam Preem Praum Sah Shanaye Namah" },
];

const S = 300;
const C = S / 2;

/** A mala of 108 beads. Each tap fills one; the ring clears and a round is counted at the last. */
export function Japa() {
  const [m, setM] = useState(6);
  const [n, setN] = useState(0);
  const [rounds, setRounds] = useState(0);

  const tap = () => {
    navigator.vibrate?.(12);
    if (n + 1 >= 108) {
      setN(0);
      setRounds((r) => r + 1);
    } else setN(n + 1);
  };

  return (
    <LabShell
      title="Japa"
      trail={
        <button type="button" onClick={() => { setN(0); setRounds(0); }} className="press flex size-11 items-center justify-center rounded-full bg-chip" aria-label="Reset">
          <RotateCcw size={18} />
        </button>
      }
    >
      <div className="noscroll -mx-4 flex gap-1.5 overflow-x-auto px-4">
        {MANTRAS.map((x, i) => (
          <button
            key={x.planet}
            type="button"
            onClick={() => { setM(i); setN(0); }}
            className={`press flex shrink-0 items-center gap-2 rounded-full py-1.5 pl-2 pr-4 text-[13px] font-medium transition-colors ${i === m ? "bg-ink text-paper" : "bg-chip"}`}
          >
            <PixelPlanet planet={x.planet} size={22} />
            {x.planet}
          </button>
        ))}
      </div>
      <Card className="flex flex-col items-center py-4">
        <div className="relative w-full max-w-[320px]">
          <svg viewBox={`0 0 ${S} ${S}`} className="block w-full">
            {Array.from({ length: 108 }, (_, i) => {
              const [x, y] = polar(C, C, 128, (i / 108) * 360);
              const done = i < n;
              const head = i === n;
              return <circle key={i} cx={x} cy={y} r={head ? 5.2 : 3.6} fill={done ? "var(--ink)" : head ? "var(--ink)" : "var(--chip)"} style={{ transition: "all 150ms" }} />;
            })}
          </svg>
          <button type="button" onClick={tap} className="absolute inset-[16%] flex flex-col items-center justify-center rounded-full bg-ink text-paper transition-transform active:scale-[0.96]" aria-label="Count">
            <span className="text-[64px] font-semibold leading-none tracking-[-2px] tnum">{n}</span>
            <span className="mt-1 text-[14px] text-paper/65 tnum">Round {rounds + 1}</span>
          </button>
        </div>
        <div className="mt-2 px-4 text-center text-[15px] font-medium leading-6">{MANTRAS[m].text}</div>
      </Card>
    </LabShell>
  );
}
