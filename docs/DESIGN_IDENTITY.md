# CoatCrew — Design Identity (`Studio Swatch & Margin Sheet`)

## 1. Visual Archetype & Mood
- **Archetype:** *Studio Swatch & Margin Sheet* — crisp architectural paint-fan deck combined with high-precision contractor estimating tables.
- **Navigation Paradigm:** **Room-Deck Swipe Carousel & Bid Dock** — zero generic tab clutter. Contractors swipe horizontally across tactile Room/Facade cards (`HorizontalPager`), jump via a top surface pill strip, interact directly with an architectural Room Wall-Unfold & Coat Layer Canvas, and monitor live Primer, Finish, Crew Hours, and Bid Total in a persistent bottom Bid Dock that expands into the full Bid Sheet, Client Proposal, and Margin Analyzer.
- **Anti-Slop Guarantee:** Instant cold-start entry directly into an editable Room-Deck bid workspace with pre-seeded sample interior room & exterior option ready to calculate, zero onboarding carousel, zero forced login wall, and zero ad banners.

## 2. Color System (WCAG AA >= 4.5:1 Verified)
- **Signature Brand Accents:**
  - Painter's Cobalt Accent: `#1E88E5` (brand swatch, canvas layer rings, dark-mode container accent)
  - Contractor Chalk Gold: `#F4B400` (primer/accent highlights, best-value Pro badge, spray-waste cue)
- **Light Theme (`Studio Chalk & Paper`):**
  - `background`: `#F8F8F6` · `onBackground`: `#14171D` (contrast `> 15:1`)
  - `surface`: `#FFFFFF` · `onSurface`: `#14171D` (`> 16:1`)
  - `surfaceVariant`: `#ECECE8` · `onSurfaceVariant`: `#484E5A` (`> 6.8:1`)
  - `primary`: `#1565C0` · `onPrimary`: `#FFFFFF` (`5.4:1`, used on filled CTA buttons)
  - `primaryContainer`: `#D6EAFF` · `onPrimaryContainer`: `#0A2E57` (`> 9.5:1`)
  - `secondary`: `#7A5600` · `onSecondary`: `#FFFFFF` (`6.2:1`)
  - `secondaryContainer`: `#F4B400` · `onSecondaryContainer`: `#1A1400` (`9.9:1`)
  - `error`: `#B3261E` · `onError`: `#FFFFFF` (`5.8:1`)
- **Dark Theme (`Slate Shop & Midnight Deck`):**
  - `background`: `#15171C` · `onBackground`: `#F1F3F6` (`> 14:1`)
  - `surface`: `#1D2028` · `onSurface`: `#F1F3F6` (`> 13:1`)
  - `surfaceVariant`: `#272B35` · `onSurfaceVariant`: `#B9C0CC` (`> 7.4:1`)
  - `primary`: `#64B5F6` · `onPrimary`: `#061E36` (`> 8.2:1`)
  - `primaryContainer`: `#1E88E5` · `onPrimaryContainer`: `#06192C` (`4.8:1`)
  - `secondary`: `#F4B400` · `onSecondary`: `#1A1400` (`9.9:1`)
  - `secondaryContainer`: `#3D2E00` · `onSecondaryContainer`: `#FFE082` (`> 9.5:1`)
  - `error`: `#F28B82` · `onError`: `#3E0907` (`> 6.4:1`)
- **Material You Dynamic Color:** Optional toggle in Settings (defaults to `false` so CoatCrew's Studio Swatch & Margin Sheet identity is unmistakable on first launch).

## 3. Typography & Tabular Numerals
- **Display & UI Sans:** `Outfit` (`outfit_regular.ttf`, `outfit_semibold.ttf`, `outfit_bold.ttf`)
- **Numeric Telemetry & Bid Figures:** `JetBrains Mono` (`jetbrains_mono_regular.ttf`, `jetbrains_mono_semibold.ttf`, `jetbrains_mono_bold.ttf`) with `fontFeatureSettings = "tnum"` on all gallon counts, sq-ft totals, timers, and dollar estimates so digits never jitter during live slider/tap updates.
- **Font Scaling Resilience:** Tested up to `150%` (`1.5f` fontScale) with `heightIn(min = 48.dp)` adaptive layouts, scrollable containers, and `maxLines`/ellipsize guards.

## 4. Signature Canvas & Tactile Interactions
- **Interactive Room Wall-Unfold & Coat Layer Canvas (`RoomUnfoldCanvas.kt`):**
  - Interior mode unfolds North, East, South, and West walls around the Ceiling center, flanked by tappable Door, Window Trim, and Baseboard zones.
  - Exterior mode renders an architectural Facade elevation with substrate-specific vector hatching (Clapboard lap lines, Stucco stipple, Brick running bond) and tappable Siding, Fascia/Trim, Entry Door, and Window zones.
  - Tapping any zone cycles coat layers (`0 -> 1 -> 2 -> 3` finish coats, plus primer toggle), triggers `HapticFeedbackType.TextHandleMove`, animates layered cobalt/gold coat bands, and updates live **1-gal / 5-gal bucket fill gauges** alongside the unfold diagram.

## 5. Native Android Superpowers (Zero Sensitive Runtime Permissions)
- **Crew Job-Timer & Sq-Ft/Hr Calibrator (`JobTimerActionReceiver` + Lockscreen-style Notification):** Painters can start, pause, or switch between **Prep** and **Spray/Roll** phases directly from the ongoing notification shade/lockscreen (when notifications are enabled) or in-app timer pill to measure real crew sq-ft/hr productivity and feed calibrated rates back into bids.
- **Jetpack Glance Bid Widget (`CoatCrewBidWidget`):** Resizable home-screen swatch card showing the active project name, total Primer & Finish gallons, crew hours, and bid total with one-tap launch.
- **App Shortcuts (`shortcuts.xml`):** Long-press launcher shortcuts for *New Interior Room*, *New Exterior Facade*, and *Crew Job Timer*.
