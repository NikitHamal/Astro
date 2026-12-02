import type { ComponentType } from "react";
import type { VariantProps } from "../variants/ui";
import { HouseQuiz } from "./HouseQuiz";
import { YogaForge } from "./YogaForge";
import { Breath } from "./Breath";
import { Pairs } from "./Pairs";
import { Orrery } from "./Orrery";
import { Prashna } from "./Prashna";
import { Ratna } from "./Ratna";
import { NakshatraWheel } from "./NakshatraWheel";
import { Hora } from "./Hora";
import { Abhijit } from "./Abhijit";
import { CompatMeter } from "./CompatMeter";
import { Eclipse } from "./Eclipse";
import { KarmaQuiz } from "./KarmaQuiz";
import { SunArc } from "./SunArc";
import { TearCalendar } from "./TearCalendar";
import { CosmicWeather } from "./CosmicWeather";
import { LagnaHorizon } from "./LagnaHorizon";
import { PanchangFlip } from "./PanchangFlip";
import { RashiMatch } from "./RashiMatch";
import { RetroTrack } from "./RetroTrack";
import { SlotMachine } from "./SlotMachine";

type Def = { id: string; letter: string; name: string; blurb: string; Component: ComponentType<VariantProps> };

export const FUN: Def[] = [
  { id: "spin", letter: "01", name: "Graha spin", blurb: "", Component: SlotMachine },
  { id: "match", letter: "02", name: "Rashi match", blurb: "", Component: RashiMatch },
  { id: "panchang", letter: "03", name: "Panchanga", blurb: "", Component: PanchangFlip },
  { id: "weather", letter: "04", name: "Cosmic weather", blurb: "", Component: CosmicWeather },
  { id: "lagna", letter: "05", name: "Lagna horizon", blurb: "", Component: LagnaHorizon },
  { id: "retro", letter: "06", name: "Retro track", blurb: "", Component: RetroTrack },
  { id: "compat", letter: "07", name: "Compatibility", blurb: "", Component: CompatMeter },
  { id: "quiz", letter: "08", name: "Karma quiz", blurb: "", Component: KarmaQuiz },
  { id: "sun", letter: "09", name: "Sun arc", blurb: "", Component: SunArc },
  { id: "calendar", letter: "10", name: "Calendar", blurb: "", Component: TearCalendar },
  { id: "eclipse", letter: "11", name: "Eclipse", blurb: "", Component: Eclipse },
  { id: "breath", letter: "12", name: "Breath", blurb: "", Component: Breath },
  { id: "pairs", letter: "13", name: "Graha pairs", blurb: "", Component: Pairs },
  { id: "orrery", letter: "14", name: "Orrery", blurb: "", Component: Orrery },
  { id: "prashna", letter: "15", name: "Prashna", blurb: "", Component: Prashna },
  { id: "ratna", letter: "16", name: "Ratna", blurb: "", Component: Ratna },
  { id: "nakshatra", letter: "17", name: "Nakshatras", blurb: "", Component: NakshatraWheel },
  { id: "hora", letter: "18", name: "Hora", blurb: "", Component: Hora },
  { id: "dash", letter: "19", name: "Abhijit dash", blurb: "", Component: Abhijit },
  { id: "houses", letter: "20", name: "House quiz", blurb: "", Component: HouseQuiz },
  { id: "yoga", letter: "21", name: "Yoga forge", blurb: "", Component: YogaForge },
];
