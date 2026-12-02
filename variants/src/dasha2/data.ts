import type { PlanetName } from "../components/PixelPlanet";
import { DASHA_YEARS, START_MONTH, subPeriods, type Period } from "../data";
import { APASAVYA, ASHT, CHARA, NARAYANA, NOW, SAVYA, YOGINI, at, type Seg } from "../dasha/systems";

const FIRST = START_MONTH - 34 * 12;
const SEQ: PlanetName[] = ["Rahu", "Jupiter", "Saturn", "Mercury", "Ketu", "Venus"];

/** The six vimshottari mahas this native has lived and will live through. */
export function lifeMahas(): Seg[] {
  let cursor = FIRST;
  return SEQ.map((planet) => {
    const end = planet === "Saturn" ? cursor + DASHA_YEARS[planet] * 12 - 3 : cursor + DASHA_YEARS[planet] * 12;
    const seg: Seg = { key: planet, label: planet, years: DASHA_YEARS[planet], planet, start: cursor, end };
    cursor = end;
    return seg;
  });
}
export const MAHAS = lifeMahas();
export const LIFE_START = FIRST;
export const LIFE_END = MAHAS[MAHAS.length - 1].end;

const toSeg = (p: Period): Seg => ({ key: p.planet, label: p.planet, years: DASHA_YEARS[p.planet], planet: p.planet, start: p.start, end: p.end });
export const kids = (s: Seg): Seg[] => subPeriods({ planet: s.planet!, start: s.start, end: s.end }).map(toSeg);
export const within = (list: Seg[], t: number) => list.find((x) => t >= x.start && t < x.end) ?? list[list.length - 1];

export type System = { id: string; title: string; segs: Seg[] };
export const SYSTEMS: System[] = [
  { id: "vimshottari", title: "Vimshottari", segs: MAHAS },
  { id: "yogini", title: "Yogini", segs: YOGINI },
  { id: "ashtottari", title: "Ashtottari", segs: ASHT },
  { id: "chara", title: "Chara", segs: CHARA },
  { id: "narayana", title: "Narayana", segs: NARAYANA },
  { id: "kalachakra", title: "Kalachakra", segs: SAVYA },
];
export { APASAVYA, NOW, at };
