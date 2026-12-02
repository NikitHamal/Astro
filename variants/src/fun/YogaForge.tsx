import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const P: PlanetName[] = ["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Rahu", "Ketu"];
const key = (a: string, b: string) => [a, b].sort().join("+");

const YOGAS: Record<string, [string, string]> = {
  [key("Moon", "Jupiter")]: ["Gajakesari", "Honour, wisdom and a name that outlasts setbacks."],
  [key("Sun", "Mercury")]: ["Budhaditya", "Sharp mind, standing in learned or official circles."],
  [key("Moon", "Mars")]: ["Chandra Mangala", "Earning drive and a restless, fast temper."],
  [key("Mars", "Saturn")]: ["Sangharsha", "Hard labour that finally builds something solid."],
  [key("Venus", "Mercury")]: ["Lakshmi touch", "Charm with numbers, art that sells."],
  [key("Jupiter", "Venus")]: ["Guru Shukra", "Two teachers in one chart, comfort and conscience pull apart."],
  [key("Sun", "Moon")]: ["Amavasya", "Mind and soul fused, inward and intense."],
  [key("Moon", "Saturn")]: ["Punarphoo", "Heavy moods, deep patience, late reward."],
  [key("Sun", "Rahu")]: ["Grahana", "Ambition shadowed by a need to be seen."],
  [key("Moon", "Rahu")]: ["Chandra Grahana", "An imaginative, anxious mind chasing something new."],
  [key("Jupiter", "Rahu")]: ["Guru Chandala", "Unusual teachers, a rule broken for a bigger truth."],
  [key("Jupiter", "Ketu")]: ["Moksha seed", "Spiritual pull, little interest in the usual race."],
  [key("Mars", "Rahu")]: ["Angaraka", "Courage with no brake. Channel it."],
  [key("Venus", "Saturn")]: ["Slow love", "Late but durable bonds."],
  [key("Mars", "Jupiter")]: ["Guru Mangala", "Principled action, a good fighter for a good cause."],
};

/** Yoga forge: drop two grahas into the crucible and see which yoga, if any, they make. */
export function YogaForge() {
  const [a, setA] = useState<PlanetName | null>("Moon");
  const [b, setB] = useState<PlanetName | null>("Jupiter");
  const res = a && b && a !== b ? YOGAS[key(a, b)] : null;

  const toggle = (p: PlanetName) => {
    if (a === p) return setA(null);
    if (b === p) return setB(null);
    if (!a) return setA(p);
    if (!b) return setB(p);
    setA(b);
    setB(p);
  };

  return (
    <LabShell title="Yoga forge">
      <div className="hair r-lg flex h-[168px] items-center justify-center bg-card dgap-13">
        <Slot p={a} />
        <span className="font-grotesk text-[20px] text-muted">+</span>
        <Slot p={b} />
      </div>
      <div key={`${a}${b}`} className="rise r-card bg-chip dp-13" style={res ? { background: "var(--hero)", color: "var(--hero-ink)" } : undefined}>
        <div className="text-[22px] font-semibold tracking-[-0.5px]">{res ? res[0] : a && b ? "No named yoga" : "Choose two"}</div>
        <div className="dmt-4 text-[12.5px] leading-relaxed" style={{ opacity: 0.85 }}>{res ? res[1] : a && b ? "They share a house, but nothing classic is formed." : ""}</div>
      </div>
      <div className="grid grid-cols-5 gap-[3px]">
        {P.map((p) => {
          const on = a === p || b === p;
          return (
            <button key={p} type="button" onClick={() => toggle(p)} className={`press flex h-[60px] items-center justify-center ${on ? "bg-ink" : "bg-chip"}`} style={{ borderRadius: rs(on ? 26 : 12) }} aria-label={p}>
              <PixelPlanet planet={p} size={32} />
            </button>
          );
        })}
      </div>
    </LabShell>
  );
}

function Slot({ p }: { p: PlanetName | null }) {
  return (
    <div className="flex h-[104px] w-[104px] items-center justify-center bg-chip" style={{ borderRadius: rs(30), color: "var(--ink)" }}>
      {p ? (
        <div key={p} className="rise flex flex-col items-center">
          <PixelPlanet planet={p} size={58} />
          <span className="text-[11px] text-muted">{p}</span>
        </div>
      ) : (
        <span className="text-[11px] text-muted">Empty</span>
      )}
    </div>
  );
}
