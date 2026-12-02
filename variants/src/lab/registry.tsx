import type { ComponentType } from "react";
import type { VariantProps } from "../variants/ui";
import { ChartStudio } from "./ChartStudio";
import { DayDial } from "./DayDial";
import { Drums } from "./Drums";
import { PixelStudio } from "./PixelStudio";
import { GrahaCards } from "./GrahaCards";
import { GunaMilan } from "./GunaMilan";
import { Japa } from "./Japa";
import { KitShelf } from "./KitShelf";
import { MoonDial } from "./MoonDial";
import { MuhurtaHeat } from "./MuhurtaHeat";
import { Oracle } from "./Oracle";
import { Profiles } from "./Profiles";
import { Radar } from "./Radar";
import { SearchLab } from "./SearchLab";
import { TransitMachine } from "./TransitMachine";

type Def = { id: string; letter: string; name: string; blurb: string; Component: ComponentType<VariantProps> };

export const LAB: Def[] = [
  { id: "profiles", letter: "01", name: "Profile sheet", blurb: "M3E switcher: raised cards, inverted pick, in-place actions.", Component: Profiles },
  { id: "search", letter: "02", name: "Search", blurb: "The one reusable morph search, three hosts.", Component: SearchLab },
  { id: "kit", letter: "03", name: "Components", blurb: "Button groups, split button, FAB menu, wavy progress, sliders.", Component: KitShelf },
  { id: "cards", letter: "04", name: "Graha cards", blurb: "Tilt, turn and open nine grahas for the full reading.", Component: GrahaCards },
  { id: "tithi", letter: "05", name: "Tithi", blurb: "Thirty moons, light curve and tithi notes.", Component: MoonDial },
  { id: "guna", letter: "06", name: "Guna Milan", blurb: "Tile ledger, koota ladder, doshas and remedies.", Component: GunaMilan },
  { id: "muhurta", letter: "07", name: "Muhurta", blurb: "Day tide, hora lords, rahu kaal and the best windows.", Component: MuhurtaHeat },
  { id: "radar", letter: "08", name: "Strength radar", blurb: "Shadbala radar that morphs between grahas.", Component: Radar },
  { id: "japa", letter: "09", name: "Japa", blurb: "A turning 108-bead mala with graha mantras.", Component: Japa },
  { id: "chart", letter: "10", name: "Chart studio", blurb: "North and South Indian charts, tap a house.", Component: ChartStudio },
  { id: "time", letter: "11", name: "Time machine", blurb: "Drag ten years either way across the sky.", Component: TransitMachine },
  { id: "oracle", letter: "12", name: "Daily card", blurb: "Riffle, cut and draw a nakshatra card with a line of wisdom.", Component: Oracle },
  { id: "day", letter: "13", name: "Day dial", blurb: "24-hour ring with muhurta bands and a hand.", Component: DayDial },
  { id: "drums", letter: "14", name: "Birth moment", blurb: "Snap-scroll drums for date and time.", Component: Drums },
  { id: "pixel", letter: "15", name: "Pixel studio", blurb: "Resize, tint and turn the nine grahas.", Component: PixelStudio },
];
