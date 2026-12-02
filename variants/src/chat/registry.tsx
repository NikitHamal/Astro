import type { ComponentType } from "react";
import type { VariantProps } from "../variants/ui";
import { ChatDemo } from "./ChatDemo";
import { ModelPicker } from "./ModelPicker";
import { Providers } from "./Providers";

type Def = { id: string; letter: string; name: string; blurb: string; Component: ComponentType<VariantProps> };

export const CHAT: Def[] = [
  { id: "chat", letter: "01", name: "Astrologer chat", blurb: "", Component: ChatDemo },
  { id: "models", letter: "02", name: "Model selector", blurb: "", Component: ModelPicker },
  { id: "providers", letter: "03", name: "AI models", blurb: "", Component: Providers },
];
