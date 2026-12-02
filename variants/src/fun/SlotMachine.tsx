import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const PLANETS: PlanetName[] = ["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Rahu", "Ketu"];
const AREAS = ["Career", "Home", "Love", "Study", "Money", "Health", "Travel", "Rest"];
const MOVES = ["Begin", "Wait", "Ask", "Give", "Finish", "Speak", "Listen", "Walk"];
const H = 76;

function Reel({ items, at, spinning, delay, render }: { items: string[]; at: number; spinning: boolean; delay: number; render: (v: string) => React.ReactNode }) {
  const loop = [...items, ...items, ...items];
  const y = -(items.length + at) * H;
  return (
    <div className="relative h-[76px] flex-1 overflow-hidden bg-chip" style={{ borderRadius: rs(18) }}>
      <div style={{ transform: `translateY(${spinning ? y - items.length * H * 2 : y}px)`, transition: spinning ? `transform ${900 + delay}ms cubic-bezier(0.2,0.7,0.2,1)` : "none" }}>
        {loop.map((v, i) => (
          <div key={i} className="flex h-[76px] items-center justify-center">
            {render(v)}
          </div>
        ))}
      </div>
    </div>
  );
}

/** Graha spin: pull the lever and three reels settle on a planet, a life area and a move for the day. */
export function SlotMachine() {
  const [res, setRes] = useState([0, 0, 0]);
  const [spin, setSpin] = useState(false);
  const [count, setCount] = useState(0);

  const pull = () => {
    if (spin) return;
    setRes([Math.floor(Math.random() * 9), Math.floor(Math.random() * 8), Math.floor(Math.random() * 8)]);
    setSpin(true);
    setCount((c) => c + 1);
    window.setTimeout(() => setSpin(false), 1500);
  };
  const shown = spin ? res : res;

  return (
    <LabShell title="Graha spin">
      <div className="hair r-lg bg-card dp-13">
        <div className="flex dgap-6">
          <Reel items={PLANETS} at={shown[0]} spinning={spin} delay={0} render={(v) => <span className="flex flex-col items-center"><PixelPlanet planet={v as PlanetName} size={34} /><span className="text-[10px] text-muted">{v}</span></span>} />
          <Reel items={AREAS} at={shown[1]} spinning={spin} delay={250} render={(v) => <span className="text-[14px] font-semibold">{v}</span>} />
          <Reel items={MOVES} at={shown[2]} spinning={spin} delay={500} render={(v) => <span className="text-[14px] font-semibold">{v}</span>} />
        </div>
        <div className="dmt-13 text-center text-[15px] font-semibold tracking-[-0.3px]">
          {count === 0 ? "Pull to spin" : `${MOVES[shown[2]]} in ${AREAS[shown[1]].toLowerCase()}, under ${PLANETS[shown[0]]}`}
        </div>
        <button type="button" onClick={pull} disabled={spin} className="press dmt-11 flex h-[48px] w-full items-center justify-center bg-ink text-[13px] font-medium text-paper disabled:opacity-60" style={{ borderRadius: rs(24) }}>
          {spin ? "Spinning" : "Spin"}
        </button>
      </div>
      <div className="text-center text-[10.5px] text-muted tnum">Spins today: {count}</div>
    </LabShell>
  );
}
