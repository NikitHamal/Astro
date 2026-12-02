import { RotateCcw } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

const PAIRS: [string, string][] = [["Aries", "Mars"], ["Taurus", "Venus"], ["Gemini", "Mercury"], ["Cancer", "Moon"], ["Leo", "Sun"], ["Capricorn", "Saturn"]];

function deal() {
  const tiles = PAIRS.flatMap(([a, b], i) => [{ id: `${i}a`, pair: i, label: a }, { id: `${i}b`, pair: i, label: b }]);
  for (let i = tiles.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [tiles[i], tiles[j]] = [tiles[j], tiles[i]];
  }
  return tiles;
}

/** Rashi match: flip two tiles to pair each sign with the graha that rules it. */
export function RashiMatch() {
  const [tiles, setTiles] = useState(deal);
  const [open, setOpen] = useState<string[]>([]);
  const [done, setDone] = useState<number[]>([]);
  const [moves, setMoves] = useState(0);
  const won = done.length === PAIRS.length;
  const byId = useMemo(() => Object.fromEntries(tiles.map((t) => [t.id, t])), [tiles]);

  useEffect(() => {
    if (open.length !== 2) return;
    const [a, b] = open.map((i) => byId[i]);
    const id = window.setTimeout(() => {
      if (a.pair === b.pair) setDone((d) => [...d, a.pair]);
      setOpen([]);
    }, 700);
    return () => window.clearTimeout(id);
  }, [open, byId]);

  const flip = (id: string) => {
    if (open.length >= 2 || open.includes(id) || done.includes(byId[id].pair)) return;
    setOpen((o) => [...o, id]);
    if (open.length === 1) setMoves((m) => m + 1);
  };
  const reset = () => { setTiles(deal()); setOpen([]); setDone([]); setMoves(0); };

  return (
    <LabShell title="Rashi match" trail={<button type="button" onClick={reset} className="press flex dsz-36 items-center justify-center r-pill bg-chip" aria-label="Reset"><RotateCcw size={16} /></button>}>
      <div className="flex items-baseline justify-between">
        <div className="text-[19px] font-semibold tracking-[-0.5px] tnum">{won ? `Done in ${moves}` : `${done.length} of ${PAIRS.length}`}</div>
        <div className="text-[11px] text-muted tnum">{moves} moves</div>
      </div>
      <div className="grid grid-cols-3 gap-[6px]">
        {tiles.map((t) => {
          const up = open.includes(t.id) || done.includes(t.pair);
          const good = done.includes(t.pair);
          return (
            <button key={t.id} type="button" onClick={() => flip(t.id)} className="press h-[84px]" style={{ perspective: 600 }}>
              <span className="relative block size-full transition-transform duration-500" style={{ transformStyle: "preserve-3d", transform: up ? "rotateY(180deg)" : "none" }}>
                <span className="absolute inset-0 flex items-center justify-center bg-ink font-grotesk text-[18px] text-paper" style={{ backfaceVisibility: "hidden", borderRadius: rs(18) }}>
                  ?
                </span>
                <span
                  className="absolute inset-0 flex items-center justify-center text-[13px] font-semibold"
                  style={{ backfaceVisibility: "hidden", transform: "rotateY(180deg)", borderRadius: rs(18), background: good ? "var(--pos-wash)" : "var(--chip)", color: good ? "var(--pos)" : "var(--ink)" }}
                >
                  {t.label}
                </span>
              </span>
            </button>
          );
        })}
      </div>
    </LabShell>
  );
}
