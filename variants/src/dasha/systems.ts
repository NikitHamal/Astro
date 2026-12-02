import type { PlanetName } from "../components/PixelPlanet";
import { START_MONTH, totalMonths } from "../data";

/** Mock "today": 80 months into the Saturn maha dasha, the same moment the timeline card shows. */
export const NOW = START_MONTH + Math.round((totalMonths("Saturn") * 80) / 225);
export const BIRTH = 1999 * 12 + 5;

export type Item = { key: string; label: string; years: number; planet?: PlanetName };
export type Seg = Item & { start: number; end: number };

/** Lay items end to end from a start month. */
export function lay(start: number, items: Item[]): Seg[] {
  let cursor = start;
  return items.map((it) => {
    const seg = { ...it, start: cursor, end: cursor + it.years * 12 };
    cursor = seg.end;
    return seg;
  });
}

export const at = (segs: Seg[], t: number) => segs.find((s) => t >= s.start && t < s.end) ?? segs[segs.length - 1];

/** Sub-periods of one segment, rotated so the parent leads, sized by each item's share of the cycle. */
export function divide(parent: Seg, items: Item[]): Seg[] {
  const i = items.findIndex((x) => x.key === parent.key);
  const order = [...items.slice(i), ...items.slice(0, i)];
  const total = items.reduce((n, x) => n + x.years, 0);
  const span = parent.end - parent.start;
  let cursor = parent.start;
  return order.map((it) => {
    const len = (span * it.years) / total;
    const seg = { ...it, start: cursor, end: cursor + len };
    cursor = seg.end;
    return seg;
  });
}

const p = (key: string, label: string, years: number, planet?: PlanetName): Item => ({ key, label, years, planet });

export const YOGINI_ITEMS: Item[] = [
  p("mangala", "Mangala", 1, "Moon"),
  p("pingala", "Pingala", 2, "Sun"),
  p("dhanya", "Dhanya", 3, "Jupiter"),
  p("bhramari", "Bhramari", 4, "Mars"),
  p("bhadrika", "Bhadrika", 5, "Mercury"),
  p("ulka", "Ulka", 6, "Saturn"),
  p("siddha", "Siddha", 7, "Venus"),
  p("sankata", "Sankata", 8, "Rahu"),
];
export const YOGINI = lay(1998 * 12, YOGINI_ITEMS);

export const ASHT_ITEMS: Item[] = [
  p("Sun", "Sun", 6, "Sun"),
  p("Moon", "Moon", 15, "Moon"),
  p("Mars", "Mars", 8, "Mars"),
  p("Mercury", "Mercury", 17, "Mercury"),
  p("Saturn", "Saturn", 10, "Saturn"),
  p("Jupiter", "Jupiter", 19, "Jupiter"),
  p("Rahu", "Rahu", 12, "Rahu"),
  p("Venus", "Venus", 21, "Venus"),
];
export const ASHT = lay(1999 * 12, ASHT_ITEMS);

export const SIGN_NAMES = [
  "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
  "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
];

const sign = (i: number, years: number): Item => p(SIGN_NAMES[i], SIGN_NAMES[i], years);

/** Pisces lagna is an even sign, so Chara runs backwards through the zodiac. */
const CHARA_YEARS = [9, 5, 8, 2, 11, 4, 7, 10, 3, 6, 12, 1];
export const CHARA_ITEMS: Item[] = CHARA_YEARS.map((y, n) => sign((11 - n + 12) % 12, y));
export const CHARA = lay(BIRTH, CHARA_ITEMS);

const NARAYANA_YEARS = [9, 4, 7, 11, 2, 8, 5, 10, 3, 6, 12, 1];
export const NARAYANA_ITEMS: Item[] = NARAYANA_YEARS.map((y, n) => sign((11 + n) % 12, y));
export const NARAYANA = lay(BIRTH, NARAYANA_ITEMS);

/** Kalachakra paths: nine signs, one hundred years. */
export const SAVYA_ITEMS: Item[] = [sign(0, 7), sign(1, 16), sign(2, 9), sign(3, 21), sign(4, 5), sign(5, 9), sign(6, 16), sign(7, 7), sign(8, 10)];
export const APASAVYA_ITEMS: Item[] = [sign(7, 7), sign(6, 16), sign(5, 9), sign(4, 21), sign(3, 5), sign(2, 9), sign(1, 16), sign(0, 7), sign(11, 10)];
export const SAVYA = lay(BIRTH, SAVYA_ITEMS);
export const APASAVYA = lay(BIRTH, APASAVYA_ITEMS);

/** Shoola: every sign runs nine years. */
export const SHOOLA_ITEMS: Item[] = SIGN_NAMES.map((_, i) => sign(i, 9));
export const SHOOLA = lay(BIRTH, SHOOLA_ITEMS);
export const SHOOLA_SIGNS = ["Gemini", "Virgo", "Scorpio", "Aquarius"];

export const yearsLabel = (months: number) => {
  const m = Math.max(0, Math.round(months));
  const y = Math.floor(m / 12);
  const r = m % 12;
  return y > 0 ? `${y}y ${r}m` : `${r}m`;
};
