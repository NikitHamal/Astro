# Neo-Vedic Design System

## Complete Implementation Guide for Android & Web

**Version:** 1.0  
**Design Language:** Ethereal Vedic Grid / Neo-Vedic Minimalist  
**Platforms:** Android (Jetpack Compose), Web (CSS/HTML)  
**Last Updated:** 2024

---

## Table of Contents

1. [Design Philosophy](#design-philosophy)
2. [Color System](#color-system)
3. [Typography](#typography)
4. [Spacing & Layout](#spacing--layout)
5. [Shapes & Borders](#shapes--borders)
6. [Elevation & Depth](#elevation--depth)
7. [Components](#components)
8. [Motion & Animation](#motion--animation)
9. [Accessibility](#accessibility)
10. [Localization](#localization)
11. [Implementation Guide](#implementation-guide)

---

## Design Philosophy

### Core Principles

The Neo-Vedic Design System embodies a **"Ethereal Vedic Grid"** aesthetic that merges ancient Vedic wisdom with modern minimalism:

1. **Sacred Geometry** - Sharp 2dp corners, L-shaped corner markers, grid-based layouts
2. **Parchment & Ink** - Warm vellum backgrounds with cosmic indigo text (ink-on-paper feel)
3. **Gold Accents** - Vedic gold for sacred/highlight moments
4. **Flat Surfaces** - Zero elevation, hairline borders for depth
5. **Data-Forward** - Typography-driven, glyph-heavy cards for dense information
6. **Bilingual Ready** - Designed for English and Nepali (Devanagari) from the ground up

### Visual Identity Keywords

- Ethereal
- Minimalist
- Sacred
- Data-dense
- Flat
- Sharp
- Warm
- Cosmic

---

## Color System

### Primary Palette

#### Light Theme - "Vellum Parchment"

| Token | Value | Usage |
|-------|-------|-------|
| `CosmicIndigo` | `#1A233A` | Primary text, primary actions |
| `CosmicIndigoLight` | `#2D3654` | Secondary text |
| `CosmicIndigoDark` | `#0F1520` | Dark backgrounds |
| `Vellum` | `#F2EFE9` | Screen background |
| `PressedPaper` | `#EBE7DE` | Card backgrounds |
| `PaperHover` | `#E0DCCF` | Hover states |
| `PaperDark` | `#D8D3C8` | Elevated surfaces |

#### Dark Theme - "Deep Cosmic Night"

| Token | Value | Usage |
|-------|-------|-------|
| `DarkVellum` | `#1A1E2E` | Screen background |
| `DarkPaper` | `#232840` | Card backgrounds |
| `DarkPaperHover` | `#2D3352` | Hover states |
| `DarkBorderSubtle` | `#3A3F55` | Subtle borders |
| `DarkBorderStrong` | `#4A5070` | Strong borders |
| `DarkSlateMuted` | `#7A7E8A` | Muted text |

### Accent Colors

| Token | Light Value | Dark Value | Usage |
|-------|-------------|------------|-------|
| `VedicGold` | `#C5A059` | `#D4B574` | Sacred highlights, Jupiter |
| `VedicGoldLight` | `#D4B574` | `#E5C88C` | Gold accents |
| `VedicGoldDark` | `#A88840` | `#9A6A14` | Dark gold |
| `MarsRed` | `#B85C5C` | `#CF7A7A` | Malefic indicators, errors |
| `MarsRedLight` | `#CF7A7A` | `#DFB1B1` | Light red |
| `MarsRedDark` | `#943E3E` | `#943E3E` | Dark red |

### Semantic Colors

#### Status Colors

| Status | Light | Dark | Usage |
|--------|-------|------|-------|
| Success | `#2E7D32` | `#86D997` | Positive states |
| Warning | `#9A6A14` | `#D4B574` | Caution states |
| Error | `#B85C5C` | `#CF7A7A` | Error states |
| Info | `#3670B0` | `#7EAAE0` | Information |

#### Border Colors

| Token | Light | Dark | Usage |
|-------|-------|------|-------|
| `BorderSubtle` | `#C8C4BA` | `#3A3F55` | Subtle dividers |
| `BorderStrong` | `#A9A598` | `#4A5070` | Card borders |

### Planet Colors (Traditional Vedic)

| Planet | Color | Hex |
|--------|-------|-----|
| Sun | Warm Amber | `#D2691E` |
| Moon | Silver Grey | `#8C8F96` |
| Mars | Mars Red | `#B85C5C` |
| Mercury | Forest Green | `#4A8B5E` |
| Jupiter | Vedic Gold | `#C5A059` |
| Venus | Royal Purple | `#9370DB` |
| Saturn | Royal Blue | `#4169E1` |
| Rahu | Smoky Indigo | `#5C5C8A` |
| Ketu | Earthy Brown | `#8B6B5C` |

### Feature Accent Colors

| Feature | Background | Foreground |
|---------|------------|------------|
| Orange | `#F2E3C9` | `#8D672A` |
| Purple | `#E4E0D8` | `#525C78` |
| Green | `#E3EBE1` | `#3F6444` |
| Blue | `#E1E4E8` | `#2D3654` |
| Red | `#F0DCDC` | `#943E3E` |
| Amber | `#F0E1C3` | `#87622A` |
| Teal | `#DFE7E4` | `#355F5C` |
| Indigo | `#E0E2E8` | `#3B4563` |
| Cyan | `#DFE5E6` | `#3A5D65` |
| Pink | `#EBDCDF` | `#7D4D59` |

### CSS Custom Properties (Web)

```css
:root {
    /* Core Palette */
    --primary: #1A233A;
    --primary-dark: #0F1520;
    --primary-rgb: 26, 35, 58;
    --on-primary: #F2EFE9;
    
    --secondary: #C5A059;
    --on-secondary: #1A233A;
    
    --tertiary: #B85C5C;
    --on-tertiary: #FFFFFF;
    
    --background: #F2EFE9;
    --on-background: #1A233A;
    --surface: #EBE7DE;
    --on-surface: #1A233A;
    --surface-variant: #E0DCCF;
    --on-surface-variant: #5A6070;
    
    --outline: #A9A598;
    --outline-variant: #C8C4BA;
    
    /* Geometry */
    --radius-xs: 2px;
    --radius-sm: 2px;
    --radius-md: 2px;
    --radius-lg: 2px;
    --radius-xl: 2px;
    --radius-full: 9999px;
    
    /* Spacing */
    --space-xs: 4px;
    --space-sm: 8px;
    --space-md: 10px;
    --space-lg: 16px;
    --space-xl: 24px;
}

.dark-theme {
    --primary: #D6DEEE;
    --background: #121825;
    --surface: #1A2234;
    --surface-variant: #242E46;
    /* ... dark theme overrides */
}
```

### Kotlin/Compose Color Objects (Android)

```kotlin
// Color.kt
val CosmicIndigo = Color(0xFF1A233A)
val Vellum = Color(0xFFF2EFE9)
val VedicGold = Color(0xFFC5A059)
val MarsRed = Color(0xFFB85C5C)
val BorderSubtle = Color(0xFFC8C4BA)
val BorderStrong = Color(0xFFA9A598)

// AppTheme.kt
data class AppThemeColors(
    val ScreenBackground: Color,
    val CardBackground: Color,
    val AccentPrimary: Color,
    val AccentGold: Color,
    val TextPrimary: Color,
    val TextMuted: Color,
    val BorderColor: Color,
    // ... more properties
)

val LightAppThemeColors = AppThemeColors(/* ... */)
val DarkAppThemeColors = AppThemeColors(/* ... */)
```

---

## Typography

### Font Families

| Purpose | Font Family | Usage |
|---------|-------------|-------|
| Display/Headings | `Cinzel Decorative` | Screen titles, logotype, dramatic headers |
| Serif Accent | `Cormorant Garamond` | Decorative headings, quote moments |
| Tech/Data | `Space Grotesk` | Degrees, nakshatras, technical labels, navigation |
| Primary UI | `Poppins` | Body text, cards, readable content |
| Devanagari Fallback | `Noto Sans Devanagari` | Nepali language support |

### Font Weights

| Weight | Value | Usage |
|--------|-------|-------|
| Light | 300 | Secondary text, large displays |
| Regular | 400 | Body text |
| Medium | 500 | Labels, buttons |
| SemiBold | 600 | Headlines, emphasis |
| Bold | 700 | Titles, strong emphasis |
| ExtraBold | 800 | Feature titles |

### Type Scale (Android - sp)

| Style | Size | Line Height | Letter Spacing | Font |
|-------|------|-------------|----------------|------|
| Display Large | 40sp | 48sp | -0.5sp | Cinzel Decorative Bold |
| Display Medium | 32sp | 40sp | -0.25sp | Cinzel Decorative Bold |
| Display Small | 28sp | 36sp | 0sp | Cinzel Decorative Regular |
| Headline Large | 24sp | 30sp | 0sp | Poppins SemiBold |
| Headline Medium | 20sp | 27sp | 0sp | Poppins SemiBold |
| Headline Small | 18sp | 24sp | 0sp | Poppins Medium |
| Title Large | 20sp | 26sp | 0sp | Poppins Bold |
| Title Medium | 17sp | 23sp | 0sp | Poppins SemiBold |
| Title Small | 15sp | 20sp | 0sp | Poppins Medium |
| Body Large | 15sp | 23sp | 0sp | Poppins Regular |
| Body Medium | 14sp | 21sp | 0sp | Poppins Regular |
| Body Small | 13sp | 18sp | 0sp | Poppins Regular |
| Label Large | 13sp | 18sp | 0.1sp | Poppins Medium |
| Label Medium | 11sp | 15sp | 0.1sp | Poppins Medium |
| Label Small | 10sp | 14sp | 0.1sp | Poppins Medium |

### Type Scale (Web - rem/px)

```css
:root {
    --font-family: 'Poppins', 'Noto Sans Devanagari', sans-serif;
    --font-display: 'Cinzel Decorative', 'Cormorant Garamond', 'Noto Sans Devanagari', serif;
    --font-accent: 'Cormorant Garamond', 'Noto Sans Devanagari', serif;
    --font-data: 'Space Grotesk', 'Noto Sans Devanagari', sans-serif;
    --font-ui: 'Poppins', 'Noto Sans Devanagari', sans-serif;
}

h1, h2, h3, .brand-title, .greeting-text {
    font-family: var(--font-display);
    letter-spacing: 0.02em;
}

.tab-btn, .chip-btn, .segment-btn, .home-section-title {
    font-family: var(--font-data);
    text-transform: uppercase;
    letter-spacing: 0.08em;
}
```

### Nepali Localization Typography

```css
html[lang="ne"] {
    --font-family: 'Noto Sans Devanagari', 'Poppins', sans-serif;
    --font-display: 'Noto Sans Devanagari', 'Cormorant Garamond', serif;
    font-size: 17px; /* Larger base size for Devanagari readability */
}

html[lang="ne"] h1,
html[lang="ne"] h2,
html[lang="ne"] strong {
    font-weight: 600;
}

html[lang="ne"] .brand-title {
    font-size: 1.78rem;
    letter-spacing: 0.01em;
    text-transform: none;
}
```

### Semantic Type Aliases (Android)

```kotlin
object NeoVedicTypeScale {
    val PageTitle: TextStyle = Typography.displaySmall
    val PageSubtitle: TextStyle = Typography.labelLarge
    val SectionTitle: TextStyle = Typography.titleMedium
    val CardTitle: TextStyle = Typography.titleSmall
    val Body: TextStyle = Typography.bodyMedium
    val BodyCompact: TextStyle = Typography.bodySmall
    val DataValue: TextStyle = Typography.titleSmall.copy(fontFamily = SpaceGroteskFamily)
    val DataLabel: TextStyle = Typography.labelMedium.copy(fontFamily = SpaceGroteskFamily)
    val ChipLabel: TextStyle = Typography.labelMedium
    val TimelineTime: TextStyle = Typography.titleSmall.copy(fontFamily = SpaceGroteskFamily)
}
```

---

## Spacing & Layout

### Spacing Scale

| Token | Android (dp) | Web (px) | Usage |
|-------|--------------|----------|-------|
| `SpaceXXS` / `--space-xs` | 4dp | 4px | Micro spacing, icon gaps |
| `SpaceXS` / `--space-sm` | 8dp | 8px | Small gaps, padding |
| `SpaceSM` / `--space-md` | 10dp | 10px | Medium padding |
| `SpaceMD` / `--space-lg` | 14dp | 16px | Standard padding |
| `ScreenPadding` | 16dp | 16px | Screen edge padding |
| `SpaceLG` | 20dp | - | Large gaps |
| `SectionSpacing` / `--space-xl` | 24dp | 24px | Section margins |

### Layout Constants

| Token | Android | Web | Usage |
|-------|---------|-----|-------|
| `TopBarHorizontalPadding` | 16dp | - | Top bar side padding |
| `TopBarVerticalPadding` | 10dp | - | Top bar vertical padding |
| `TopBarIconSize` | 40dp | - | Top bar icon size |
| `SectionHorizontalPadding` | 16dp | - | Section side padding |
| `SectionVerticalPadding` | 10dp | - | Section vertical padding |
| `ContentInset` | 16dp | - | Content inset |
| `header-height` | - | 64px | Header height |
| `bottom-nav-height` | - | 80px | Bottom nav height |
| `nav-rail-width` | - | 80px | Nav rail width |

### Grid System (Web)

```css
.home-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: var(--space-md);
}

@media (min-width: 768px) {
    .home-grid {
        grid-template-columns: repeat(3, 1fr);
        gap: var(--space-lg);
    }
}

@media (min-width: 1024px) {
    .home-grid {
        grid-template-columns: repeat(4, 1fr);
    }
}
```

### Content Constraints

```css
#router-view {
    flex: 1;
    overflow-y: auto;
    padding: var(--space-lg);
    max-width: 1200px;
    margin: 0 auto;
}

@media (max-width: 1200px) {
    #router-view {
        padding: var(--space-md);
    }
}
```

---

## Shapes & Borders

### Corner Radius

| Token | Android (dp) | Web (px) | Usage |
|-------|--------------|----------|-------|
| `CardCornerRadius` / `--radius-md` | 2dp | 2px | Cards, surfaces |
| `ElementCornerRadius` / `--radius-sm` | 2dp | 2px | UI elements |
| `ChipCornerRadius` / `--radius-md` | 2dp | 2px | Chips, pills |
| `RadiusFull` / `--radius-full` | - | 9999px | Circular elements |

**Key Principle:** All corners use sharp 2dp radius for the signature Neo-Vedic geometric look.

### Border Widths

| Token | Android (dp) | Web (px) | Usage |
|-------|--------------|----------|-------|
| `BorderWidth` | 1dp | 1px | Standard borders |
| `ThinBorderWidth` | 0.5dp | - | Hairline borders |

### Corner Markers (Signature Element)

The L-shaped corner marker is a signature decorative element:

#### Android Implementation

```kotlin
fun Modifier.vedicCornerMarkers(
    color: Color,
    cornerLength: Dp = 12.dp,
    strokeWidth: Dp = 1.dp
) = this.drawWithContent {
    drawContent()
    val len = cornerLength.toPx()
    val sw = strokeWidth.toPx()

    // Top-left
    drawLine(color, Offset(0f, sw / 2), Offset(len, sw / 2), sw)
    drawLine(color, Offset(sw / 2, 0f), Offset(sw / 2, len), sw)

    // Top-right
    drawLine(color, Offset(size.width - len, sw / 2), Offset(size.width, sw / 2), sw)
    drawLine(color, Offset(size.width - sw / 2, 0f), Offset(size.width - sw / 2, len), sw)

    // Bottom-left
    drawLine(color, Offset(0f, size.height - sw / 2), Offset(len, size.height - sw / 2), sw)
    drawLine(color, Offset(sw / 2, size.height - len), Offset(sw / 2, size.height), sw)

    // Bottom-right
    drawLine(color, Offset(size.width - len, size.height - sw / 2), Offset(size.width, size.height - sw / 2), sw)
    drawLine(color, Offset(size.width - sw / 2, size.height - len), Offset(size.width - sw / 2, size.height), sw)
}
```

#### Web Implementation (CSS)

```css
.card::after {
    content: '';
    position: absolute;
    inset: 0;
    pointer-events: none;
    background-image:
        linear-gradient(var(--secondary), var(--secondary)),
        linear-gradient(var(--secondary), var(--secondary)),
        linear-gradient(var(--secondary), var(--secondary)),
        linear-gradient(var(--secondary), var(--secondary));
    background-repeat: no-repeat;
    background-size: 8px 1px, 1px 8px, 8px 1px, 1px 8px;
    background-position: 
        8px 8px, 
        8px 8px, 
        calc(100% - 8px) calc(100% - 8px), 
        calc(100% - 8px) calc(100% - 8px);
    opacity: 0.3;
}
```

---

## Elevation & Depth

### Elevation Strategy

**Key Principle:** Flat design with zero elevation. Depth is created through borders and color contrast, not shadows.

| Token | Android (dp) | Web | Usage |
|-------|--------------|-----|-------|
| `CardElevation` | 0dp | none | Cards |
| `SurfaceElevation` | 0dp | none | Surfaces |

### Border-Based Depth

```css
/* Hairline depth through borders */
--elevation-1: 0 1px 0 rgba(26, 35, 58, 0.08);
--elevation-2: 0 1px 0 rgba(26, 35, 58, 0.12);
--elevation-3: 0 2px 0 rgba(26, 35, 58, 0.16);

/* Card styling */
.card {
    border: 1px solid var(--outline-variant);
    box-shadow: none !important; /* No shadows */
    background-color: var(--surface);
}

.card:hover {
    border-color: var(--outline);
    transform: translateY(-1px);
}
```

### Background Grid Pattern (Web)

```css
body::before {
    content: '';
    position: fixed;
    inset: 0;
    pointer-events: none;
    background-image:
        linear-gradient(to right, rgba(var(--primary-rgb), 0.05) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(var(--primary-rgb), 0.05) 1px, transparent 1px);
    background-size: 28px 28px;
    opacity: 0.16;
    z-index: 0;
}
```

---

## Components

### Primitive Components (Android)

#### NeoVedicPageHeader

```kotlin
@Composable
fun NeoVedicPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
)
```

**Usage:**
- Full-width flat header
- Optional back/action buttons
- Title + optional subtitle
- Border and status bar padding

#### NeoVedicStatusPill

```kotlin
@Composable
fun NeoVedicStatusPill(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
)
```

**Usage:**
- Status badges
- Category indicators
- Auspicious/malefic markers

#### NeoVedicTimelineItem

```kotlin
@Composable
fun NeoVedicTimelineItem(
    timeLabel: String,
    glyphText: String,
    title: String,
    subtitle: String,
    severityColor: Color,
    isHighlighted: Boolean,
    showConnector: Boolean = true,
    modifier: Modifier = Modifier
)
```

**Usage:**
- Transit timelines
- Event sequences
- Dasha periods

#### NeoVedicCard

```kotlin
@Composable
fun NeoVedicCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.CardBackground,
    borderColor: Color = AppTheme.BorderColor,
    content: @Composable ColumnScope.() -> Unit
)
```

**Usage:**
- Standard card container
- Flat surface with border
- Consistent padding

#### NeoVedicEmptyState

```kotlin
@Composable
fun NeoVedicEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
)
```

**Usage:**
- No data states
- Error states
- Onboarding prompts

### Tab Components

#### ModernPillTabRow (Android)

```kotlin
@Composable
fun ModernPillTabRow(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
)
```

**Features:**
- Chip-based tab navigation
- Smooth animations
- Auto-scroll to selected tab
- Selected state with tinted accent background

#### Tab Buttons (Web)

```css
.tab-btn,
.chip-btn,
.segment-btn {
    border-radius: var(--radius-md);
    border: 1px solid var(--outline-variant);
    background: var(--surface);
    color: var(--on-surface-variant);
    font-family: var(--font-data);
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0.08em;
    text-transform: uppercase;
}

.tab-btn.active {
    background: var(--primary);
    color: var(--on-primary);
    border-color: var(--primary);
}
```

### Form Components

#### NeoVedicTextField (Android)

```kotlin
@Composable
fun NeoVedicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true
)
```

#### Input Fields (Web)

```css
input[type="text"],
input[type="search"],
input[type="number"],
select,
textarea {
    border-radius: var(--radius-md);
    border: 1px solid var(--outline);
    background: var(--surface);
    color: var(--on-surface);
    min-height: 40px;
    padding: 9px 12px;
    font-family: var(--font-ui);
}

input:focus,
select:focus,
textarea:focus {
    border-color: var(--primary);
    outline: 2px solid rgba(var(--primary-rgb), 0.2);
}
```

### Button Components

#### NeoVedicButton (Android)

```kotlin
@Composable
fun NeoVedicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = AppTheme.AccentPrimary,
    contentColor: Color = AppTheme.ButtonText
)
```

#### Buttons (Web)

```css
.btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 10px 24px;
    border-radius: 20px;
    font-weight: 500;
    font-size: 14px;
    gap: 8px;
    cursor: pointer;
    border: none;
}

.btn-primary {
    background-color: var(--primary);
    color: var(--on-primary);
}

.btn-outlined {
    border: 1px solid var(--outline);
    color: var(--primary);
    background: transparent;
}
```

### Card Components

#### Feature Cards (Web)

```css
.feature-card {
    background: var(--surface);
    border: 1px solid var(--outline-variant);
    border-radius: var(--radius-xl);
    padding: 20px;
    display: flex;
    flex-direction: column;
    gap: 8px;
    cursor: pointer;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.feature-card:hover {
    border-color: var(--primary);
    background: var(--background);
    transform: translateY(-2px);
}

.feat-hero-card {
    grid-column: span 2;
    padding: 24px;
    border-radius: 24px;
    display: flex;
    align-items: center;
    gap: 20px;
}

.feat-standard-card {
    padding: 20px;
    border-radius: 20px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
    text-align: center;
}
```

### Bottom Sheet (Web)

```css
.bottom-sheet-overlay {
    position: fixed;
    top: 0;
    left: 0;
    width: 100vw;
    height: 100vh;
    background: rgba(0, 0, 0, 0.4);
    z-index: 2000;
    visibility: hidden;
    opacity: 0;
    display: flex;
    align-items: flex-end;
    justify-content: center;
}

.bottom-sheet-overlay.open {
    visibility: visible;
    opacity: 1;
}

.bottom-sheet {
    width: 100%;
    max-width: 600px;
    background: var(--background);
    padding: 16px 24px 32px 24px;
    border-radius: 28px 28px 0 0;
    transform: translateY(100%);
}

.bottom-sheet-overlay.open .bottom-sheet {
    transform: translateY(0);
}

.sheet-handle {
    width: 32px;
    height: 4px;
    background: var(--outline-variant);
    border-radius: 2px;
    margin: 0 auto 16px auto;
}
```

---

## Motion & Animation

### Animation Principles

1. **Subtle & Purposeful** - Animations serve function, not decoration
2. **Quick Transitions** - 200-300ms for most interactions
3. **Smooth Easing** - Cubic-bezier curves for natural motion
4. **Transform-Based** - Use transform over layout changes for performance

### Common Animations

#### Card Hover (Web)

```css
.feature-card {
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.feature-card:hover {
    transform: translateY(-2px);
}
```

#### Tab Selection (Android)

```kotlin
val backgroundColor by animateColorAsState(
    targetValue = if (isSelected) accentColor.copy(alpha = 0.15f)
    else AppTheme.ChipBackground,
    animationSpec = tween(200),
    label = "chipBg"
)
```

#### Slide Up Animation (Web)

```css
@keyframes slideUp {
    from {
        opacity: 0;
        transform: translateY(20px);
    }
    to {
        opacity: 1;
        transform: translateY(0);
    }
}

.animate-slide-up {
    animation: slideUp 0.5s cubic-bezier(0.22, 1, 0.36, 1) forwards;
}
```

#### Bottom Sheet (Web)

```css
@keyframes slideUp {
    from {
        transform: translateX(-50%) translateY(100px);
        opacity: 0;
    }
    to {
        transform: translateX(-50%) translateY(0);
        opacity: 1;
    }
}

.pwa-update-toast {
    animation: slideUp 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}
```

### Content Transitions

#### Android - Crossfade

```kotlin
Crossfade(
    targetState = currentTab,
    animationSpec = tween(300)
) { tab ->
    // Tab content
}
```

#### Android - AnimatedContent

```kotlin
AnimatedContent(
    targetState = selectedSection,
    transitionSpec = {
        slideInHorizontally { it } + fadeIn() togetherWith
        slideOutHorizontally { -it } + fadeOut()
    }
) { section ->
    // Section content
}
```

---

## Accessibility

### Color Contrast

- **Minimum Contrast Ratio:** 4.5:1 for normal text
- **Large Text:** 3:1 for text 18px+ or 14px+ bold
- **UI Components:** 3:1 for interactive elements

### Touch Targets

| Platform | Minimum Size | Recommended |
|----------|--------------|-------------|
| Android | 48dp | 56dp |
| Web | 44px | 48px |

### Focus States

```css
input:focus,
select:focus,
textarea:focus,
button:focus {
    border-color: var(--primary);
    outline: 2px solid rgba(var(--primary-rgb), 0.2);
    outline-offset: 0;
}
```

### Screen Reader Support

- Use semantic HTML elements
- Add `aria-label` to icon-only buttons
- Provide alt text for images
- Use proper heading hierarchy

### Dynamic Type Support

#### Android

```kotlin
val baseDensity = LocalDensity.current
val typographyScale = if (language == Language.NEPALI) 1.12f else 1f
val effectiveDensity = remember(baseDensity, typographyScale) {
    Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * typographyScale
    )
}
```

#### Web

```css
html {
    font-size: 16px; /* Base size for rem calculations */
}

@media (prefers-reduced-motion: reduce) {
    * {
        animation-duration: 0.01ms !important;
        animation-iteration-count: 1 !important;
        transition-duration: 0.01ms !important;
    }
}
```

---

## Localization

### Supported Languages

1. **English** (Default)
2. **Nepali** (Devanagari script)

### Font Switching

```css
html[lang="ne"] {
    --font-family: 'Noto Sans Devanagari', 'Poppins', sans-serif;
    --font-display: 'Noto Sans Devanagari', 'Cormorant Garamond', serif;
    font-size: 17px; /* Larger for Devanagari readability */
}
```

### Typography Adjustments for Nepali

```css
html[lang="ne"] .brand-title {
    font-family: var(--font-ui);
    font-size: 1.78rem;
    letter-spacing: 0.01em;
    text-transform: none;
}

html[lang="ne"] .tab-btn,
html[lang="ne"] .chip-btn {
    font-family: var(--font-ui);
    text-transform: none;
    letter-spacing: 0.02em;
    font-size: 12px;
}
```

### Number Formatting

- Support for both Western and Devanagari numerals
- Locale-sensitive date formatters
- Localized planet/sign/nakshatra labels

---

## Implementation Guide

### Android (Jetpack Compose)

#### 1. Theme Setup

```kotlin
// MainActivity.kt
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val useDarkTheme = /* your theme logic */
        
        setContent {
            JyotishSakhaTheme(darkTheme = useDarkTheme) {
                // Your app content
            }
        }
    }
}
```

#### 2. Using Theme Colors

```kotlin
@Composable
fun MyScreen() {
    val colors = LocalAppThemeColors.current
    
    Surface(
        color = colors.ScreenBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "Hello",
            color = colors.TextPrimary
        )
    }
}
```

#### 3. Using Primitives

```kotlin
@Composable
fun MyScreen() {
    Column {
        NeoVedicPageHeader(
            title = "My Screen",
            subtitle = "Subtitle",
            onBack = { navController.popBackStack() }
        )
        
        NeoVedicCard(
            modifier = Modifier
                .padding(NeoVedicTokens.ScreenPadding)
                .vedicCornerMarkers(AppTheme.AccentGold)
        ) {
            Text("Card Content")
        }
    }
}
```

#### 4. Tab Navigation

```kotlin
@Composable
fun TabbedScreen() {
    var selectedTab by remember { mutableStateOf(0) }
    
    val tabs = listOf(
        TabItem("Overview"),
        TabItem("Details"),
        TabItem("Analysis")
    )
    
    Column {
        ModernPillTabRow(
            tabs = tabs,
            selectedIndex = selectedTab,
            onTabSelected = { selectedTab = it }
        )
        
        when (selectedTab) {
            0 -> OverviewContent()
            1 -> DetailsContent()
            2 -> AnalysisContent()
        }
    }
}
```

### Web (HTML/CSS)

#### 1. HTML Structure

```html
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="stylesheet" href="css/styles.css">
</head>
<body>
    <div id="app">
        <header class="screen-header">
            <div class="header-title">
                <h1>Page Title</h1>
                <span class="subtitle">Subtitle</span>
            </div>
            <div class="header-actions">
                <button class="icon-btn">
                    <span class="material-icons-round">settings</span>
                </button>
            </div>
        </header>
        
        <main id="router-view">
            <!-- Content -->
        </main>
    </div>
</body>
</html>
```

#### 2. Using CSS Variables

```css
.card {
    background-color: var(--surface);
    border: 1px solid var(--outline-variant);
    border-radius: var(--radius-md);
    padding: var(--space-lg);
    margin-bottom: var(--space-md);
}

.card:hover {
    border-color: var(--outline);
    transform: translateY(-1px);
}
```

#### 3. Tab Navigation

```html
<div class="tabs-scroll-container">
    <div class="tabs">
        <button class="tab-btn active">Overview</button>
        <button class="tab-btn">Details</button>
        <button class="tab-btn">Analysis</button>
    </div>
</div>
```

#### 4. Feature Grid

```html
<div class="home-grid">
    <div class="feat-hero-card feat-kundali">
        <div class="feat-icon">
            <span class="material-icons-round">dashboard</span>
        </div>
        <div>
            <h3 class="feat-title">Kundali</h3>
            <p class="feat-desc">Birth chart analysis</p>
        </div>
    </div>
    
    <div class="feat-standard-card feat-yogas">
        <div class="feat-icon-small">
            <span class="material-icons-round">star</span>
        </div>
        <span class="feat-label">Yogas</span>
    </div>
</div>
```

### File Structure

#### Android

```
app/src/main/java/com/jyotish/sakha/ui/
├── theme/
│   ├── Color.kt          # Color palette definitions
│   ├── AppTheme.kt       # Semantic theme colors
│   ├── Theme.kt          # Material3 theme setup
│   ├── Type.kt           # Typography system
│   └── DesignTokens.kt   # Spacing, shapes, borders
├── components/common/
│   ├── NeoVedicPrimitives.kt  # Reusable components
│   ├── ModernTabRow.kt        # Tab components
│   └── ModernCards.kt         # Card components
└── screen/
    ├── main/
    │   ├── MainScreen.kt
    │   ├── HomeTab.kt
    │   └── InsightsTab.kt
    └── ... (feature screens)
```

#### Web

```
AstroWeb/
├── css/
│   ├── theme.css              # CSS custom properties
│   ├── styles.css             # Main stylesheet
│   └── components/
│       ├── screens.css        # Screen layouts
│       ├── home.css           # Home screen
│       ├── neo_vedic_overrides.css  # System overrides
│       └── ... (feature styles)
├── js/
│   └── ... (JavaScript)
├── views/
│   └── ... (HTML templates)
└── assets/
    └── ... (images, fonts)
```

---

## Quick Reference

### Color Quick Pick

```kotlin
// Android
AppTheme.ScreenBackground    // Main background
AppTheme.CardBackground      // Card surface
AppTheme.TextPrimary         // Primary text
AppTheme.AccentGold          // Gold accent
AppTheme.BorderColor         // Borders
```

```css
/* Web */
var(--background)            /* Main background */
var(--surface)               /* Card surface */
var(--on-surface)            /* Primary text */
var(--secondary)             /* Gold accent */
var(--outline-variant)       /* Borders */
```

### Spacing Quick Pick

```kotlin
// Android
NeoVedicTokens.SpaceXXS      // 4dp
NeoVedicTokens.SpaceXS       // 8dp
NeoVedicTokens.ScreenPadding // 16dp
NeoVedicTokens.SectionSpacing // 24dp
```

```css
/* Web */
var(--space-xs)              /* 4px */
var(--space-sm)              /* 8px */
var(--space-lg)              /* 16px */
var(--space-xl)              /* 24px */
```

### Typography Quick Pick

```kotlin
// Android
Typography.displaySmall      // Page titles (Cinzel)
Typography.titleMedium       // Section titles
Typography.bodyMedium        // Body text
Typography.labelMedium       // Labels, chips
```

```css
/* Web */
var(--font-display)          /* Headings */
var(--font-ui)               /* Body text */
var(--font-data)             /* Technical labels */
```

---

## Best Practices

### Do's

1. ✅ Use semantic theme colors (`AppTheme.*` / CSS variables)
2. ✅ Apply 2dp corner radius consistently
3. ✅ Use hairline borders for depth (no shadows)
4. ✅ Keep surfaces flat (0dp elevation)
5. ✅ Use Space Grotesk for technical/data labels
6. ✅ Implement proper touch targets (48dp/44px minimum)
7. ✅ Support both light and dark themes
8. ✅ Test with Nepali localization

### Don'ts

1. ❌ Don't use shadows for elevation
2. ❌ Don't use rounded corners > 2dp (except pills/circles)
3. ❌ Don't hardcode colors (use theme tokens)
4. ❌ Don't mix font families inconsistently
5. ❌ Don't use heavy animations
6. ❌ Don't ignore localization requirements

---

## Resources

### Font Files

- Cinzel Decorative (Regular, Bold)
- Cormorant Garamond (Regular, Medium, SemiBold, Bold, Italic)
- Space Grotesk (Light, Regular, Medium, SemiBold, Bold)
- Poppins (Light, Regular, Medium, SemiBold, Bold)
- Noto Sans Devanagari (for Nepali)

### Icon Library

- Material Icons Round
- Use 24px as base size
- Consistent stroke weight

### Design Tools

- Figma (design system file)
- Android Studio (Compose preview)
- Chrome DevTools (web inspection)

---

## Version History

| Version | Date | Changes |
|---------|------|---------|
| 1.0 | 2024 | Initial complete documentation |

---

## Support

For questions or contributions to this design system, refer to:
- Android: `F:\Github\Astro\app\src\main\java\com\astro\vajra\ui\`
- Web: `F:\AstroWeb\css\`

---

*This document captures the complete Neo-Vedic Design System as implemented in the JyotishSakha Android app and website. Use this as the single source of truth for implementing consistent UI across all platforms.*
