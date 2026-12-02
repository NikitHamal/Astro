import type { ComponentType } from "react";
import type { VariantProps } from "../variants/ui";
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
];
