import type { PlanetName } from "../components/PixelPlanet";

export type Quote = { text: string; by: string };

const files = import.meta.glob("./quotes/*.txt", { query: "?raw", import: "default", eager: true }) as Record<string, string>;

/** Lines of Vedic wisdom, one "Tag|text" per line across quotes/*.txt. The Android app generates its list from the same files. */
export const QUOTES: Quote[] = Object.keys(files)
  .sort()
  .flatMap((k) =>
    files[k]
      .split("\n")
      .map((l) => l.trim())
      .filter(Boolean)
      .map((l) => {
        const i = l.indexOf("|");
        return { by: l.slice(0, i), text: l.slice(i + 1) };
      })
  );

const THEMES = new Set(["Karma", "Dharma", "Dasha", "Kala", "Gochara", "Yoga", "Bhava", "Lagna", "Graha", "Remedies", "Retrograde", "Tithi", "Panchanga", "Jyotish"]);

/** Primary rashis of each nakshatra, in deck order. */
const SIGNS: string[][] = [
  ["Aries"], ["Aries"], ["Aries", "Taurus"], ["Taurus"], ["Taurus", "Gemini"], ["Gemini"], ["Gemini", "Cancer"], ["Cancer"], ["Cancer"],
  ["Leo"], ["Leo"], ["Leo", "Virgo"], ["Virgo"], ["Virgo", "Libra"], ["Libra"], ["Libra", "Scorpio"], ["Scorpio"], ["Scorpio"],
  ["Sagittarius"], ["Sagittarius"], ["Sagittarius", "Capricorn"], ["Capricorn"], ["Capricorn", "Aquarius"], ["Aquarius"], ["Aquarius", "Pisces"], ["Pisces"], ["Pisces"],
];

const pickFrom = <T,>(list: T[]) => list[Math.floor(Math.random() * list.length)];

/** A line for the drawn nakshatra: mostly its own, then its ruling graha, its rashi, and now and then a general teaching. */
export function drawQuote(nakshatra: string, ruler: PlanetName, deckIndex: number): Quote {
  const own = QUOTES.filter((q) => q.by === nakshatra);
  const graha = QUOTES.filter((q) => q.by === ruler);
  const rashi = QUOTES.filter((q) => (SIGNS[deckIndex] ?? []).includes(q.by));
  const theme = QUOTES.filter((q) => THEMES.has(q.by));
  const roll = Math.random();
  const pool = roll < 0.5 ? own : roll < 0.72 ? graha : roll < 0.94 ? rashi : theme;
  return pickFrom(pool.length ? pool : QUOTES);
}
