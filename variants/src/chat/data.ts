export type Model = { id: string; name: string; tools: "native" | "text"; think?: boolean; ctx: string; best?: boolean };
export type Provider = { id: string; name: string; sub: string; models: Model[] };

/** Mirrors the Android registry: flagship and latest models only. */
export const PROVIDERS: Provider[] = [
  {
    id: "antigravity",
    name: "Antigravity",
    sub: "Gemini 4 family and Claude 5.5",
    models: [
      { id: "g4h-x", name: "Gemini 4 Hydrogen XHigh", tools: "native", think: true, ctx: "1M", best: true },
      { id: "g4h-h", name: "Gemini 4 Hydrogen High", tools: "native", think: true, ctx: "1M" },
      { id: "g4n-h", name: "Gemini 4 Neon High", tools: "native", think: true, ctx: "1M" },
      { id: "g4c-h", name: "Gemini 4 Carbon High", tools: "native", think: true, ctx: "1M" },
      { id: "g4a-h", name: "Gemini 4 Argon High", tools: "native", think: true, ctx: "1M" },
      { id: "g4po", name: "Gemini 4 Pro Orchestrator", tools: "native", think: true, ctx: "1M" },
      { id: "g38f", name: "Gemini 3.8 Flash High", tools: "native", think: true, ctx: "1M" },
      { id: "co55", name: "Claude Opus 5.5 High", tools: "native", think: true, ctx: "200K" },
      { id: "cs55", name: "Claude Sonnet 5.5 High", tools: "native", think: true, ctx: "200K" },
    ],
  },
  {
    id: "gemini4",
    name: "Gemini 4 Direct",
    sub: "Google web, five-node cluster",
    models: [
      { id: "d-h", name: "Gemini 4 Hydrogen", tools: "text", ctx: "1M" },
      { id: "d-ht", name: "Gemini 4 Hydrogen Thinking", tools: "text", think: true, ctx: "1M" },
      { id: "d-n", name: "Gemini 4 Neon Thinking", tools: "text", think: true, ctx: "1M" },
      { id: "d-c", name: "Gemini 4 Carbon", tools: "text", think: true, ctx: "1M" },
    ],
  },
  {
    id: "hfrouter",
    name: "HF Router",
    sub: "DeepSeek, Qwen, GLM, MiniMax",
    models: [
      { id: "q38", name: "Qwen 3.8 2.4T", tools: "native", think: true, ctx: "262K" },
      { id: "dsp", name: "DeepSeek V4 Pro", tools: "native", think: true, ctx: "1M" },
      { id: "glm", name: "GLM 5.3", tools: "native", think: true, ctx: "1M" },
      { id: "mmx", name: "MiniMax M2.7", tools: "native", think: true, ctx: "1M" },
    ],
  },
  {
    id: "together",
    name: "Together Frontier",
    sub: "Kimi K3 and GLM 5.3",
    models: [
      { id: "k3", name: "Kimi K3 2.8T", tools: "native", think: true, ctx: "1M" },
      { id: "glm53", name: "GLM 5.3", tools: "native", think: true, ctx: "1M" },
    ],
  },
  {
    id: "freellm",
    name: "FreeLLM Hub",
    sub: "Mistral Large and DeepSeek V4.1",
    models: [
      { id: "ml3", name: "Mistral Large 3", tools: "native", ctx: "262K" },
      { id: "ds41", name: "DeepSeek V4.1 Flash", tools: "native", think: true, ctx: "1M" },
    ],
  },
  {
    id: "aibridge",
    name: "AI Bridge",
    sub: "GPT-6 Luna and Claude Haiku 5.5",
    models: [
      { id: "luna", name: "GPT-6 Luna", tools: "native", think: true, ctx: "1M" },
      { id: "ds41b", name: "DeepSeek V4.1 Flash", tools: "native", think: true, ctx: "1M" },
      { id: "ch55", name: "Claude Haiku 5.5", tools: "native", ctx: "200K" },
    ],
  },
  {
    id: "nim",
    name: "NVIDIA NIM",
    sub: "Nemotron, Mistral Large 4, Kimi",
    models: [
      { id: "nem3u", name: "Nemotron 3 Ultra 550B", tools: "native", think: true, ctx: "1M" },
      { id: "ml4", name: "Mistral Large 4 1T", tools: "native", ctx: "262K" },
      { id: "k31", name: "Kimi K3.1 Pro", tools: "native", think: true, ctx: "1M" },
      { id: "s5", name: "Step 5 Preview", tools: "native", think: true, ctx: "262K" },
      { id: "mm31", name: "MiniMax M3.1 Flash", tools: "native", think: true, ctx: "1M" },
    ],
  },
  {
    id: "blockrun",
    name: "BlockRun",
    sub: "Nemotron 3 Ultra",
    models: [
      { id: "br-u", name: "Nemotron 3 Ultra 550B", tools: "native", think: true, ctx: "1M" },
      { id: "br-s", name: "Nemotron 3 Super 120B", tools: "native", think: true, ctx: "1M" },
    ],
  },
  {
    id: "zen",
    name: "OpenCode Zen",
    sub: "Big Pickle, DeepSeek, MiMo",
    models: [
      { id: "bp", name: "Big Pickle", tools: "native", think: true, ctx: "200K" },
      { id: "zds", name: "DeepSeek V4.1 Flash", tools: "native", think: true, ctx: "1M" },
      { id: "mimo", name: "MiMo V2.6 Flash", tools: "native", ctx: "262K" },
    ],
  },
  {
    id: "qwen",
    name: "Qwen",
    sub: "chat.qwen.ai",
    models: [
      { id: "qmax", name: "Qwen 3.8 Max", tools: "native", think: true, ctx: "262K" },
    ],
  },
  {
    id: "unikey",
    name: "Unikey",
    sub: "GPT, Grok, Claude trial",
    models: [
      { id: "gpt55", name: "GPT 5.5", tools: "text", think: true, ctx: "400K" },
      { id: "grok43", name: "Grok 4.3", tools: "text", ctx: "256K" },
    ],
  },
];

export const ALL_MODELS = PROVIDERS.flatMap((p) => p.models.map((m) => ({ ...m, provider: p })));
export const DEFAULT_MODEL = ALL_MODELS[0];
