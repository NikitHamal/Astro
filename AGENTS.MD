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
| Gradle wrapper | 9.7.1 | `gradle/wrapper/gradle-wrapper.properties` |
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

## 5. Design system — editorial print

Monochrome warm-grey ramp (`#f7f7f7 → #141414`), `.5px` hairlines, radii
**0–3px for elements / ~20–24px for app cards**, one transition
(`all .3s ease-in-out`). Three type roles: Cormorant serif (voice),
Poppins 14/20 body, Space Grotesk mono-caps labels. Positive/negative
meaning travels in **30%-opacity highlight washes**, never tinted text.
Signature patterns: eyebrow → serif H2 → body → `TEXT >` link; placement
analysis blocks (`PLANET · SIGN+DEGREE · HOUSE`); sentence-form inputs with
dashed underlines; Big-Three identity line; perspective-grid backdrop.

## 6. Localization (EN + NE)

- All strings via `StringKey*` + `stringResource()` — never hardcode UI text.
- Nepali: no uppercase transforms, no letter-spacing, Devanagari-first font
  stack, ~1.12× font scale (see `Theme.kt` density override).
- Use display-name helpers (`getLocalizedName`) — never raw enum names.

## 7. AI providers (anonymous, no backend)

`data/ai/provider/`: `AiProvider` interface, `BaseProxyProvider`
(stateless SSE helpers in `ProxyHttp`), `ProviderRegistry` (object),
wired in `AppModule`, routed in `AstroAgent.getProvider`, picked in
`ModelSelectorSheet` (fully registry-driven — registering is surfacing).

| Provider | Source | Auth | Models |
|---|---|---|---|
| Qwen | chat.qwen.ai, cookies/bx-ua/midtoken | none (browser spoof) | qwen3.8-max … qwen-flash (11) |
| QwenCloud | qwencloud.com RPC+SSE | pasted `bx-umidtoken` (prefs, model sheet) | qwen3.8-max … (11) |
| TryingOpen | tryingopen.com/api/open, Vercel SSE | none | 16 open models |
| Unikey | getunikey.ai anon completions, fresh fingerprint/call | none | GPT/Gemini/Grok/DeepSeek/Claude (12) |
| DeepAI | api.deepai.org, minted try-it key | none | 11 free |

- Only Qwen supports tool calls; others are chat-only (agent loop tolerates it).
- Every provider must fail as an `error` event with a human message —
  never hang, never throw out of `chatStream`.
- Reference implementations live in the sibling checkout `F:/Neb`
  (`backend_python/api/*_proxy.py`, `neby_cli/neby_cli/providers.py`).
  Port from there; keep the same endpoint shapes and model IDs.
- Upstreams are reverse-engineered and rot: when one dies, check Neb first
  (it is maintained against the same upstreams), then port the fix.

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
