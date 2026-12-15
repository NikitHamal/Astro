export type Model = { id: string; name: string; tools: "native" | "text"; think?: boolean; ctx: string; best?: boolean };
export type Provider = { id: string; name: string; sub: string; models: Model[] };

/** Mirrors the Android BYOK & local-first provider catalog. */
export const PROVIDERS: Provider[] = [
  {
    id: "openai",
    name: "OpenAI",
    sub: "api.openai.com · BYOK",
    models: [
      { id: "gpt-5", name: "GPT-5", tools: "native", think: true, ctx: "400K", best: true },
      { id: "gpt-5-mini", name: "GPT-5 Mini", tools: "native", think: true, ctx: "400K" },
      { id: "o3", name: "o3", tools: "native", think: true, ctx: "200K" },
      { id: "gpt-4.1", name: "GPT-4.1", tools: "native", ctx: "1M" },
    ],
  },
  {
    id: "anthropic",
    name: "Anthropic",
    sub: "api.anthropic.com · BYOK",
    models: [
      { id: "claude-opus-4-1", name: "Claude Opus 4.1", tools: "native", think: true, ctx: "200K" },
      { id: "claude-sonnet-4-5", name: "Claude Sonnet 4.5", tools: "native", think: true, ctx: "200K" },
      { id: "claude-haiku-4-5", name: "Claude Haiku 4.5", tools: "native", think: true, ctx: "200K" },
    ],
  },
  {
    id: "gemini",
    name: "Google Gemini",
    sub: "Google AI Studio · BYOK",
    models: [
      { id: "gemini-2.5-pro", name: "Gemini 2.5 Pro", tools: "native", think: true, ctx: "1M" },
      { id: "gemini-2.5-flash", name: "Gemini 2.5 Flash", tools: "native", think: true, ctx: "1M" },
    ],
  },
  {
    id: "openrouter",
    name: "OpenRouter",
    sub: "300+ frontier & open models",
    models: [
      { id: "or-sonnet", name: "Claude Sonnet 4.5", tools: "native", think: true, ctx: "200K" },
      { id: "or-gemini", name: "Gemini 2.5 Pro", tools: "native", think: true, ctx: "1M" },
      { id: "or-deepseek", name: "DeepSeek R1", tools: "native", think: true, ctx: "128K" },
    ],
  },
  {
    id: "deepseek",
    name: "DeepSeek",
    sub: "api.deepseek.com · BYOK",
    models: [
      { id: "deepseek-reasoner", name: "DeepSeek R1", tools: "native", think: true, ctx: "128K" },
      { id: "deepseek-chat", name: "DeepSeek V3", tools: "native", ctx: "128K" },
    ],
  },
  {
    id: "xai",
    name: "xAI (Grok)",
    sub: "api.x.ai · BYOK",
    models: [
      { id: "grok-4", name: "Grok 4", tools: "native", think: true, ctx: "256K" },
      { id: "grok-3-mini", name: "Grok 3 Mini", tools: "native", think: true, ctx: "128K" },
    ],
  },
  {
    id: "groq",
    name: "Groq",
    sub: "api.groq.com · BYOK",
    models: [
      { id: "llama-3.3-70b", name: "Llama 3.3 70B", tools: "native", ctx: "128K" },
      { id: "qwen-qwq-32b", name: "Qwen QwQ 32B", tools: "native", think: true, ctx: "128K" },
    ],
  },
  {
    id: "ollama",
    name: "Ollama (Local)",
    sub: "127.0.0.1:11434 · No key needed",
    models: [
      { id: "qwen2.5:7b", name: "Qwen 2.5 7B", tools: "native", ctx: "32K" },
      { id: "llama3.2", name: "Llama 3.2", tools: "native", ctx: "128K" },
      { id: "deepseek-r1:8b", name: "DeepSeek R1 8B", tools: "native", think: true, ctx: "64K" },
    ],
  },
];

export const ALL_MODELS = PROVIDERS.flatMap((p) => p.models.map((m) => ({ ...m, provider: p })));
export const DEFAULT_MODEL = ALL_MODELS[0];
