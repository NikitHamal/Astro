import { ChevronRight } from "lucide-react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { START_MONTH, subPeriods, totalMonths } from "../data";
import { go } from "../lib/nav";
import { Label, fullDate } from "./Kit";
import { ASHT, CHARA, NARAYANA, NOW, SAVYA, SHOOLA, SIGN_NAMES, YOGINI, at, BIRTH, type Seg } from "./systems";
import { rs } from "../lib/rs";

const maha = { planet: "Saturn" as PlanetName, start: START_MONTH, end: START_MONTH + totalMonths("Saturn") };
const antar = subPeriods(maha).find((a) => NOW >= a.start && NOW < a.end)!;
const praty = subPeriods(antar).find((a) => NOW >= a.start && NOW < a.end)!;

type Tile = { id: string; title: string; now: string; progress: number; until: string };
const fromSeg = (id: string, title: string, segs: Seg[]): Tile => {
  const s = at(segs, NOW);
  return { id, title, now: s.label, progress: (NOW - s.start) / (s.end - s.start), until: fullDate(s.end) };
};
const age = Math.floor((NOW - BIRTH) / 12);

const TILES: Tile[] = [
  fromSeg("yogini", "Yogini", YOGINI),
  fromSeg("ashtottari", "Ashtottari", ASHT),
  fromSeg("chara", "Chara", CHARA),
  fromSeg("narayana", "Narayana", NARAYANA),
  fromSeg("kalachakra", "Kalachakra", SAVYA),
  fromSeg("shoola", "Shoola", SHOOLA),
  { id: "drig", title: "Drig", now: at(CHARA, NOW).label, progress: (NOW - at(CHARA, NOW).start) / (at(CHARA, NOW).end - at(CHARA, NOW).start), until: fullDate(at(CHARA, NOW).end) },
  { id: "sudarshana", title: "Sudarshana", now: SIGN_NAMES[(11 + (age % 12)) % 12], progress: (age % 12) / 12, until: `Age ${age + 1}` },
  { id: "sandhi", title: "Sandhi", now: "Ketu antar ends", progress: 0.92, until: "Jan 2027" },
];

/** The dasha hub: the running vimshottari stack on top, every other system as a tile beneath. */
export function Hub() {
  const rows: [string, PlanetName, number, number][] = [
    ["Maha", maha.planet, maha.start, maha.end],
    ["Antar", antar.planet, antar.start, antar.end],
    ["Pratyantar", praty.planet, praty.start, praty.end],
  ];
  return (
    <div className="flex min-h-full flex-col dpb-32">
      <header className="dpx-13 dpb-9 pt-[calc(env(safe-area-inset-top)+14px)]">
        <h2 className="text-[21.5px] font-semibold tracking-[-0.6px]">Dashas</h2>
      </header>
      <div className="flex flex-col dpx-13" style={{ gap: "var(--gap)" }}>
        <button type="button" onClick={() => go("dasha", "vimshottari")} className="press w-full text-left">
          <div className="flex flex-col gap-[3px]">
            {rows.map(([k, planet, s, e], i) => {
              const big = 24;
              const first = i === 0;
              const last = i === rows.length - 1;
              return (
                <div
                  key={k}
                  className={`flex items-center dgap-9 dpx-13 dpy-9 ${first ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                  style={{ borderRadius: `${rs(first ? big : 8)} ${rs(first ? big : 8)} ${rs(last ? big : 8)} ${rs(last ? big : 8)}` }}
                >
                  <PixelPlanet planet={planet} size={first ? 40 : 30} />
                  <div className="min-w-0 flex-1">
                    <div className={`${first ? "text-[15.5px]" : "text-[13.5px]"} font-semibold leading-5`}>{planet}</div>
                    <div className={`text-[10px] ${first ? "text-paper/65" : "text-muted"}`}>{k}</div>
                  </div>
                  <div className={`text-right text-[10px] tnum ${first ? "text-paper/75" : "text-muted"}`}>
                    {fullDate(s)}
                    <br />
                    {fullDate(e)}
                  </div>
                  {first && <ChevronRight size={16} className="text-paper/70" />}
                </div>
              );
            })}
          </div>
        </button>

        <Label>Systems</Label>
        <div className="grid grid-cols-2 gap-[3px]">
          {TILES.map((t, i) => {
            const col = i % 2;
            const lastRow = i >= TILES.length - 2 || (i === TILES.length - 1);
            const r = 22;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => go("dasha", t.id)}
                className="press flex flex-col items-start bg-card dp-11 text-left hair"
                style={{
                  borderRadius: `${rs(i < 2 ? (col === 0 ? r : 8) : 8)} ${rs(i < 2 ? (col === 1 ? r : 8) : 8)} ${rs(lastRow && col === 1 ? r : 8)} ${rs(lastRow && col === 0 ? r : 8)}`,
                  gridColumn: i === TILES.length - 1 && TILES.length % 2 === 1 ? "1 / span 2" : undefined,
                }}
              >
                <div className="text-[10px] text-muted">{t.title}</div>
                <div className="dmt-2 truncate text-[13.5px] font-semibold leading-5">{t.now}</div>
                <div className="dmt-7 h-1.5 w-full overflow-hidden rounded-full bg-chip">
                  <div className="h-full rounded-full bg-ink" style={{ width: `${Math.round(t.progress * 100)}%` }} />
                </div>
                <div className="dmt-6 text-[10px] text-muted tnum">{t.until}</div>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}
