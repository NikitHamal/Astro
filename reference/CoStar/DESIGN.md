# Co–Star — Full Design Reference

> A teardown of **costarastrology.com** and the Co–Star iOS / Android apps, built for use as a
> design-inspiration reference. Every token, measurement, class name and CSS value below was
> **extracted from the live site** (computed styles + decompressed production bundle), not estimated.
>
> Captured **21 September 2026**. Site: 31 routed pages + 7 discovered routes, 61 full-page
> screenshots, 176 saved assets, 14 font files, 4.7 MB decompressed source bundle.

---

## Table of contents

1. [How to use this document](#1-how-to-use-this-document)
2. [What Co–Star is](#2-what-co-star-is)
3. [Brand & visual thesis](#3-brand--visual-thesis)
4. [Design tokens](#4-design-tokens)
   - [4.1 Colour](#41-colour)
   - [4.2 Typography](#42-typography)
   - [4.3 Spacing, grid & containers](#43-spacing-grid--containers)
   - [4.4 Borders, radius & elevation](#44-borders-radius--elevation)
   - [4.5 Motion](#45-motion)
   - [4.6 Breakpoints & z-index](#46-breakpoints--z-index)
5. [Component library](#5-component-library)
6. [Page inventory & templates](#6-page-inventory--templates)
7. [Responsive behaviour](#7-responsive-behaviour)
8. [The mobile apps](#8-the-mobile-apps)
9. [Copy & voice](#9-copy--voice)
10. [The astrological vocabulary](#10-the-astrological-vocabulary)
11. [What's worth stealing](#11-whats-worth-stealing)
12. [Asset & screenshot index](#12-asset--screenshot-index)
13. [Method & provenance](#13-method--provenance)

---

## 1. How to use this document

This is a **reference**, not a spec to copy wholesale. Three useful entry points:

| If you want to… | Read |
|---|---|
| Grab the palette / type scale fast | [§4 Design tokens](#4-design-tokens) |
| Rebuild a specific component | [§5 Component library](#5-component-library) |
| **Copy the real CSS** | **`raw/global_css_full.txt`** — the global sheet with unhashed class names |
| Understand the page architecture | [§6 Page inventory](#6-page-inventory--templates) |
| Steal a *technique* (not a look) | [§11 What's worth stealing](#11-whats-worth-stealing) |
| **Use the domain content** (sign data, planet meanings, FAQ) | **[CONTENT-MODEL.md](CONTENT-MODEL.md)** |
| See the screenshots | `screenshots/` — see [§12](#12-asset--screenshot-index) |

Local paths in this folder:

```
CoStar/
├── DESIGN.md              ← this file
├── CONTENT-MODEL.md       ← the product's domain content, clean UTF-8
├── design-system.html     ← visual sheet, real fonts, live swatches
├── README.md              ← folder index
├── screenshots/           217 PNGs (desktop, mobile, per-section, components, canvas export)
├── gallery/               16 contact sheets — fastest way to review
├── assets/
│   ├── site/              208 assets — the complete emitted set (188 PNG, 11 GIF, 9 SVG) — 44 MB
│   ├── inline/            36 embedded assets: 11 planet glyphs ×2 colours + 14 collage cut-outs
│   ├── fonts/             14 font files (Akkurat, Romana, slick)
│   ├── app-ios/           5 App Store screenshots + icon + montages
│   ├── app-android/       Play Store screenshots + montage
│   ├── gridcanvas-perspective-grid.png   ← exported from the live canvas
│   └── chart-wheel-sample.png            ← the natal wheel
├── raw/                   extracted data (CSS, JSON, copy, manifests)
└── _tools/                the Playwright scrapers used to produce all of it
```

---

## 2. What Co–Star is

**Co–Star** (styled `Co–Star` or `Co–Star.`, with an en-dash) is a hyper-personalised astrology
app. Its pitch: it uses **NASA JPL ephemeris data** plus a proprietary natural-language engine to
generate birth charts, daily horoscopes, friendship compatibility and Q&A readings — as opposed to
the sun-sign-only horoscopes of magazines.

| | |
|---|---|
| **Company** | Co–Star Astrology Society |
| **Founder / CEO** | Banu Guler (studied psychology at NYU; ex-fashion/tech — DVF, Michael Kors, VFILES) |
| **Founded** | App launched 5 Oct 2017 |
| **Acquired** | by **Midjourney**, July 2026 |
| **iOS** | *Co–Star Personalized Astrology* — 4.79★ from 205,698 ratings, 456 MB, iOS 18.0+, v5.43 |
| **Android** | 4.5★ from 94.9K reviews |
| **Genres** | Lifestyle, Social Networking |
| **Business model** | Freemium. "100% of our revenue comes from people paying for a la carte in-app purchases" — adding friends, advanced readings, Ask-the-Stars credits |
| **Stack note** | The marketing site is a SPA served from a single `bundle.js` + Bootstrap 3.3.7 CSS. The HTML `<meta name="keywords">` reads *"co–star, astrology, gpt, birth chart, haskell"* and links to `/why-haskell` — the front-end was built in **Haskell (GHCJS)**. |

Site navigation vocabulary: **Download iOS · Download Android · Natal Chart · Learn Astrology · Shop**.

---

## 3. Brand & visual thesis

The single most important thing to understand: **Co–Star's aesthetic is anti-tech.** It looks like a
1970s print astrology pamphlet that happens to be rendered in a browser.

**The six rules it plays by:**

1. **A near-monochrome palette.** No brand colour, no gradient, no accent hue. The entire
   experience is a ramp of warm greys between `#f7f7f7` and `#141414`. Colour appears only as two
   translucent semantic tints (a pink and a blue) and a single error red.
2. **Three typefaces, each with a job.** A Didone serif (*Romana*) for anything emotional or
   editorial; a Swiss grotesque (*Akkurat Pro*) for body text and UI; a monospace (*Akkurat Mono*)
   for all-caps labels. No fourth font ever appears.
3. **Hairline rules instead of boxes.** The signature border is **`0.5px solid #c7c7c7`** — half a
   pixel. Cards are outlined, not filled. Almost nothing has a shadow (exactly one shadow exists in
   the whole design system).
4. **Squares, not pills.** Border-radius is **0px** nearly everywhere; where it exists it is
   **3px** or **4px**. No rounded buttons, no pill chips, no soft cards.
5. **Extreme whitespace with asymmetric collage.** Sections are separated by 90–100px of vertical
   padding. Long-form pages float black-and-white cut-out images (flowers, fruit, fish, feathers,
   rocks, a pencil-holding hand, a skull) at scattered coordinates rather than in neat grid cells.
6. **Deliberate jitter.** The one decorative animation is a `wiggle` keyframe that nudges an
   element by ±1px and ±1° — a hand-drawn nervousness applied to an otherwise rigid grid.

**Mood in one line:** *Swiss grid discipline + photocopied occult zine + deadpan one-liners.*

**What it deliberately is not:** purple/indigo "mystical" gradients, starfield sparkles, moon-phase
emoji, glassmorphism, neon. The competitors all do that; Co–Star's differentiation *is* the refusal.

---

## 4. Design tokens

### 4.1 Colour

**Core ramp** — measured by frequency across 31 pages:

| Role | Hex | RGB | Usage count | Notes |
|---|---|---|---|---|
| **Page background** | `#f7f7f7` | `rgb(247,247,247)` | 71 | The default canvas. Every page body. |
| **Card / raised surface** | `#fbfbfb` | `rgb(251,251,251)` | 94 | Cards, quote boxes, "off-white" surfaces |
| **Pure white** | `#ffffff` | — | 30 | Forms, inputs |
| **Ink / dark surface** | `#141414` | `rgb(20,20,20)` | 178 | Dark bands, footer, buttons, headings |
| **Darker surface** | `#252525` | `rgb(37,37,37)` | 7 | Inputs *inside* dark sections |
| **Body text** | `#575657` / `#575757` | `rgb(87,86,87)` | 4,103 | The workhorse text colour |
| **Headline text** | `#141414` | — | 2,126 | Headings |
| **Muted / meta** | `#a6a6a6` | `rgb(166,166,166)` | 433 | Labels, secondary meta, dark-section text |
| **Hairline border** | `#c7c7c7` | `rgb(199,199,199)` | 466 | The 0.5px card outline |
| **Border (alt)** | `#d6d6d6` | `rgb(214,214,214)` | 265 | Input borders, dark-section borders |
| **Chip / tag fill** | `#e8e8e8` | `rgb(232,232,232)` | 12 | Inline `span` chips in cards |
| **Error red** | `#d0021b` | — | 3 | Error text, `.red` |
| **Focus cyan** | `#03b2cb` | — | 1 | Third-party phone-input focus ring |

**Semantic tints** — the *only* colour in the system, and they are 30%-opacity washes applied as
**backgrounds**, not text colours. Their real names, from the global stylesheet:

```css
.red  { background-color: rgba(243,144,144,.3); }   /* pink wash  — negative / retrograde */
.blue { background-color: rgba(144,202,243,.3); }   /* blue wash  — positive / harmony */
.grey { color: #a6a6a6; }
```

| Class | Value | Meaning |
|---|---|---|
| `.red` | `rgba(243,144,144,.3)` | pink **background** highlight |
| `.blue` | `rgba(144,202,243,.3)` | blue **background** highlight |
| `.grey` | `color: #a6a6a6` | muted text |
| — | `#fdefc6` | pale yellow chip |
| — | `#d9ead3` | pale green chip |

> Note these are applied as *highlights behind text* — the tint marks a passage (a transit, an
> aspect) the way a highlighter would. That's a much better use of colour than tinting the text
> itself, and it keeps the type always at full contrast.

**Gradients** — all three are *fade masks*, never decoration:

```css
/* horizontal edge-fade for the quote carousel */
linear-gradient(90deg,  rgba(247,247,247,0) 0%, rgba(247,247,247,.9) 50%, #f7f7f7 100%)
linear-gradient(-90deg, rgba(247,247,247,0) 0%, rgba(247,247,247,.9) 50%, #f7f7f7 100%)
/* mobile: white veil over a section */
linear-gradient(-180deg, rgba(255,255,255,0) 0%, rgba(255,255,255,.8) 100%)
/* dark scrim for text over imagery */
linear-gradient(180deg, #141414 0%, rgba(20,20,20,0) 100%)
```

> **Takeaway:** a monochrome system is *cheaper to build* and *harder to make ugly*. The two
> translucent tints are enough to carry positive/negative semantics without introducing a hue.

---

### 4.2 Typography

Three families, all weight **400** except two mono labels at 500. This is the whole scale.

| Family | Real identity | Job |
|---|---|---|
| **`Romana-Book`** | *Romana* — a Didone/transitional serif, "Book" weight | All editorial & emotional voice: H1/H2/H3, quotes, article prose |
| **`AkkuratPro-Regular`** | *Akkurat* by **Laurenz Brunner**, **Lineto Type Foundry**, 2004 (v1.002) | Body copy, UI text, form fields |
| **`Akkurat-Mono`** | *Akkurat Mono* (Lineto) + `AkkuratMonoLL-Bold` | Every all-caps label, eyebrow, nav item, button |
| *(fallbacks)* | `Arial`, `Andale Mono` | Declared in the stack, rarely reached |

Font files are self-hosted at the site root under content-hashed names
(`e8a6d4716100ea070710b334d24d765c.ttf` etc.) — all 14 are saved in `assets/fonts/`.
A fourth font, `slick`, is the icon font for the react-slick carousel arrows.

#### The measured type scale

**Romana-Book — display / editorial** (weight 400 only, deliberately tight leading):

| Size | Line-height | Uses | Where |
|---|---|---|---|
| 40px | 40px | 28 | Page H1 (`Aries`, hero wordmark) |
| 40px | 48px | 3 | Largest article titles |
| 30px | 34px | 76 | Section H2 — **the most common heading** |
| 30px | 40px | 71 | Section H2, airier variant |
| 24px | 40px | 80 | H3 with generous leading |
| 23px | 26px | **256** | Body-serif — the single most-used serif size |
| 22px | 26px | 6 | Card headers on dark (`#fff`) |
| 18px | 21px | 144 | H3 / subhead |
| 18px | 26px | 111 | H3 / list intro |

**Akkurat-Mono — labels / chrome** (almost always uppercase):

| Size | Line-height | Letter-spacing | Transform | Uses | Where |
|---|---|---|---|---|---|
| 12px | 16px | normal | uppercase | **447** | The canonical eyebrow / label |
| 12px | 30px | normal | uppercase | 310 | Spaced-out nav / list rows |
| 12px | 26px | normal | uppercase | 199 | Sidebar TOC rows |
| 12px | 18px | normal | uppercase | 24 | Dense meta |
| 14px | 20px | **1.4px** | none | 331 | Wide-tracked mono body (article standfirst) |
| 14px | 20px | −0.3px | none | 39 | Mono at weight 500 — small emphasis |
| 16px | 30px | normal | none | 36 | Large mono paragraph |
| 24px | 16px | normal | uppercase | 10 | Oversized mono number |

**AkkuratPro-Regular — body / UI:**

| Size | Line-height | Uses | Where |
|---|---|---|---|
| 14px | 20px | **964** | **The default body text.** `#575757` |
| 14px | 22px | 306 | Airier body |
| 14px | 26px | 132 | Long-form article body |
| 13px | 20px | 117 | Secondary / captions |
| 12px | 20px | 48 | Small meta |
| 11px | 20px | 180 | Footer links, fine print |

**The base text style, verbatim from the bundle:**

```css
.body-font-basics {
  font-family: "AkkuratPro-Regular", Arial, sans-serif;
  font-size: 14px;
  line-height: 20px;
  letter-spacing: 0;
  color: #575757;
}

.smallcaps {
  font-family: Akkurat-Mono, "Andale Mono", sans-serif;
  font-size: 12px;
  line-height: 16px;
  text-transform: uppercase;
}

.astroHeader { color: #a6a6a6; }
```

> **Note:** `Times New Roman 16px` appears 1,675 times in the crawl — that is the *browser default*
> for `<title>` and `<style>` elements, not a design decision. Ignore it.

> **Takeaway:** the pairing works because the two sans/mono faces are from the *same foundry* as
> each other (Akkurat + Akkurat Mono share skeletons), so the mono reads as "the same voice, in
> caps" rather than as a third typeface. The serif provides the only tonal contrast.

---

### 4.3 Spacing, grid & containers

**Container widths** (measured `max-width` values, by frequency):

| Width | Uses | Role |
|---|---|---|
| **1440px** | 58 | Primary page shell |
| **1600px** | 28 | Wide/hero shell |
| **600px** | 19 | Narrow prose column |
| **500px** | 14 | Founder-letter / focused column |
| **700px** | 12 | Medium prose |
| **900px** | 5 | `.anchorLinks` — the long-form article measure |
| 1000px / 1200px / 1500px | 5/1/1 | Special cases |
| 335px | — | The standard **card** max-width (`.container`) |
| 315×493px | — | The **product card** art frame (Ask-the-Stars, You-in-Love) |

**Section padding** (the rhythm that makes the pages feel expensive):

| Padding | Uses | Notes |
|---|---|---|
| `10px 0 25px` | **216** | The default block padding |
| `0` | 150 | Full-bleed sections |
| `48px 0 100px` | 55 | Major section, heavy bottom |
| `50px 50px 48px` | 41 | Padded box |
| `50px` | 32 | Uniform |
| `30.4px 40px 30.4px 24px` | 19 | Asymmetric (note the `.4`) |
| `90px 100px 100px` | 5 | Hero-scale section |
| `0 100px 100px` | 5 | Hero-scale, full-bleed top |

**Grids actually in use:**

```css
/* the main two-up at 1440px */
grid-template-columns: 670px 670px;          /* 13 uses */

/* four-up small cards */
grid-template-columns: 225px 225px 225px 225px;

/* three-up */
grid-template-columns: 473.875px 473.875px 473.875px;

/* the Do/Don't chip grid — fluid, from the bundle */
.DoDont-parent {
  margin-top: 10px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(100px, 1fr));
  grid-gap: 10px;
}
```

**Gaps:** `100px` (12 uses — the dominant gutter, unusually large), then `24px`, `30px`, `32px`.

**The 36px grid unit.** The background canvas ([§4.6](#46-breakpoints--z-index)) draws its vertical
rules at exactly **36px intervals**, which makes 36px the site's underlying spatial unit. It shows up
in the type scale too — 18px (½ unit), 36px implied, and `3.7rem` ≈ 59px ≈ 1.65 units. The larger
spacing values are mostly multiples: `72px` (2 units), `108px` (3), `144px` (4), `216px` (6). The
one deliberate exception is the `100px` gutter, which is *off* the grid — likely why the layouts feel
hand-tuned rather than mechanical.

| Unit multiple | px | Where |
|---|---|---|
| 1× | 36 | grid rule interval, small gaps |
| 2× | 72 | section padding |
| 3× | 108 | section padding |
| 4× | 144 | `9rem` — desktop section top |
| 6× | 216 | large section padding |
| — | 100 | **off-grid** — the dominant flex gutter |

**Flex idiom:** `display:flex; justify-content:space-between` (257 uses) is the single most common
layout declaration on the site — headers, meta rows, card footers, nav bars.

---

### 4.4 Borders, radius & elevation

This is where the personality lives.

```css
/* THE signature: half-pixel hairline */
.container {
  background: #f7f7f7;
  border: .5px solid #c7c7c7;
  display: flex;
  flex-direction: column;
  text-align: left;
  max-width: 335px;
}
```

| Token | Value | Notes |
|---|---|---|
| **Radius (default)** | `0px` | The overwhelming majority |
| **Radius (buttons)** | `3px` | `.button { border-radius: 3px; }` |
| **Radius (misc)** | `4px` | A single instance |
| **Border width** | `.5px` | Cards. Visually a true hairline on retina. |
| **Border width** | `1px` | Inputs, buttons |
| **Shadow** | `0 6px 12px rgba(0,0,0,.18)` | **The only shadow in the entire system** — dropdowns |

> **Takeaway:** removing radius and shadow is a *faster* decision than tuning them, and it instantly
> reads as editorial rather than app-like. `.5px` borders are a cheap trick that signals craft.

---

### 4.5 Motion

There are **two motion systems**, and the CSS one is the smaller of the two.

### (a) CSS — one transition, two keyframes

```css
/* 1 — the signature "nervous hand-drawn" jitter */
@keyframes wiggle {
  0%   { transform: translate(1px, 0px)   rotate(0deg); }
  10%  { transform: translate(0px, -1px)  rotate(-1deg); }
  20%  { transform: translate(-1px, 0px)  rotate(1deg); }
  30%  { transform: translate(0px, -1px)  rotate(0deg); }
  40%  { transform: translate(1px, 0px)   rotate(1deg); }
  50%  { transform: translate(0px, 1px)   rotate(-1deg); }
  60%  { transform: translate(-1px, 1px)  rotate(0deg); }
  70%  { transform: translate(0px, 0px)   rotate(-1deg); }
  80%  { transform: translate(-1px, -1px) rotate(1deg); }
  90%  { transform: translate(0px, 0px)   rotate(0deg); }
  100% { transform: translate(1px, -1px)  rotate(-1deg); }
}
/* applied as: */
animation: wiggle 1.5s ease 0s infinite;

/* 2 — the marquee / ticker band */
@keyframes marquee {
  0%   { left: 0; }
  100% { left: -100%; }
}
/* applied at three speeds: */
animation: marquee 3s  linear infinite;   /* fast ticker  */
animation: marquee 7s  linear infinite;   /* medium       */
animation: marquee 11s linear infinite;   /* slow, ambient */
```

**Transitions:** one idiom only — `transition: all .3s ease-in-out`.
**Easing:** `ease-in-out` and `linear`. No cubic-bezier curves anywhere.
**Durations observed:** `.3s` (interaction), `1.5s` (wiggle), `3s / 7s / 11s` (marquee).

**What they're applied to** (found by enumerating every element with
`animationName !== 'none'` across four pages):

| Animation | Target | Detail |
|---|---|---|
| `wiggle 1.5s ease infinite` | **`.hero-arrow`** — inside `.chart-info` | A **603×20px div whose entire content is the character `↓`**. It's the scroll-down affordance. The ±1px/±1° jitter is what makes a plain glyph feel like a hand-drawn bobbing arrow. Only **one** element on the site wiggles. |
| `marquee 3s / 7s / 11s linear infinite` | Ticker bands | Three speeds, `left: 0 → -100%`. |

### (b) GIF — the larger motion system

> **Correction.** An earlier pass of this document claimed the site had "two animated elements" and
> "roughly 15,000px of static page per route". That was **wrong**, and it was wrong because I only
> looked for CSS animations. A full asset sweep turned up **11 animated GIFs totalling 6.4 MB**, with
> up to **186 frames each**. The site's *substantial* motion is raster, not CSS.

| Frames | Size | What it is |
|---|---|---|
| 186 | 800×800 | **House-wheel explainer** — concentric rings, 12 spokes, labels `BIRTH`, with the caption *"These are your natal placements. This is the transit of the planets…"* |
| 143 | 972×540 | **Orbital diagram** — chart fragment with `SUN`, `EARTH`, `MERCURY`, `VENUS` and animated orbital arcs |
| 128 / 82 | 734×734 / 900×900 | **Solar-system diagrams** — concentric orbits with a body in motion |
| 103 | 900×900 | **"Porphyry House System — 1,800 YEARS OLD"** |
| 89 | 900×900 | **"Whole Sign House System — 2,100 YEARS OLD"** |
| 89 | 900×900 | **"Placidus House System — 400 YEARS OLD"** |
| 23 / 8 | 626×954 / 600×915 | **Animated phone mockups** — `9:41`, `Co — Star`, *"Good afternoon, Devon…"*, a circular B&W portrait, `DAILY UPDATES` |
| **11** | **728×44** | **The marquee content: a yellow/black `⚠ UNDER CONSTRUCTION ⚠` hazard-stripe ticker** |
| 12 | 32×32 | **The loader** — a radiating-spoke spinner |

Three things this changes:

1. **The house-system education pages are built on animated GIFs.** *Porphyry (1,800 years old)*,
   *Whole Sign (2,100)* and *Placidus (400)* each get a 900×900 animation: a black curved
   Earth-horizon with two tiny figures standing on it, constellation lines overhead, and the system
   name and age in serif. It's a genuinely lovely teaching device — three animations that let you
   *see* the difference between house systems rather than read a definition. This is the site's best
   piece of pedagogy and it's entirely invisible in a static screenshot.
2. **The homepage phone mockups are animated GIFs, not static images.** The "Daily Updates" card is a
   short loop — which is why the hero feels alive without any CSS work.
3. **The marquee is a joke.** A `<marquee>`-style scrolling band whose *content* is a hazard-striped
   `UNDER CONSTRUCTION` sign is a deliberate 1990s-web gag — and it fits the site's whole retro-print
   posture. It also explains the three marquee speeds: the GIF is scrolled by CSS at 3s/7s/11s.

> **Takeaway:** don't assume a site's motion is CSS. Grep the asset manifest for `.gif` and
> `.webm`/`.mp4` before you write "the site has almost no animation". I did, and I was wrong.
> Also: an animated GIF is a completely legitimate choice for a self-contained looping diagram —
> zero JS, zero layout, works everywhere, and the designer can art-direct every frame.

---

### 4.6 Breakpoints & z-index

**Breakpoints** (from the bundle's 1,015 media-query blocks):

| Width | Uses | Role |
|---|---|---|
| **656px** | 476 (max) + 336 (min) | **Primary** — phone/tablet boundary |
| **980px** | 293 (min) + 18 (max) | **Secondary** — tablet/desktop |
| 1200px | 10 | Wide desktop |
| 480px | 18 + 12 | Small phone |
| 420 / 421px | 3 + 3 | Fine phone |
| 353px | 70 | Small phone |
| 280px | 30 | Very small phone |
| 2000px | 2 | Ultra-wide |

The house style is `@media only screen and (min-width: 656px) and (max-width: 980px)` — an explicit
three-band system (mobile → tablet → desktop) rather than min-width-only progressive enhancement.

**Z-index scale:** `-1, 0, 1, 2, 10, 11`. That's it — 6 values for the whole site.
Notably `-1` belongs to `.gridCanvas`:

```css
.gridCanvas {
  z-index: -1;
  position: fixed;
  top: 0; left: 0;
  height: 100vh;
  width: 100%;
}
```

> A **fixed, full-viewport `<canvas>` at z-index −1** sits behind every page — a sibling of the app
> root, not a CSS `background-image`.

**What it actually draws.** I exported the canvas bitmap rather than guessing, and it is **not a flat
paper grid** — it's a **perspective grid**:

- Horizontal rules that **converge toward two vanishing points**, left and right of centre, so the
  plane reads as receding — like a drafting table or a 3D viewport's ground plane.
- Measured on the mid-row, the vertical rules land at **exactly 36px intervals** (0, 36, 72, 108,
  144 …) — so **36px is the base grid unit**.
- Drawn in **`#e7e7e7` at 45% opacity**, with a brighter **`#e8e8e8` at 82%** for the convergence
  lines. Everything else is fully transparent, so the page's `#f7f7f7` shows through.

The full bitmap is saved at **`assets/gridcanvas-perspective-grid.png`** — it's a genuine design
asset, and it's the single most under-appreciated thing on the site. A perspective plane behind an
astrology product is a quietly brilliant choice: it reads as *space* rather than *paper*, without a
single starfield or nebula gradient.

> Worth copying: one `<canvas>`, one draw call, zero layout cost, and it makes every page feel like
> it's floating over a coordinate system. Costs you nothing at runtime.

The header (`z-index:10`) and modals (`z-index:11`) are the only things above the content.

---

### 4.7 Layout systems

Three hand-authored positioning systems do most of the heavy lifting. They're unusual enough to be
worth understanding properly, because they explain why the pages look composed rather than laid out.

#### (a) The collage system — `.cutoutImage`

This is how the scattered black-and-white cut-outs are placed. Definitively, from the global CSS:

```css
.cutoutImage {
  z-index: 1;
  max-width: 100px;
  max-height: 100px;
  position: absolute;
}

/* coordinates are hand-authored per child index — not computed */
.cutoutImage:first-child  { transform: translate(20rem, -28rem); }
.cutoutImage:nth-child(2) { transform: translate(-24rem, -9.5rem); }
.cutoutImage:nth-child(3) { transform: translate(23rem, 9rem); }
.cutoutImage:nth-child(4) { transform: translate(-2rem, 35rem); }

/* …then a second, third and fourth coordinate set, for other breakpoints/pages */
.cutoutImage:first-child  { transform: translate(18rem, -28rem); }
.cutoutImage:nth-child(2) { transform: translate(-21rem, -7.5rem); }
/* …and so on — 95 distinct translate() values across the bundle */
```

The properties that matter:

- **Everything is `position:absolute` + `transform: translate(Xrem, Yrem)`.** No grid, no flex, no
  `top/left`. Transforms keep the elements on the compositor and let them be nudged without
  triggering layout.
- **Coordinates are `rem`-based and hand-authored per `:nth-child()` index.** There are multiple
  coordinate sets — the collage is re-placed per page and per breakpoint, by hand. That's 95 unique
  translate values in the bundle. This is not a system you generate; it's a system you art-direct.
- **`.captionContainer` carries the caption** under each cut-out: `min-width:130px; max-width:150px`,
  `text-align:center`, with `h4 { color:#fbfbfb }` and `p { color:#a6a6a6 }` — i.e. captions are
  designed for **dark sections only**.
- `.cutoutImage:first-child` / `:last-of-type` get different treatment from the middle children.

> **The trade-off, honestly:** this is brittle. Reflowing the copy means re-tuning the coordinates by
> hand, and the collage will collide with text at unexpected viewport widths. But it's exactly why the
> pages feel *designed* — a human placed every element. If you copy this, copy the *idea*
> (absolutely-positioned `rem` transforms, hand-placed) rather than the numbers.

#### (b) Image width classes

Three named widths, and the desktop→mobile behaviour is a full-bleed-to-capped flip:

```css
/* desktop: full-bleed with negative horizontal margin */
.wideImage, .zodiacRingImg, .medImage {
  width: 100vw !important;
  margin: 50px -10rem !important;
}

/* narrow: capped */
@media … {
  .wideImage, .zodiacRingImg, .medImage { width: 100%; max-width: 500px; margin: 50px 0; }
}

/* the zodiac ring gets its own treatment */
.zodiacRingImg { width: 80vw !important; margin-top: 70px !important; margin-bottom: -10px !important; }

/* the heliocentric chart */
.helio { width: 85vw !important; border: .5px solid #c7c7c7; }
```

`margin: 50px -10rem` is the trick — a `-10rem` horizontal negative margin on a `100vw` image breaks
it out of any container padding and goes true full-bleed, with `overflow-x:hidden` on
`.pageContainer` (`width:100vw`) clipping the overflow.

#### (c) The numbered index — `.linkList` + CSS counters

The `01 / 02 / 03 …` "ALL SECTIONS" list is not manually numbered. It's a CSS counter:

```css
.linkList { display:flex; flex-direction:column; align-items:flex-start; margin-top:18px; }
.linkList ol { list-style:none; text-align:left; }
.linkList ol li { counter-increment: pages; padding: 2.5px 0; }
.linkList ol li h4 { line-height: 26px; padding: 2px; }
.linkList ol li::before {
  content: counter(pages);
  color: #575657;
  margin-right: 8px;
  display: inline-block;
  vertical-align: 5px;      /* nudges the number off the baseline */
  font-size: 12px;
  line-height: 18px;
}
/* desktop placement */
.linkList { padding-top: 2rem; }
.linkList { align-self: flex-start; margin-top: 0; width: 33%; margin-left: 10%; }
.linkList { width: 40%; }
```

Two nice details: `vertical-align: 5px` raises the counter so the small number optically aligns with
the larger serif link text, and the list is sized at **33% width with a 10% left margin** — a
deliberately off-centre column, not a symmetric sidebar.

#### (d) Section overlap

Sections are pulled into each other with large negative margins rather than being separated by
whitespace. The phone-mockup cluster is the extreme case:

```css
/* the hero phone cluster, re-tuned at every breakpoint */
.c35 { align-items:flex-end; transform:translate(-2.7rem, -31.75rem); margin-bottom:-475px; overflow-y:revert; }
@media (min-width:656px) and (max-width:980px) {
  .c35 { transform:translate(4.5rem, -39.75rem); margin-bottom:-575px; }
}
@media (min-width:980px) {
  .c35 { align-items:baseline; text-align:left !important; transform:translate(-15rem, -20.4rem); margin-bottom:-80px; }
}
.c43 { /* tablet */ transform:translate(22.5rem, -46.5rem); margin-bottom:-36rem; }
.c54 { margin-bottom:-32rem; }
```

`margin-bottom: -475px` (and `-36rem` ≈ −576px) means the next section starts *inside* the previous
one. `overflow-y: revert` is used to undo a parent's `overflow:hidden` so the overlap can escape.

Other negative-margin values found: `-150px`, `-575px`, `-80px`, `-55px`, `-75px`, `-11px`, `-1rem`,
`-2.5rem`, `-0.8rem`, `-0.75rem`, `-7rem`, and `margin: -10rem -15rem -15rem` / `-1rem -5rem`.

The footer uses the same trick: `min-width:900px; max-width:900px; margin-top:-150px`.

#### (e) Two bugs worth knowing about

Found while reading the source, not asked for, but you'd hit them if you copied the CSS:

1. **`padding: 20px,20px,40px !important`** — on `.footer`. **Comma-separated values are invalid
   CSS**, so the browser discards the declaration entirely. The footer's intended padding has never
   applied. (A correct version would be `padding: 20px 20px 40px`.)
2. **`.hide-on-mobile` vs `.hideOnMobile`** — the site uses *both* conventions. The header uses
   kebab-case (`hide-on-mobile`, `hide-on-tablet`, `hide-on-desktop`); the global sheet also defines
   camelCase (`hideOnMobile`, `hideOnTablet`, `hideOnDesktop`, `hideOnDesktopTablet`). Two parallel
   visibility utility sets, presumably from different eras of the codebase.

---

## 5. Component library

Every class name below is a real string from the production bundle (`className:"…"`). There are
**159** named component classes; this is the meaningful inventory, grouped by role, with the CSS
that drives them.

### 5.1 Layout primitives

| Class | Purpose | Key CSS |
|---|---|---|
| `container` | Page shell | `max-width:335px` on cards; `padding:0 40px 40px` at tablet; `0` on mobile |
| `container-inner` | Inner wrapper | `flex-direction:column; border:none` on mobile + white fade gradient |
| `container-hero` | Hero shell | mobile: `padding:20px 20px 30px; min-height:98vh` |
| `container.dark-container` | Dark band | `background-color:#141414` |
| `container.feature` | Feature band | `padding:30px 10px 20px` (tablet) / `30px 0` (mobile) |
| `container.static-container` | Long-form page | — |
| `container.early-beta` | Legacy banner | — |
| `container.about` | About page | — |
| `anchorLinks` | Article measure | `max-width:900px; margin:0 auto` |
| `gridCanvas` | **Fixed background texture** | `z-index:-1; position:fixed; height:100vh; width:100%` |
| `hide-on-mobile` | Utility | `display:none` below 656px |
| `floating-container` / `floating-container-inner` | Floating overlay card | — |
| `group`, `center`, `right`, `multi-lined`, `underline`, `off-white`, `black` | Utilities | — |

### 5.2 Buttons

There are **two separate button systems**, and the distinction matters.

**(a) `.btn` — the small mono pill-less button.** Used for CTAs, form submits, nav actions.

| Class | bg | color | border | radius | padding | font |
|---|---|---|---|---|---|---|
| `.btn.black` / `.submit.black.btn` | `#141414` | `#fbfbfb` | `1px solid #252525` | 0–3px | `15px 55px 13px` | Akkurat-Mono 12px uppercase |
| `.btn.white` | `#fbfbfb` | `#252525` | `1px solid transparent` | 3px | `10px 0` (w 160px) | Akkurat-Mono 12px uppercase |
| `.btn.sign-up.black` | `#141414` | `#fbfbfb` | — | 3px | — | Akkurat-Mono |
| `.btn.sign-up.white` | `#fbfbfb` | `#252525` | — | 3px | — | Akkurat-Mono |
| `.btn.white.learn-more` | `#fbfbfb` | `#252525` | `1px solid #252525` | 0px | `10px 0` (w 200px) | Akkurat-Mono |
| `.switch-btn` | — | — | — | — | — | Chart view toggle |
| `.mobile-signup-scroll-btn` | `#141414` | — | — | 3px | — | Sticky mobile CTA |

Measured geometry: the primary CTA is **450×45px**; secondary buttons are **160–200×38px**.

**(b) `.button` — the full-width, left-aligned card-button.** A completely different component,
used for the big product/jobs CTAs. It is *not* a pill; it's a **stacked text block**:

```css
.button {
  background-color: #141414;
  color: #fbfbfb;
  width: 100%;
  display: flex; align-items: flex-start; flex-direction: column;
  padding: 1.25rem 2.5rem 1.75rem;   /* 20px 40px 28px */
  margin-top: 5px;
  cursor: pointer;
}
.button h1 { font-size: 18px; text-transform: capitalize; justify-self: flex-start; }
.button p  { font-family: AkkuratPro-Regular; text-align: left; font-size: 13px; }

/* hover AND active are the same full inversion */
.button:hover, .button:active {
  color: #141414;
  background-color: #fbfbfb;
  border: .5px solid #a6a6a6;
}
.button:hover h1, .button:hover span, .button:hover p { color: #141414; }
```

Note the hover state **introduces** a `.5px` hairline that doesn't exist at rest — the border appears
on hover rather than being present-but-invisible. And the inversion is total (dark→light, light→dark),
not a subtle tint. Related: `.buttonGroup`, `.buttonIndex`.

**(c) `.appDownloadButtons` — the store badges.** Also inverting, and with structural margins:

```css
.appDownloadButtons {
  max-width: max-content; margin-top: 20px; margin-left: 0;
  padding: 15px 15px; justify-content: space-between;
  align-items: flex-start; align-self: flex-start; flex-direction: row;
}
.appDownloadButtons a    { text-decoration: none; }
.appDownloadButtons h4   { align-self: flex-start; }
.appDownloadButtons span { padding-left: 2rem; }          /* gap between label and arrow */
.appDownloadButtons:first-of-type { margin-top: 40px; }
.appDownloadButtons:last-of-type  { margin-bottom: 60px; }
.appDownloadButtons:hover, .appDownloadButtons:active {
  background-color: #fbfbfb !important; color: #141414 !important;
}
.appDownloadButtons:hover h4, .appDownloadButtons:hover span { color: #141414 !important; }
```

> **The house hover rule, across every button: full inversion.** `#141414`↔`#fbfbfb`, with the child
> text elements re-coloured explicitly via `!important`. There is no partial-opacity, no underline
> slide, no scale. Just the flip. This is why the site feels like print — it's how an inverted plate
> would behave.

### 5.3 The card (`.container` / `.header` / `.innerContainer`)

This is the most reusable pattern on the site — a 335px outlined card with a **black header bar**:

```css
.container {
  background: #f7f7f7;
  border: .5px solid #c7c7c7;
  display: flex; flex-direction: column;
  text-align: left; max-width: 335px;
}
.header { background-color: #141414; padding: 1rem 1.25rem; }
.header h3 { color: #fbfbfb; font-size: 22px; }
.innerContainer { display: flex; flex-direction: row; padding: 1rem 1.25rem; }
.innerColumn { max-width: 50%; }
.innerColumn h4 { color: #a6a6a6; line-height: 18px; padding-bottom: 15px; }
.innerColumn span { background-color: #e8e8e8; padding: .25rem .5rem; }
.innerColumn p:last-child { padding-top: 1rem; }
.innerColumn:first-child { padding-right: 1.25rem; }
```

Note the **two-column inner split** (`max-width:50%`) with a `1.25rem` gutter — used for the
"Do / Don't" and "planet / meaning" layouts.

### 5.4 Product cards (Ask-the-Stars, You-in-Love)

Fixed **315×493px** framed art, built by stacking two background images:

```css
.backgroundContainer {
  background-image: url(ac-modal-border.png), url(ask-the-stars-bg.png);
  background-position: center, center;
  background-repeat: no-repeat, no-repeat;
  background-size: contain, contain;
  width: 315px; height: 493px;
}
.contentContainer {
  height: 100%; display: flex; flex-direction: column;
  justify-content: space-around; align-items: center;
}
.contentContainer h3 { padding: 10px 50px 5px; font-size: 22px; line-height: 26px; color: #fff; }
.contentContainer img { width: 296px; margin-top: -30px; }
```

The `margin-top:-30px` deliberately overlaps the art frame. `You-in-Love` uses the same skeleton
with `you-in-love-card-bg.png` and `padding:40px 0`.

### 5.5 Navigation

The header is tiny and minimal — **`position:fixed`, `z-index:10`, exactly 40px tall, transparent
background**. It floats over the page content rather than sitting in a bar.

**The real markup, captured live:**

```html
<header class="header">                    <!-- fixed · z-index:10 · height:40px · bg transparent -->
  <a href="/"><h3 class="logo">Co – Star</h3></a>
  <div class="right">
    <a href="itunes…"><h4><span class="hide-on-mobile">Download iOS</span></h4></a>
    <a href="play…"><h4><span class="hide-on-mobile">Download Android</span></h4></a>
    <a href="/natal-chart"><h4><span class="hide-on-mobile">Natal chart</span></h4></a>
    <span class="hide-on-mobile" id="astroDropDown_toggle"
          style="font-family:Akkurat-Mono,'Andale Mono',sans-serif; font-size:12px; line-height:16px;
                 text-transform:uppercase; margin-left:20px; margin-right:5px;
                 color:rgb(87,86,90); cursor:pointer;">
      <a href="/how-does-astrology-work"><h4><span class="hide-on-mobile">Learn Astrology</span></h4></a>
    </span>
    <span class="hide-on-mobile" id="shopDropDown_toggle" style="…same…">
      <h4><span class="hide-on-mobile">Shop</span></h4>
    </span>
  </div>
  <div class="hide-on-tablet hide-on-desktop hamburger">
    <span class="bar"></span><span class="bar"></span><span class="bar"></span><span class="bar"></span>
  </div>
</header>
```

Five things worth noticing:

1. **Labels are sentence case in the DOM** (`Download iOS`, `Natal chart`, `Learn Astrology`) and
   turned into caps by `text-transform: uppercase`. Semantic markup, visual caps — good practice.
2. **Nav items are `<h4>` inside `<a>`** — headings used as nav primitives, which is unusual but
   gives them a default text hierarchy for free.
3. **A three-way visibility utility system:** `hide-on-mobile`, `hide-on-tablet`, `hide-on-desktop`.
   The hamburger carries two of them, so it appears only in the 656–980px band *and* below 656px.
4. **A 4-bar hamburger** (four `.bar` spans) that visually reads as three — the fourth is a
   hover/animation affordance.
5. The dropdown toggles use `color: rgb(87,86,90)` = **`#57565A`**, a value that appears nowhere
   else in the palette — a slightly cooler grey, only for nav toggles.

**Desktop dropdowns.** Hovering `Learn Astrology` / `Shop` reveals a **130×200px transparent panel**
positioned at `top: 35px` (just under the header), containing a bullet-prefixed mono list:

```
• WHAT IS ASTRO?     |     • READINGS
• NATAL CHART        |
• ZODIAC SIGNS       |
• RISING SIGN        |
• HOUSES             |
• HOUSE SYSTEMS      |
• ASPECTS            |
• TRANSITS & ORBS    |
```

Note the `•` bullet as a literal text prefix, the full-bleed transparency (no card, no shadow), and
that the panel is a *fixed 130×200px* regardless of how few items it holds — the Shop panel is
mostly empty space. The dropdown is content on the page, not a floating UI surface.

**Mobile menu.** Tapping the hamburger swaps the hamburger for an **X**, and the menu takes over the
page in the same typographic voice — no slide-in drawer, no dimmed scrim:

```
Co–Star                                    ✕
─────────────────────────────────────────────
NATAL CHART
LEARN ASTROLOGY
  - WHAT IS ASTRO?
  - NATAL CHART
  - ZODIAC SIGNS
  - RISING SIGN
  - HOUSES
  - HOUSE SYSTEMS
  - ASPECTS
  - TRANSITS & ORBS
SHOP
  - READINGS

DOWNLOAD IOS APP
DOWNLOAD ANDROID APP

FAQ — ABOUT — JOBS — TEAM — HASKELL
CONTACT — PRIVACY
◎
```

Two details that carry the brand: sub-items are prefixed with a literal **hyphen `-`** (not a bullet
or chevron), and the footer row separates links with an **em-dash `—`** rather than whitespace. It
reads like a printed contents page.

**Component classes:**

| Class | Role |
|---|---|
| `modalMenuContainer` | The overlay wrapper (measured 390px wide on mobile) |
| `menuModalComponents` | The main link list |
| `menuModalSiteNavigation` | Primary nav column |
| `menuModalSocialLinks` | Social column |
| `menuModalAppStoreLinks` | iOS + Android badges |
| `menuModalFooterLinks` | Legal / secondary |
| `menuModalInsta` | Instagram highlight |
| `MenuModalPortal` | React portal mount (a sibling of the app root) |

```css
.modalContainer { display:flex; flex-direction:column; align-items:center; justify-content:center; padding:10px; }
.modalContainer p { text-align:center; }
.modalButtonsContainer { display:flex; flex-direction:row; align-items:center; padding-top:20px; }
.modalButton { width:max-content !important; padding:10px !important; }
```

Captures: `screenshots/comp__nav__default.png`, `comp__nav__dropdown-astro.png`,
`comp__nav__dropdown-shop.png`, `comp__nav__hover-1…4.png`, `comp__mobile__nav-closed.png`,
`comp__mobile__menu-open.png`.

### 5.6 Forms

| Element | Spec |
|---|---|
| Text input (light) | `background:#f7f7f7`, color `#575657`, border **none**, radius 0, AkkuratPro 14px, `padding:5px 7px 0` |
| Text input (dark) | `background:#252525`, color `#f7f7f7`, `border:1px solid #d6d6d6` |
| Input (hero, dark bg) | transparent, color `#fbfbfb`, Akkurat-Mono 16px, placeholder `"a city"` |
| Select | `background:#fff`, `border:1px solid #d6d6d6`, radius 0, AkkuratPro 14px, `padding:12px 5px 10px` |
| Submit | `background:#141414`, color `#fff`, `border:1px solid #d6d6d6`, AkkuratPro 12px, `padding:15px 55px 13px` |
| Placeholder colour (dark) | `#d6d6d6` |

#### The sentence form — the best idea on the site

The natal-chart form is not a stack of labelled fields. It is **one sentence with blanks in it**,
set in **Akkurat-Mono 16px**, where every field is an inline run of text with a **dashed underline**
instead of a box:

```
I was born in  a city  on  mm/dd/yyyy  at  --:-- --  ⌚ . My email is  email address
              ‾‾‾‾‾‾      ‾‾‾‾‾‾‾‾‾       ‾‾‾‾‾‾‾‾        ‾‾‾‾‾‾‾‾‾‾‾‾‾‾

[ GET UR CHART ]
```

Details that make it work:

- **The sentence carries the labels.** No `Label:` above a field — the grammar does that job. It
  eliminates an entire column of UI.
- **Dashed underlines, not boxes.** `border-bottom` dashed in `#a6a6a6`. The page stays flat; nothing
  looks like a form control.
- **The whole sentence is one colour** (`#a6a6a6`) with the *filled* values rendered darker than the
  placeholders. It reads as a sentence with some words lighter, not as form chrome.
- **Inline glyph affordances** — a clock icon before *"My email is"*, a calendar icon at the end of
  the date run. Icons sit *inside the line of text*.
- **Focus state:** the active field segment gets a **`rgba(26,145,255,0.5)` blue block highlight**
  plus a stronger underline — i.e. it looks like a text selection, not a focus ring.
- **The CTA is deliberately informal:** `GET UR CHART`. The whole form is casual, so the button is
  too.

> **Why this is worth stealing:** it converts a 4-field form into a single readable line, cuts the
> visual weight to almost nothing, and makes data entry feel like filling in a sentence rather than
> operating a machine. It's the single most distinctive interaction on the site.
> Captures: `screenshots/comp__form__empty.png`, `comp__form__focus-1…5.png`.

#### Dark-section form inversion — a complete theme flip in one rule set

```css
.dark form input:not(.submit), .dark form select, .dark form textarea {
  background-color: #252525 !important;
  color: #f7f7f7 !important;
  border: 1px solid #d6d6d6 !important;
}
.dark form input:not(.submit)::placeholder { color: #d6d6d6; }
.dark form .submit.black.btn { background-color: #f7f7f7 !important; color: #141414 !important; }
```

Related classes: `signup-form`, `signup-footer-container`, `email-form`, `input-group`,
`update-form`, `ac-form`, `add-user-section`, `form-info`, `password-reset`, `captcha-image`,
`error-message`, `error-text-section`, `success-text-section`, `user-data info`, `feedback-link`.
The `or` class separates the two signup options (phone number *or* Apple account).
Phone entry is a third-party component (`PhoneInputCountry`, `PhoneInputCountrySelectArrow`, …).

### 5.7 Quote carousel

Built on **react-slick** (`slick-list`, `slick-track`), with the edge-fade gradients above.

```css
.quotes-container { padding-bottom:35px; }        /* mobile */
.carousel-main-container { }                      /* the rail */
.quote-box { }                                    /* card */
.quote { }                                        /* serif text */
.quote-attribution { }                            /* mono source label */
```

Each card = a Romana serif pull-quote plus an uppercase mono source (`BUZZFEED`, `THE VERGE`,
`COSMO`, `NEW YORKER`, or a person's name). Five visible at 1440px. Prev/Next controls are
**invisible hit-areas** (a 50×250px transparent button) rather than visible arrows.

### 5.8 Data / chart components

| Class | Role |
|---|---|
| `chart-container` | Chart wheel wrapper |
| `chart-container-outer` / `.landing-page-chart` | Landing-page variant |
| `chart-container.natal-chart-landing-container` | Natal-chart page |
| `natal-chart-container`, `chart-page` | Page shells |
| `chart-boundary` | Error boundary around the wheel |
| `chart-picture-container` | Raster chart image |
| `simple-chart` | Simplified wheel |
| `chart-description`, `chart-description-detail`, `chart-info`, `chart-message`, `chart-share` | Side panel copy + share |
| `analysis-analysis`, `analysis-block`, `analysis-block.empty`, `analysis-house`, `analysis-name`, `analysis-position`, `analysis-sign`, `analysis-stats`, `analysis-symbol`, `analysis-title` | **The planet-position table** — one block per planet |
| `core-signs-section`, `core-sign-and-giph`, `core-sign-and-giph__text` | The Sun/Moon/Rising triptych |
| `SunMoonRising`, `SunMoonRisingContainer`, `SunMoonRisingNoBreak` | Glyph row (`height:10px; margin-right:2px`) |
| `user-name-and-sign-section`, `names-section`, `names username` | Name + sign display |

Planet glyphs are real Unicode, injected via CSS `content`:

```
☉ Sun   ↑ Rising/Ascendant   ☽ Moon   ☿ Mercury   ♀ Venus   ♂ Mars
♃ Jupiter   ♄ Saturn   ♅ Uranus   ♆ Neptune   ♇ Pluto
```

**Correction, and worth flagging:** an earlier pass of this document claimed the chart wheel's
planets are positioned with rem-based `transform: translate(...)` values. That was **wrong** — those
95 coordinates belong to `.cutoutImage`, the collage system ([§4.7(a)](#47-layout-systems)). Verified
by inspecting the live sample chart.

#### How the wheel is actually built

Inspected on `/natal-chart/19`:

| Property | Value |
|---|---|
| Container | `<div class="chart-page">`, 1440×4207 |
| Renderer | **SVG** (not canvas) — exactly 1 `<svg>` in the page |
| `<path>` | **36** — the ring segments and glyph outlines |
| `<line>` | **29** — the 12 house-cusp spokes plus the aspect lines drawn across the centre |
| `<circle>` | 0 — the ring is built from paths, not circles |
| `<text>` | **12** — one per zodiac sign label around the ring |

So the wheel is a single SVG with roughly 77 vector elements, and the aspect web is drawn as plain
`<line>` elements between points on the ring. No canvas, no charting library — just SVG paths and
lines, which is why it stays crisp at any size and can be styled with the same hairline colours as
everything else. The asset is saved at `assets/chart-wheel-sample.png`.

#### The `analysis-*` blocks — the planet table

Below the wheel, each placement gets a block. Measured structure, **525px wide** (the analysis
column measure), three levels deep:

```
┌ 525×238  analysis block (3 children)
│ ├ 525×58   header row (4 children)
│ │ ├ 525×16  "SUN"                        ← analysis-name   (mono caps)
│ │ ├ 525×16  "SCORPIO, 19°12'33""         ← analysis-sign   (mono caps)
│ │ └ 525×16  "FIFTH HOUSE"                ← analysis-house  (mono caps)
│ └ 525×140  "The sun determines your ego, identity, and
│             'role' in life. It's the core of who you are…"  ← analysis-block prose
```

Example rows: `SUN | SCORPIO, 19°12'33" | FIFTH HOUSE` ·
`ASCENDANT | CANCER, 21°45'38" | FIRST HOUSE`.

Two details: coordinates are given to **arcseconds** (`19°12'33"`) — a precision signal that supports
the "NASA data" claim — and the three-value header (`planet · sign+degree · house`) is the same
three-part grammar the app uses for the Big Three. There are **88 such elements** on one sample chart.

### 5.9 Loaders & states

| Class | Role |
|---|---|
| `loader-wrapper`, `loader` | Spinner |
| `progress-message`, `progress-bar`, `bar` | Chart-calculation progress (Bootstrap-derived `progress-bar-stripes` keyframe) |
| `error-message`, `error-text-section` | Failure |
| `success-text-section` | Success |
| `captcha-image` | Bot check |
| `beta-copy` | Beta disclaimer |

### 5.10 Content-specific components

| Class | Where |
|---|---|
| `about-containers-parent`, `about-box`, `about-image`, `about-finale` | About page collage |
| `founder-letter`, `founder-signoff`, `message-header` | Founder's letter |
| `explanation-section`, `explanation-questions` | "How does astrology work" |
| `feature-text`, `feature-image-desktop-{chart,compat,update}`, `feature-image-mobile-{chart,compat,update}` | Home feature bands |
| `jobsOpeningTable`, `jobsOpeningBox`, `jobsApplyLink`, `jobsPressTable`, `jobsPressBox` | Jobs page |
| `card`, `cardHeader`, `teamHeadshot`, `bio` | Team cards |
| `haskell-img.img-responsive` | The `/why-haskell` post |
| `public-chart-page__explanation-section-container`, `…___add-user-link` | Public chart pages |
| `sharable`, `social-text` | Share affordances |

The team card uses a **floated headshot** — a deliberately old-school technique:

```css
.card { max-width: 90vw; }
.cardHeader { min-height: 120px; }
.teamHeadshot { width:100px; height:100px; margin-right:20px; margin-bottom:20px; float:left; }
.bio > p { margin: 0 !important; }
```

The founder's letter uses a **classic print first-line indent**:

```css
.founder-message .founder-letter > div:first-child { text-indent: 7em; }
.founder-message .founder-letter > div { text-align: justify; }
.founder-message .founder-letter .founder-signoff { padding-top: 40px; text-align: center; }
.founder-message.static-container > * { max-width: 500px; }
.founder-message .message-header {
  display:flex; justify-content:space-between; align-items:baseline;
  padding-top:40px; padding-bottom:34px;
}
```

`text-align: justify` + `text-indent: 7em` + a 500px measure is straight out of a book. Almost no
web product does this.

### 5.11 The global class vocabulary (unhashed)

Most of the site's CSS is CSS-modules with hashed names (`._9kOnAN80c3F1coDQo1omSQ\=\=`). But there
is also a **global stylesheet using real, semantic class names** — the site's own vocabulary. These
are the names worth knowing, extracted verbatim:

| Group | Classes |
|---|---|
| **Colour/state** | `.black` `.white` `.grey` `.red` `.blue` |
| **Buttons** | `.btn` `.button` `.buttonGroup` `.buttonIndex` `.appDownloadButtons` |
| **Layout** | `.pageContainer` `.containerInner` `.sideBySide` `.sideBySideImages` `.titleGroup` `.header` `.footer` `.footerTitle` `.navItemsContainer` `.parentPageHeader` |
| **Collage** | `.cutoutImage` `.captionContainer` `.imageCaptionContainer` |
| **Images** | `.wideImage` `.medImage` `.zodiacRingImg` `.helio` |
| **Lists** | `.linkList` `.link` `.linksHeader` |
| **Visibility** | `.hideOnMobile` `.hideOnTablet` `.hideOnDesktop` `.hideOnDesktopTablet` `.hide` |
| **Text** | `.uppercase` `.underline` `.italic` `.highlightedText` `.center` `.arrow` |
| **Other** | `header .carrot::before` (the header caret) · `::selection` · `::-moz-selection` |

`.black` / `.white` are the theme pair:

```css
.black { background-color: #141414; color: #fbfbfb; }
.white { background-color: #fbfbfb; color: #252525; }
.red   { background-color: rgba(243,144,144,.3); }
.blue  { background-color: rgba(144,202,243,.3); }
.grey  { color: #a6a6a6; }
.link  { text-decoration: underline; }
.italic { font-style: italic; }
.error-message { color: #d0021b; font-size: 12px; margin-bottom: 10px; }
```

**The error state, which is the same idea as the sentence form:**

```css
.email-form.black input.error { color: #d0021b; border-bottom: 1px dashed #d0021b; }
.email-form.footer input.error { color: #d0021b; border-bottom: 1px solid #d0021b; }
```

Errors turn the field's **dashed underline red** — they don't add a red box or a message bubble next
to the field. Consistent with everything else: the affordance is a line, and the state changes the
line's colour and weight.

Also worth noting: `a { text-decoration: none; }` globally, with `.link` opting back in — so
underlines are **deliberate** on this site, not default. When you see an underlined word, someone
chose it.

---

## 6. Page inventory & templates

31 routed pages in the sitemap, plus 7 routes discovered by link-crawling that the sitemap omits.

### 6.1 Route map

**Marketing / landing**
| Route | Title | Desktop height |
|---|---|---|
| `/` *(not in sitemap)* | Co–Star: Hyper-Personalized, Real-Time Horoscopes | 4,677px |
| `/download` *(not in sitemap)* | same shell as home | 4,751px |
| `/natal-chart` | Free Natal Chart | 4,634px |
| `/natal-chart/19` *(not in sitemap)* | Sample public chart | — |
| `/advanced-readings` | Astrology Readings | 1,900px |
| `/advanced-readings/you-in-love` | Love Astrology Reading | 2,821px |
| `/advanced-readings/ask-the-stars` | Ask the stars, get your answers | 1,077px |
| `/zodiac-signs` | Zodiac Signs: Personality Traits, Qualities, Quirks | 2,579px |

**Editorial / educational**
| Route | Height |
|---|---|
| `/about` | 4,461px |
| `/team` | **14,950px** — the longest page on the site |
| `/jobs` | 3,141px |
| `/faq` | 8,711px |
| `/mental-health-resources` | 5,906px |
| `/how-does-astrology-work` | 1,942px |
| `/how-does-astrology-work/what-is-astrology` | 6,412px |
| `/how-does-astrology-work/what-is-a-natal-chart` | 9,339px |
| `/how-does-astrology-work/rising-sign` | 9,205px |
| `/how-does-astrology-work/houses` | **11,775px** |
| `/how-does-astrology-work/house-systems` | 7,097px |
| `/how-does-astrology-work/aspects` | 7,279px |
| `/how-does-astrology-work/transits-orbs` | 6,958px |
| **`/why-haskell`** *(not in sitemap)* | 4,489px — **the site's only blog-style post** |

**Zodiac detail pages** (12 routes, `/zodiac-signs/{sign}-sign`) — 7,322–8,666px each.

**Utility**
| Route | Notes |
|---|---|
| `/contact` | 1,077px, includes a captcha modal (`CaptchaModalPortal`) |
| **`/privacy`** *(not in sitemap)* | 7,030px — legal long-form, 56 headings |
| **`/terms`** *(not in sitemap)* | 13,234px — the longest legal page, 57 headings |
| **`/natal-chart/19`** *(not in sitemap)* | 4,474px — a **public sample chart**: the rendered wheel |
| `/faq/#about-astro` | Deep anchor into FAQ |

#### `/why-haskell` — the closest thing to a blog

Worth calling out separately, since it's the one place the site publishes prose that isn't marketing.
It's an engineering essay on why the front-end is written in Haskell, and it's the clearest look at
the company's actual voice:

> *"Co–Star is built by a small team of thirty. Thirty humans, with backgrounds in big fashion,
> independent publishing, intentional communities, and tech, create software for 25% of young women
> in the US. We currently have exactly two backend engineers. A single Haskell engineer can support a
> 2:3+:1 data:FE:BE developer ratio and still have free BE time."*

Three reasons given, each a mono caps sub-heading: **FUNCTIONS IN THE MATHEMATICAL SENSE** ·
**TYPE-DRIVEN PROGRAMMING** · **HASKELL MAKES ILLEGAL STATES UNREPRESENTABLE**.

Design-wise it introduces a component not seen elsewhere: **dark syntax-highlighted code blocks**
(`#141414` ground, light mono text) that bleed nearly full-width. The layout is the standard essay
template — centered serif title in a bordered box, justified body prose at a ~600px measure.

#### `/natal-chart/19` — the rendered chart wheel

A public sample chart, and the only page showing the wheel fully drawn: zodiac sign names set around
the outer ring (`ARIES` … `PISCES`), twelve numbered house-cusp spokes, **aspect lines drawn straight
across the centre** forming the characteristic geometric web, and planet glyphs placed on the ring.
Below it, the `analysis-*` block family lists each placement. This is what all the `rem`-coordinate
positioning exists to produce.

### 6.2 Template A — the Landing / Hero template
**Used by:** `/`, `/download`, `/natal-chart`, and the `/natal-chart/*` sample.

Section order (from measured scroll stops):

1. **Hero** — light `#f7f7f7` over the faint `.gridCanvas` grid texture. Centered serif wordmark
   `Co–Star.` (Romana 40px), a 2-line subtitle
   (*"The astrology app that deciphers the mystery of human relations through NASA data and biting
   truth."*), then **two buttons of opposite weight** — `DOWNLOAD IOS` as an outlined white button,
   `DOWNLOAD ANDROID` as a filled `#141414` button — and a third text link, `OR LEARN MORE`.
   Below: **three iPhone mockups** overlapping at different heights, showing the app's own UI.
   On mobile the composition collapses to a single phone (see [§7](#7-responsive-behaviour)).

   > The phone mockups aren't abstract renders — they contain a **real screenshot of the shipping
   > app**, showing a friend's profile: `Robin @robinness`, the Big Three as
   > `♊ Gemini ♂ Aquarius ↑ Scorpio`, tabs `Compatibility / Updates / Chart`, and the collapsible
   > compatibility rows (`☺ MOODS & EMOTIONS — Leo → Aquarius`, `♡ LOVE & PLEASURE — Gemini →
   > Sagittarius`, `♂ SEX & AGGRESSION — Aquarius → Aries`, `♃ PHILOSOPHIES OF LIFE — Taurus →
   > Pisces`). The website hero is marketing its own product by showing the product. A very
   > effective trick: the hero does double duty as a UI showcase.
2. **"WHAT IS THIS"** — dark `#141414` band. Mono eyebrow, then a **3-column layout of circular
   black-and-white images** (moon, a hand holding a pencil, a skull), each above a paragraph.
3. **Chart wheel + "Understand your birth chart"** — wheel left, serif H2 right, body copy,
   `GET YOUR CHART ONLINE >` text-link CTA.
4. **Form + checklist** — a bordered form card (Name / Birth date / Birth time / Birth location →
   `SEE YOUR CHART`) beside a **5-row checklist with glyph icons**:
   `MERGE SUN & MOON?` · `SELECT A CONSTELLATION` · `REVEAL YOUR SUN SIGN` ·
   `LEARN YOUR RISING SIGN` · `EXPLORE YOUR PLANETARY BODIES`
5. **"Better together"** — form card left, serif H2 + copy right, `DOWNLOAD IOS >` /
   `DOWNLOAD ANDROID >`, phone mockup with a *"Pluto into Aries"* notification.
6. **"Real-time insights, as the planets move"** — chart wheel with a *"Pluto into Aries"* callout,
   serif H2 + copy.
7. **Quote carousel** — 5 press quotes, edge-faded, invisible nav hit-areas.
8. **Newsletter band** — dark. Mono: `SIGN UP FOR OUR NEWSLETTER TO GET A WEEKLY RUNDOWN OF SPACE`,
   email input + `SUBMIT`.
9. **Footer** — dark `#141414`. `Co–Star` wordmark left; three link columns; social icons;
   two app-store badges.

### 6.3 Template B — the Editorial Essay template
**Used by:** `/about`, `/why-haskell`, `/mental-health-resources`, `/jobs`.

- Centered serif headings inside **hairline-bordered boxes**.
- Body prose at ~600–700px measure, Romana or AkkuratPro.
- **Scattered black-and-white collage cut-outs** floating between text blocks at irregular
  positions — flowers, fruit, fish, feathers, rocks, hands. These are the `about-image` assets in
  `assets/site/`.
- The About page's five headings are pure brand manifesto:
  - *"Reality is unraveling faster than we can scroll."*
  - *"Astrology is an exit."*
  - *"Co–Star is a key for decoding the cosmos."*
  - *"Powered by AI that merges NASA data with the insight of human astrologers."*
  - *"We're hacking tech, culture, and consciousness to build new practices for reflection & collectivity."*

### 6.4 Template C — the Reference / Spec-sheet template
**Used by:** the 12 `/zodiac-signs/{sign}-sign` pages, `/how-does-astrology-work/*`.

This is the most distinctive template. Structure:

1. **Centered H1** (Romana 40px) inside a hairline box — e.g. `Aries`.
2. **A definition list** — label/value rows separated by hairlines, labels in Akkurat-Mono 12px
   uppercase `#a6a6a6`. Fields: `symbol`, `dates`, `element`, `modality`, `ruling planet`, plus
   traits, likes, dislikes, tarot card, keyword, mantra, body part, birthstone, colours, day of
   week, zodiac gemstone.
3. **A dark section** — `ABOUT ARIES` in serif, long body prose on `#141414`.
4. **Q&A blocks** — serif H3 questions with prose answers
   (*"What is the personality of an Aries?"*, *"What are an Aries' weaknesses?"*).
5. **"Aries in Sex, Love, and Romance"** — further H3 questions.
6. **A constellation line-drawing** (the `inline_*.svg` assets) as the only illustration.
7. **`NEXT ARTICLE` card** — a black box with a serif link and an arrow, plus an
   **`ALL SECTIONS` numbered sidebar** (01 WHAT IS ASTROLOGY · 02 NATAL CHART · 03 ZODIAC SUN SIGNS
   · 04 RISING SIGN · 05 HOUSES · 06 HOUSE SYSTEMS · 07 ASPECTS · 08 TRANSITS & ORBS).

The `/zodiac-signs` index is a **2-column grid of 12 bordered cards**, each with the sign name,
date range, a constellation sketch, and a `➝` link. Two monochrome photographs are dropped into
the grid's whitespace.

### 6.5 Template D — the FAQ / TOC template
**Used by:** `/faq`, `/terms`, `/privacy`, and the long `/how-does-astrology-work` pages.

- Centered bordered title box: *"Frequently asked questions"*.
- **Sticky left sidebar TOC** (`anchorLinks`, `max-width:900px`) with numbered, underlined section
  links: `01 THE APP` · `02 ASK THE STARS & GET ANSWERS TO YOUR DEEPEST, DARKEST QUESTIONS` ·
  `03 THE COMPANY` · `04 ASTROLOGY` · `05 SHOP`.
- **Right column:** H2 section headings (Romana 30px), then question headings
  (Romana 18–24px) with body answers. **Everything is expanded — there is no accordion.**
- Answer formatting: bulleted lists, inline links, and **Unicode planet glyphs as list markers**
  (`☉ Sun: ego, identity…`, `☽ Moon: emotions…`).

### 6.6 Template E — the Product page
**Used by:** `/advanced-readings`, `/advanced-readings/you-in-love`, `/advanced-readings/ask-the-stars`.

Short pages (1,077–2,821px) built around the **315×493px framed product card** — dark, full-bleed
art with a serif title and a `TAKE THE QUIZ AND GET YOUR READING` / `VIEW DETAILS` button sitting
inside the frame. This is the closest the site comes to a commerce page, and it still refuses to
look like one: no price badge, no urgency, no star ratings.

| Route | Layout |
|---|---|
| `/advanced-readings` | **Three product cards in a row** on `#f7f7f7`, serif H2 `Astrological Chart Readings` above, then a short mono/body intro and a `GET THE APP` link. |
| `/advanced-readings/ask-the-stars` | Two-column: serif H2 `Answers to your deepest, darkest questions` + body copy on the left, a single framed card on the right. |
| `/advanced-readings/you-in-love` | **The one page with a form.** Left: `Name / Birth date / Birth time / Birth place` → `SEE YOUR CHART` (450×45 black CTA). Right: a preview reading card. Below: **testimonial quote cards**, each with a small circular avatar and a short pull-quote. |

> **The rare colour moment:** the You-in-Love preview card is a **pale blue/lavender surface** — one
> of the very few places on the entire site where a surface is tinted rather than grey. If you're
> looking for where Co–Star permits itself colour, it's here and in the two 30%-opacity tints.

### 6.7 Template F — the Team / People page
**Used by:** `/team` (14,950px — the longest page on the site).

1. **A full-bleed statement** — serif H2 *"We're taking astrology seriously in the weird world."*
2. **The founder's letter** — a portrait photograph on the left, and on the right a body of
   `text-align: justify` prose with a **`text-indent: 7em`** first line, capped at a 500px measure
   and signed off centred (`.founder-signoff`). This is a book page, rendered in a browser.
3. **`Meet our team`** — a grid of **bordered name cards**, each a two-column hairline definition
   row (`Name` / `Role`). Roughly four columns, twelve-plus people, and no headshots in the grid —
   the photos live in the letter and in individual cards further down.

The team page is where the editorial ambition peaks: it's essentially a magazine profile spread that
happens to be a website. See `screenshots/desktop__team.png`.

---

## 7. Responsive behaviour

The site is **three-band**, not fluid: mobile (≤656), tablet (656–980), desktop (>980).

**Key responsive rules, verbatim:**

```css
@media only screen and (max-width: 656px) {
  .hide-on-mobile { display: none; }
  .container { padding: 0; }
  .container-inner {
    flex-direction: column;
    border: none;
    background-color: transparent;
    background-image: linear-gradient(-180deg, rgba(255,255,255,0) 0%, #fff 100%);
    padding: 40px 40px 0 40px;
  }
  .container-hero { padding: 20px 20px 30px; height: initial; min-height: 98vh; }
  .container-hero .container-inner { max-width: 100%; background-image: none; padding: 0 20px 30px; }
  .launch-hero { padding: 90px 20px 30px; }
  .launch-hero-image-desktop { display: none; }
  .launch-hero-image-mobile { display: block; width: 100%; margin: 50px auto -20px; max-width: 350px; }
  .feature-image-desktop { display: none; }
  .feature-image-mobile { display: block; width: 100%; margin: 0 auto; }
  .container.feature { padding: 30px 0; }
  .dark-container { padding-top: 10px; margin-top: -11px; }
  .dark-container .container-inner { align-items: center; padding: 40px 20px 60px; background-image: none; }
  .dark-container .section-title { margin-bottom: 10px; margin-top: 25px; }
  .quotes-container { padding-bottom: 35px; }
}

@media only screen and (min-width: 656px) and (max-width: 980px) {
  .container { padding: 0 40px 40px 40px; }
  .dark-container { padding: 60px 40px; }
  .container.feature { padding: 30px 10px 20px; }
}
```

**Four notable techniques:**

1. **Desktop/mobile image swapping.** Rather than `object-fit`, the site ships *two different
   compositions* per feature — `launch-hero-image-desktop` (three phones side-by-side) and
   `launch-hero-image-mobile` (a single phone) — and toggles them. More art direction, more control.
2. **A white veil on mobile.** `.container-inner` gains a
   `linear-gradient(180deg, rgba(255,255,255,0), #fff)` overlay so text stays readable over the
   background texture as sections stack.
3. **`min-height: 98vh`** on the mobile hero — nearly full-viewport, but never exactly `100vh`
   (avoiding the mobile browser-chrome jump).
4. **Negative margin joins.** `.dark-container { margin-top: -11px }` pulls dark bands up to
   butt-join the previous section and hide the seam.

---

## 8. The mobile apps

Both apps share the brand's DNA — but they are **not** the website in an app shell. The app is
warmer, denser, and much more photographic.

### 8.1 iOS — *Co–Star Personalized Astrology*

| Field | Value |
|---|---|
| Rating | **4.79★** (205,698 ratings) |
| Category | Lifestyle (also listed under Social Networking) |
| Price | Free (freemium IAP) |
| Size | **456 MB** |
| Minimum OS | iOS 18.0 |
| Latest version | 5.43 (1 Aug 2026) |
| First released | 5 Oct 2017 |
| Languages | English |
| Age rating | 4+ |
| Developer | Co-Star Astrology Society |
| Awards | **2× App of the Day**, "3× App of the Day" shown in-app |

Store copy highlights: *"2x App of the Day. Featured in the New York Times, Vogue, Vanity Fair."*
Quotes used in marketing: *"Good advice." — New York Times*, *"Banging astrology app." — Dua Lipa*,
*"Connect with people about your astrology sign." — Conor Oberst*.

**Feature set as described:** add friends to compare natal charts; personalised daily horoscopes;
daily push notifications; learn to read your entire birth chart.
**Premium:** Ask the Stars Q&A; full natal chart of a non-user; a personalised love report;
**Eros** — a couples feature for everyday relationship situations.

#### Screenshot anatomy (5 App Store shots — see `assets/app-ios/`)

| # | Headline | What the UI shows |
|---|---|---|
| 1 | *"Blame the stars"* | **Daily home.** Serif headline; `3 X APP OF THE DAY` flanked by **laurel/sprig ornaments**; then a large-radius card headed `CO — STAR` (mono caps, wide-tracked) containing *"Good afternoon, **Hina**. It's **55°** and sunny. Today at a glance:"* → *"You're not sad, just bored."* Below it a **Do / Don't two-column grid** — `Do: Antiques · Budgeting · Dental care` / `Don't: Stay home · Deflect praise · Spicy foods` — with a circular B&W portrait beside it. |
| 2 | *"Understand why you do what you do."* | **Your chart.** Header: circular avatar + `You` (serif) + `@hina` (mono, grey), then the Big Three inline — **`☉ Leo   ☽ Scorpio   ↑ Aries`**. Tabs: **`Updates · Chart · Saved · Settings`**, active tab underlined, labels in serif. A card `Sun in Leo` with prose, and an overlapping `Moon in Scorpio` card. B&W collage at the edges. |
| 3 | *"See if you're compatible."* | **Compatibility.** Back chevron + avatar + `Justine` (serif) + **`☉ Pisces   ☽ Gemini   ↑ Leo`**. Tabs: **`Compatibility · Updates · Chart`**. Then `Today  November 20` and truncated prose. A floating white card titled `Compatibility` holds **collapsible rows**, each a `>` prefix + a custom glyph + a mono-caps label, a `Sign — Sign >` value, and hairline separators: `LOVE & PLEASURE — Leo → Pisces`, `BASIC IDENTITES — Leo → Pisces`, `MOODS & EMOTIONS — Scorpio → Sagittarius`, `SEX & AGGRESSION — Gemini → Virgo`. |
| 4 | *"NASA data charts the exact location of the stars."* | **Transits.** Eyebrow **`WHAT IT LOOKS LIKE IN SPACE`**, then a dark illustrated panel: Saturn with rings, the Earth, a light source, a `90°` angle marker, and boxed mono labels `SATURN NOW`, `YOUR PISCES SUN`, `YOU`. Below, the **sentence-from-rows**: `Rules & restrictions` / `SATURN NOW` → *"are challenging"* / `SQUARE (90°)` → `your emotional nature.` / `YOUR PISCES SUN`. Closes with *"Saturn does this to you approximately once every 14 years."* |
| 5 | *"So you know exactly what to expect."* | **Push notification.** An iOS lock screen — `Monday, June 6` / `11:11` — over the **Laika / Sputnik 2 capsule** photograph, with a frosted Co–Star notification: `Your day at a glance` / *"You're not sad, just bored."* / `now`. |

> Values above were re-read from **native-resolution crops** (`raw/crops/app-ui-crops.png`). An earlier
> pass of this table was built from a 330px montage and got the user's name, the temperature, the tab
> names, the Big Three glyphs, the date, the eyebrow copy and the bottom-nav tab count **all wrong**.
> The lesson is in [§13](#13-method--provenance): a montage is for triage, not for reading.

#### iOS app design language

Read at full resolution from the 1242×2208 App Store shots (`assets/app-ios/`), not from thumbnails.
Several things only become visible at native size.

**It shares the website's background.** The **same perspective grid** from `.gridCanvas`
([§4.6](#46-breakpoints--z-index)) is clearly visible behind every app screenshot — converging
horizon lines and all. The app and the web are running the same background system. That's a stronger
brand-consistency decision than matching a palette.

**The card radius diverges — deliberately.** The website uses **0–3px** radii; the app's cards use a
**large radius (~24px)**, with a soft white fill floating over the grid. This is the biggest
web↔app difference, and it's correct: a 0px-radius card reads as print on a large screen, and as
*broken* on a phone. The app keeps the type system and inverts the geometry.

| | Website | iOS app |
|---|---|---|
| Card radius | `0px` / `3px` | **~24px** |
| Card surface | `#f7f7f7` + `.5px` hairline | **white**, no visible border |
| Background | perspective grid canvas | **same perspective grid** |
| Headlines | Romana serif | Romana serif (same) |
| Labels | Akkurat Mono caps | Akkurat Mono caps (same) |

**The five-tab bar.** `HOME · FRIENDS · VOID · SHOP · YOU` — **VOID sits in the centre** and is the
Ask-the-Stars portal ("tap the portal in the center of the navigation bar", per the FAQ). The active
tab is marked by weight, not colour. *(An earlier pass of this document said three tabs — that was a
misread of a low-resolution thumbnail. It's five.)*

**The Big Three is rendered inline with glyphs:** `☉ Leo  ☽ Scorpio  ↑ Aries` — one line, glyph
then sign, repeated three times. It's the identity header on every profile.

**The "sentence from rows" explainer.** The cleverest pattern in the app, and the one I'd steal
first. A transit is explained as a **sentence assembled from stacked rows**, each row being an
icon + a serif phrase + a mono-caps label identifying what that phrase refers to:

```
[Saturn icon]        Rules & restrictions      ← serif phrase
                     SATURN NOW                ← mono caps: what it refers to

[angle diagram]      are challenging
                     SQUARE (90°)

[white circle]       your emotional nature.
                     YOUR PISCES SUN           ← grey chip highlight
```

Read top to bottom it forms one sentence: *"Rules & restrictions are challenging your emotional
nature."* Three rows, three glyphs, three referents. It teaches the user to read a transit without a
single line of jargon — and the referent labels are the same mono caps used site-wide, so the app
and web share a visual grammar for "this is a technical term".

**A custom astrological diagram, not stock art.** The `WHAT IT LOOKS LIKE IN SPACE` panel is a
purpose-drawn illustration — Saturn with its rings, the Earth, a light source, a `90°` angle marker,
and boxed mono labels (`SATURN NOW`, `YOUR PISCES SUN`, `YOU`). Boxed mono labels on a dark panel:
the same vocabulary as the website's `.smallcaps` on dark sections.

**Archival space photography.** The lock-screen wallpaper is **Laika, the Soviet space dog, inside
the Sputnik 2 capsule** — a real historical photograph, not a starfield or a nebula render. The rest
of the imagery is B&W collage: sculpture fragments, hands, a fork, a raven, anatomical plates,
moons. For an app whose entire pitch is "NASA data", using the actual history of spaceflight as its
visual register is a much more sophisticated choice than cosmic gradients.

**Other patterns:**
- **Serif display headlines**, sentence case, with a full stop: *"Blame the stars."* ·
  *"See if you're compatible."* · *"So you know exactly what to expect."*
- **`3 X APP OF THE DAY`** with **laurel/sprig ornaments** flanking it — the only ornament in the
  system, and it's earned social proof.
- **Do / Don't two-column grid** in serif, with mono-caps labels. The website's `.DoDont-parent`
  class (`repeat(auto-fit, minmax(100px, 1fr))`) is the same component.
- **Collapsible compatibility rows** — each with a small square custom glyph, a mono-caps label, a
  `Sign — Sign >` value, and hairline separators. Four rows: *Love & Pleasure*, *Basic Identities*,
  *Moods & Emotions*, *Sex & Aggression*.
- **A horizontal time scrubber** at the bottom of the transit view, with a small collage image as the
  thumb.
- **Push notification as a designed surface** — the notification carries the horoscope one-liner
  (*"You're not sad, just bored."*) over an archival photo, treated as a first-class placement.

> **A real copy bug in the shipping app:** the compatibility row reads **"BASIC IDENTITES"** —
> missing an `I`. It's been in the App Store screenshots long enough to be photographed for
> marketing. Worth checking your own store assets for this class of error.

### 8.2 Android — Google Play

| Field | Value |
|---|---|
| Rating | **4.5★** from **94.9K reviews** |
| Data safety | No data shared with third parties; collects Personal info, Messages + 3 others; encrypted in transit; deletion available |
| Developer | Co-Star Astrology Society |

Play Store screenshots (`assets/app-android/`, read at native resolution in
`gallery/app-android_montage.png`) confirm **feature parity with iOS** — same type system, same card
language, same grid background. Platform differences are minor; the *content* is where the detail is.

| Headline | Notes |
|---|---|
| *"Astrology for life on Earth."* | Phone in hand: `November 28 2022` / *"You're not sad just bored"* / a full forecast paragraph + Do/Don't chips + `ABOUT TODAY'S FORECAST`. |
| *"See if you're compatible."* | Serif headline; back chevron + avatar + `Justine` + Big Three; `Today November 20`; then a full compatibility paragraph addressed to the user — *"Hina, you have a refined capacity to see the qualities that make up a good idea, and Justine is learning to handle imperfection. They don't need to prove their point right now, they just want to talk…"* — then the accordion rows. |
| *"NASA data charts the exact location of the stars."* | `Today · through Saturday` / serif subhead `Desire creating limits` / three prose paragraphs / then a **geocentric chart wheel with the Earth at its centre**, concentric rings and a directional arrow. |
| *"Understand why you do what you do."* | `Hina (you)` + `☉ Leo ☽ Scorpio ↑ Aquarius`, then **full-length** `Sun in Leo` and `Moon in Scorpio` cards with a B&W peony between them. |

**The compatibility rows, read properly.** Each row is a **custom glyph + a mono-caps label + a
`Sign — Sign >` value**, separated by hairlines:

```
[face icon]   INTELLECT & COMMUNICATION   Virgo — Pisces >
[flask icon]  PHILOSOPHIES OF LIFE        Leo — Pisces >
[pair icon]   BASIC IDENTITES             Leo — Pisces >
[moon icon]   MOODS & EMOTIONS            Scorpio — Sagittarius >
[Venus icon]  LOVE & PLEASURE             Gemini — Virgo >
```

The glyphs are **bespoke abstract marks** — a face, a retort flask, a paired-dot mark, a moon, a
Venus — not a standard planetary set. Only two of the five are conventional astrological glyphs.

> **The "BASIC IDENTITES" typo appears on Android too** — so it lives in the shared content layer,
> not in one platform's copy. It's been in the App Store and Play Store screenshots simultaneously.
> Whatever review process produced those assets didn't catch it on either platform.

**One asset in the Play Store set is not Co-Star's.** The *"For life on Earth 🤞"* card — a
full-colour astronaut photograph with a mock notification and a Google Play icon, credited
`@google` — is a **Google Play editorial feature**, not Co-Star design work. It's worth knowing which
assets in a store listing actually belong to the product: a Play listing mixes the developer's
screenshots with Google's own editorial cards. (The notification copy inside it *is* Co-Star's, which
is what makes it easy to mis-attribute.)

**A caveat from the reviews:** recent reviews (Sept 2026) complain about a post-acquisition change in
the quality of the generated copy — *"the main caption was weird and didn't make sense."* Worth
knowing if you're benchmarking the *content* rather than the *interface*.

---

## 9. Copy & voice

The copy is half the product. Its rules are consistent and very stealable.

**1. Short declaratives with full stops as headlines.**
*"Blame the stars."* · *"Astrology is an exit."* · *"You're not sad, just bored."*

**2. Second person, present tense, zero hedging.**
*"You will find yourself inundated with your natural desire for beauty."* Never "you might feel".

**3. Dry humour delivered deadpan, never winking.**
The privacy FAQ answers *"How does Co–Star utilize user data?"* with:
> *"if you always look at your 6th/10th house or Saturn transits, we assume that's because you're a
> workaholic and show you more of those transits – and sometimes show you less because you should
> go outside more. ;)"*

**4. Blunt refusal of the mystic cliché.**
> *"There are no bad zodiac signs, only complicated dynamics."*
> *"do not follow the stars blindly. Astrology describes the conditions. No star can compromise the
> human faculty of will."*

**5. All-caps mono for anything systemic** — eyebrows, nav, buttons, table labels, footer links.
Sentence case serif for anything human.

**6. Technical specificity as a trust signal.** "NASA's Jet Propulsion Laboratory", "Porphyry",
"the oldest system of quadrant style house division", "4,000-year-old system".

**7. A consistent asterisked disclaimer** on every zodiac page:
> *"Note that there is an offset between Sun Sign in the Tropical and Sidereal zodiac. We use the
> Tropical zodiac."*

**Microcopy worth noting:** `a city` (placeholder), `or` (between signup options), `SEE YOUR CHART`,
`GET YOUR CHART ONLINE >`, `TRY IT OUT IN APP`, `EXIT SITE`, `VIEW DETAILS`, `NEXT ARTICLE`,
`ALL SECTIONS`, `We're hiring. Join us. →`.

---

## 10. The astrological vocabulary

The domain model the whole product is built on. Useful if you're building anything in this space.

**Planets & glyphs** (the app renders these as Unicode, not images):

| Glyph | Planet | Meaning |
|---|---|---|
| ☉ | Sun | ego, identity, role in life |
| ☽ | Moon | emotions, moods, feelings |
| ☿ | Mercury | how you communicate, think, process |
| ♀ | Venus | how and what you love |
| ♂ | Mars | sex and aggression |
| ♃ | Jupiter | growth, expansion, philosophy |
| ♄ | Saturn | responsibility, limits, fears, discipline |
| ♅ | Uranus | innovation, rebellion, change |
| ♆ | Neptune | dreams, imagination, the unconscious |
| ♇ | Pluto | power, intensity, obsession, transformation |
| ↑ | Rising / Ascendant | how you present to others |

**Aspects** (angles) — the app names six:

| Aspect | Angle | Energy |
|---|---|---|
| Conjunction | 0° | transformation |
| Sextile | 60° | opportunity |
| Square | 90° | unlucky accidents |
| Trine | 120° | acceleration |
| Quincunx | 150° | change and separation |
| Opposition | 180° | conflict and challenges |

*(The FAQ also lists Semi-Square 45°, Sesqui-Quadrate 135° and Semi-Sextile 30°.)*

**Houses** — the app maps all twelve: Self-image · Personal resources · What you know · Home life ·
Pleasure & creativity · Productivity · Significant relationships · Beginnings and endings ·
Open-mindedness · How people see you · Friends & acquaintances · Unconscious.

**House system:** **Porphyry** — "the oldest system of quadrant style house division… uses the
ascendant as the 1st house cusp and midheaven as the 10th."
**Zodiac:** **Tropical** (not sidereal), stated explicitly.

**The `analysis-*` component family** renders exactly this: one `analysis-block` per planet, each
with `analysis-symbol` (glyph), `analysis-name`, `analysis-sign`, `analysis-house`,
`analysis-position`, `analysis-title` and `analysis-stats`.

---

## 11. What's worth stealing

The most transferable ideas, ranked by how rarely you see them done well.

**Visual system**
1. **A truly monochrome palette.** Pick one warm grey ramp and one near-black, and *refuse* a brand
   colour. Use 30%-opacity tints for semantic meaning. It reads as confidence.
2. **`.5px` hairline borders.** Half-pixel borders look like real print rules on retina. Cheapest
   craft signal available.
3. **Two radii: `0` and `3px`.** No pills, no 12px rounded cards. Squares read as editorial.
4. **One shadow in the whole system**, reserved for floating menus.
5. **A fixed `z-index:-1` background canvas.** Put texture/pattern on a static layer and let content
   scroll over it. Free depth, zero layout cost.
6. **The same foundry for sans and mono.** Choose a family with a mono sibling (Akkurat/Akkurat Mono)
   so the caps-labels read as one voice rather than a third typeface.
7. **Scattered collage cut-outs placed by hand.** `position:absolute; max-width:100px` with
   `transform: translate(Xrem, Yrem)` authored per `:nth-child()` index — 95 hand-tuned coordinates
   in the bundle. Brittle, but it's why the pages feel *composed* rather than laid out. See
   [§4.7(a)](#47-layout-systems).
8. **Tint as highlighter, never as text colour.** `.red` and `.blue` are 30%-opacity *backgrounds*
   that mark a passage, so the type always stays at full contrast. See [§4.1](#41-colour).
9. **Hover = full inversion.** Every button flips `#141414`↔`#fbfbfb`, with child elements
   re-coloured explicitly. No opacity, no scale, no slide — it behaves like an inverted printing
   plate. See [§5.2](#52-buttons).
10. **Errors change the underline, not the box.** `.input.error { border-bottom: 1px dashed #d0021b }`
    — the same line affordance as the resting state, just red and dashed. No red outline, no tooltip
    bubble.
11. **Underlines are deliberate.** `a { text-decoration: none }` globally, with `.link` opting back
    in. When you see an underline on this site, a person chose it.

**Typography**
12. **Tight serif leading.** Romana at 30px/34px and 40px/40px. Serif display type usually gets set
    too loose; tightening it is the single biggest upgrade.
13. **Three sizes per family, no more.** 11/13/14px sans; 12/14px mono; 18/23/30/40px serif.
14. **`letter-spacing: 1.4px` on 14px mono** for standfirsts — a wide-tracked mono line reads as
    editorial authority.
15. **`text-indent: 7em` + `text-align: justify` + a 500px measure** for a founder's letter. Nobody
    does this on the web; it's instantly literary.

**Structure**
16. **The sentence form.** `I was born in ___ on ___ at ___` — one line, dashed underlines, no
    labels, no boxes. Turns a 4-field form into a single readable sentence. See
    [§5.6](#56-forms). This is the single best idea on the site.
17. **The eyebrow → serif H2 → body → text-link CTA rhythm.** Mono caps label, serif statement,
    plain paragraph, then a `>` link instead of a button. Repeats down the entire page.
18. **Put the real product inside the hero.** The homepage phone mockups contain an actual app
    screenshot, so the hero markets *and* demos at once.
19. **Ship two art-directed compositions per feature** (desktop + mobile) instead of one responsive
    image. Far more control over composition.
20. **Dark bands that butt-join** via `margin-top: -11px` to hide the seam.
21. **A sticky numbered TOC sidebar** for long-form pages, with content fully expanded — no
    accordion. Better for SEO and for scanning.
22. **Numbered section indexes** (`01 WHAT IS ASTROLOGY`, `02 NATAL CHART`, …) — turns a content
    library into something that feels navigable.
23. **Typographic list markers instead of icons.** Sub-nav items prefixed with a literal `-`, footer
    links separated by `—`, dropdown items by `•`. Zero icon assets, entirely on-brand.
24. **A 40px transparent fixed header.** Almost no vertical budget spent on chrome; the page gets
    the space instead.

**Motion**
25. **The `wiggle` keyframe.** ±1px / ±1° jitter at 1.5s, applied to **exactly one element** (the `↓`
    scroll arrow). Hand-drawn nervousness on a rigid grid, and it costs 11 lines of CSS.
26. **A slow marquee at 3s / 7s / 11s.** An 11-second marquee reads as ambient atmosphere; a
    3-second one reads as a ticker. Same component, three moods.
27. **`transition: all .3s ease-in-out` and nothing else.** One transition token for the whole site.
28. **Animated GIFs for self-contained looping diagrams.** The house-system pages use 900×900 GIFs
    (89–186 frames) to *show* the difference between Porphyry, Whole Sign and Placidus rather than
    define it in prose. Zero JS, zero layout, works everywhere, and the designer art-directs every
    frame. **Before you reach for a canvas or a JS animation library, ask whether a GIF would do.**
29. **Make the ticker a joke.** A scrolling band whose content is a hazard-striped
    `⚠ UNDER CONSTRUCTION ⚠` sign is a 1990s-web gag that fits the retro-print posture perfectly.
    Delight is cheap when you stop taking the chrome seriously.

**Product**
28. **Make the push notification a designed surface**, not an afterthought.
29. **Explain jargon inline in plain language** — *"Saturn does this to you approximately once every
    14 years"* next to `SQUARE (90°)`.
30. **The Big Three as the identity unit** (`Sun · Moon · Rising`). Three values is enough to feel
    personalised; twelve would be noise.
31. **Do/Don't chip grids** — `repeat(auto-fit, minmax(100px, 1fr))`. Turns abstract advice into
    scannable, screenshot-able content. Highly shareable.
32. **The "sentence from rows" explainer.** Stack rows of *icon + phrase + mono-caps referent*, and
    let them read top-to-bottom as one sentence: *"Rules & restrictions / are challenging / your
    emotional self."* Teaches a technical concept without jargon. See [§8.1](#81-ios--costar-personalized-astrology).
33. **Keep the type system, invert the geometry.** The app uses the identical serif + mono pairing
    and the identical perspective-grid background, but swaps the website's `0–3px` card radii for
    **~24px** and drops the hairline for a white fill. A 0px-radius card reads as print on desktop
    and as *broken* on a phone — so the radius is the one token that *should* change. Don't port a
    geometry system across devices; port the type and the grid, and re-decide the radius.
34. **Use real archival imagery, not genre clichés.** An astrology app whose visual register is
    **Laika in the Sputnik 2 capsule** and B&W collage — rather than nebulas and starfields — is
    claiming "NASA data" with its pictures, not just its copy.

---

## 12. Asset & screenshot index

### Screenshots — `screenshots/` (60 files)

> **This copy is curated.** The full capture set (217 files) lives in the authoring archive at
> `F:/Designs/CoStar`. Here, per-section viewport captures, blank files and template-duplicate
> mobile shots have been removed to keep the reference lean — the numbers in the rest of this
> document describe the full archive.

| Pattern | Count | What |
|---|---|---|
| `desktop__<slug>.png` | 35 | Full-page desktop, 1440×900 @2× — **every routed page**, including the 4 that aren't in the sitemap. The canonical design reference. |
| `mobile__<slug>.png` | 13 | Full-page mobile, 390×844 @3× — the design-significant pages (landing, zodiac index + aries, about, team, faq, why-haskell, advanced readings). |
| `comp__*.png` | 12 | Component crops: nav default/dropdowns/hover, mobile nav + menu, the sentence form, the exported canvas, the chart wheel |

**Component captures** (`comp__`): `nav__default`, `nav__dropdown-astro`, `nav__dropdown-shop`,
`nav__hover-1…4`, `mobile__nav-closed`, `mobile__menu-open`, `form__empty`, `code-block`,
`gridcanvas-1`, `chart-wheel`.

**Section-level detail** now lives in `gallery/` contact sheets rather than per-section captures —
see the table below.

### Contact sheets — `gallery/`
Composite sheets, the fastest way to review the visual system:

| File | Shows |
|---|---|
| `nav_montage.png` | Desktop nav dropdowns + mobile nav closed/open (the full menu) |
| `home_montage.png` | All 6 homepage sections in one image |
| `form_montage.png` | The sentence form, empty + focused states |
| `faq_montage.png` | The sticky-TOC long-form template |
| `aries_montage.png` | The zodiac spec-sheet template |
| `product_montage.png` | Advanced Readings / Ask-the-Stars / You-in-Love / Team |
| `why-haskell_montage.png` | The essay template + dark code blocks + the chart wheel |
| **`icon-set.png`** | **The 36 inline icons — 11 planet glyphs ×2 colours, plus the 14 collage cut-outs** |
| **`animated-gifs.png`** | **All 11 animated GIFs, one frame each — the site's real motion system** |
| **`site-svgs.png`** | **The 9 SVGs served from the site root** — arrow, Instagram, music note, chevrons, card frames |
| `app-ios_montage.png`, `app-android_montage.png` | The app screenshots side by side |
| `app-ios_daily-and-chart.png`, `app-ios_compatibility-and-transits.png`, `app-ios_lockscreen.png` | **iOS screens read at native resolution** (2-up, 580px each) — the only way to actually read the app UI |

### Site assets — `assets/site/` (208 files, 44 MB)

**The complete emitted asset set.** Not just what appeared in the DOM — I extracted every webpack
asset binding (`n.p + "<hash>.<ext>"`) from the bundle, which is the definitive list of what the build
emits, then synced against it.

| Type | Count | What |
|---|---|---|
| `.png` | **188** | Collage cut-outs, chart renders, phone mockups, product-card art, team headshots, the 11 GIFs' poster frames |
| `.gif` | **11** | **6.4 MB of animated content — see [§4.5(b)](#45-motion)** |
| `.svg` | **9** | UI chrome only — see below |

**The 9 SVGs are not illustrations.** A useful correction: an earlier pass of this document described
the SVG set as "constellation line drawings, zodiac marks, borders". It's none of those. What's
actually served:

| viewBox | What it is |
|---|---|
| `0 0 7 84` | **The `↑` hero arrow** — a 7×84px line with an arrowhead. This is the element the `wiggle` animation targets. |
| `0 0 17 17` | **The Instagram icon** (Sketch `<title>` reads *"insta"*) |
| `0 0 20 20` | **A music note** — the Mixtapes icon |
| `0 0 10 11` ×2 | A `>` chevron and a crescent, both `fill="white"` — so they're invisible on light sections and only appear on dark ones |
| `0 0 337 229`, `0 0 422 265`, `0 0 422 214` | **Pale rounded-rect frames** (`#F2F2F2` fill, `#C7C7C7` stroke) — the product-card border art |
| `0 0 17 18` | A raster PNG wrapped in an `<svg>` (29 KB of embedded base64) |

So the site's *illustration* is all raster; the SVGs are chrome. Contact sheet:
**`gallery/site-svgs.png`**.

> **Process note.** 12 of the 21 `.svg` files I'd originally saved were **HTML error pages** — the
> 1,131-byte SPA shell, written to disk with a `.svg` extension. My first download pass had no
> content-type guard; later passes did (`!/<html|<!doctype/i.test(firstBytes)`), which is why they
> were caught on the second sweep. **Always validate downloaded bytes, not just HTTP status** — a SPA
> will return `200 text/html` for every path that doesn't exist.

### Inline assets — `assets/inline/` (36 files, 1.8 MB)

Two distinct sets, both embedded as base64 data-URIs in the bundle:

**1. The planet glyph set — 11 icons × 2 colour variants = 22 SVGs.**
Hand-drawn in Sketch (the `<title>` tags read *"Page 1 Copy 7"* etc.), stroke-based, 12–21px. Each
icon ships in a **dark** version (`#020303` / `#161616`) and a **white** version (`#FFFFFF`) so it
works on both `#f7f7f7` and `#141414` sections — no CSS filters, no `currentColor`, just two files.

```
inline_001/002  ☉ Sun            inline_013/014  ♃ Jupiter
inline_003/004  ↑ Ascendant      inline_015/016  ♄ Saturn
inline_005/006  ☽ Moon           inline_017/018  ♅ Uranus
inline_007/008  ☿ Mercury        inline_019/020  ♆ Neptune
inline_009/010  ♀ Venus          inline_021/022  ♇ Pluto
inline_011/012  ♂ Mars
```

Note this means the site carries the planet glyphs **twice**: as Unicode characters in text
(`☉ ☽ ☿ ♀ ♂ ♃ ♄ ♅ ♆ ♇`) *and* as custom SVG icons for the checklist/list UI. A pragmatic
duplication — Unicode renders inline in prose, the SVGs give precise control at 12px.

**2. The collage cut-out set — 14 PNGs.** Flower, walnut, acorns, a textured fruit, a flying bird, an
**owl**, a pyramid, a geode, a moth, a **beetle**, a dancing figure, a classical **statue**, and two
feathers. These are the small B&W cut-outs placed by `.cutoutImage` ([§4.7(a)](#47-layout-systems)).

Contact sheets: **`gallery/icon-set.png`** and **`gallery/animated-gifs.png`**.

### Exported design assets — `assets/`

| File | What |
|---|---|
| **`gridcanvas-perspective-grid.png`** | **The `.gridCanvas` bitmap, exported from the live `<canvas>`.** A perspective grid with two vanishing points, 36px vertical rule interval, `#e7e7e7` @45% and `#e8e8e8` @82%. A genuine reusable asset. |
| `chart-wheel-sample.png` | The natal chart wheel, cropped from `/natal-chart/19` — SVG, 36 paths / 29 lines / 12 texts. |
| `app-ios/app-icon-512.png` | The app icon at 512px |

### Fonts — `assets/fonts/` (14 files)
`AkkuratPro-Regular` (Lineto, Laurenz Brunner, 2004, v1.002), `Akkurat-Mono`, `AkkuratMonoLL-Bold`,
`Romana-Book` (FontXChange), `slick` (carousel icon font).

### App assets
- `assets/app-ios/` — 5 App Store screenshots at 1242×2208, `app-icon-512.png`, `ios_montage.png`
- `assets/app-android/` — 22 Play Store assets, `android_montage.png`, `playstore_page.png`

### Raw data — `raw/`

**The CSS — the most useful part of this folder:**

| File | Contents |
|---|---|
| **`global_css_full.txt`** | **22 KB — the global stylesheet with REAL, unhashed class names.** `.button`, `.cutoutImage`, `.linkList`, `.appDownloadButtons`, `.black/.white/.red/.blue`. Start here. |
| **`global_selectors.txt`** | 153 distinct global selectors, as a plain list |
| `all_css.txt` | All 18 style-loader stylesheets, raw (106 KB) |
| `css_unique.txt` | Same, with hashed names normalized to `c1..cN` (84 KB) |
| `css_inventory.txt` | Per-class declaration inventory, sorted by richness (58 KB) |
| `media_queries.txt` | 1,015 responsive blocks (139 KB) |
| `bundle_deep.txt` | Gradients, shadows, transforms, letter-spacing, pseudo-content |

**Source & structure:**

| File | Contents |
|---|---|
| `bundle.dec.js` | **4.7 MB decompressed production bundle** — the full source |
| `pages/*.json` (31) | Per-page computed styles, typography, palette, layout, sections, headings, links, buttons, inputs, images, keyframes |
| `pages5/*.json` + `.txt` (8) | The 4 recovered routes (`why-haskell`, `privacy`, `terms`, `natal-chart-sample`) |
| `aggregate.md` / `aggregate.json` | Site-wide design-system rollup |
| `measurements.md` | Container widths, gaps, paddings, grid templates, full type scale |
| `copy_strings.txt` | 2,595 extracted copy strings (213 KB) |
| `css_classes.txt` | All 159 component class names |
| `astro_data.json` | Planet glyphs, aspects, font refs |
| `fonts_identified.json` | Font file → family mapping |
| `site_assets.json` | Asset manifest with dimensions and source page |
| `sitemap.xml`, `all_urls.txt` | Route inventory (31 sitemap + 7 discovered) |
| `itunes_lookup.json`, `playstore_meta.json` | App store metadata |
| `header_inspect.json` | Nav DOM probe |

---

## 13. Method & provenance

**How this was produced.** Playwright (Chrome channel, headless) drove the live site at
1440×900 @2× and 390×844 @3×, scrolling each page fully to trigger lazy-load and scroll
animations before capturing. For each of the 31 routed pages a full-page screenshot was taken and a
deep `getComputedStyle` sweep was run over every element, harvesting colour, typography, radius,
shadow, transitions, `@keyframes`, media queries and layout declarations. The production bundle was
downloaded, decompressed with zlib (2.4 MB gzip → 4.7 MB), and mined for CSS, class names, fonts,
copy and inline assets. App data came from the iTunes Lookup API and a rendered Play Store listing.
The scrapers are preserved in `_tools/` and can be re-run.

**On the CSS specifically.** The site ships its styles two ways, and both were extracted:

1. **CSS-modules** — 18 style-loader stylesheets with hashed class names
   (`._9kOnAN80c3F1coDQo1omSQ\=\=`). 352 hashes were normalized to 57 real classes
   (`raw/css_unique.txt`, `raw/css_inventory.txt`).
2. **A global stylesheet** using real, semantic names (`.button`, `.cutoutImage`, `.linkList`,
   `.appDownloadButtons`, `.black/.white/.red/.blue`). This is the more useful half and lives in
   **`raw/global_css_full.txt`** with the selector list in `raw/global_selectors.txt`.

Total: 106 KB of stylesheet text recovered, plus 1,015 media-query blocks. An earlier pass had
extracted only 8 KB — if you re-run this on another site, expect to need more than one extraction
strategy, because the bundle's CSS is not in one place.

**Known gaps — stated plainly:**

1. **The site rate-limits automated traffic.** After roughly 200 automated requests it began
   returning the 1,131-byte HTML shell in place of `bundle.js` (0-byte or `text/html` responses),
   which broke client-side rendering entirely. This hit once, mid-capture. It recovered after a
   pause and **two paced recovery passes filled every gap**: the nav dropdowns, the mobile menu, the
   sentence-form focus states, the section captures for all remaining routes, and the four routes
   that had never rendered at all (`/why-haskell`, `/privacy`, `/terms`, `/natal-chart/19`).
   The 30 files that rendered blank were quarantined and are excluded from this copy.
   **Re-run `_tools/recover.js` or `_tools/gapfill2.js` if anything is still missing.**
2. **No live iOS/Android *app* captures.** The app study is based on the official App Store and
   Play Store screenshots plus listing copy and published reviews. Installing and driving the
   binaries was out of scope. The store screenshots do expose the real interface (tab bars, chip
   grids, transit cards, lock-screen notification), so the UI analysis holds — but interaction
   detail (gestures, transition timings, haptics) is not covered.
3. **No scroll-animation or hover-transition recordings.** The two keyframes are documented from
   source and reproduced in `design-system.html`, and the hover behaviour is documented from the
   real CSS (`:hover`/`:active` rules), but neither could be captured *as motion* — only as static
   states and source. Scroll-triggered behaviour on long pages is inferred from the presence of
   `transition: all .3s` on many elements.
4. **The app's typography is inferred, not measured.** The website self-hosts Romana + Akkurat; the
   app's headlines are visually a Romana-family serif and its labels are mono, so the same system is
   almost certainly in use — but the iOS binary was not inspected, so treat that as strong
   inference rather than measurement.
5. **Colour values are computed `rgb()` from a live browser**, so they are exact. Typography
   frequencies are counts of *elements* across the 31 crawled pages — a signal of importance, not a
   strict usage count. `Times New Roman 16px` appears 1,675 times and is the browser default for
   `<title>`/`<style>`, not a design token.
6. **The CSS-module class names are meaningless.** `c1..cN` in `raw/css_unique.txt` are my
   normalizations; the real hashes carry no semantic information. For component *intent*, always
   prefer `raw/global_css_full.txt`, where the names are the site's own.

**To re-run the capture** (once the site has stopped throttling):

```bash
cd F:/Designs/CoStar/_tools
node crawl.js        # full-page desktop + mobile + per-page style JSON
node capture2.js     # section-level shots, nav/menu, mobile key pages
node capture3.js     # extra routes, component crops, hover states, animations
node aggregate.js    # roll the page JSONs into a design-system summary
```

---

*Compiled 21 September 2026. All measurements are live-site derived. Co–Star is a trademark of
Co–Star Astrology Society; this document is a design study for reference purposes.*
