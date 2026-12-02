# AGENTS.md — JyotishSakha

> Vedic astrology Android app (Jetpack Compose + Hilt). This file is the
> single source of truth for agentic coding on this repo. Keep it current:
> when you learn something load-bearing, add it under Learnings.

## 1. What this is

- **Product:** JyotishSakha — Vedic birth charts, dashas, yogas, transits,
  matchmaking, muhurta, remedies, and an AI astrologer chat. English + Nepali.
- **Modules:** `:app` (UI, DI, services), `:core:model` (charts, planets,
  signs), `:core:common` (strings, localization, converters).
- **Ephemeris:** Swiss Ephemeris via `app/libs/swisseph-2.00.00-01.jar`
  (`SwissEphemerisEngine`); feature calculators in `ephemeris/`.

## 2. Toolchain (exact — do not downgrade)

| Tool | Version | Notes |
|---|---|---|
| Gradle wrapper | 9.9.3 | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin | 9.4.1 | Needs Gradle ≥ 9.6, JDK 17 |
| Kotlin | AGP built-in (embedded KGP 2.2.10) | NEVER apply `org.jetbrains.kotlin.android` — it conflicts |
| KSP | 2.3.12 | Decoupled from KGP since 2.3.0; needs ≥ 2.3.6 for AGP 9 |
| Compose compiler | Automatic via `buildFeatures.compose` | Never set `kotlinCompilerExtensionVersion` or the compose plugin |
| Serialization plugin | 2.2.10 | Matches AGP-embedded Kotlin; stdlib pinned to 2.2.10 in all modules |
| `android.builtInKotlin` | unset (default `true`) | Deprecated flag; must not be set to `false` |
| compileSdk / targetSdk | 37 / 36 | JDK 17 in CI (`actions/setup-java@v6`, Temurin) |
| Compose BOM | 2026.09.00 | Hilt 2.60.1, Room 2.8.5, Places 5.3.0 |

## 3. Commands

```bash
./gradlew assembleRelease --build-cache --parallel --configuration-cache -x lint -x lintVitalRelease -x test
```

- **Verification path is CI**, not local builds: push, then
  `gh run watch <id> --exit-status`. Read failures with
  `gh run view <id> --log-failed`.
- **Do not commit/push unless explicitly asked.** The owner batches changes
  and pushes deliberately.
- **Never commit secrets.** `local.properties`, `keystore/`, `reference/`
  are gitignored. API keys arrive via `local.properties`
  (`MAPS_API_KEY=…`) locally and the `MAPS_API_KEY` repo secret in CI
  (empty key is legal — features degrade to free fallbacks).

## 4. Architecture & key files

```
app/src/main/java/com/jyotish/sakha/
├── di/AppModule.kt                 # Hilt singletons: providers, registry, engine
├── JyotishSakhaApplication.kt        # inits Places SDK (key may be absent)
├── ui/
│   ├── theme/{Color,AppTheme,DesignTokens,Type,Theme}.kt
│   ├── components/common/
│   │   ├── NeoVedicPrimitives.kt   # PageHeader, Card, Button, Pill, TextField
│   │   ├── EditorialPrimitives.kt  # Editorial grammar (eyebrow, analysis block, …)
│   │   ├── ModernTabRow.kt         # Square inversion tabs (39 screens)
│   │   └── ModernCards.kt          # SectionHeader, Highlight/Info/Stat cards
│   ├── components/CommonComponents.kt
│   ├── screen/main/{MainScreen,HomeTab,InsightsTab,SettingsTab}.kt
│   ├── screen/ChartInputScreen.kt  # sentence-form birth-data entry
│   ├── screen/chartdetail/tabs/ChartTabContent.kt  # placements as analysis blocks
│   └── screen/ai/AiChatScreen.kt   # registry-driven provider/model picker
├── data/
│   ├── ai/provider/                # 5 anonymous AI providers (see §7)
│   └── api/{GeocodingService,PlacesApi}.kt  # Google Places → Nominatim fallback
└── service/AiChatService.kt
```

- UI state: per-screen `ViewModel` + `StateFlow`; Hilt injection everywhere.
- Shared components are **leverage points**: `NeoVedicPageHeader` serves
  61 screens, `ModernPillTabRow` 39 — change the component, not the screens.
- New screens must reuse `NeoVedicPageHeader`, `ModernPillTabRow`,
  `NeoVedicCard`, and theme tokens (`AppTheme.*`, `NeoVedicTokens.*`).
  No hardcoded colors, no rounded pills, no shadows (one dropdown shadow
  max), no gradients.

## 5. Design system — JyotishSakha modern minimalist

Defined in `ui/theme/` (`Color.kt`, `Type.kt`, `Tokens.kt`, `Motion.kt`,
`Script.kt`, `AppTheme.kt`) and expressed through the shared primitives in
`ui/components/common/`. Screens compose primitives; they do not re-declare
colours, radii, strokes or durations.

**Colour.** Two ramps, both warm and low-chroma: paper/ink for light
(`PaperBase → InkBase`) and night/moon for dark (`NightBase → MoonBase`).
Semantics are `Positive` / `Negative` / `Caution` / `Info`, each with a light
and a dark variant, plus a matching wash. Meaning travels in the wash behind
a phrase, never by tinting the phrase. Each graha has a light and a dark
value; reach for them via `AppTheme.getPlanetColor` / `planetColor`.

**Type.** Space Grotesk is structural — every heading, value and caps label.
Poppins sets running prose at 13–15sp and nothing else. Cormorant is reserved
for the poetic register (`JyotishTypeScale.Voice`, `SerifBody`) and is never
used for structure. Prefer a `JyotishTypeScale` alias over naming a family
and a size.

**Geometry.** One line weight — `JyotishTokens.HairlineWidth` (1dp) — for
every border and divider, with the single sanctioned exception of
`GridLineWidth` (0.5dp) for the interior rules of the ashtakavarga and
sarvatobhadra grids. Radii: cards 18dp, controls 12dp, chips 10dp, primary
actions 26dp. Spacing is a 4dp grid. **No shadows anywhere** — depth is
surface colour alone.

**Motion.** `JyotishMotion` holds every duration and easing: arrivals
decelerate, departures accelerate, data settles slowly. Press feedback is a
`graphicsLayer` scale (`Modifier.pressableCard`), navigation runs through the
four `nav*` transitions wired once on the `NavHost`, disclosure through
`expandIn` / `collapseOut`. Nothing animates by inventing its own `tween`.

**Signature patterns.** Eyebrow → headline → body → `TEXT ›` link;
`JyotishPageHeader` on every screen (circular back affordance, eyebrow above
the title, closing hairline); placement blocks (`PLANET · SIGN+DEGREE ·
HOUSE`); sentence-form inputs; ink/paper inversion on the primary action.

## 6. Localization (EN + NE)

- All strings via `StringKey*` + `stringResource()` — never hardcode UI text.
- Nepali: no uppercase transforms, no letter-spacing, Devanagari-first font
  stack, ~1.12× font scale (see `Theme.kt` density override). Do not write
  the `if (language == NEPALI)` test by hand — call `displayCaps(text)` and
  `capsTracking(default)` from `ui/theme/Script.kt`, which switch case and
  tracking together.
- Use display-name helpers (`getLocalizedName`) — never raw enum names.

## 7. AI providers (anonymous, no backend)

`data/ai/provider/`: `AiProvider` interface, `ProxyHttp` (stateless SSE helpers),
`GatewayCatalog` (keyless OpenAI-compatible gateways ported from Stormy's
`MultiTargetOaiClient` / `Gemini4MeshClient`), `OaiGatewayProvider` (multi-target
failover, native tool calls with a text-protocol fallback), `ProviderRegistry`
(object), wired in `AppModule`, routed in `AstroAgent.getProvider`, picked in
`ModelSelectorSheet` and `AiModelsScreen` (fully registry-driven).

**Policy: flagship and latest only.** No Gemma, no Llama, nothing below Qwen 3.8,
no older GPT/Claude/Gemini generations. TryingOpen and DeepAI were deleted for this.

| Provider | Models | Tools |
|---|---|---|
| Antigravity | Gemini 4 Hydrogen/Neon/Carbon/Argon (effort levels), Pro Orchestrator, Gemini 3.8 Flash, Claude Opus/Sonnet 5.5 | native |
| Gemini 4 Direct | Gemini 4 Hydrogen/Neon/Carbon over the Google web gateways, Antigravity as last resort | text protocol |
| HF Router | Qwen 3.8, DeepSeek V4 Pro, GLM 5.3, MiniMax M2.7 | native |
| Together Frontier | Kimi K3, GLM 5.3/5.2 | native |
| FreeLLM Hub | Mistral Large 3, DeepSeek V4.1 Flash, GLM 5.3, Kimi K2.7 Code | native |
| AI Bridge | GPT-6 Luna, DeepSeek V4.1 Flash, Claude Haiku 5.5 | native |
| NVIDIA NIM | Nemotron 3 Ultra 550B, Mistral Large 4 1T, Kimi K3.1 Pro, Step 5, MiniMax M3.1 | native |
| BlockRun | Nemotron 3 Ultra/Super, Laguna XS 2.1 | native |
| OpenCode Zen | Big Pickle, DeepSeek V4.1 Flash, MiMo V2.6 Flash | native |
| Qwen / QwenCloud | Qwen 3.8 Max only | Qwen: text, QwenCloud: chat |
| Unikey | Claude Opus 4.8, GPT 5.5, Grok 4.3, DeepSeek V4, MiniMax M3, Kimi K3 | chat only |

- Not ported on purpose: providers that need an embedded API key (Agnes, LongCat, Zhipu,
  Groq, NIM key pool) and the Anthropic Messages proxies; Claude 5.5 is reached through Antigravity.
- `VedicPrompt` carries the persona, topic playbooks (love and marriage, career, wealth,
  health, others) and a verification pass. `AstroAgent.buildDossier` attaches the chart as a
  dossier so even chat-only and text-tool models answer from real data.
- Every provider must fail as an `error` event with a human message, never hang or throw out of `chatStream`.
- Upstreams are reverse-engineered and rot: when one dies, check Stormy's `MultiTargetOaiClient.kt`
  (maintained against the same upstreams), then port the fix.

## 8. Location stack (mirrors AstroWeb `F:/AstroWeb/js/utils/geocoder.js`)

`GeocodingService`: Google Places SDK (`places:5.3.0`,
`initializeWithNewPlacesApiEnabled`, parallel place-details) first,
Nominatim fallback second. `resolveTimezone`: timeapi.io → BigDataCloud →
device → UTC. `ChartInputScreen` auto-fills timezone on place select
(overridable). Same `MAPS_API_KEY` secret as CI; needs “Places API (New)”
enabled on the key or Android silently rides the fallback.

## 9. Hard-won learnings

- **Line endings: repo blobs are LF.** Python on Windows writes CRLF —
  always normalize edited files back to LF or diffs explode whole-file.
- PWA/web cache: stale-while-revalidate for local assets.
- Dashas: Jaimini-oriented precision needs exaltation/debilitation weighting.
- Chart edit with no field changes is a no-op success (don't recalc).
- Sanitize legacy timezone IDs centrally (`TimezoneSanitizer`) before any
  calculation; `ChartViewModel` retries sanitized → system → UTC.
- Devanagari renders small under Latin micro-label styling — language-aware
  casing/tracking + Nepali font-scale multiplier.
- `reference/` (design teardowns) is local-only and gitignored; sibling
  checkouts `F:/AstroWeb` (web parity) and `F:/Neb` (AI proxy reference)
  are read-only sources — never edit them from here.
- CI gotchas: Gradle/AGP majors move together (AGP table first); KSP must
  be ≥ 2.3.6 for AGP 9 and is decoupled from the Kotlin version (AGP 9.4
  embeds KGP 2.2.10 — match serialization/stdlib to that); never apply
  `org.jetbrains.kotlin.android` or set `android.builtInKotlin=false`.
- Workflow pins: `actions/{checkout→v7, setup-java→v6, upload-artifact→v7}`,
  `gradle/actions/setup-gradle→v6`, `runs-on: ubuntu-24.04`.

## 10. Known issues / watchlist

- `length=13; index=13` crash origin still unconfirmed; guarded by
  timezone sanitization + fallback calculation.
- Reverse-engineered AI upstreams (Qwen cookies/WAF, QwenCloud risk token,
  Unikey trial quota) can break without notice — symptom is always
  `error` events; fix by re-porting from `F:/Neb`.
- Places key in the APK is extractable: restrict it (Android app,
  `com.jyotish.sakha`) in Cloud Console.

## Learnings (home overhaul)

- **One search.** Every search in the app is `JyotishMorphSearch`
  (`ui/components/common/`), a port of Stormy's `OroMorphTitleSearch`: title
  plus a 48dp button that morphs into a pill, a dot when a query is active,
  stays open on zero matches. Never add a `TextField` for searching.
- **Home top is locked.** `HomeTopBar.kt` (connected profile/assistant pair)
  and `HomeDashaCard.kt` (timeline arc, `PixelPlanet`, big-three tiles) match
  the approved concept. Bottom-of-home variants live in `variants/` (Vite app,
  deployed to GitHub Pages by `.github/workflows/pages.yml`); pick one there
  before touching `HomeSections.kt`.
- `HomeTab.kt` was split into `HomeKit`, `HomeSections`, `HomeEmptyState`,
  `InsightFeature` to stay under 1,000 lines. `InsightsTab.kt`, `SettingsTab.kt`
  and a few calculators/string tables are still over; split before editing.

## Learnings (gallery, dashas, profile sheet)

- **Gallery has three spaces** (`variants/src/variants/registry.tsx`): Home
  (locked top bar and timeline card over eight bottoms), Dashas (hub plus ten
  redesigned dasha screens), Lab (fun components and screens). Hash routing is
  `#space/id`; add a screen by writing the component and one registry line.
  Dasha data is mocked in `variants/src/dasha/systems.ts`, nothing there is
  an ephemeris result. The Android dasha screens are NOT redesigned yet; the
  web previews are the brief.
- **Home is compact** (web and Android agree): timeline hero 28sp, arc 126dp,
  top bar controls 44dp, quick actions 88dp. Do not scale it back up.
- **Profile switcher** is `ProfileSwitcherBottomSheet.kt`: `SheetSurface`
  (darker than the page) with `SheetItem` cards on it, connected list shapes,
  the chosen card inverts to ink and opens Edit/Delete in place, search is
  `JyotishMorphSearch` once there are more than four profiles. Mirror of the
  web `ProfileSheet.tsx`.
- No local Gradle builds. Push and watch CI (`/actions` API if `gh` is absent).

### Dasha kit (`ui/components/dasha/DashaKit.kt`)

Shared shapes for the dasha screens, mirrored from the gallery in `variants/src/dasha`:
`DashaNowCard` (inked running-period card, tiles switch the level), `DashaLifeBar`
(proportional life strip), `DashaRow` (connected period list) and `DashaGauge`
(half-dial). They take pre-formatted strings, never calculate, and never draw a shadow.
Wired into Vimsottari, Yogini, Ashtottari, Chara, Drig, Kalachakra, Shoola and Sandhi.
Narayana and Sudarshana still use the older cards; move them onto the kit next.

### Dasha components (`ui/components/dasha/DashaViz*.kt`, `DashaAdapters.kt`)

Compose ports of the gallery screens. `DashaViz.kt`: dial (Yogini, Chara), dock (Ashtottari),
snake board (Kalachakra), year grid (Shoola), period list. `DashaViz2.kt`: sign board (Narayana),
chord diagram (Drig), wheels (Sudarshana), time travel (Vimshottari), junction radar (Sandhi).
Components draw and select only; `DashaAdapters.kt` turns each calculator result into `DashaSeg`s.
Each screen keeps its tabs and calculators; the timeline tab (Overview on Sandhi) now opens on the
viz. Strings live in `StringKeyDashaViz`. The gallery's reading tabs live in `variants/src/dasha/extras.ts`.

## Dasha screens and wisdom (latest)

- Every dasha screen is one scrolling page: `DashaPageHeader` (flat top bar, imported as
  `JyotishPageHeader` so the screen code is unchanged), the visualisation first, then
  `DashaReading` tabs below it. No About tab, no "how this works" cards.
- `ui/components/dasha/DashaFrame.kt` holds the header, `DashaPage` and `DashaReading`.
  `DashaDial` is the shared wheel for Yogini and Chara: slices carry a short label only; the
  facts live in the centre and the pair tiles.
- Planets screen is a grid of flip cards (`PlanetsScreen.kt`), same as the gallery's Graha cards.
- Draw a card: its own screen, `ui/screen/DrawCardScreen.kt` (route `draw_card`). Home carries one compact row,
  `HomeDrawCard`, under the timeline card: an invitation until a card is drawn today, the day's line after.
  Today's draw is kept by `WisdomStore` (`ui/components/wisdom/WisdomDraw.kt`).
- Wisdom lines are Vedic teachings in the voice of a nakshatra, graha, rashi or theme, never quotes from real
  people. They live in `variants/src/lab/quotes/*.txt` (`Tag|text`, one per line; a tag is a nakshatra, graha,
  rashi or theme name). After editing run `node tools/gen-quotes.mjs` to regenerate `WisdomQuotes.kt`; never
  hand-edit the Kotlin file. `WisdomDraw.pickQuote` favours the drawn nakshatra, then its ruler, rashi and themes.
- Dasha life strip (`DashaLife.kt`) is a sideways-scrolling row of fixed-size period cards. Screens that sit in a
  `Scaffold` must hand `paddingValues` to `DashaPage`, or the first card hides under the top bar.
- Gallery defaults to Tight corners (`--rs: 0.6`). Guna Milan, Muhurta, Tithi, Strength and Japa were
  rebuilt; shared Milan helpers live in `lab/guna/ui.tsx`.
