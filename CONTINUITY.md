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
   rows in the profile sheet and Settings are gone. This was first done by
   swapping the dot for a 10x2dp rule (`KitMarker`), which was wrong — see
   the crash-and-scale round below, where the marker was deleted outright.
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

## Crash-and-scale round (second review):
Four items, all applied and verified by `:app:assembleDebug`.

1. **No marker glyph at all.** Replacing the dot with a dash was read as
   substitution, not removal — correctly. `KitMarker` is deleted, with
   nothing in its place. `SectionLabel` lost its `accent` parameter along
   with the marker it coloured (20 call sites updated), `StatusLine` lost
   its inline 10x2dp box, and eleven further dots across eight screens were
   removed: `VarshaphalaScreen`, `VimsottariDashaScreen` (x2),
   `AshtakavargaTabContent` (`LegendItem`), `YogasScreenRedesigned`,
   `ChartDialogs` (x3), `PlanetDetailDialog`, `CharaDashaScreen` (its
   private `ChaDot` composable is gone). Where the dot carried a colour,
   that colour moved onto the word it preceded, so nothing was lost.
   In `InsightsTab` the five-dot strength row became one `KitMeter` — a
   magnitude drawn as five glyphs asks the reader to count before they can
   compare two cards.
   **Judgement call, overrulable:** prose bullets (`KitBullet`,
   `MatchmakingComponents`, `NarayanaDashaScreen:630`) and the timeline
   node dot in `JyotishPrimitives` were kept. Those are punctuation and
   structure, not styling on a control.

2. **Insights scroll crash.** `SlidingTabs` measured its track with a
   `BoxWithConstraints` to derive a tab width, under
   `Modifier.height(IntrinsicSize.Min)`. `BoxWithConstraints` is a
   `SubcomposeLayout`, and subcomposition cannot answer an intrinsic query —
   it throws "Asking for intrinsic measurements of SubcomposeLayout layouts
   is not supported". The screen died the instant the control scrolled into
   view, which is why there was no visible error: it was a layout-pass
   throw, not a logged failure. Fixed by *drawing* the indicator in
   `drawBehind` (which already knows the track width when it paints) and
   animating its position as a fraction — `JyotishMotion.indicatorFractionSpec`
   is new. This was a regression from correction-round item 6: before the
   revamp `PeriodSelector` used its own `PeriodSelectorItem` and never
   touched `SlidingTabs`.

3. **About crash.** `painterResource(R.mipmap.ic_launcher_round)` resolves
   to `mipmap-anydpi-v26/ic_launcher_round.xml` on every device this app
   runs on (minSdk 26), and that file is an `<adaptive-icon>`.
   `painterResource` routes any `.xml` to the vector parser, which accepts
   `<vector>` and nothing else, so it threw `ResourceResolutionException` as
   the screen composed. Now uses `R.drawable.ic_jyotishsakha`. Separately,
   `developer.jpg` (1078x1078) moved from `res/drawable/` — which is mdpi,
   so it was upscaled ~3x into a ~42 MB bitmap on an xxhdpi device — to
   `res/drawable-nodpi/`, where it decodes at its natural 4.6 MB.

4. **Type and icon scale.** "Minimize" meant the type too. The whole ramp in
   `Type.kt` steps down one notch: 24 hero, 19 section, 15 card title, 14
   row title, 13 body, 11 label, with line heights following. Hand-set
   styles (`Voice`, `SerifBody`, `StatusLabel`, `BadgeLabel`, `Action`,
   `DataValueEmphasized`) came down with them; the drop cap is 34sp over
   15sp. `Tokens.kt` gained a five-step icon scale — `IconTiny` 12,
   `IconSmall` 14, `IconRow` 16, `IconCard` 18, `IconHero` 22 — replacing
   the ad-hoc 20-28dp sizes that were reading larger than the cards holding
   them. Controls came down with them: section spacing 28→22, card padding
   20→16, row padding 16→14, primary button 56→52, button 48→44, field
   56→52, tab 40→36, list item min 56→48, meters 8→6 and 6→4. `TouchTarget`
   stays at 48 and the radii are untouched.

## Issue #206, commit 1 — the nine screenshots:

The issue sequences the work explicitly: one commit for the flaws in the
attached screens, a *second* for the unified dashboard, so the second can be
reverted on its own. This is the first.

1. **A sentence in a tab pill.** `NityaYogaScreen` used
   `PANCHANGA_BIRTH_INSIGHT` — the explanatory body paragraph — as a tab
   caption. New key `UI_TAB_BIRTH_INSIGHT`. A repo-wide scan of
   `StringKey*` values over 45 characters against tab/label/`SegmentItem`
   call sites found no other genuine case.

2. **Chips wrapping two per row.** See `design.md` §4: Material reserves a
   48dp touch target around a 32dp chip. `JyotishChoicePill` opts out and
   takes `ChipHeight` 36 instead, which is the target rather than a box
   around it. Muhurta's activity chips also dropped to `Meta` at one line.

3. **A two-line header title.** `DIVISIONAL_CHARTS_TITLE` was "Divisional
   Charts Analysis" — the screen is already inside an analysis section, so
   the last word only cost a line.

4. **Settings rows wrapping while their values truncated.** The value had a
   weight, which split the row down the middle so both halves lost. It is
   content-sized under a `ValueMaxWidth` cap now and the title is one line.
   `SettingsOption` gained `shortLabel` for the collapsed row ("Classical",
   not "Classical only (de…"); the option list keeps the full wording.
   Export moved into the profile-actions group — it was a section label and
   a card for a single row.

5. **Two alignment systems in one card.** `KitDataRow`'s value column had
   `weight(fill = false)`, so it was placed at the start of its slot and
   `TextAlign.End` did nothing; short values sat left, long wrapped ones
   right. The column fills now, and Place passes
   `valueAlign = TextAlign.Start` because a place name is a sentence.

6. **"Shodashvarg / a".** New `FitText` primitive (design.md §7) for
   single-word labels in fixed cells. Separately, 29 `InsightFeature`
   entries shared glyphs three and four ways — Birth Chart, Divisional
   Charts and Shodashvarga were all the same grid icon. Every feature now
   has its own; verified zero duplicates.

7. **A headline that began mid-sentence and repeated itself.**
   `OverviewJudgment.lifeTheme` was three or four sentences assembled from
   the long gloss phrases, and `LifePathCard` renders it as the card title:
   display type opening with "responsiveness, care, and pattern sensitivity
   is central." It is a title now — `planetThemeTitle` through
   `signThemeTitle` — and the evidence node keeps the long form as
   `themeSummary`. The body below it said the same things again:
   `overallPath` named the lagna lord's mode and house meaning and then
   repeated both with the planet attached (the same nine-word house gloss
   twice in a row), and closed by restating the first karmic pattern, which
   the Karmic Patterns card prints in full. Three sentences now, one fact
   each, using new short forms (`planetModeShort`, `houseMeaningShort`,
   `signStyleShort`). `keyFactors` per life area was six bullets of which
   four were the paragraphs above them; it is the divisional-chart evidence
   only.

8. **Ragged stat tiles and a duplicated percentage.** The Yogas stat row is
   `IntrinsicSize.Min` with three equal-height tiles; the third was "55%
   Strength" directly above the strength bar and is the challenging-yoga
   count instead. `YOGA_TOTAL` is "Total", not "Total Yogas".

9. **A legend that folded.** `SpaceEvenly` had no slack left in a four-item
   row, so "Mool Tri." broke. Fixed three-column grid, labels in `FitText`.
   The "Tap chart to view fullscreen" hint went with it — there are two
   fullscreen affordances on the screen already.

**Native Analysis, Nepali in an English app.** `Yoga.sanskritName` is stored
in Devanagari and `JyotishYogasCard` printed it raw as the row title; the
Yogas screen goes through `YogaLocalization` for exactly this reason. Name
and effects both do now. The overview also printed itself three times: the
roadmap's "Stop repeating" was the What-not-to-force list concatenated with
every contradiction's growth path, both of which are separate cards on the
same screen, and "Ripening next" fell back to the Temporal patterns card
verbatim. `LifeRoadmap` lost `stopRepeating` and the never-read
`recurringObstacles`; `ripeningNext` has no fallback.

## Issue #206, commit 2 — the dashboard and the finder:

Separate commit by the reporter's own instruction: "only then do the new
thing i asked so that if i don't like it, we can revert." Commit 1 is
`56fe2aa`; this sits on top of it and nothing in it is load-bearing for
commit 1.

**The complaint.** Two halves. "There's no single place to see all the
curations results on some single dashboard" — the app computes a great deal
and shows each result only on the screen that owns it, so reading a chart
means visiting nine screens and holding them in your head. And "Even I don't
know most what most of the features are for" — the Home grid was fifty-six
two-across name-only tiles behind six accordions.

**A dashboard, not a seventh analysis.** New `MainTab.DASHBOARD`, second in
the bottom bar, because "what does my chart say" is the question Home's tiles
were making the reader assemble by hand. `DashboardViewModel` runs no new
mathematics: it calls the existing `DashaCalculator`, `YogaCalculator`,
`ShadbalaCalculator`, `AshtakavargaCalculator`, `ManglikDoshaCalculator` and
`SadeSatiCalculator` and keeps one or two figures from each. Every block is
in its own `runCatching`, so one calculator failing costs one card, not the
screen. Result is cached per chart key plus date.

Six cards — current period, chart signature, yogas, strength, ashtakavarga,
cautions — and each is a tap through to the screen that owns the subject. So
it is a contents page. Nothing was moved off the screen it lived on, which is
what "without ruining or breaking anything" asks for.

Two of the six show results that had no screen at all: `ManglikDoshaCalculator`
and `SadeSatiCalculator` were referenced only by `ChartExporter` and
`MatchmakingCalculator`. The app was computing both and displaying neither.
Panchanga and today's transits are deliberately absent — `TodaySnapshotSection`
on Home already has them, and duplication is half of what the reporter is
complaining about.

No navigation was added. `MainScreen`'s seventy-branch `onFeatureClick` was
hoisted out of the `HomeTab(...)` argument list into a local the Dashboard
reads too; a second copy of that `when` would be a second place for a route to
go stale.

**Fifty-six tools, now named and explained.** Every `InsightFeature` entry has
carried a `descriptionKey` since the enum was written and `getLocalizedDescription`
was never called from anywhere. The two-column grid is now one feature per row,
full width, with that sentence under the name — which also retires the `FitText`
shrinking that was squeezing names into half a tile.

Above the accordions, a finder: it matches title, description and enum name, so
"varga", "saturn" and "shodashvarga" all land somewhere. While the field is
empty the screen is exactly what it was. It does not auto-focus — the remedies
search does, but popping a keyboard on the home screen is not the same thing.

New strings live in `StringKeyDashboard`, in their own file, so the whole
de-cluttering change is one file to read and one file to drop.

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
  - Crash-and-scale round: marker deletion, the two crashes, the type and
    icon scale.
  - Issue #206 commit 1 above: all nine screenshots plus the Predictions and
    Native Analysis clutter, compiling clean.
  - Issue #206 commit 1 pushed as `56fe2aa` on `design/expressive-revamp`.
  - Issue #206 commit 2 above: the Dashboard tab, the feature finder, and the
    feature descriptions the enum had always carried, compiling clean.
  - Issue #206 commit 2 pushed as `5d90ccb` on `design/expressive-revamp`.
  - Issue #206 comment (2026-09-25) commit 3, four workstreams:
    - Filters: `FilterKit` (`JyotishFilterButton` / `JyotishFilterBar` /
      `JyotishFilterSheet` / `JyotishFilteredEmptyState`) replaces the
      wrapping pill rows in Remedies, Shodashvarga, Muhurta, Prashna, Argala,
      Ashtavarga Transit and Yogas. The button is a M3E shape and morphs from
      `Cookie4Sided` to `Sunny` when a filter is on. Required pickers pass
      `allowAll = false`; the transit sort passes a sort glyph.
    - Yogas: `YogasScreenRedesigned` rewritten around `KitDisclosureCard`;
      `YogasTabContent` went from 810 lines to 38 by calling the same
      `YogasContent`, so there is one yogas design instead of two forks.
    - Components: `CardKit` (`KitStatStrip`, `KitMetricRow`, `KitGlyphChip`,
      `KitDisclosureCard`) holds the arrangements every analysis screen was
      drawing by hand. `KitStatStrip` avoids `IntrinsicSize` on purpose.
    - Interpretations: `AstrologicalNarrativeRenderer` rewritten to second
      person, meaning first, mechanism as a trailing clause; the raw-double
      period label is now "3 years and 7 months left in this period"; the
      karmic-pattern and transit strings in `CanonicalInferenceEngine` say
      what they mean; `PredictionsScreen` lost the doubled intensity, the
      nested pattern cards, and the five labelled sub-sections per life area;
      `StringKeyPlacement` + `getPlacementMeaning` replace the planet dialog's
      `"Saturn House 1"` non-reading, bilingually.
  - Issue #206 commit 3 pushed as `d9edea4` on `design/expressive-revamp`.
  - Issue #206 commit 4 — the rails and the tags:
    - `JyotishLabelTabs`: the plain-label form of `JyotishTabRow`. Eight
      screens each had their own `private fun TabSelector`, seven of them
      byte-identical `LazyRow`s of `JyotishChoicePill`, so the app shipped two
      different tab controls depending on which screen you stood in.
    - `JyotishSelectionRail`: the typed pick-one rail, with an optional
      `deselectable` and scroll-into-view. Kaksha's planets, the chart
      detail's sixteen vargas, Sarvatobhadra's letters and Native Analysis's
      eight sections had four different answers to "which one is selected".
    - `KitTag`: eleven screens declared their own single-word chip
      (`AvtChip`, `ArgPlanetChip`, `NakChip`, `ThemeChip` twice,
      `PlanetChip` twice, `BBChip`, `BBPlanetChip`, `ShoolaChip`, `DvChip`,
      `LifeAreaChip`, `SwatchChip`), drifted apart in padding, type role,
      border and tint strength. Two keep a three-line wrapper: Nakshatra maps
      an "applies to you" flag onto the tint, Remedies carries the a11y
      reason the planet is listed.
    - Nine more nested `LazyRow` chip strips (Mrityu Bhaga, Upachaya,
      Tarabala, Arudha Pada twice, Graha Yuddha twice) became `ChipFlowRow`s
      of `KitTag`; Graha Yuddha's were `SuggestionChip`s with an empty
      `onClick` — a control that invited a tap and did nothing.
    - Dead imports cleaned from the 25 touched screens.
  - Issue #206 commit 4 pushed as `b394311` on `design/expressive-revamp`.
  - Issue #206 workstream 4 — the interpretations themselves, rewritten to
    read like something addressed to a person:
    - **The shadowing bug first.** `YogaLocalization` was falling through to
      a loose name-matching table for English as well as Nepali, so every
      rewrite made at an evaluator was discarded before it reached the
      screen. `usesSourceEnglish` now returns the evaluator's own text for
      English and leaves the `StringKey*` tables to translation, which is
      what they are for. Without this the rest of the workstream is invisible.
    - ~350 yogas across seventeen evaluators plus `PanchMahapurushaYogaCalculator`:
      Parivarttana (all 66 house pairs written individually, not templated),
      Nabhasa, Negative, Chandra, Solar, Dhana, Raja, Conjunction,
      Mahapurusha, Vipareeta. Each carries a one-sentence `description`, an
      `effects` body with a named cost, and a `YogaVoice.window(...)`
      activation instead of `"Saturn Dasha"`.
    - `BhavaYogaEvaluator`: the 144 lord-in-house readings were two strings —
      "Favorable placement bringing positive results related to {0} and {1}"
      and its negative twin. Now composed from three independent tables so
      that two lords in the same house still read differently.
    - `ConjunctionYogaEvaluator`: all 21 two-planet pairs written out;
      the key table kept for Nepali only.
    - `NativeAnalysisCalculator`: ~180 strings out of consultant register
      ("Income depends on whether value creation and gains channels are
      active at the same time") into second person.
    - `HoroscopeCalculator`: all 105 gochara transit results.
    - `RetrogradeCombustionCalculator` (30) and `GrahaYuddhaCalculator` (21).
    - design.md §10b records the rules, the two-field contract, the
      vary-on-more-than-one-axis rule, and the source-English precedence.
- Now:
  - Nothing in flight.
- Next:
  - Still in the old register: every Nepali (`ne`) string value — the tables
    are keyword dumps and English no longer reads them, so Nepali readers now
    get a visibly worse app than English readers; and roughly eighteen
    smaller calculators (`ShadbalaCalculator`, `IshtaKashtaPhalaCalculator`,
    `ArgalaCalculator`, `DrigBalaCalculator`, `DashaSandhiAnalyzer`,
    `ArudhaPadaCalculator`, `NityaYogaCalculator`, `MarakaCalculator`,
    `BadhakaCalculator`, `CharaDashaCalculator`, `TajikaYogaCalculator`,
    `DrigDashaCalculator`, `AshtamangalaPrashnaCalculator` and the rest).
    Most of those are text-report builders rather than Compose surfaces.
  - `CardKit` still has to reach Doshas, Remedies and transits.
  - Visual pass on a device for the spacing residue, and for whether four
    bottom-nav labels fit at large font scales — the two things this
    environment cannot check.

## Open Questions (UNCONFIRMED if needed):
- None.

## Working Set (files/ids/commands):
- `app/src/main/java/com/jyotish/sakha/ui/theme/` — `Type.kt`, `Tokens.kt`,
  `Color.kt`, `AppTheme.kt`, `Motion.kt`
- `app/src/main/java/com/jyotish/sakha/ui/components/common/ScreenKit.kt`
- `app/src/main/java/com/jyotish/sakha/ui/screen/` — all screens
- `design.md`
- Build: `./gradlew :app:compileDebugKotlin`
