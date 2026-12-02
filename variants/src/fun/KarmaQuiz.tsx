import { RotateCcw } from "lucide-react";
import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const Q: { q: string; a: [string, PlanetName][] }[] = [
  { q: "A free evening. You would", a: [["Cook for people", "Moon"], ["Start a project", "Mars"], ["Read alone", "Saturn"], ["Go somewhere new", "Rahu"]] },
  { q: "Your friends call you", a: [["The steady one", "Saturn"], ["The funny one", "Mercury"], ["The wise one", "Jupiter"], ["The charming one", "Venus"]] },
  { q: "Success to you is", a: [["Being recognised", "Sun"], ["Being free", "Ketu"], ["Being loved", "Venus"], ["Being right", "Jupiter"]] },
];

/** Karma quiz: three questions, each answer votes for a graha; the one with most votes is yours. */
export function KarmaQuiz() {
  const [i, setI] = useState(0);
  const [votes, setVotes] = useState<PlanetName[]>([]);
  const done = i >= Q.length;
  const tally = votes.reduce<Record<string, number>>((m, p) => ({ ...m, [p]: (m[p] ?? 0) + 1 }), {});
  const top = (Object.entries(tally).sort((x, y) => y[1] - x[1])[0]?.[0] ?? "Sun") as PlanetName;

  return (
    <LabShell title="Karma quiz" trail={<button type="button" onClick={() => { setI(0); setVotes([]); }} className="press flex dsz-36 items-center justify-center r-pill bg-chip" aria-label="Restart"><RotateCcw size={16} /></button>}>
      {done ? (
        <div className="rise hair r-lg flex flex-col items-center dgap-9 bg-card dpy-24">
          <PixelPlanet planet={top} size={92} />
          <div className="text-[26px] font-semibold tracking-[-0.8px]">{top}</div>
        </div>
      ) : (
        <div key={i} className="rise flex flex-col dgap-9">
          <div className="flex gap-[3px]">
            {Q.map((_, n) => (
              <span key={n} className="h-[5px] flex-1 rounded-full" style={{ background: n <= i ? "var(--ink)" : "var(--chip)" }} />
            ))}
          </div>
          <div className="dpy-9 text-[21px] font-semibold leading-7 tracking-[-0.6px]">{Q[i].q}</div>
          <div className="flex flex-col gap-[3px]">
            {Q[i].a.map(([label, planet], n) => (
              <button
                key={label}
                type="button"
                onClick={() => { setVotes((v) => [...v, planet]); setI(i + 1); }}
                className="press hair bg-card dp-13 text-left text-[13.5px] font-medium"
                style={{ borderRadius: `${rs(n === 0 ? 22 : 8)} ${rs(n === 0 ? 22 : 8)} ${rs(n === 3 ? 22 : 8)} ${rs(n === 3 ? 22 : 8)}` }}
              >
                {label}
              </button>
            ))}
          </div>
        </div>
      )}
    </LabShell>
  );
}
