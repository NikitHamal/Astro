# JyotishSakha Design System

**Design language:** modern minimalist
**Platform:** Android (Jetpack Compose + Material 3)
**Source of truth:** `app/src/main/java/com/jyotish/sakha/ui/theme/` and
`app/src/main/java/com/jyotish/sakha/ui/components/common/`
**Supersedes:** the Neo-Vedic / "Ethereal Vedic Grid" system (sharp 2–3px
radii, `.5px` hairlines, perspective-grid backdrop), removed in full.

---

## 0. The idea in one paragraph

JyotishSakha shows dense, unfamiliar data — nine grahas, twelve bhavas, a
dasha tree eight levels deep. The interface has exactly one job: get out of
the way of that data and make its structure legible. So there is no
ornament, no gradient, no shadow, and no second opinion about any value. One
line weight, one spacing grid, two type families, two colour ramps, one set
of durations. Everything else is composition.

The onboarding flow (`ui/screen/OnboardingScreen.kt`) is the reference
implementation. When a decision here is ambiguous, look at what onboarding
does.

---

## 1. Rules

1. **One line weight.** Every border and divider in the app is
   `JyotishTokens.HairlineWidth` (1dp). There is no emphasis border and no
   half-strength rule. The single sanctioned exception is
   `GridLineWidth` (0.5dp), for the interior rules of the ashtakavarga and
   sarvatobhadra grids — at 9×12, full-weight hairlines stop reading as
   structure and start reading as texture.
2. **No shadows.** `CardElevation` and `SurfaceElevation` are `0.dp` and
   stay there. Depth is surface colour: page → card → sunken. Only a
   transient overlay (a dropdown) casts anything.
3. **Colour is a highlighter.** Positive and negative meaning travel in the
   wash *behind* a phrase, never by tinting the phrase. Prose stays at full
   contrast.
4. **A 4dp grid.** Every gap comes from the `Space*` scale, so vertical
   rhythm survives translation into Nepali (~1.3× longer) without collapsing.
5. **No screen holds a literal.** Colours, radii, strokes, durations and
   type all come from the theme. The one exception in the codebase is the
   land/ocean palette of the globe in `WorldMapPrecisionViewfinder` — that is
   cartography, not chrome.

---

## 2. Colour — `ui/theme/Color.kt`

Two warm, low-chroma ramps. Light is paper and ink; dark is night and moon.

### Light

| Token | Value | Role |
|---|---|---|
| `PaperBase` | `#F7F7F7` | page |
| `PaperCard` | `#FFFFFF` | card / raised surface |
| `PaperSunken` | `#F2F2F6` | inputs, wells, unselected track |
| `PaperLine` | `#E5E5EB` | the 1dp card outline |
| `PaperLineStrong` | `#D4D4DE` | dividers that must be seen |
| `PaperChip` | `#EDEDF2` | inline chip fill |
| `InkBase` | `#141414` | headings, primary ink, filled buttons |
| `InkBody` | `#52525E` | body text (7.4:1 on paper) |
| `InkMuted` | `#7A7A88` | labels, meta (4.6:1 on paper) |
| `InkFaint` | `#9A9AA8` | decorative only — never load-bearing |

### Dark

| Token | Value | Role |
|---|---|---|
| `NightBase` | `#0E0E16` | page |
| `NightCard` | `#181824` | card / raised surface |
| `NightSunken` | `#20202C` | inputs, wells |
| `NightSheet` | `#14141E` | sheets, dialogs, nav bar |
| `NightLine` | `#2C2C3E` | the 1dp card outline |
| `NightLineStrong` | `#3A3A4E` | dividers that must be seen |
| `NightChip` | `#232332` | inline chip fill |
| `MoonBase` | `#FBFBFB` | headings, primary ink |
| `MoonBody` | `#B9B9C8` | body text |
| `MoonMuted` | `#8E8EA2` | labels, meta |
| `MoonFaint` | `#6A6A7E` | decorative only |

### Semantics

Each meaning has a light value, a dark value, and a wash for each.

| Meaning | Light | Dark | Wash (light / dark) |
|---|---|---|---|
| Positive | `#1F7A5A` | `#63D2A4` | `PositiveWash` / `PositiveWashDark` |
| Negative | `#BE3244` | `#FF8797` | `NegativeWash` / `NegativeWashDark` |
| Caution | `#8A6015` | `#E5B45E` | `CautionWash` / `CautionWashDark` |
| Info | `#2F6398` | `#8CB8E8` | `InfoWash` / `InfoWashDark` |

### Grahas

Every graha carries a light and a dark value. Never read one directly —
call `AppTheme.getPlanetColor(planet)` inside a composable, or
`AppTheme.planetColor(planet, isDark)` outside one. Same for signs
(`getSignColor` / `signColor`). Strength verdicts go through
`AppTheme.verdictColor(fraction)` (positive ≥ 0.66, caution ≥ 0.33,
negative below).

### Access

Never import a raw colour into a screen. `AppTheme` exposes every semantic
slot as a `@ReadOnlyComposable` accessor (`AppTheme.TextPrimary`,
`AppTheme.CardBackground`, `AppTheme.DividerColor`, `AppTheme.isDark`, …),
distributed by `LocalAppThemeColors`. `AppThemeColors` is `@Immutable`, so
reading one does not cost skippability.

---

## 3. Type — `ui/theme/Type.kt`

Two working families and one voice.

| Family | Role |
|---|---|
| **Space Grotesk** | every heading, every value, every caps label. Structural. |
| **Poppins** | running prose at 12–14sp. Nothing else. |
| **Cormorant Garamond** | the poetic register only — a sign's character line, a reveal, a blessing. Never structural. |

Headings are SemiBold or Medium; body is Regular. Sizes: 24 hero, 19
section, 15 card title, 14 row title, 13 body, 11 label.

The whole ramp sits one step below a conventional Material scale. That is
deliberate and it is the second time it has been set: the first pass used
Material's own numbers and the screens came back too loud, because this app
is a reference tool before it is a reading app. A card is judged by how much
of a chart it holds at once, and every step up the scale costs two or three
rows of that. Re-pointing a role is free; adding a size is not.

Call sites name a **role**, never a family and a size. A screen that writes
`fontFamily = … , fontSize = 15.sp, fontWeight = SemiBold` has made a
decision the scale already made, and made it slightly differently from the
screen next to it. The app had 1,768 such call sites and eleven distinct
sizes between 12 and 24sp; it now has none outside `ui/theme/`.

| Role | What it sets |
|---|---|
| `Eyebrow` | the caps line above a title |
| `PageTitle` · `PageTitleEmphasized` | screen hero, 24 |
| `DisplayTitle` | 21, a hero that shares its screen |
| `SectionTitle` · `SectionTitleEmphasized` | 19 |
| `Subheading` | 17 |
| `CardTitle` | 15, the title inside a card |
| `RowTitle` | 14, a list row |
| `BodyLarge` · `Body` · `BodyCompact` | 14 · 13 · 12 prose |
| `DataValue` · `DataValueEmphasized` | tabular figures (`tnum`) |
| `DataLabel` · `FieldLabel` · `Meta` | the small print |
| `ChipLabel` · `StatusLabel` · `BadgeLabel` | chips, pills, glyph badges |
| `TimelineTime` · `MonoStandfirst` · `Action` | timeline, standfirst, buttons |
| `Voice` · `SerifBody` | Cormorant. The poetic register only. |

Every role is an alias onto a step that already exists in `Typography`, so
the scale stays closed: a new role can only ever re-point, never add a size.
`TextStyle.emphasized()` bumps one weight step for a selected or active
state — it exists so a screen never reaches for `fontWeight` directly.

Two things the sweep corrected rather than transliterated. Cinzel
Decorative ships Regular and Bold only, so every `SemiBold` set on it was
synthetic — the font is now ornamental, never structural. And the insights
drop cap took `first()` of a Devanagari string, which splits a conjunct and
renders a dotted circle. It now takes the first **grapheme
cluster** via `BreakIterator`, so a conjunct stays whole.

The raised letter itself stays: Space Grotesk SemiBold at 34sp in
`AccentGold`, the paragraph following it in Poppins at 15sp. Compose does
not wrap text around a float, so it is a raised initial rather than a true
drop cap — but it is the one ornament on the daily reading and it is what
marks that screen as the one you read rather than consult.

---

## 4. Geometry — `ui/theme/Tokens.kt`

**Spacing.** `SpaceXXS` 4 · `SpaceXS` 8 · `SpaceSM`/`SpaceMD` 12 ·
`SpaceLG` 16 · `SpaceXL` 20 · `SpaceXXL` 24. Screen padding 16,
section spacing 22, card spacing 12, card padding 16, row padding 14.

**Radii.** Cards 22 (`CardCornerRadius`), large cards 28, groups 26
(`GroupCornerRadius`, a step above a card so a group of rows reads as one
container), sheets and dialogs 28, controls 16 (`ElementCornerRadius`),
nested and chips 12, pills 100 (`PillCornerRadius`). Nothing picks a radius
of its own; `JyotishShapes` binds these into Material's shape slots.
A badge is the exception that proves it: `badgeShape(size)` scales its
corner with its diameter, so a 20dp check and a 36dp planet glyph are the
same silhouette rather than a rounded square and a near-circle.

A bar, a track, a progress meter and a drag handle are capsules —
`CircleShape`, not a 2dp corner on a 4dp-tall rectangle, which is the same
capsule drawn the long way round and drifts as soon as the height changes.

**Controls.** Primary button 52 · button 44 · field 52 · tab 36 ·
chip 36 · list item min 48 · touch target 48. The heights sit a step under
M3 Expressive's, which are drawn for a 16sp button face; under a 14sp one
they read as slabs. `TouchTarget` does not move — a control may be shorter
than 48dp but its slop never is.

`ChipHeight` is the one control that *is* its own touch target. Material
draws a chip at 32dp and then reserves 48dp around it through
`minimumInteractiveComponentSize()`, so a wrapped row of chips carries 16dp
of invisible padding on every side: the cloud of tags reads as a loose grid
with holes in it, and it wraps two-per-row where four would fit.
`JyotishChoicePill` opts out with `LocalMinimumInteractiveComponentSize
provides Dp.Unspecified` and takes 36dp of real height instead.

**Icons.** Five sizes and no sixth: `IconTiny` 12 · `IconSmall` 14 ·
`IconRow` 16 · `IconCard` 18 · `IconHero` 22. An inline glyph is set one
step *below* the cap height of the text beside it, never above it. At 24dp —
where most of the app sat — a leading icon reads as the row's subject rather
than its marker, and a list turns into a column of pictures with captions.

**There is no marker glyph.** Not a dot, not a dash, not a short rule. A
status, a legend entry and a selected row all carry their meaning in the
colour of the *word*, which says the same thing in one object instead of
two. The prose bullet in `KitBullet` is the only survivor, and it is
punctuation in running text rather than styling on a control.

**Elevation.** `SurfaceElevation` and `CardElevation` are both `0.dp` and
there are no `shadow` modifiers in `ui/`. Depth is the hairline and the
fill; a shadow would also cost an elevation-overlay pass per surface.

---

## 5. Motion — `ui/theme/Motion.kt`

Arrivals decelerate, departures accelerate, data settles slowly. Every
animation is built from these:

| Duration | ms | Easing | |
|---|---|---|---|
| `Instant` | 120 | `Standard_` | `FastOutSlowIn` |
| `Quick` | 180 | `Decelerate` | `LinearOutSlowIn` |
| `Short` | 240 | `Accelerate` | `FastOutLinearIn` |
| `Standard` | 320 | `EmphasizedEasing` | `cubic-bezier(.2,0,0,1)` |
| `Emphasized` | 380 | | |
| `Slow` | 520 | | |

- **Press** — `Modifier.pressableCard()` / `pressScale()`: a
  `graphicsLayer` dip to `PressedScale` (0.97) and a spring back. Runs on
  the render thread; pressing a card costs a draw, not a relayout.
- **Navigation** — `navEnter` / `navExit` / `navPopEnter` / `navPopExit`,
  wired once on the `NavHost` so all ~100 destinations push and pop with the
  same gesture.
- **Tab swap** — `fadeThrough()`. Tabs replace each other in place, so
  nothing should slide.
- **Stepper** — `forwardStep()` / `backwardStep()`.
- **Disclosure** — `expandIn()` / `collapseOut()`. Opening is unhurried
  because the reader asked for it; closing is quick because they are done.
- **Entrance** — `StaggeredReveal(index)`, capped at `StaggerMaxItems` (8)
  so a long list does not stagger end to end.
- **Skeletons** — `ShimmerBox` draws its sweep in `drawWithCache`; no child
  composables, no recomposition while it runs.

Nothing animates by inventing its own `tween`.

---

## 6. Script — `ui/theme/Script.kt`

The app ships in English and Nepali. The caps label is the one place the two
scripts genuinely disagree: Latin gains structure from caps and tracking,
while Devanagari is unicase and letter-spacing pulls apart the conjuncts
that make a word legible.

So the treatment switches as a unit. Use `displayCaps(text)` and
`capsTracking(default)` (composable forms) or their `(…, language)`
overloads. Do not write the `if (language == NEPALI)` test by hand.

Nepali also gets a ~1.12× font-scale density override in `Theme.kt`.

---

## 7. Primitives — `ui/components/common/`

Screens compose these; they do not re-lay them out.

**`JyotishPrimitives.kt`** — `JyotishPageHeader` (every screen: circular
back affordance, eyebrow *above* the title so a long Nepali section name
lengthens the column instead of stealing title width, closing hairline),
`FitText`, `JyotishHairline`, `JyotishIconAction`, `JyotishCard`,
`JyotishSectionHeading`, `JyotishStatusPill`, `JyotishStrengthIndicator`,
`JyotishMeter`, `JyotishGlyphBadge`, `JyotishButton`,
`JyotishOutlinedButton`, `JyotishTextField`, `JyotishEmptyState`,
timeline and ephemeris rows.

**A label in a fixed cell shrinks; it does not break.** When a single word
is wider than the line it is given, Compose's fallback is to break *inside*
the word — a feature tile was reading "Shodashvarg / a". `FitText` wraps
`TextAutoSize.StepBased`, stepping the size down in half-points until the
label fits and ellipsizing only below `minFontSize`. Use it for the
single-word Sanskrit labels that fill this app's tiles, chips and legends;
use plain `Text` for prose, which has spaces to break at.

**`JyotishTabs.kt`** — `JyotishTabRow` (scrolling ink-fill pills that
centre the selection), `JyotishLabelTabs`, `JyotishSelectionRail`,
`JyotishChipTabs`, `JyotishSegmentedTabs` and `JyotishSlidingSegments` (a
single indicator sliding on `animateDpAsState`), `JyotishChoicePill`,
`JyotishNavItem`.

`JyotishLabelTabs` is `JyotishTabRow` for the common case — plain labels, the
app accent, the screen's standard padding. Reach for it rather than writing a
`TabSelector`: eight screens had one, seven of them byte-identical, and the
app shipped two different tab controls depending on which screen you stood
in. It pads **vertically only**, because `JyotishTabRow` already insets its
own content by `ScreenPadding`.

`JyotishSelectionRail` is the other kind of horizontal row of pills, and the
difference is what the selection *means*. A tab switches which page you are
reading, so it is styled as navigation: eyebrow caps, ink fill, always one
selected. A rail picks the subject the page then talks about — a planet, a
divisional chart, a first letter — so it keeps proper names in their own case
and it can be empty; with `deselectable` set, tapping the selected item is
how the transit screens get back to the all-planets view. Both keep the
selection scrolled into view, so a sixteen-varga rail does not open with the
current chart off screen.

All four draw **one** indicator and move it. A segmented control that
cross-fades a fill per segment lights two of them for the length of the
fade, which reads as the selection being in two places rather than
travelling between them; for the same reason the segments take no ripple —
the indicator is already under the finger. `SegmentItem` carries the label
and an optional trailing icon, so a segment with nothing behind it can say
so without a second control.

**`JyotishCards.kt`** — `ModernCard`, `ExpandableCard`, `InfoCard`,
`ProgressCard`, `StatCard`, `HighlightCard`, `SectionHeader`.

**`LayoutPrimitives.kt`** — `StatusChip`, `HeaderRow`, `LabelValueRow`,
`ChipFlowRow`. These encode one rule: the elastic side takes the weight,
the chip keeps its intrinsic width. Without it a one-word chip wraps while
the title still has room.

**`EditorialPrimitives.kt`** — the reading rhythm of a long analysis
screen: eyebrow → headline → body → text link, plus placement blocks
(`PLANET · SIGN+DEGREE · HOUSE`), do/don't pairs and numbered section
indices.

**`JyotishMotion.kt`** — `pressableCard`, `StaggeredReveal`, `ShimmerBox`,
`JyotishCardSkeleton`, `rememberChevronRotation`,
`rememberAnimatedFraction`, `SectionReveal`.

**`CitySearchSheet.kt`** — the birthplace picker, full-height, owning its
own query, 350ms debounce and results. Popular cities answer instantly and
`OfflineLocationCatalog` covers the rest with no network. Onboarding and the
chart form ask for a birthplace with the same sheet; when it was private to
onboarding the form had a text field with a dropdown, and the two drifted.

**`ScreenKit.kt`** — the heavier screen scaffolding, and the card itself.

`KitCard` is the one card. Paper, a 1dp hairline, `CardCornerRadius`, no
shadow, and — when it takes an `onClick` — the `pressableCard` morph that
tells a reader the card is a button. It had been written out longhand at 253
call sites across the analysis screens, each one a chance for a radius or a
border weight to drift, and none of the hand-built ones morphed on press.
Ten of them rolled their own `clip().clickable(ripple)` instead, two
clipping to a *smaller* radius than the border they washed over.

`KitDataRow` is label-left, value-right, and its value column *fills* its
weight. With `fill = false` the value was sized to its content and then
placed at the start of the column, so `TextAlign.End` had nothing to align
against: a short value sat flush left and a long wrapped one sat flush
right, in the same card. Pass `valueAlign = TextAlign.Start` when the value
is a sentence — a place name is not a figure and should not be ranged
right over three ragged lines.

Pass a `background`/`border` pair for a tonal card; pass `padding = 0.dp`
when the body already sets its own insets. `KitGroup` is the same chrome at
group radius with no padding, for rows that should read as one list.
A card never draws a second border inside itself — a tonal wash instead.

**`CardKit.kt`** — the *arrangements* the Kit did not cover, because every
analysis screen was drawing them by hand and no two agreed.

`KitStatStrip` is two to four counts across a card, separated by hairlines
of a fixed height. The version it replaces was three tinted tiles held level
by `Modifier.height(IntrinsicSize.Min)` — and intrinsics cannot be measured
inside a `SubcomposeLayout`, so that pattern crashed wherever it met a lazy
list. Nothing in the strip needs to know how tall anything else is.

`KitMetricRow` is a label, its figure in the bar's own colour, and the bar.
`KitGlyphChip` is a glyph and a name in the chip background — not a white
glyph on a saturated disc, which turned a row of six planets into a row of
traffic lights.

`KitTag` is a word in a chip: a quality, a theme, a weekday, an industry, a
planet's name. Eleven screens had their own, and they had drifted apart in
every dimension a chip has — 7dp of vertical padding or 8, `Meta` or
`BodyCompact`, a hairline or none, a tint at 8% or 10%, the tint on the text
or `TextPrimary` on top of it. Nobody chose those differences. `tone` left
`Color.Unspecified` gives the neutral chip; give it a colour and the chip
carries that colour at a tenth of its strength with the word in full. The
text is allowed to wrap: a chip is as wide as its word, and an industry name
or a Nepali compound that does not fit should make the chip taller rather
than lose its ending.

A list of tags goes in a `ChipFlowRow`, never a `LazyRow`. A horizontally
scrolling strip nested in a vertical scroller hides everything past the third
chip behind a drag that fights the page — and if it also sets
`softWrap = false`, each chip it does show is cut mid-word. A `LazyRow` is for
cards you are meant to page through, not for labels.

`KitDisclosureCard` is the shape every list of findings in this app already
had: badge, title, state, a line you can read without tapping, and a body
you only see if you ask. `summary` is what the reader gets for free and must
say what the finding *means*; `detail` is the apparatus. The whole card is
the tap target, because a chevron is 18dp and a card is a screen wide.

**`FilterKit.kt`** — narrowing a list costs one row, not four.

A filter used to be a wrapping row of pills: ten categories at three or four
to a line, so the control took a third of the screen before a single result
appeared. `JyotishFilterBar` is one line of state plus `JyotishFilterButton`,
and the options live in `JyotishFilterSheet` as full-width rows — the only
layout in which a long Nepali category name and its count can both be read.

The button carries the state as **shape**: `MaterialShapes.Cookie4Sided` at
rest, `MaterialShapes.Sunny` in the accent when something is selected. A
scalloped edge reads as "on" from across the screen at any font scale, which
a word would not. `MaterialShapes.X.toShape()` is `@Composable`, so it
cannot be hoisted into a `remember`.

Pass `allowAll = false` for a picker whose answer is required (which planet,
which activity) — it has no "All" row and nothing to clear. Pass `icon` when
the control orders a list rather than narrowing it; a funnel over a sort is
a lie. `JyotishFilteredEmptyState` is for a list the *reader* emptied, which
is a different message from a chart that has none of the thing.

---

## 8. Charts — `ui/chart/ChartRenderer.kt`

`ChartColorConfig` has three presets. `Light` and `Dark` are rebased on the
ramps above (`PaperCard` / `NightCard` fill, `PaperLineStrong` /
`NightLineStrong` border, `PaperLine` / `NightLine` interior rules, graha
colours from the theme, dignity from the semantics). `Print` stays pure
black on white — it is for paper, not for a screen.

---

## 9. Performance

The design system is also the performance budget.

- No shadows means no elevation overlay pass and no shadow layer.
- Press and shimmer animate on the render thread (`graphicsLayer`,
  `drawWithCache`), so a running animation never invalidates layout or
  re-runs composition.
- `AppThemeColors` is `@Immutable`; `core:model` applies the Compose plugin
  so cross-module stability inference works.
- Long lists are keyed `LazyColumn`s with `remember`ed calculations.
- `MutableInteractionSource` is always `remember`ed — a bare
  `MutableInteractionSource()` default argument allocates on every
  recomposition.

---

## 10. Wayfinding — `MainTab.DASHBOARD`, `DashCard`, `FeatureRow`

The app computes more than any one screen shows, and for a while the only way
to read a chart was to visit nine screens and remember all nine. The Dashboard
tab is the index: six cards, one per subject, each stating the one or two
figures its subject leads with and then handing off to the screen that owns it.

- **It is a contents page, not a seventh analysis.** A card shows what fits on
  three lines. Anything more belongs on the screen the card points at, and that
  screen keeps everything it had.
- **`DashCard(title, onClick, meta, content)`** is the shell: a `KitCard` with
  a `KitCardHeader` and a right chevron at `IconRow`. The chevron is the promise
  that the card goes somewhere; a card with no destination does not belong here.
- **Nothing on the Dashboard calculates.** `DashboardViewModel` calls the
  existing calculators and keeps a handful of numbers. Each block is its own
  `runCatching`, so one calculator throwing costs one card rather than the tab.
- **Navigation is not duplicated.** `MainScreen` owns one `onFeatureClick`
  dispatch; Home and the Dashboard both read it. A second copy of that `when`
  is a second place for a route to go stale.

`FeatureRow` is the Home grid's replacement: one feature per row, full width,
name on the first line and the feature's own `descriptionKey` on the second. A
full-width row needs no `FitText`, and a tool with a sentence attached is a tool
a reader can choose. Above the categories, the finder filters on title,
description and enum name; empty query means the screen is unchanged.

---

## 10b. Interpretations — `ephemeris/inference/`, `StringKeyPlacement`

The reader came for an answer, not for the working.

**Second person, about them.** Not "the chart's direction is discipline and
structure" but "you would rather build slowly and have it hold". The subject
of the sentence is a person, not a diagram.

**Meaning first; mechanism last, short, and optional.** A placement gets one
subordinate clause at the end of a thought — "…that is Saturn, ruler of your
rising sign, sitting in your first house" — and never a sentence of its own.
"Saturn House 1" is not a reading; it is the question restated.

**No lists pretending to be prose.** A house is two things a life actually
contains, not five nouns separated by commas. "This activates intelligence,
creativity, authorship, and children" is a glossary entry wearing a verb.

**No labelled sub-sections where the prose can carry the structure.** A life
area used to expand into Short term / Medium term / Long term / Key factors /
Advice, each paragraph opening by restating its own label. The timeframe
belongs inside the sentence — "Right now…", "Over the next few years…",
"Over a lifetime…" — which is where a reader looks for it.

**No number the reader has no scale for.** An intensity of 3 out of an
unstated range, printed twice, counts planets in dusthanas and means nothing
outside the engine.

`AstrologicalNarrativeRenderer` composes from small tables written to slot
into one known sentence position each: `houseArena` (what a house *is*),
`houseWork` (what it asks), `planetDrive` (a motive), `planetGift` (a
capacity), `planetShadow` (that capacity failing). Add a sentence by adding a
table, not by concatenating adjectives.

That renderer is English-only, because it composes rather than looks up.
Where a reading has to be bilingual, do what `StringKeyPlacement` does:
keep the fragments in the string table with their Nepali postpositions, and
let each language's `{0}`/`{1}` template decide the word order.

**Always name the cost.** A reading that only flatters is not a reading. Every
yoga interpretation carries the gift, the shape it takes in an ordinary life,
and one named failure mode — "the cost is that your self-worth moves with your
balance, so a thin year reads to you as a verdict on you rather than a season".
Where the classical verdict is harsher than the evidence supports, say so
rather than repeating it: "the texts call this cursed, which overstates it".

**Two fields, two jobs.** On a `Yoga`, `description` is one sentence of meaning
— it is what the collapsed card shows at `maxLines = 2`. `effects` is the
expanded body: two to four sentences, and the card hides it entirely when it is
equal to `description`. Writing the same text into both produces a card that
opens onto nothing.

**Vary on more than one axis.** Where a reading is generated per pair — 144
house-lord placements, 66 exchanges — composing one sentence from one table
gives every row the same shape, which is the complaint that started this.
`BhavaYogaEvaluator` composes three sentences from three independent tables:
what the lord carries, what the house it landed in does to whatever it is
given, and the cost read from the placement counted from the lord's own house.
Two lords sitting in the same house differ in two of the three.

### English comes from the evaluator, not the key table

`YogaLocalization.usesSourceEnglish` returns the evaluator's own
`description` / `effects` for English and only falls through to the
`StringKey*` tables for other languages. The tables were written as keyword
lists — `"Poor, dirty, ignorant, idle"` — and they cannot see the chart, so
for a long time every rewrite at an evaluator was silently discarded before it
reached the screen. Write the English where the planets, houses and
cancellations are known; leave the keys to be a translation table, which is
the job they are actually for.

`YogaVoice` holds the phrases that would otherwise be retyped at three hundred
call sites: `names(planets)`, `window(planet, "what is happening")` for an
activation period, `alwaysOn(...)` for a pattern that never switches off. An
`activationPeriod` is a sentence about what the reader will notice, not the
string `"Saturn Dasha"`.

---

## 11. Checklist for a new screen

- [ ] `JyotishPageHeader` at the top. No Material `TopAppBar`.
- [ ] Content in `KitCard` / `KitGroup`. No hand-built `Surface` card, no
      `Card` with elevation, no `shadow`.
- [ ] Every colour from `AppTheme`. No `Color(0x…)`, and no screen-local
      palette rebuilt from `isDark` — the screen is already inside the theme.
- [ ] Every radius, gap and stroke from `JyotishTokens`. No literal `.dp`
      for those three.
- [ ] Every text style a `JyotishTypeScale` role. No `fontFamily`,
      `fontSize` or `fontWeight` at a call site — `emphasized()` for a
      selected state.
- [ ] Every animation from `JyotishMotion`.
- [ ] Caps via `displayCaps`, tracking via `capsTracking`.
- [ ] All strings via `StringKey*` + `stringResource()`.
- [ ] Lists keyed; interaction sources `remember`ed.
