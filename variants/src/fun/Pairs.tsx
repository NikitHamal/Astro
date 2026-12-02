import { useEffect, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const NAMES: PlanetName[] = ["Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Rahu"];

const deal = () => {
  const d = [...NAMES, ...NAMES].map((p, i) => ({ id: i, p }));
  for (let i = d.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [d[i], d[j]] = [d[j], d[i]];
  }
  return d;
};

/** Graha pairs: sixteen face-down cards, find the eight matching grahas in as few turns as you can. */
export function Pairs() {
  const [cards, setCards] = useState(deal);
  const [open, setOpen] = useState<number[]>([]);
  const [done, setDone] = useState<PlanetName[]>([]);
  const [moves, setMoves] = useState(0);
  const [best, setBest] = useState<number | null>(null);
  const won = done.length === NAMES.length;

  useEffect(() => {
    if (open.length !== 2) return;
    const [a, b] = open.map((i) => cards.find((c) => c.id === i)!);
    setMoves((m) => m + 1);
    const t = window.setTimeout(() => {
      if (a.p === b.p) setDone((d) => [...d, a.p]);
      setOpen([]);
    }, a.p === b.p ? 350 : 800);
    return () => window.clearTimeout(t);
  }, [open, cards]);

  useEffect(() => {
    if (won) setBest((b) => (b === null ? moves : Math.min(b, moves)));
  }, [won, moves]);

  const flip = (id: number) => {
    if (open.length >= 2 || open.includes(id)) return;
    setOpen((o) => [...o, id]);
  };
  const again = () => {
    setCards(deal());
    setOpen([]);
    setDone([]);
    setMoves(0);
  };

  return (
    <LabShell title="Graha pairs">
      <div className="grid grid-cols-4 gap-[6px]">
        {cards.map((c) => {
          const up = open.includes(c.id) || done.includes(c.p);
          return (
            <button
              key={c.id}
              type="button"
              onClick={() => flip(c.id)}
              className="press relative aspect-[3/4] [perspective:600px]"
              aria-label={up ? c.p : "Card"}
            >
              <div className="absolute inset-0 transition-transform duration-500 [transform-style:preserve-3d]" style={{ transform: up ? "rotateY(180deg)" : "none" }}>
                <div className="absolute inset-0 bg-ink [backface-visibility:hidden]" style={{ borderRadius: rs(14) }}>
                  <div className="absolute inset-[6px] border border-paper/30" style={{ borderRadius: rs(9) }} />
                </div>
                <div
                  className={`hair absolute inset-0 flex flex-col items-center justify-center gap-1 [backface-visibility:hidden] ${done.includes(c.p) ? "bg-pos-wash" : "bg-card"}`}
                  style={{ borderRadius: rs(14), transform: "rotateY(180deg)" }}
                >
                  <PixelPlanet planet={c.p} size={34} />
                  <span className="text-[9.5px] text-muted">{c.p}</span>
                </div>
              </div>
            </button>
          );
        })}
      </div>
      <div className="flex items-center justify-between">
        <div className="text-[13px] font-semibold tnum">{won ? `Cleared in ${moves} turns` : `Turns ${moves}`}</div>
        <div className="text-[10.5px] text-muted tnum">{best === null ? "" : `Best ${best}`}</div>
      </div>
      <button type="button" onClick={again} className="press h-[46px] w-full bg-ink text-[13px] font-medium text-paper" style={{ borderRadius: rs(23) }}>
        {won ? "Play again" : "Reshuffle"}
      </button>
    </LabShell>
  );
}
