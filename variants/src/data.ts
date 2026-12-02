import {
  Atom,
  BookOpen,
  CalendarClock,
  Compass,
  Flame,
  Gauge,
  Gem,
  Grid3x3,
  Heart,
  History,
  Hourglass,
  Infinity as InfinityIcon,
  Layers,
  LayoutGrid,
  Link2,
  Orbit,
  Scale,
  Shield,
  Sparkles,
  Star,
  Sunrise,
  Table2,
  Target,
  Telescope,
  Waves,
  Zap,
  type LucideIcon,
} from "lucide-react";
import type { PlanetName } from "./components/PixelPlanet";

export const SIGNS = [
  "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
  "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
] as const;

export const PROFILE = { name: "Nikit Hamal", initials: "NH", sun: "Sagittarius", moon: "Libra", asc: "Pisces" };
const ASC_INDEX = SIGNS.indexOf("Pisces");

export type Placement = {
  planet: PlanetName;
  abbr: string;
  sign: (typeof SIGNS)[number];
  deg: number;
  retro?: boolean;
  nakshatra: string;
  house: number;
};

const raw: Omit<Placement, "house">[] = [
  { planet: "Sun", abbr: "Su", sign: "Sagittarius", deg: 14.4, nakshatra: "Purva Ashadha" },
  { planet: "Moon", abbr: "Mo", sign: "Libra", deg: 8.1, nakshatra: "Chitra" },
  { planet: "Mars", abbr: "Ma", sign: "Capricorn", deg: 21.7, nakshatra: "Shravana" },
  { planet: "Mercury", abbr: "Me", sign: "Scorpio", deg: 27.2, nakshatra: "Jyeshtha" },
  { planet: "Jupiter", abbr: "Ju", sign: "Gemini", deg: 11.3, retro: true, nakshatra: "Ardra" },
  { planet: "Venus", abbr: "Ve", sign: "Sagittarius", deg: 2.9, nakshatra: "Mula" },
  { planet: "Saturn", abbr: "Sa", sign: "Aquarius", deg: 6.5, nakshatra: "Dhanishta" },
  { planet: "Rahu", abbr: "Ra", sign: "Pisces", deg: 3.2, retro: true, nakshatra: "Purva Bhadrapada" },
  { planet: "Ketu", abbr: "Ke", sign: "Virgo", deg: 3.2, retro: true, nakshatra: "Uttara Phalguni" },
];

export const PLACEMENTS: Placement[] = raw.map((p) => ({
  ...p,
  house: ((SIGNS.indexOf(p.sign) - ASC_INDEX + 12) % 12) + 1,
}));

export const houseSign = (house: number) => SIGNS[(ASC_INDEX + house - 1) % 12];

/* ---------- Vimshottari ---------- */
export const DASHA_YEARS: Record<PlanetName, number> = {
  Ketu: 7, Venus: 20, Sun: 6, Moon: 10, Mars: 7, Rahu: 18, Jupiter: 16, Saturn: 19, Mercury: 17,
};
export const DASHA_ORDER: PlanetName[] = ["Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury"];
export const START_MONTH = 2020 * 12 + 3; // Apr 2020
const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

export const totalMonths = (p: PlanetName) => DASHA_YEARS[p] * 12 - 3;
export const monthLabel = (idx: number) => `${MONTHS[((idx % 12) + 12) % 12]} ${Math.floor(idx / 12)}`;

export function leftLabel(monthsLeft: number): string {
  if (monthsLeft >= 12) return `${Math.floor(monthsLeft / 12)}y ${Math.floor(monthsLeft % 12)}m`;
  if (monthsLeft >= 1) return `${Math.floor(monthsLeft)}m ${Math.round((monthsLeft % 1) * 30)}d`;
  return `${Math.max(0, Math.round(monthsLeft * 30))}d`;
}

export type Period = { planet: PlanetName; start: number; end: number };

/** Sub-periods of a period, sized by the planet's share of the 120-year cycle. */
export function subPeriods(parent: Period): Period[] {
  const order = [...DASHA_ORDER.slice(DASHA_ORDER.indexOf(parent.planet)), ...DASHA_ORDER.slice(0, DASHA_ORDER.indexOf(parent.planet))];
  const span = parent.end - parent.start;
  let cursor = parent.start;
  return order.map((planet) => {
    const len = (span * DASHA_YEARS[planet]) / 120;
    const period = { planet, start: cursor, end: cursor + len };
    cursor += len;
    return period;
  });
}

/* ---------- Features (mirrors InsightFeature / FeatureCategory) ---------- */
export type Group = "Core" | "Timing" | "Predictions" | "Strength" | "Advanced" | "Remedial";
export type Feature = { id: string; title: string; group: Group; icon: LucideIcon };

const f = (id: string, title: string, group: Group, icon: LucideIcon): Feature => ({ id, title, group, icon });

export const FEATURES: Feature[] = [
  f("chart", "Full Chart", "Core", LayoutGrid),
  f("planets", "Planets", "Core", Orbit),
  f("nakshatra", "Nakshatra", "Core", Star),
  f("divisional", "Divisional Charts", "Core", Grid3x3),
  f("shodashvarga", "Shodashvarga", "Core", Layers),
  f("ashtakavarga", "Ashtakavarga", "Core", Table2),
  f("dashas", "Dashas", "Timing", Hourglass),
  f("yogini", "Yogini Dasha", "Timing", History),
  f("chara", "Chara Dasha", "Timing", CalendarClock),
  f("ashtottari", "Ashtottari Dasha", "Timing", Hourglass),
  f("sudarshana", "Sudarshana Chakra", "Timing", Compass),
  f("kalachakra", "Kalachakra Dasha", "Timing", History),
  f("narayana", "Narayana Dasha", "Timing", CalendarClock),
  f("dasha-sandhi", "Dasha Sandhi", "Timing", Zap),
  f("predictions", "Predictions", "Predictions", Sparkles),
  f("yogas", "Yogas", "Predictions", Link2),
  f("transits", "Transits", "Predictions", Telescope),
  f("varshaphala", "Varshaphala", "Predictions", Sunrise),
  f("prashna", "Prashna", "Predictions", Target),
  f("muhurta", "Muhurta", "Predictions", CalendarClock),
  f("panchang", "Panchanga", "Predictions", CalendarClock),
  f("native", "Native Analysis", "Predictions", Atom),
  f("matchmaking", "Matchmaking", "Predictions", Heart),
  f("shadbala", "Shadbala", "Strength", Gauge),
  f("sthana", "Sthana Bala", "Strength", Gauge),
  f("kala", "Kala Bala", "Strength", Gauge),
  f("drig", "Drig Bala", "Strength", Gauge),
  f("ishta", "Ishta Kashta Phala", "Strength", Scale),
  f("avastha", "Avastha", "Strength", Waves),
  f("argala", "Argala", "Advanced", Shield),
  f("arudha", "Arudha Pada", "Advanced", Target),
  f("bhrigu", "Bhrigu Bindu", "Advanced", Orbit),
  f("sarvatobhadra", "Sarvatobhadra Chakra", "Advanced", Grid3x3),
  f("graha-yuddha", "Graha Yuddha", "Advanced", Flame),
  f("gochara", "Gochara Vedha", "Advanced", Telescope),
  f("nitya", "Nitya Yoga", "Advanced", InfinityIcon),
  f("jaimini", "Jaimini Karaka", "Advanced", Star),
  f("remedies", "Remedies", "Remedial", Gem),
  f("lal-kitab", "Lal Kitab", "Remedial", BookOpen),
];

export const GROUPS: Group[] = ["Core", "Timing", "Predictions", "Strength", "Advanced", "Remedial"];
export const feat = (id: string) => FEATURES.find((x) => x.id === id)!;

/* ---------- Today ---------- */
export const PANCHANG = {
  vara: "Thursday",
  tithi: "Shukla Saptami",
  nakshatra: "Anuradha",
  yoga: "Siddha",
  karana: "Vanija",
  sunrise: "06:12",
  sunset: "17:48",
};

export type Window = { label: string; from: string; to: string; tone: "pos" | "neg" | "warn" };
export const WINDOWS: Window[] = [
  { label: "Abhijit", from: "11:48", to: "12:36", tone: "pos" },
  { label: "Rahu Kaal", from: "13:56", to: "15:22", tone: "neg" },
  { label: "Gulika", from: "09:15", to: "10:41", tone: "warn" },
  { label: "Brahma Muhurta", from: "04:36", to: "05:24", tone: "pos" },
];

export const TRANSITS = [
  { planet: "Mars" as PlanetName, to: "Capricorn", on: "12 Jun" },
  { planet: "Mercury" as PlanetName, to: "Scorpio", on: "03 Jul" },
  { planet: "Venus" as PlanetName, to: "Capricorn", on: "21 Jul" },
  { planet: "Sun" as PlanetName, to: "Capricorn", on: "14 Jan" },
];

export const LIFE_AREAS = [
  { label: "Career", score: 72, note: "Saturn aspects the 10th" },
  { label: "Love", score: 58, note: "Venus in the 9th" },
  { label: "Health", score: 81, note: "Lagna lord well placed" },
  { label: "Finance", score: 64, note: "Mars in the 11th" },
  { label: "Growth", score: 77, note: "Jupiter retrograde" },
  { label: "Spirit", score: 69, note: "Ketu in the 6th" },
];

export const ACTIVE_YOGAS = ["Gajakesari", "Budhaditya", "Sasa", "Dharma Karmadhipati"];
