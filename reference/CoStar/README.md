# Co–Star design study — folder index

A complete teardown of **costarastrology.com** and the Co–Star iOS / Android apps, produced as a
design-inspiration reference. Start with **[DESIGN.md](DESIGN.md)**.

Captured 21 September 2026.

---

## What's here

| Path | What it is |
|---|---|
| **[DESIGN.md](DESIGN.md)** | **The main deliverable.** Full design reference: tokens, layout systems, component library, page templates, responsive rules, app study, copy analysis, "what's worth stealing". ~13,000 words. |
| **[CONTENT-MODEL.md](CONTENT-MODEL.md)** | **The product's domain content**, clean UTF-8: all 12 zodiac spec sheets as an attribute matrix, planet/house/aspect meanings, the chart-analysis grammar, and canonical brand-voice lines. |
| **[design-system.html](design-system.html)** | Visual cheat sheet — live palette, type scale, components, layout systems and the two signature animations, rendered with the site's own fonts. |
| `screenshots/` | **217 PNGs** — 35 desktop + 33 mobile full pages, 137 per-section captures, 12 component crops, plus the exported `.gridCanvas` bitmap. |
| `gallery/` | 16 contact sheets — best place to look first. Includes `icon-set.png`, `animated-gifs.png`, and `site-svgs.png`. |
| **`raw/global_css_full.txt`** | **The global stylesheet with real, unhashed class names** — `.button`, `.cutoutImage`, `.linkList`, `.appDownloadButtons`. The most directly reusable file here. |
| `assets/site/` | **208 files, 44 MB — the complete emitted asset set.** 188 PNG, **11 animated GIF**, 9 SVG (UI chrome, not illustrations). |
| `assets/inline/` | 36 embedded assets: **11 planet glyphs × 2 colour variants** (hand-drawn Sketch SVGs) + 14 collage cut-outs. |
| `assets/fonts/` | 14 font files — Akkurat Pro / Akkurat Mono (Lineto) and Romana Book, plus the slick carousel icon font. |
| `assets/app-ios/` | 5 App Store screenshots (1242×2208), app icon, montage. |
| `assets/app-android/` | 22 Play Store assets, montage, store page capture. |
| `raw/` | All extracted data — see below. |
| `_tools/` | The Playwright scrapers. Re-runnable. |

---

## About this copy

This is a **curated** copy of the study, placed here as a design reference for JyotishSakha.

| | |
|---|---|
| **Full archive** | `F:/Designs/CoStar` — every capture, 217 screenshots, 894 files, 327 MB |
| **This copy** | 60 screenshots, 524 files, 187 MB |

Removed to keep it lean, with nothing design-relevant lost:

- **Per-section viewport captures** (137 files, 70 MB) — every page still has a full-page capture, and
  `gallery/` carries section-level contact sheets for the key templates.
- **Template-duplicate mobile shots** (18 files) — the 11 other zodiac signs and the 6
  `how-does-astrology-work` pages share one template; `aries` and the index are kept as the reference.
- **Mobile shots of text-only pages** (`terms`, `privacy`, `mental-health`) — 21 MB of legal prose with
  no design content; the copy itself is in `CONTENT-MODEL.md`.
- **`_tools/node_modules`** (19 MB) — reinstallable.
- **`raw/bundle.js`** (2.3 MB) — the gzip of `raw/bundle.dec.js`, which is kept.

Everything else is intact: all four docs, the full CSS set, the fonts, the planet glyphs, every
route's full-page design, the app screenshots and all 16 contact sheets.

---

## The 60-second summary

**Co–Star's design thesis is anti-tech.** It looks like a 1970s print astrology pamphlet rendered in
a browser — and that refusal is the entire differentiator.

- **Monochrome.** One warm grey ramp `#f7f7f7 → #141414`. No brand colour, no gradients (only fade
  masks). Two 30%-opacity tints carry positive/negative meaning.
- **Three typefaces, each with one job.** *Romana* (Didone serif) for editorial voice, *Akkurat Pro*
  (Swiss grotesque) for body, *Akkurat Mono* for every all-caps label. Same foundry for sans + mono.
- **`.5px` hairline borders** instead of boxes. `border: .5px solid #c7c7c7`.
- **Two radii: `0px` and `3px`.** No pills, no rounded cards.
- **Exactly one shadow** in the whole system (`0 6px 12px rgba(0,0,0,.18)`, for dropdowns).
- **Two animations total:** a `wiggle` (±1px, ±1°) jitter, and a `marquee` at 3s / 7s / 11s.
- **One transition:** `all .3s ease-in-out`.
- **A fixed `z-index:-1` `<canvas>`** behind everything draws a **perspective grid** — horizontal
  rules converging toward two vanishing points, vertical rules at exactly **36px intervals**. It
  reads as *space*, not paper. Exported bitmap: `assets/gridcanvas-perspective-grid.png`.
- **Scattered B&W collage cut-outs placed by hand.** `position:absolute; max-width:100px` positioned
  by `transform: translate(Xrem, Yrem)` authored per `:nth-child()` — 95 hand-tuned coordinates.
- **Hover = full inversion.** Every button flips `#141414`↔`#fbfbfb`. No opacity, no scale, no slide.
- **The best idea:** the natal-chart form is a **sentence** — *"I was born in ___ on ___ at ___"* —
  with dashed underlines instead of labelled boxes.

**Motion is bigger than it looks.** Two CSS keyframes (`wiggle` — applied to *exactly one element*,
the `↓` scroll arrow — and `marquee` at 3s/7s/11s). But a full asset sweep found **11 animated GIFs,
6.4 MB, up to 186 frames each**: the house-system pages use 900×900 animations to *show* the
difference between Porphyry / Whole Sign / Placidus rather than define it in prose. The ticker's
content is a hazard-striped `⚠ UNDER CONSTRUCTION ⚠` sign. **Don't assume a site's motion is CSS.**

**The app keeps the type and inverts the geometry.** Same serif + mono pairing, same perspective-grid
background — but the website's `0–3px` card radii become **~24px** in the app. A 0px-radius card reads
as print on desktop and as *broken* on a phone. Five-tab nav: `HOME · FRIENDS · VOID · SHOP · YOU`,
with VOID centre as the Ask-the-Stars portal.

Key numbers: container `1440px` / `1600px`; prose measure `600px`–`900px`; card `335px`;
section padding `90px 100px 100px`; grid gutter `100px`; primary breakpoints **656px** and **980px**;
z-index scale `-1 … 11`; body text **AkkuratPro 14px/20px `#575657`**; header **40px, fixed,
transparent**; footer **900px wide, `margin-top:-150px`**.

**One genuine bug found:** `.footer { padding: 20px,20px,40px !important }` — comma-separated
padding is invalid CSS, so that rule has never applied. (Also: the codebase uses *both*
`.hide-on-mobile` and `.hideOnMobile`.)

---

## Raw data reference

| File | Contents |
|---|---|
| `bundle.dec.js` | 4.7 MB decompressed production bundle (the full site source) |
| `pages/*.json` (31) | Per-page computed styles, typography, palette, layout, sections, headings, links, buttons, inputs, images, keyframes |
| `aggregate.md` / `.json` | Site-wide design-system rollup |
| `measurements.md` | Container widths, gaps, paddings, grid templates, full type scale |
| `global_css.txt` | Real CSS rule blocks from the bundle |
| `media_queries.txt` | 1,015 responsive blocks (139 KB) |
| `bundle_deep.txt` | Gradients, shadows, transforms, letter-spacing, pseudo-content |
| `copy_strings.txt` | 2,595 extracted copy strings |
| `css_classes.txt` | All 159 component class names |
| `astro_data.json` | Planet glyphs, aspects, font refs |
| `fonts_identified.json` | Font file → family mapping |
| `site_assets.json` | Asset manifest with dimensions and source page |
| `sitemap.xml`, `all_urls.txt` | Route inventory (31 routes + 7 discovered) |
| `itunes_lookup.json`, `playstore_meta.json` | App store metadata |
| `pages4/` | Gap-fill pass: nav JSON, menu modal, animations, page copy |

---

## Re-running the capture

```bash
cd _tools
node crawl.js       # full-page desktop + mobile screenshots + per-page style JSON
node capture2.js    # section-level shots, nav/menu, mobile key pages
node capture3.js    # extra routes, component crops, hover states
node gapfill2.js    # nav dropdowns, mobile menu, sentence-form focus, remaining sections
node aggregate.js   # roll page JSONs into the design-system summary
node measure.js     # container/gap/padding/type-scale measurements
node mine_bundle.js # inline assets, copy strings, astro data
node extract_css.js # global CSS + media queries
node classes.js     # component class inventory
node id_fonts2.js   # font identification
```

Requires Playwright and a local Chrome. **`_tools/node_modules` was removed from this copy to save
space** — run `npm install playwright` inside `_tools/` before re-running any script.

---

## Caveats

The site **rate-limits automated traffic** — after ~200 requests it serves the HTML shell in place
of `bundle.js`, breaking client-side rendering. This was hit once mid-capture; a paced gap-fill pass
recovered everything that mattered (nav dropdowns, mobile menu, sentence-form focus states, and the
section captures for the remaining routes).

Not covered: live iOS/Android **app** interaction (the app study uses official store screenshots and
listing copy), and **scroll-triggered motion** (the two keyframes are documented from source and
reproduced in `design-system.html`, but scroll-triggered fades/parallax could not be recorded).
Full list in [DESIGN.md §13](DESIGN.md#13-method--provenance).

Co–Star is a trademark of Co–Star Astrology Society (acquired by Midjourney, July 2026). This is a
design study for reference and inspiration only.
