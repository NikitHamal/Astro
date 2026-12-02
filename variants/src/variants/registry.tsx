import { Hourglass, House, FlaskConical, type LucideIcon } from "lucide-react";
import type { ComponentType } from "react";
import { Ashtottari } from "../dasha/Ashtottari";
import { Chara } from "../dasha/Chara";
import { Drig } from "../dasha/Drig";
import { Hub } from "../dasha/Hub";
import { Kalachakra } from "../dasha/Kalachakra";
import { Narayana } from "../dasha/Narayana";
import { Sandhi } from "../dasha/Sandhi";
import { Shoola } from "../dasha/Shoola";
import { Sudarshana } from "../dasha/Sudarshana";
import { Vimshottari } from "../dasha/Vimshottari";
import { Yogini } from "../dasha/Yogini";
import { LAB } from "../lab/registry";
import { parseHash } from "../lib/nav";
import { Bento } from "./Bento";
import { ChartPeek } from "./ChartPeek";
import { DashaLadder } from "./DashaLadder";
import { Feed } from "./Feed";
import { GrahaDock } from "./GrahaDock";
import { Index } from "./Index";
import { SkyWheel } from "./SkyWheel";
import { TodayRail } from "./TodayRail";
import type { VariantProps } from "./ui";

export type VariantDef = {
  id: string;
  letter: string;
  name: string;
  blurb: string;
  Component: ComponentType<VariantProps>;
};

export type SpaceDef = {
  id: string;
  name: string;
  icon: LucideIcon;
  /** Locked spaces draw the fixed top bar and timeline card above each screen. */
  locked: boolean;
  items: VariantDef[];
};

const HOME: VariantDef[] = [
  { id: "bento", letter: "A", name: "Bento", blurb: "Today strip, six tools at different weights, one search.", Component: Bento },
  { id: "today", letter: "B", name: "Today rail", blurb: "The day as a bar: abhijit, rahu kaal, panchanga.", Component: TodayRail },
  { id: "grahas", letter: "C", name: "Graha dock", blurb: "Nine planets in a scroller; the chosen one opens below.", Component: GrahaDock },
  { id: "index", letter: "D", name: "Index", blurb: "Search-first catalogue with group filters.", Component: Index },
  { id: "sky", letter: "E", name: "Sky wheel", blurb: "The live sky as a wheel, next ingresses beneath.", Component: SkyWheel },
  { id: "ladder", letter: "F", name: "Dasha ladder", blurb: "Maha, antar and pratyantar read in one glance.", Component: DashaLadder },
  { id: "feed", letter: "G", name: "Daily feed", blurb: "Life-area scores, active yogas, one remedy.", Component: Feed },
  { id: "chart", letter: "H", name: "Chart peek", blurb: "The birth chart inline; tap a house to open it.", Component: ChartPeek },
];

const DASHA: VariantDef[] = [
  { id: "hub", letter: "1", name: "Dashas hub", blurb: "The running stack, every system as a live tile.", Component: Hub },
  { id: "vimshottari", letter: "2", name: "Vimshottari", blurb: "Time-travel slider, life band, drill-down ladder.", Component: Vimshottari },
  { id: "yogini", letter: "3", name: "Yogini", blurb: "A spinning eight-slice dial sized by years.", Component: Yogini },
  { id: "ashtottari", letter: "4", name: "Ashtottari", blurb: "Planet dock where bar height is years.", Component: Ashtottari },
  { id: "chara", letter: "5", name: "Chara", blurb: "Twelve-sign dial that turns to the chosen sign.", Component: Chara },
  { id: "narayana", letter: "6", name: "Narayana", blurb: "South Indian sign board with a playable token.", Component: Narayana },
  { id: "kalachakra", letter: "7", name: "Kalachakra", blurb: "Snake path board, savya and apasavya.", Component: Kalachakra },
  { id: "shoola", letter: "8", name: "Shoola", blurb: "A life as 108 squares; afflicted signs in red.", Component: Shoola },
  { id: "drig", letter: "9", name: "Drig", blurb: "Chord diagram of Jaimini sign aspects.", Component: Drig },
  { id: "sudarshana", letter: "10", name: "Sudarshana", blurb: "Three wheels, one age spoke.", Component: Sudarshana },
  { id: "sandhi", letter: "11", name: "Sandhi", blurb: "Radar of period junctions with a time slider.", Component: Sandhi },
];

export const SPACES: SpaceDef[] = [
  { id: "home", name: "Home", icon: House, locked: true, items: HOME },
  { id: "dasha", name: "Dashas", icon: Hourglass, locked: false, items: DASHA },
  { id: "lab", name: "Lab", icon: FlaskConical, locked: false, items: LAB },
];

/** Resolve the hash to a space and item, falling back to the first of each. */
export function resolve(): { space: SpaceDef; item: VariantDef } {
  const { space: s, id } = parseHash();
  const legacy = HOME.find((v) => v.id === s);
  const space = legacy ? SPACES[0] : (SPACES.find((x) => x.id === s) ?? SPACES[0]);
  const item = space.items.find((v) => v.id === (legacy ? s : id)) ?? space.items[0];
  return { space, item };
}
