import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { Card, LabShell } from "./Kit";

const DECK: [string, PlanetName, string, string][] = [
  ["Ashwini", "Ketu", "Ashwini Kumaras", "Begin the healing you have been postponing."],
  ["Bharani", "Venus", "Yama", "Carry only what you can carry well."],
  ["Krittika", "Sun", "Agni", "Burn off the thing that is not yours."],
  ["Rohini", "Moon", "Brahma", "Plant it and let it grow."],
  ["Mrigashira", "Mars", "Soma", "Keep searching; the trail is warm."],
  ["Ardra", "Rahu", "Rudra", "After the storm, the ground is clear."],
  ["Punarvasu", "Jupiter", "Aditi", "You are allowed to return."],
  ["Pushya", "Saturn", "Brihaspati", "Nourish what feeds you back."],
  ["Ashlesha", "Mercury", "Nagas", "Say less; see more."],
  ["Magha", "Ketu", "Pitris", "Honour the line you come from."],
  ["Purva Phalguni", "Venus", "Bhaga", "Rest is also work."],
  ["Uttara Phalguni", "Sun", "Aryaman", "Give your word, then keep it."],
  ["Hasta", "Moon", "Savitar", "Make something with your hands."],
  ["Chitra", "Mars", "Vishvakarma", "Design the day you want."],
  ["Swati", "Rahu", "Vayu", "Bend, do not break."],
  ["Vishakha", "Jupiter", "Indra and Agni", "Pick one goal and aim."],
  ["Anuradha", "Saturn", "Mitra", "Friendship is a practice."],
  ["Jyeshtha", "Mercury", "Indra", "Lead by going first."],
  ["Mula", "Ketu", "Nirriti", "Dig until you hit the root."],
  ["Purva Ashadha", "Venus", "Apas", "Wash off yesterday."],
  ["Uttara Ashadha", "Sun", "Vishvadevas", "Slow wins hold."],
  ["Shravana", "Moon", "Vishnu", "Listen before you answer."],
  ["Dhanishta", "Mars", "Vasus", "Find the rhythm and ride it."],
  ["Shatabhisha", "Rahu", "Varuna", "A hundred small cures."],
  ["Purva Bhadrapada", "Jupiter", "Aja Ekapada", "Burn bright, burn briefly."],
  ["Uttara Bhadrapada", "Saturn", "Ahir Budhnya", "Go deep, stay quiet."],
  ["Revati", "Mercury", "Pushan", "Safe passage; go."],
];

/** Draw a nakshatra card for the day: shuffle, turn, read. */
export function Oracle() {
  const [pick, setPick] = useState<number | null>(null);
  const [shuffling, setShuffling] = useState(false);
  const [n, setN] = useState(0);

  const draw = () => {
    if (shuffling) return;
    setPick(null);
    setShuffling(true);
    navigator.vibrate?.([10, 40, 10]);
    window.setTimeout(() => {
      setPick(Math.floor(Math.random() * DECK.length));
      setShuffling(false);
      setN((x) => x + 1);
    }, 800);
  };
  const c = pick === null ? null : DECK[pick];

  return (
    <LabShell title="Daily card">
      <Card className="flex flex-col items-center dpy-20">
        <div key={shuffling ? "s" : "r"} className={`aspect-[3/4] w-[62%] max-w-[240px] [perspective:900px] ${shuffling ? "shuffle" : ""}`}>
          <div className="flip relative size-full" style={{ transform: c ? "rotateY(180deg)" : "none" }}>
            <div className="face absolute inset-0 flex items-center justify-center rounded-[calc(24px*var(--rs))] bg-ink">
              <div className="flex size-20 items-center justify-center rounded-full border-2 border-paper/30">
                <svg width="38" height="38" viewBox="0 0 40 40">
                  <path d="M20 4.5c.9 4.1 2.3 5.5 6.4 6.4-4.1.9-5.5 2.3-6.4 6.4-.9-4.1-2.3-5.5-6.4-6.4 4.1-.9 5.5-2.3 6.4-6.4Z" fill="var(--bg)" />
                  <path d="M8.5 22.5h23a11.5 11.5 0 0 1-23 0Z" fill="var(--bg)" />
                </svg>
              </div>
            </div>
            <div className="face hair absolute inset-0 flex flex-col items-center justify-between rounded-[calc(24px*var(--rs))] bg-card dp-16 text-center" style={{ transform: "rotateY(180deg)" }}>
              {c && (
                <>
                  <span className="self-start font-grotesk text-[10px] font-bold text-muted tnum">{String((pick ?? 0) + 1).padStart(2, "0")} / 27</span>
                  <PixelPlanet planet={c[1]} size={65} />
                  <div>
                    <div className="text-[15.5px] font-semibold leading-5 tracking-[-0.3px]">{c[0]}</div>
                    <div className="text-[10px] text-muted">
                      {c[1]}, {c[2]}
                    </div>
                  </div>
                </>
              )}
            </div>
          </div>
        </div>
        <div className="dmt-16 min-h-[48px] max-w-[280px] text-center text-[13.5px] font-medium leading-5">{c ? c[3] : ""}</div>
        <button type="button" onClick={draw} disabled={shuffling} className="press dmt-9 dh-40 r-pill bg-ink dpx-25 text-[12.5px] font-medium text-paper disabled:opacity-60">
          {n === 0 ? "Draw a card" : "Draw again"}
        </button>
      </Card>
    </LabShell>
  );
}
