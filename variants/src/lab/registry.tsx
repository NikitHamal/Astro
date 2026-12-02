import type { ComponentType } from "react";
import type { VariantProps } from "../variants/ui";

type Def = { id: string; letter: string; name: string; blurb: string; Component: ComponentType<VariantProps> };

/** Filled in as lab screens land. */
export const LAB: Def[] = [];
