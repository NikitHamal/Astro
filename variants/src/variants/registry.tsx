import type { ComponentType } from "react";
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

export const VARIANTS: VariantDef[] = [
  { id: "bento", letter: "A", name: "Bento", blurb: "Today strip, six tools at different weights, one search.", Component: Bento },
  { id: "today", letter: "B", name: "Today rail", blurb: "The day as a bar: abhijit, rahu kaal, panchanga.", Component: TodayRail },
  { id: "grahas", letter: "C", name: "Graha dock", blurb: "Nine planets in a scroller; the chosen one opens below.", Component: GrahaDock },
  { id: "index", letter: "D", name: "Index", blurb: "Search-first catalogue with group filters.", Component: Index },
  { id: "sky", letter: "E", name: "Sky wheel", blurb: "The live sky as a wheel, next ingresses beneath.", Component: SkyWheel },
  { id: "ladder", letter: "F", name: "Dasha ladder", blurb: "Maha, antar and pratyantar read in one glance.", Component: DashaLadder },
  { id: "feed", letter: "G", name: "Daily feed", blurb: "Life-area scores, active yogas, one remedy.", Component: Feed },
  { id: "chart", letter: "H", name: "Chart peek", blurb: "The birth chart inline; tap a house to open it.", Component: ChartPeek },
];
