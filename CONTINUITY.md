## Goal (incl. success criteria):
Hand-redesign and revamp every component and every screen of the Astro
(JyotishSakha) app onto one design system, on the same Material 3 Expressive
version as NEB, and push the result to its own branch. Success: the whole app
speaks one language for type, chrome, radius, colour and motion; nothing
compiles against a hand-rolled copy of a system rule.

## Constraints/Assumptions:
- AGP 9.1.1 carries Kotlin itself — `org.jetbrains.kotlin.android` must NOT be
  applied. Gradle 9.3.1, KSP 2.3.5, Hilt 2.60.1, compileSdk 37, minSdk 26,
  Java 17.
- `material3:1.5.0-alpha10` is pinned *ahead of* the Compose BOM (2026.09.00)
  to match NEB, with the `ExperimentalMaterial3Api` / `ExpressiveApi` opt-ins.
- Bilingual English/Nepali throughout: `LocalLanguage`, `displayCaps`,
  `.caps()`, and a 1.12x Nepali font scale. No user-visible string is a
  literal; everything goes through `StringKey*` + `stringResource()`.
- Build environment is JDK 17, 2 CPUs, ~1.6 GB RAM. Cold build 2-5 min,
  incremental 7-20 s, so edits are batched before compiling.
- Every scripted replacement asserts its own match count, and every sweep is
  preceded by a tarball of `ui/`.
- Never commit `local.properties`, `google-services.json`, keystores or
  `.env*`. `app/build.gradle.kts` contains a committed release keystore
  password — do not echo it anywhere.

## Key Decisions:
- **One card.** `KitCard` is the only card: paper, one 1dp hairline,
  `CardCornerRadius`, no shadow, `pressableCard` morph when clickable. 253
  hand-built `Surface` cards across 49 files now go through it, including 13
  that had been drawn with no border at all and 10 that rolled their own
  `clip().clickable(ripple)`.
- **Type is a role, not a font.** 1,768 call sites that named a family, a size
  and a weight now name a `JyotishTypeScale` role. `fontFamily`, `fontSize`
  and `fontWeight` no longer appear anywhere outside `ui/theme/`. New roles
  are aliases onto existing `Typography` steps, so the scale cannot grow a
  new size by accident; `TextStyle.emphasized()` covers selected states.
- **Preserve intent over pixels.** Where the old code contradicted itself the
  intent was rebuilt, not transliterated, with the reasoning left in a
  comment: Cinzel Decorative's synthetic SemiBold (it ships Regular and Bold
  only), the Devanagari drop cap that rendered a dotted circle, the wheel
  picker's doubled size cue, and `PlanetSymbolBadge`'s solid fill.
- **The theme is already applied.** `OnboardingScreen` recomputed
  `darkTheme` and rebuilt four colours in hex that matched their tokens byte
  for byte, then threaded them through 12 composables. It now reads
  `AppTheme` like the other sixty screens; 82 parameters and arguments went
  away with them.
- **Signature stability.** Public component signatures stay source-compatible,
  so 60+ screens restyle without call-site churn.
- **Left deliberately alone.** The residual off-grid `.dp` values (6, 10, 14,
  18) are mostly icon sizes and stroke widths; snapping them wholesale would
  move layout that cannot be visually verified in this environment. The map's
  land/ocean colours are cartography, not chrome. Dialog containers keep
  `ScreenBackground` because they hold cards that need to read against it.

## Correction round (review feedback on the revamp):
Ten items, all applied.
1. **Splash** — loader animation removed; the splash no longer claims to be
   loading something.
2. **AI astrologer card** — deleted from `HomeTab`. The topbar
   `AutoAwesome` action already leads there; the card was a second door to
   one room, taking a screenful.
3. **Decorative dots** — the dot-in-ring `StatusLine` marker and the dotted
   rows in the profile sheet and Settings are gone. `KitMarker` (a 10x2dp
   rule) carries the same structure. This style was explicitly rejected in
   NEB and should not come back: hairlines carry structure, not dots.
4. **Settings** — eight expander cards became one `KitGroup` of one-line
   rows: noun and current value on the same baseline, description moved
   inside the disclosure, `RadioButton` replaced by a trailing check.
5. **Chart input** — the "your sentence" card is gone (it also built an
   English-only sentence in both languages). The Material date and time
   dialogs are now `ChartPickerSheet` bottom sheets carrying onboarding's
   `CosmicDatePicker` / `CosmicBSDatePicker` / `CosmicTimePicker`, and the
   location field opens the shared `CitySearchSheet`.
6. **Period tabs** — `PeriodSelector` routes through the new
   `JyotishSlidingSegments`; one indicator travels instead of three fills
   cross-fading, and segments take no ripple.
7. **Daily horoscope drop cap** — restored to the original fonts, sizes and
   `AccentGold`. The only change kept from its removal is `BreakIterator`
   for the first grapheme cluster, so Devanagari conjuncts stay whole.
8. **Compaction** — Settings, the Home masthead, the dasha card, the Big
   Three row and the chart form, plus 38 spacing literals across 17 screens
   stepped down onto the tokens.
9. **Mahadasha card** — the wavy progress bar is gone. A `DashaProgressRing`
   (Canvas arc, percentage in the middle) replaces the bar, the percentage
   pill and the planet monogram, which were three statements of one number.
10. **Home masthead** — name at `SectionTitleEmphasized` instead of a 28sp
    headline, spacers stepped down, and `BigThreeLine` is one row divided by
    hairlines instead of a two-line stack.

**Two components came out of screens and into `ui/components/`:**
`CitySearchSheet` (was private to `OnboardingScreen`) and
`JyotishSlidingSegments` + `SegmentItem` (generalized from the private
`SlidingTabs`). Five `ONB_*` keys were added to `StringKeyUIExtra`; the
sheet had been hardcoded English.

**Left alone deliberately.** `JyotishPageHeader` is already at
`SpaceXS`/`SpaceSM` — there was nothing to take out of it. The remaining
large `.dp` values in the detail screens are icon sizes and chart geometry,
not vertical rhythm.

## State:
- Done:
  - Cloned `NikitHamal/Astro`; matched NEB's Material 3 Expressive version
    and verified it compiles.
  - Component layer: `ScreenKit` (`KitCard`, `KitGroup`, `KitCardHeader`,
    `KitBadge`, `KitMeter`, `KitNote`, `StatusLine`, `SectionLabel`,
    `badgeShape`), tabs, primitives, motion, empty and loading states.
  - Type sweep across 67 files; `MaterialTheme.typography` call sites aliased
    onto roles; five roles added (`DisplayTitle`, `Subheading`, `RowTitle`,
    `BodyLarge`, `Meta`) plus `emphasized()`.
  - Chrome sweep: 253 cards onto `KitCard`; shape, elevation and colour
    literals retired outside `ui/theme/`; `InsightsTab` and `OnboardingScreen`
    reworked by hand.
  - `design.md` rewritten for the current tokens, roles and card rule.
  - Correction round above: all ten items, compiling clean.
- Now:
  - Push the correction round to `design/expressive-revamp`.
- Next:
  - Visual pass on a device for the spacing residue, which is the one thing
    this environment cannot check.

## Open Questions (UNCONFIRMED if needed):
- None.

## Working Set (files/ids/commands):
- `app/src/main/java/com/jyotish/sakha/ui/theme/` — `Type.kt`, `Tokens.kt`,
  `Color.kt`, `AppTheme.kt`, `Motion.kt`
- `app/src/main/java/com/jyotish/sakha/ui/components/common/ScreenKit.kt`
- `app/src/main/java/com/jyotish/sakha/ui/screen/` — all screens
- `design.md`
- Build: `./gradlew :app:compileDebugKotlin`
