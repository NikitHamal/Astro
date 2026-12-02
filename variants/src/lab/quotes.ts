import raw from "./quotes.txt?raw";

export type Quote = { text: string; by: string };

/** Hundreds of lines of wisdom, one "text|source" per line. The Android app generates its list from this same file. */
export const QUOTES: Quote[] = raw
  .split("\n")
  .map((l) => l.trim())
  .filter(Boolean)
  .map((l) => {
    const i = l.lastIndexOf("|");
    return { text: l.slice(0, i), by: l.slice(i + 1) };
  });
