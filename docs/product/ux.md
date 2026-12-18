# UX and Design Specification

Read this when you are designing, building, auditing or changing any screen,
component, gesture, theme token, navigation shell or haptic interaction in Talex.
This document owns the visual language, motion physics, haptic vocabulary,
component patterns and screen-level design rules.

**Status:** established (D-039–D-043, [ADR-0034](../decisions/0034-configurable-bottom-bar.md),
[ADR-0039](../decisions/0039-expressive-design-system.md)). Future post-release
extensions (liquid-glass refraction and selectable motion presets) are marked
**Later**.

---

## 1. Design Philosophy and Reference Lineage

Talex combines privacy-first financial clarity with a tactile, responsive
**Material 3 Expressive** interface. Every expressive choice must guide attention
to what matters on the screen; anything that does not improve hierarchy or tactile
clarity is omitted.

The design language synthesizes proven patterns from nine open-source reference
applications and the owner's `idle-android` shell prototype:

| Reference | Adopted design principle |
|---|---|
| **Tomato** (`nsh07/Tomato`) | Expressive `Google Sans Flex` headings, segmented card grouping (`2dp` gap with `20dp` outer and `4dp` inner corners), structured Settings hub with an Appearance sub-screen, and paired high-contrast metric tiles. |
| **Traffic Light** (`leekleak/traffic-light`) | Frosted blur chrome over scrolling content (`haze`), `1dp` rim borders, interactive Hero metrics that respond to press with spring physics and haptics, and connected `ButtonGroup` selectors. |
| **ClearPDF / Artefact** (`Chethan616/Artefact`) | Physical press feedback (`0.97f` card sink, pill swell and liquid stretch along drag velocity), draggable active pill selection, and a semantic haptic engine built on Android `VibrationEffect.Composition` primitives. |
| **Metrolist** (`MetrolistGroup/Metrolist`) | Floating bottom pill paired with a detached right-hand circular/squircle action island and smooth M3 Expressive state transitions. |
| **Morphe Manager** (`MorpheApp/morphe-manager`) | Frosted dark/AMOLED glass aesthetic, crisp `1dp` translucent outlines, and progressive disclosure between simple daily views and deep configuration. |
| **Idle** (`idle-android`) | Active-only label expansion in the bottom pill (`#Page` vs `#`), and the right-hand drop-up FAB speed-dial (`=FABs`) supporting both tap and hold-and-slide selection. |
| **Animite** (`imashnake0/Animite`) | `Manrope` typography option, clean container transitions, and device-aware corner harmony. |
| **Mihon & Dantotsu** | High-density list scannability, Pure Black (AMOLED) dark mode, fast filter chips, and clear empty states with recovery actions. |
| **OpenNutriTracker** | Daily-entry focus with an unmistakable center quick-add trigger and at-a-glance dashboard progress bars. |

---

## 2. Color System and Frosted Blur

### 2.1 Theme modes and palettes

Talex supports four orthogonal color axes, configured in **Settings ▸ Appearance**
and persisted in plaintext `SharedPreferences` so the Setup and Unlock screens use
the user's theme before the database is unlocked ([ADR-0039](../decisions/0039-expressive-design-system.md)):

1. **Theme mode:** `System` (default), `Light`, `Dark`.
2. **Color source:**
   - **Dynamic color (Material You, Android 12+):** derives the tonal palette from
     the device wallpaper (D-040).
   - **Custom seed color:** when Dynamic color is off (or on Android 8–11), the
     user picks from a curated row of tonal seed swatches:
     - *Emerald (Talex default):* `#1F6F54`
     - *Ocean:* `#1B6CA8`
     - *Violet:* `#6750A4`
     - *Rose:* `#B94668`
     - *Amber:* `#B86B11`
     - *Slate:* `#4A6267`
3. **Pure Black (AMOLED) mode:** optional toggle active in Dark theme. Pins
   `background` and `surface` to `#000000`, `surfaceContainerLowest` to `#050505`,
   and steps `surfaceContainerLow` (`#0E110F`), `surfaceContainer` (`#151816`) and
   `surfaceContainerHigh` (`#1E2220`) so segmented cards remain distinct without
   elevated gray wash.
4. **Semantic financial accents:**
   - **Positive / Income / Works / Low risk:** `primary` and `primaryContainer`
     (or harmonized emerald tone when the seed is warm/red so positive cash flow
     never reads as an error).
   - **Neutral / Idle / Transfer:** `secondary` and `secondaryContainer`.
   - **Special emphasis / Goals / Medium risk:** `tertiary` and
     `tertiaryContainer`.
   - **Warning / Lost / Drain / Over-budget / High risk:** `error` and
     `errorContainer`.
   - Never communicate state by color alone: every financial delta or alert pairs
     color with a sign (`+` / `−`), an icon, or a text label.
5. **Window background:** `TalexTheme` mirrors the active
   `colorScheme.background` into the Activity window behind the transparent
   system bars, so recreating the Activity for a language change never leaves
   gray strips at the top or bottom.

### 2.2 Frosted matte blur (`Haze`)

Floating chrome uses real-time backdrop blur via `dev.chrisbanes.haze`
([ADR-0039](../decisions/0039-expressive-design-system.md)):

- **Where applied:**
  1. The floating bottom navigation pill and the detached right-hand FAB island.
  2. The drop-up FAB speed-dial item cards (`=FABs`).
  3. Top app bars (`TalexTopBar`) once scrolling content passes underneath them.
  4. The calculator panel (`CalculatorOverlay`). It is rendered in the main
     window, above the dock, so it samples the same backdrop. When it is opened
     from a dialog with an amount field, the dialog stays open and the calculator
     rises above it in a transparent, undimmed window with a system backdrop blur
     on Android 12+.
- **Visual recipe (`Modifier.frostedGlass`):**
  - Backdrop blur radius: `20.dp` by default, tunable `0-48.dp` in
    **Settings ▸ Appearance ▸ Frosted blur**.
  - Tonal tint overlay: `surfaceContainerHigh` at `0.72` alpha by default, tunable
    `0.2-1.0` opacity in the same expanded blur section. The dock, top bars,
    calculator and speed-dial all follow the two values. The section opens by
    itself as soon as the switch is on; there is no chevron to hunt for.
  - Rim border: `1.dp` stroke using `outlineVariant.copy(alpha = 0.45f)` (outer
    container) and `primary.copy(alpha = 0.40f)` on the active navigation pill.
- **Fallback and toggle:** when **Settings ▸ Appearance ▸ Frosted blur** is turned
  off (or on devices where hardware blur is unavailable), `Modifier.frostedGlass`
  falls back cleanly to an opaque tonal fill (`surfaceContainerHigh` with the same
  `1.dp` `outlineVariant` rim). The switch itself is the main control; when it is
  on, the strength and opacity sliders appear below it.
- **Later (post-release):** refractive liquid-glass shaders (lens distortion and
  chromatic edge dispersion, as in ClearPDF) will layer on top of this `Haze`
  pipeline as an optional preset.

---

## 3. Typography and Font System

### 3.1 Selectable font families

The user can choose the interface font family in **Settings ▸ Appearance ▸ Font**
([ADR-0039](../decisions/0039-expressive-design-system.md)):

| Option | Bundled asset | Character |
|---|---|---|
| **Expressive (Default)** | `Outfit` (variable, OFL-1.1) | Rounded, expressive M3 headers with crisp geometric body text (Tomato / Traffic Light style). |
| **Jakarta** | `Plus Jakarta Sans` (OFL-1.1) | Warm, modern editorial geometric sans (ClearPDF style). |
| **Manrope** | `Manrope` (OFL-1.1) | Clean, high-legibility technical sans with open counters for numbers (Animite style). |
| **System** | `FontFamily.SansSerif` | Platform default Roboto / system font. |

### 3.2 Role-based typographic rules

Regardless of which font family is active, Talex applies strict role-based weights
and OpenType features across the M3 Expressive type scale:

| Role | M3 token | Size / Line | Weight & variation rules | Where used |
|---|---|---|---|---|
| **Hero Amount** | `displayMedium` / `displaySmall` | `45sp/52sp` or `36sp/44sp` | `Bold` (`700`), `fontFeatureSettings = "tnum"` (tabular numerals), tracking `0sp` | Overview Net Worth hero, Calculator main display, Account detail balance |
| **Screen Title** | `headlineLarge` / `headlineMedium` | `32sp/40sp` or `28sp/36sp` | `ExtraBold` / `Black` (`800–900`); the expressive default font supplies the rounded character | Top-level screen titles (`Overview`, `Settings`, `Analytics`, `Appearance`) |
| **Section Header** | `titleLarge` | `22sp/28sp` | `Bold` (`700`) | Group titles (`Today`, `Capital profile`, `General`, `Finance`) |
| **Card Metric** | `headlineSmall` | `24sp/32sp` | `SemiBold` (`600`), `"tnum"` | Paired metric cards (`Works`, `Idle`, `Lost`, `Income`, `Expenses`) |
| **Row Title & Amount** | `titleMedium` / `bodyLarge` | `16sp/24sp` | Title: `SemiBold` (`600`); Amount: `SemiBold` (`600`) + `"tnum"` | Transaction rows, account rows, budget/goal titles, settings item titles |
| **Supporting Text** | `bodyMedium` / `bodySmall` | `14sp/20sp` or `12sp/16sp` | `Regular` (`400`), color `onSurfaceVariant` | Subtitles, dates, category breadcrumbs, settings summaries |
| **Active Pill & CTA** | `labelLarge` (Emphasized) | `14sp/20sp` | `Bold` (`700`), tracking `0.1sp` | Active bottom-dock label, primary buttons, segmented type selector |
| **Badge & Caption** | `labelMedium` / `labelSmall` | `12sp/16sp` or `11sp/16sp` | `SemiBold` (`600`), `"tnum"` | Risk percentages (`80/20`), label chips, chart axis labels |

**Rule:** every monetary value, percentage, exchange rate, date counter and chart
label **must** enable `"tnum"` so digits align vertically in lists and never
jitter during animation or calculator input.

---

## 4. Shapes, Containment and Segmented Grouping

### 4.1 Corner radius scale

Talex uses the 10-step M3 Expressive shape scale:

- **Extra small (`4.dp`):** inner corners of segmented list items (`SegmentedGap = 2.dp`).
- **Small (`8.dp`):** compact tag badges and inline status pills.
- **Medium (`12.dp`):** text fields, compact buttons, nested inner cards.
- **Large (`16.dp`):** standalone compact cards, speed-dial items at rest.
- **Large increased (`20.dp`):** outer corners of segmented card groups, standard
  dashboard cards, metric tiles (Tomato style).
- **Extra large (`28.dp`):** modal bottom sheets (`CalculatorSheet`, pickers),
  dialogs, pressed/selected morph state of segmented items, Hero Net Worth card.
- **Full (`CircleShape`):** floating navigation dock, active slot indicator pill,
  center `(+)` quick-add button, filter chips, calculator keys, top-bar action
  buttons.

**Optical nesting rule:** whenever a container holds a padded inner container,
`innerRadius = (outerRadius - padding).coerceAtLeast(4.dp)`. Never reuse the
outer radius on a child.

### 4.2 Segmented Card Grouping (`TalexSegmentedGroup`)

Inspired by Tomato's `SegmentedListItem` pattern, related rows (in Settings,
account groups, category breakdowns, insight lists and date-grouped transactions)
are contained in **segmented stacks** with a `2.dp` vertical gap
(`Arrangement.spacedBy(2.dp)`) instead of full-bleed dividers:

- **Single item (`count == 1`):** `RoundedCornerShape(20.dp)`
- **Top item (`index == 0`):** `RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)`
- **Middle item (`0 < index < count - 1`):** `RoundedCornerShape(4.dp)`
- **Bottom item (`index == count - 1`):** `RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)`
- **Interactive shape morphing:** while a segmented item is pressed, hovered or
  selected, its corner radius animates via a fast spatial spring toward
  `RoundedCornerShape(24.dp)`.

---

## 5. Motion Physics and "Jelly" Responsiveness

### 5.1 Spatial vs. Effects springs

All motion in Talex is driven by springs (`TalexMotion`), never by fixed-duration
linear keyframes. We enforce the M3 Expressive split:

| Token | Damping | Stiffness | Purpose |
|---|---|---|---|
| `TalexMotion.SpatialDefault` | `0.72f` | `380f` | Expanding/collapsing the active nav pill label, sheet snapping, card layout bounds, Hero press expansion. |
| `TalexMotion.SpatialFast` | `0.62f` | `680f` | Icon rotation/pop on tab switch, button/chip shape morphing, FAB `90°` close rotation, speed-dial hover zoom. |
| `TalexMotion.SpatialSlow` | `0.78f` | `220f` | Dock hide/reveal on scroll, screen-level shared transitions. |
| `TalexMotion.PressIn` | `1.0f` | `1600f` | Immediate finger-down sink (`0.97f` on cards, `0.92f` on keys). |
| `TalexMotion.PressOut` | `0.58f` | `420f` | Elastic release bounce back to `1.0f` on floating controls and pills. |
| `TalexMotion.EffectsDefault` | `1.0f` | `1200f` | Color crossfades, surface tint transitions, alpha fades. **Never overshoots.** |

### 5.2 Tactile press and liquid stretch

1. **Flat surfaces and cards (`Modifier.tactilePressable`):** on finger down,
   scales to `0.97f` with `PressIn`; holds for at least `80ms` so quick taps are
   always visible; returns to `1.0f` without ringing when a sheet or navigation
   opens above it.
2. **Floating dock indicator & FAB (`LiquidStretch`):** when the user drags the
   active pill across the bottom dock or drags the calculator sheet handle, the
   element tracks the finger `1:1` during the track phase (`snapTo`) and applies a
   subtle velocity-proportional squash-and-stretch (`scaleX` / `scaleY` within
   `0.92f..1.08f`), settling via `SpatialFast` on release.
3. **Reduced motion compliance:** if the system animator duration scale is `0f`
   (Accessibility *Remove animations*), all spatial springs automatically clamp
   their damping ratio to `1.0f` (no bounce, no wobble) while preserving 1:1
   gesture tracking.
4. **Later (post-release):** user-selectable physics presets (`Calm`, `Balanced`,
   `Bouncy`, `Jelly`) in **Settings ▸ Appearance**. Phase 7 ships the tuned
   **Balanced Expressive** profile as the single default.

---

## 6. Semantic Haptic Vocabulary (`TalexHaptics`)

Every meaningful state change produces distinct tactile feedback through
`TalexHaptics` ([ADR-0039](../decisions/0039-expressive-design-system.md)), built on
Android `VibrationEffect.Composition` primitives (API 30+) with `View` haptic
fallbacks on API 26–29 and a `35ms` debounce window so gestures never buzz
continuously. Controlled by **Settings ▸ Appearance ▸ Haptic feedback**.

| Feel | Primitive composition (API 30+) | Fallback | When triggered |
|---|---|---|---|
| `Tap` | `PRIMITIVE_CLICK` (`0.55f`) | `VIRTUAL_KEY` | Calculator keys, standard buttons, opening a card or row. |
| `Tick` | `PRIMITIVE_TICK` (`0.75f`) | `CLOCK_TICK` | Moving the calculator caret, changing period chips. |
| `TickSoft` | `PRIMITIVE_TICK` (`0.45f`) | `CLOCK_TICK` | Switching dock tabs or hovering speed-dial items during a swipe (a soft pass-over). |
| `Press` | `PRIMITIVE_TICK` (`0.45f`) | `LONG_PRESS` | Finger-down on the Overview Hero chart, entering dock drag mode or FAB hold-and-slide mode. |
| `ToggleOn` | `CLICK (0.8f)` + `40ms` + `TICK (0.5f)` | `TOGGLE_ON` / `CONTEXT_CLICK` | Enabling a switch, selecting an entry-type pill (`Expense`, `Income`, `Split`, `Refund`, `Transfer`). |
| `ToggleOff` | `PRIMITIVE_TICK` (`0.65f`) | `TOGGLE_OFF` / `CLOCK_TICK` | Disabling a switch, collapsing an expanded section. |
| `Rise` | `QUICK_RISE (0.55f)` + `10ms` + `CLICK (0.7f)` | `GESTURE_START` | Opening the `=FABs` speed-dial menu, expanding `CalculatorSheet` to large mode. |
| `Fall` | `PRIMITIVE_QUICK_FALL` (`0.5f`) | `GESTURE_END` | Closing the `=FABs` speed-dial menu, collapsing or dismissing `CalculatorSheet`. |
| `Detach` | `QUICK_RISE (0.5f)` + `18ms` + `THUD (0.65f)` | `GESTURE_START` | The centre button detaching from the dock as the quick-add fan opens. |
| `Cascade(n)` | `n` staggered `PRIMITIVE_TICK`s (`28ms` gap, rising `0.35f..0.75f`) | `CLOCK_TICK` | The `=FABs` speed-dial items fanning upward on tap. |
| `Confirm` | `CLICK (0.6f)` + `70ms` + `CLICK (1.0f)` | `CONFIRM` | Saving a transaction/transfer, unlocking the vault, completing backup/restore, releasing on a speed-dial item or a fan sector. |
| `Reject` | `QUICK_FALL (0.7f)` + `30ms` + `CLICK` + `60ms` + `CLICK` | `REJECT` | Wrong master passphrase, invalid calculator expression, form validation error. |

---

## 7. Navigation Architecture: The Two-Island Floating Dock

The navigation shell (D-039, [ADR-0034](../decisions/0034-configurable-bottom-bar.md),
[ADR-0039](../decisions/0039-expressive-design-system.md)) sits above the system
navigation bar (`navigationBarsPadding() + 12.dp` bottom margin, `16.dp` horizontal
margin). It is one shared dock made of a frosted pill and a detached FAB island,
laid out as **five equal blocks** so the quick-add button is pinned to the screen
centre and the pill and FAB share the available width:

```text
  ╭───────────────────────────────────────────╮   ╭───────╮
  │ (⌂ Overview)   ⇄        (+)     ▣ Accounts │   │   =   │
  ╰───────────────────────────────────────────╯   ╰───────╯
     Block 1      Block 2  Block 3   Block 4        Block 5
     Group 1 (two slots)     +       Group 3 (slot)   FAB
```

### 7.1 Left Island: Main Pill Dock `[( #Page  #  (+)  # )]`

- **Container:** `64.dp` height, `CircleShape`, `Modifier.frostedGlass(...)`,
  internal padding `6.dp`.
- **Three configurable destination slots around the centred `+`:**
  - Default slots: `Overview`, `Transactions`, `Accounts` (configurable in
    **Settings ▸ Layouts ▸ Navigation**).
  - The pill takes the remaining width after the FAB; the slots share it, and the
    collapsed slots keep a minimum `44.dp` hit zone instead of being squeezed to
    the edge.
  - **Active slot (`#Page`):** icon (`22.dp`, shrinking to `0.9f` while pressed)
    + label (`titleMedium`, step auto-size down to `11.sp`) inside a `52.dp`-tall
    pill indicator (`primaryContainer.copy(alpha = 0.85f)` with a `1.dp`
    `primary.copy(alpha = 0.45f)` border). The label colour switches to
    `onSurfaceVariant` the moment the highlight leaves, so the closing label
    never fades out as dark text. The label wraps to two lines only at word
    boundaries; a single word that does not fit is ellipsized (`…`) instead of
    breaking mid-word.
  - **Inactive slots (`#`):** icon only (`22.dp`, `onSurfaceVariant`).
  - **Switching animation:** the active label expands horizontally
    (`expandHorizontally(SpatialDefault) + fadeIn(EffectsDefault)`) while the
    previous label collapses; the icon of the newly active slot (and the old one) does a short
    spring bounce in size and settles back to its normal size.
- **Center Quick-Add button `(+)`:**
  - Pinned to the **screen centre** (block 3 of five), not a tab. The left slot
    group has a fixed width and the right group absorbs the overflow button's
    growth, so the add button never moves; the right slot compresses to a
    minimum before the overflow label ellipsizes.
  - `48.dp × 48.dp` circular button (`CircleShape`), `primary` container with an
    `onPrimary` `+` icon.
  - During a dock drag, passing over the add button clears the slot highlight and
    enlarges the button; releasing over it runs its action.
  - Tapping plays `Feel.Tap` and opens `EntryEditScreen` defaulting to `EXPENSE`
    (D-041). Holding still shows the swipe-up hint and arms the drag; releasing
    without moving keeps the tap action. Holding and swiping up opens the
    quick-add fan (7.5, ADR-0046, ADR-0050).
  - On the transaction form (creating or editing an entry) the dock highlights
    no section and shows no slot label: the plus is the screen's action and the
    focused, enlarged control, and the FAB island falls back to its neutral icon.
    The dock otherwise behaves exactly as on every other screen: swiping slots,
    the fan and the FAB menu all work there, so the navigation model is the same
    everywhere. Leaving the form restores the previous section highlight
    (ADR-0054, ADR-0056).
- **Interactive Drag-to-Select:** long-pressing or dragging horizontally across the
  slots enters pill-drag mode (`Feel.Press`); the active highlight follows the
  finger (`LiquidStretch`), fires `Feel.Tick` when the hovered slot changes, and
  navigates on release.

### 7.2 Right Island: Detached Overflow FAB & Speed-Dial `[ = ]`

- **Container:** `64.dp` tall — the same height as the pill — and at least `64.dp`
  wide, shape `RoundedCornerShape(20.dp)` morphing to a true circle (`32 dp`
  corners on the `64 dp` box) when open,
  `Modifier.frostedGlass(...)`; the closed state stays neutral with a
  `secondaryContainer` tint and `onSecondaryContainer` content, while the open
  state shifts to `primary` with `onPrimary` content.
- **Width is shared with the pill.** The FAB wraps its content; the pill takes the
  remaining width. When the FAB needs room for its active label it grows and the
  pill compresses (the gap between them stays `4.dp`); when a slot label needs
  room the pill takes it back. The two never clip each other.
- **Icon state:**
  - On one of the three pill slots: grid icon (`Icons.Rounded.Apps`).
  - On an overflow destination (`Budgets`, `Goals`, `Assets`, `Analytics`,
    `Settings`, …): the destination icon **and its label** in an expanding pill, so
    the current section is readable.
  - When open: rotates `90°` into `Close` (`×`) and shifts to `primary`.
- **Drop-up Speed-Dial Menu (`=FABs`):**
  - Lists every main destination not assigned to the pill, plus `Category Reports`
    and `Tags`.
  - **Height:** the menu is capped to the space above the dock
    (`BoxWithConstraints`), so all items stay on screen; the first item (closest to
    the FAB) sits at the bottom and the fan grows upward (`40ms` bottom-to-top
    stagger, `Haptics.cascade`). There is no dimming scrim; a transparent layer
    closes the menu on an outside tap.
  - **Each item:** frosted pill (`18.dp` corners, `26.dp` when hovered), icon +
    label (`titleSmall`), minimum height `48.dp`.
  - **Highlight ownership:** opening the speed-dial by tap, swipe or hold clears
    the active pill slot's highlight and gives the focus to the FAB, which pops
    up slightly while open; closing the menu restores the slot highlight.
  - **Entrance and exit:** the items arrive one by one from the FAB upward on
    the M3 spatial spring (fade, half-height slide and `0.86f` scale) with a
    fixed short stagger (`22 ms`), and leave in the reverse order, so the menu
    opens and closes as a sequence rather than a single block. Hover changes
    never restart the stagger: hovering a waiting item reveals only that item
    immediately while the other items keep their slots.
  - **Dual interaction:** tap toggles/selects; hold-and-slide enters drag-picker
    mode with root-coordinate hit-testing of the measured item bands, magnetic
    hover (`1.06f`), `Feel.TickSoft` on hover and `Feel.Tap` on release. A plain
    long-press peeks the menu and a release without a choice closes it again
    (ADR-0050). One gesture spans the pill and the FAB so the finger can travel
    from a slot to an item and back. Touching the pill, changing route or
    opening the calculator closes the menu.
  - **Fan/plus-to-FAB handoff:** entering the FAB's bounds closes any open fan
    immediately even at the FAB's top edge (not only past the row's close gap),
    whether the finger arrives from the fan, through the plus or directly from
    the plus, and hands the rest of the gesture to the speed-dial. The gesture
    stays in drag mode so no dock slot is highlighted underneath the open menu,
    and the plus ownership cannot fall back to slot mode or leave an open menu
    behind on release.

### 7.3 Auto-hide on scroll

- Top-level scrollable screens connect a `NestedScrollConnection` to the floating
  dock.
- Only **consumed** scroll moves the dock, so a screen whose content fits (or a
  drag on a non-scrollable surface) never hides it.
- **Scrolling down (`delta < -threshold`):** the dock (both islands) animates
  downward out of view (`slideOutVertically { it + margin } + scaleOut(0.88f) +
  fadeOut()`).
- **Scrolling up (`delta > threshold`) or reaching the top of the list:** the dock
  springs back into place (`SpatialSlow`).
- Opening the `=FABs` menu locks the dock visible until the menu closes.

### 7.4 Screen transitions and predictive back

Screen-level motion is governed by the same spring tokens as the dock; a
transition never fights the floating chrome.

- **Top-level switches** (both routes live in the dock or the FAB menu) use the
  Material **fade-through**: the old screen fades out in `120 ms` with the
  standard accelerate curve, then the new one fades in over `200 ms` after a
  `60 ms` delay. No slide, no scale and no shared elements, because top-level
  destinations are peers that do not imply a swipe relationship.
- **Hierarchy push and pop** (account, category, goal, entry, settings
  sub-screens) use the platform **forward/backward** pattern: the incoming screen
  slides one fifth of the width and fades in over `300 ms` with the emphasized
  decelerate curve; the outgoing screen fades out over `120-160 ms` and slides a
  small fraction the same direction. Pop mirrors the direction.
- **Easing:** full-screen transitions use the M3 duration-based tokens
  (`emphasized decelerate` `cubic-bezier(0.05, 0.7, 0.1, 1)`, `standard
  accelerate` `cubic-bezier(0.3, 0, 1, 1)`); springs stay for component-level
  motion such as the dock, sheets and the calculator (ADR-0048).
- **Predictive back (Android 13+):** the back gesture previews the destination
  behind the edge (`android:enableOnBackInvokedCallback="true"` and the
  on-back-invoked callback). The flat `navigateTopLevel` stack, the calculator's
  own window, bottom sheets and dialogs all dismiss consistently with it. On
  Android 12 and below the app keeps a plain back with no preview.
- **Reduced motion** swaps every transition for a short fade (`120-140 ms`); no
  slide and no scale, but the change stays legible instead of jumping.

### 7.5 Quick-add fan of transaction types

Holding the centre `+` and swiping up opens a radial chooser for the transaction
type, so a refund, a transfer or a split is one release away instead of two taps
(ADR-0046, ADR-0050).

- **Gesture.** One continuous gesture drives the dock, resolved by the pure
  `DockGestureMachine`:
  - A tap keeps its current action (open an expense, save a ready form, or open
    the calculator from the form).
  - A hold that stays still for the long-press timeout shows a small hint pill
    above the button (`Feel.Press`), and releasing without moving keeps the tap
    action.
  - The dock row owns the space up to its top edge and the fan owns the space
    above it. Leaving the row upward by `2 dp` opens the fan, so a tab swipe can
    turn into the fan without lifting the finger; a vertical-dominant `18 dp`
    pull from the plus opens it a little sooner for a fast flick. A gesture that
    started on the `=FABs` island never opens the fan.
  - Dropping back `10 dp` below the row's top edge closes the fan and resumes
    the slot drag at the finger: the highlight follows it, a release selects the
    slot under it, and dropping onto the plus keeps the tap action. The gap
    between the two values is the hysteresis band that stops a finger resting on
    the edge from flickering between the surfaces.
- **Shape.** A half-ring of equal tiles anchored on the lifted `+`, centred half
  a gap above the dock's top edge, and spanning `180°` from left to right. The
  outer radius is the standard content half-width (the screen minus its `16 dp`
  side margins), capped by the free space above the dock, so the ring always fits
  the tile width and adapts to the screen; the inner radius is the dead zone
  around the lifted button. Each tile is bounded by the inner and outer arcs and
  by two straight edges parallel to its slice's radial edges, each inset by half
  of the `6 dp` gap, so the gap between neighbours is the same at the centre and
  at the rim; the tiles end the same `6 dp` above the dock. The four corners are
  exact fillets (a generous outer radius and a smaller inner one so narrow
  slices end in a clean arc) and the fill is frosted glass tinted with the type
  accent. On hover the rim glows in a brighter shade of the same type colour and
  the badge disc behind the icon brightens with it, while the glyph keeps its
  colour; the inactive colours stay as they are. The fill and rim carry the
  colour; the geometry adapts to the sector count.
- **Lifted button.** The centre button keeps its enlarged focused size while the
  ring is open (one spring owns the size across hover, the entry form, the lift
  and the fan, so it never jumps between states). It is pulled out of the dock
  by the finger: while the gesture rises above the plus on a vertical pull, its
  lift follows the finger between the dock and the ring centre 1:1 through a
  tight spring, with a small physical hill near the dock's rim (the button first
  trails the finger, then catches up past the crest and pops out) rather than
  being played; the dock itself stays exactly in place and its own copy of the
  button is hidden for that span. As the fan opens, a circular aperture closes on
  the plus from the sides until only a tiny round centre is left, which becomes
  a filled circle that grows and has its middle cut out with the button colour,
  ending as a ring about two fifths of the button across; the reverse plays on
  close. A tile the finger already hovers is drawn at once, without waiting for
  its staggered reveal. The
  moment the fan crosses the dock edge the button detaches with the `Detach`
  haptic and the ring reveals around it. Closing the fan returns the button with
  the finger and settles it on the dock with the spatial spring; reduced motion
  swaps the spring for a short tween.
- **Tiles.** Each tile shows its type icon inside a round badge tinted from the
  accent (pale with a saturated icon in light, pastel with a dark icon in dark),
  with the bold localized label centred below it and kept horizontal. The badge
  and the block sit outward in the slice, and the label's width is measured at
  the label's own radius (the slice is narrower nearer the centre); the font
  steps down until it fits, so five sectors and long translations stay inside
  their tile.
- **Scrim.** The fan is drawn in one full-screen layer above the content and
  below the dock, with a modal scrim that stops at the dock's top edge, so the
  form behind calms down while the dock and the plus stay bright and tappable.
  The plus remains the focused anchor: it stays enlarged while the ring is open
  and the dock highlights no other slot until the finger returns to the row.
- **Labels.** Each sector shows the type icon and its localized label, drawn in
  the same layer as the sectors at the bisector at mid-radius and kept
  horizontal. Labels never rotate with the wedge.
- **Selection.** The sector under the finger lifts (magnetic hover), and moving
  between sectors fires `Feel.TickSoft`. Opening the fan plays the rising
  `cascade` of the sector count. Releasing on a sector fires `Feel.Confirm` and
  opens `EntryEditScreen` pre-selected to that type. Releasing in the inner dead
  zone opens an Expense; releasing outside the ring fires `Feel.Fall` and
  cancels.
- **Accessibility.** The `+` exposes one custom action per configured sector
  ("Add: Expense", "Add: Transfer", and so on), so every type stays reachable
  with TalkBack without the gesture.
- **Configuration.** **Settings ▸ Layouts ▸ Quick-add fan** lists two to five
  active sectors and the remaining types, all with drag handles; dragging a type
  between the Sectors and Available zones adds or removes it while keeping the
  fan within two to five sectors. The default is Transfer, Expense, Income,
  Refund. The order and the set live in plaintext preferences (the ADR-0034
  pattern).
- **Accessibility.** The button exposes `onClick` and `onLongClick` actions, so a
  screen-reader user can reach the same destinations without the drag; the fan
  never becomes the only path to a type.

---

## 8. Screen Specifications and Hero Moments

### 8.1 Overview (Capital Dashboard – Hero Moment #1)

The Overview screen replaces the uniform stack of identical cards with a clear
visual hierarchy (D-043):

1. **Top bar:** expressive `Overview` title (`headlineLarge` ExtraBold) on the
   left; a **Search history** shortcut and the shared three-dot action capsule
   on the right. Only the rightmost action carries the muted circle; the
   search icon sits on the shared 48 dp touch target without a backing. The
   rightmost circle is 46 dp inside the 48 dp touch target and sits on the
   standard 12 dp trailing inset so its edge lines up with the content tiles.
   The capsule holds:
   - **Hide/Show amounts** (`Visibility` / `VisibilityOff`, `Feel.ToggleOn/Off`);
   - **Month switcher** (`CalendarMonth`) toggling the month panel with the
     same expand-and-fade logic as the transaction filter bar;
   - **Edit layout** shortcut (opens the Overview layout editor directly).
   The month panel uses the transaction date-field look (`surfaceContainer`
   16 dp rounded boxes): previous/next month buttons and a centred month button.
   Tapping the month opens a month picker dialog with a year stepper and a
   3-column month grid; future months are disabled and the selected month uses
   the muted primary tint. Opening the action capsule expands it leftwards and
   pushes the search icon left with it; the Overview title stays in place and
   truncates with an ellipsis when the actions reach it.
   - **Search morph:** tapping the magnifier fades and scales the Overview content
     away and stretches the magnifier into a full-width search pill on the top bar
     (the action capsule fades and slides out), then opens Transactions in search
     with the keyboard up and the Transactions tab highlighted in the dock.
   - Transactions applies the same morph in place: the pill stretches from the
     magnifier while the Sort button travels left with it and stops at the same
     16 dp content inset, keeping the bar balanced. As the pill opens, its
     magnifier rotates into a close button; tapping it clears the query, closes
     the field and hides the keyboard.
2. **Insights entry point:** alerts, advice, motivation and forecasts live on a
   dedicated **Insights** screen reached from the dock or the FAB menu. The
   Overview stays a pure capital dashboard and no longer renders a banner or an
   advice list.
3. **Hero Card – Net Worth & Interactive Trend:**
   - Large container (`RoundedCornerShape(28.dp)`, `surfaceContainerLow` with a
     subtle tonal gradient and `1.dp` `outlineVariant` border); the header carries
     the block icon, the `Net worth` label, a chevron and a `Days / Weeks / Months`
     dropdown on the right. Tapping the card opens Accounts.
   - Below the header a two-column summary: on the left `Balance – <date>` and the
     current balance in `displayMedium` Bold (`tnum`); on the right
     `from previous day/week/month` and the signed relative change (`+X.X%`, or a
     signed amount when the previous value is zero, or an en dash with no previous
     point).
   - **Scopes:** `Days` shows the current month day by day; `Weeks` shows the last
     six months sampled weekly; `Months` shows the current year month by month
     through today. The selected range is remembered for the composition.
   - **Interactive chart:** smooth cubic line with gradient fill, three dashed
     horizontal grid lines with compact `K / M` axis labels on the left, and
     evenly spaced date/month labels below. The latest point has a dot and dashed
     vertical guide. Pressing and holding or scrubbing (`Feel.Press` on down,
     `Feel.Tick` as the point changes) moves the marker and updates the balance,
     date and relative change; releasing returns to the latest point.
4. **Capital Split – `Works / Idle / Lost` Column:**
   - Below the Hero card, three full-width rows sit in one column inside the
     shared card-tier `OverviewTile` shell under a `Capital split` header with an
     icon, without descriptions under the values:
     - **Works** (amount box `primaryContainer` / `onPrimaryContainer`):
       investment + valuation assets; opens Assets.
     - **Idle** (amount box `secondaryContainer` / `onSecondaryContainer`):
       checking, savings, cash; opens Accounts.
     - **Lost** (amount box `surfaceContainerHighest` / `onSurface`): recurring
       subscriptions + unnecessary category spending; opens Recurring.
   - Each row is a neutral `surfaceContainer` card with the title on its own line.
     Below it, the amount in `titleLarge` (`tnum`, auto-sized down to 14 sp) sits
     in a rounded tinted box on the left, and a neutral `onSurfaceVariant` share
     bar on a `surfaceVariant` track sits on the right; both take half the row
     width. A tiny non-zero share keeps a minimum visible bar segment (4%). Tapping
     a row plays `Feel.Tap` and uses the shared `0.97f` tactile press.
5. **Card-tier tiles (`OverviewTile`):**
   - Every block below the hero tier shares one container: `RoundedCornerShape(24.dp)`,
     `surfaceContainerLow`, a `1 dp` `outlineVariant` rim at `0.35` alpha, and a
     header row with an optional icon, the title, an optional trailing caption
     (selected month or count) and a chevron when the tile opens a screen. A
     clickable tile scales to `0.97f` on press and fires `Feel.Tap`.
   - **Capital Profile – Role & Risk (80/20):** two inner `surfaceContainer`
     cards (`2.dp` gap): **By Role (`Income / Neutral / Drain`)** with a stacked
     bar and three rows, and **By Risk (`Low / Medium / High`)** with the explicit
     `80/20` marker line and a pill badge showing the current risky share. This
     tile is informational and has no chevron.
   - **Cash Flow:** paired `Income` and `Expenses` tiles for the selected month,
     each with a signed percentage delta against the previous month, a savings
     rate pill and six paired month bars; the header shows the selected month and
     opens Transactions.
   - **Spending:** the tile is the donut only, with an `Expenses / Income` toggle
     above it that switches the ring and legend between the month's expense and
     income category splits. The donut takes half the card width (`weight 1`) with
     a thicker 26 dp ring, and its centre shows only the selected month and year.
     The right column (`weight 1`) starts with a `Total` row carrying the split
     total, followed by category rows with the colour dot, name and the amount in
     the base currency (no percentages). The header shows the selected month and
     opens Category Reports.
   - **Investments:** total plus up to three investment accounts with balances;
     the header shows the account count and opens Accounts.
   - **Budgets:** when there is more than one budget, a combined total row,
     followed by up to three budgets with 16 dp vertical gaps, progress bars and
     over-budget states; the header shows the selected month and opens Budgets.
   - **Goals:** when there is more than one goal, a combined saved row, followed
     by up to three goals with 16 dp gaps and their due date; opens Goals.
   - **Assets and Liabilities:** the paired asset and liability tiles without
     descriptive hints, plus a net assets line (`assets − liabilities`); opens
     Assets.
   - **Subscriptions:** the monthly total and up to three upcoming charges with
     16 dp gaps and their next due date; the header shows the count and opens
     Recurring.
   - **Typography:** every card-tier tile uses at least `bodyMedium` (14 sp) for
     values, subtitles, captions, counters and legend rows, matching the category
     rows; only the Net worth hero keeps its smaller axis and date captions.
   - **Insights:** the first alert or advice message (a tonal preview row) and
     the four section counters; opens Insights.
6. **Every card-tier tile is a door:** its chevron and tap lead to the owning
   screen, so the Overview stays a dashboard and a launcher at once.

### 8.1a Insights screen

The Insights screen is a dedicated feed with four ordered sections, each a stack
of tonal message rows:

1. **Alerts** (`errorContainer`): the five local signals from ADR-0036.
2. **Advice** (`surfaceContainerHigh` / warning tone): the three generators.
3. **Motivation** (`primaryContainer`): completed and in-progress goals, budget
   and savings streaks, current-month budget headroom and net-worth growth.
4. **Forecasts** (`tertiaryContainer`): goal completion pace, month-end budget
   projection and recurring payments due in the next seven days.

Empty sections are hidden; a global empty state appears when nothing is active.
Every message is computed on read and stays on the device (ADR-0041).

### 8.1b Customizable Overview (block dashboard)

The Overview stays the capital dashboard from 8.1 but becomes a **reorderable
block stack** so the user decides what matters first (D-013, "simple by default,
depth for power users"):

- **Default layout** matches the current hierarchy (Hero → Capital Trio →
  Capital Profile → Cash Flow → Top Categories), so an untouched install looks
  exactly like today.
- **Available blocks:** Net Worth hero, Capital split (Works / Idle / Lost),
  Capital profile, Cash flow, Spending (ranked categories or donut),
  Investments, Budgets progress, Goals, Assets & liabilities, Subscriptions and
  Insights. The old separate donut block is merged into Spending; its legacy
  `donut` key is ignored on load.
- **Layout editor:** opened from **Settings ▸ Layouts ▸ Overview** or the
  Overview top-bar capsule's **Edit layout** action, it lists the blocks with the
  same icon as the tile, drag handles in Active and Inactive zones and a
  `Reset to default` action.
  Dragging a block between the zones shows or hides it with the same drag
  physics as the other layout editors, and the empty state points to
  **Settings ▸ Layouts**.
- **Persistence:** the order and visibility live in plaintext preferences
  (the ADR-0034 pattern), not in the encrypted database — it is UI chrome, not
  financial data.
- **Each block** is a self-contained composable plus a small state computation
  reusing the existing repositories; no block invents new money math.

### 8.2 Quick Add, Entry Form and Calculator Sheet (Hero Moment #2)

Daily transaction entry is optimized for one-handed speed and tactile pleasure:

1. **Connected Type Selector (`EntryTypeBar`):**
   - At the top of `EntryEditScreen`: a horizontal M3 Expressive connected
     segmented button bar (`Expense`, `Income`, `Split`, `Transfer`, `Refund`).
     All five types are always present, including while editing; switching an
     existing entry to `Transfer` converts it into a transfer on save.
   - Swiping left or right across the form switches to the next or previous
     type; the content below the bar slides in from the direction of the change.
   - Switching type plays `Feel.ToggleOn`, morphs the selected segment from
     `CornerSmall (8.dp)` to `CornerFull (CircleShape)` on `SpatialFast`, and
     keeps the entered amount. Tapping the active type does nothing.
   - `Split` is a first-class type: picking any other type turns it off.
2. **Hero Amount Trigger:**
   - The amount field is a prominent **Amount Card** (`displaySmall` Bold `tnum`
     with a currency badge) that opens the calculator on tap.
   - The currency badge is tinted by type: red for spending, green for income,
     violet for transfer and amber for a refund, at a dim alpha so it reads in
     both themes and with dynamic colour.
3. **Tonal fields (replacing raw `OutlinedButton + DropdownMenu`):**
   - Every field shares one shape: a thin label above and a
     `RoundedCornerShape(16.dp)` `surfaceContainer` row.
   - **Account, category and date** open bottom-sheet pickers; the date adds
     previous and next arrows in separate square shapes.
   - **Description** is multiline and sits below the date; **Payee**, the label
     input and the split-line note use the same tonal input. The split form's
     total is a non-clickable `HeroAmountCard` labelled `Total amount`, shown
     in the normal amount style without a grey overlay.
   - **Labels** sit under the add-label field, whose `+` is a square tonal
     button. While typing, existing labels appear in a floating autocomplete
     overlay anchored to the field (above it while the keyboard is open, below
     otherwise) without stealing focus or closing the keyboard; clicking a
     suggestion adds it as a chip immediately. A missing label is created
     immediately so it appears on Labels and in filters.
   - **Canonical field order (ADR-0064):** every money form starts with the
     amount — right after the type selector when one exists — before name,
     description, account or category: transaction (type → amount → account →
     category → date → description → payee → labels), refund (type → amount →
     Refund for → To account → date → description → payee → labels), transfer
     (type → Amount sent → From account → rate strip → Amount received → To
     account → date → description → payee → labels), budget (amount →
     category), goal (amount → name → currency → target date), recurring
     (type → amount → account → category → frequency → anchor date →
     description → active), account create (amount → name → type → currency →
     switches → icon), valuation (amount → account → date), goal contribution
     (amount → hint → date → note), adjust balance (amount) and the
     account-edit reference cash flow. Every amount opens the shared
     calculator: primary amounts through `HeroAmountCard`, secondary amounts
     (split lines, transfer destination, refund, reference cash flow) through
     `TonalAmountField`; no amount field uses the system decimal keyboard. The
     onboarding setup wizard is the only exception, as it runs before the shell
     hosts the calculator.
   - **Transfer rate strip:** both amount fields use `HeroAmountCard` sized
     alike. Below the sent amount sit From account and the full-width strip
     `| ⌄ [1 FROM = rate TO] ✕ |`; To account sits under the received amount.
     The arrow links the amounts by the editable rate field (auto-filled from
     stored rates when the accounts/date are chosen, then manually adjustable
     only here); the cross unlinks them and gives the sent badge the expense
     red and the received badge the income green, while the linked state keeps
     both badges transfer violet. Changing either amount recalculates the other
     when linked; same-currency transfers hide the rate window. Both account
     pickers show account balances, and transfer payee and labels are saved on
     both sides.
   - **Rate-backed currency pickers (ADR-0064):** the account-create and goal
     currency pickers offer only the base currency and currencies with a
     stored exchange rate (`pickableCurrencies`), with a hint pointing to
     Settings → Currency → Exchange rates. The Change base currency screen and
     the Add rate dialog keep the full ISO 4217 list because they are where
     new currencies are added. An edited goal keeps showing its stored
     currency even if the rate was later removed.
4. **Spring-driven Calculator Sheet:**
   - The sheet opens by morphing out of the dock: the panel scales up from the
     dock height with its bottom edge anchored at the dock while the dock fades
     out. The panel is frosted like the dock, without dimming the screen.
   - **1:1 drag:** the handle tracks the finger in absolute root coordinates
     between Compact and Expanded, so the resize never fights the moving handle.
     Pulling below Compact peels the sheet away with the same reveal as the tap
     close, controlled by the finger.
   - Confirming writes the value at once and then plays the close.
   - **Drag and fling:** the handle release hands to a spring seeded with the
     finger's velocity; a flick chooses the snap point before position (down
     from expanded collapses to compact, down from compact dismisses, up
     expands), and catching the handle mid-spring cancels the old animation.
     Reduced motion keeps tracking but skips the fling and bounce.
   - **Layout choices** live in **Settings ▸ Layouts ▸ Calculator**: digit rows
     in **Normal** order (`1 2 3` first) or **Reversed** (`7 8 9` first, the
     default) picked from a horizontal list of digit-only keypad schematic
     cards drawn in the app colors (not screenshots), the opening size **Smaller** (compact,
     default) or **Larger** (expanded), and **Auto-open on new transaction**.
     Every entry point uses the one `CalculatorHost`/`CalculatorOverlay` with
     the same settings, in-window or above an amount dialog. The panel trims its
     header to `96 dp` and uses `6 dp` row gaps, so both sizes clear the
     transaction card; the choices persist in plaintext `talex.calculator`
     preferences and travel in the settings export (ADR-0057).
   - **Keys:** the app font, a bolder weight, a backspace icon, `Feel.Tap` on
     every key, `Feel.Tick` on a caret tap, `Feel.Confirm` on `✓`, and
     `Feel.Reject` with a shake on an invalid expression.
5. **Top-bar actions capsule and dock confirmation:**
   - The shared `TalexActionsCapsule` keeps a `surfaceContainer` circle behind
     its three-dot button even when closed, so the closed and open states share
     the same grey backing; it grows a capsule from the right with a horizontal
     expand-and-fade, and the three-dot icon rotates `90°` counterclockwise into
     horizontal dots while open. It is used on the entry form, account detail
     and Overview. Tapping the button folds it back, tapping an action runs it
     and folds the capsule, and five quiet seconds collapse it automatically.
     Card overflow buttons (`TalexMoreMenuButton`) keep the same always-visible
     circular backing in `surfaceContainerHigh`.
   - Trailing top-bar actions use the shared `TalexTopBarActionButton`: a
     48 dp touch target with an `onSurfaceVariant` icon and 4 dp spacing.
     Only the rightmost action in a top bar paints the muted `surfaceContainer`
     circle, 46 dp inside that touch target, so its right edge always lines up
     with the content margin on every screen. Non-rightmost actions stay bare;
     when a conditional action is hidden, the circle moves to the new rightmost
     action.
   - On the entry form the capsule holds `Save`, the refund action when it
     applies and `Delete`.
   - Once the form holds a positive amount and a category (or a refund target or
     a transfer destination), the dock's centre `+` morphs into a confirmation
     check with a scale-and-fade. Tapping it saves the form, so a transaction can
     be completed without reaching the top bar.
   - Leaving a dirty form through the system back gesture or by switching to
     another screen from the dock, FAB menu or fan shows an **Unsaved changes**
     dialog with `Save`, `Discard` and `Cancel`: `Save` validates and saves then
     exits on success, `Discard` exits without saving, and `Cancel` stays on the
     form. A clean form exits without a prompt.

### 8.3 Unlock and Onboarding Wizard (Hero Moment #3)

- **Unlock screen:** centered brand mark / lock emblem, large expressive welcome
  title, passphrase field with reveal toggle, primary unlock pill, and an
  expressive biometric trigger button. Successful unlock plays `Feel.Confirm`; a
  wrong passphrase plays `Feel.Reject` and shakes the input horizontally with a
  damped spring.Respects full system bar and IME insets on API 26–35+.
- **No-prompt profiles:** only the demo profile never shows the unlock screen:
  it opens directly on cold start and after any background timeout (a neutral
  loading surface fills the brief decrypt gap). Real profiles always require
  the passphrase or biometric unlock; the `Skip passphrase` setting is gone,
  and any stale skip key from earlier versions is cleared on launch. Biometric
  unlock wraps the database key after setup and after every passphrase unlock,
  so a rotated or stale wrapped key repairs itself, and the setting stays
  enabled if a stale key has to be discarded (ADR-0062, ADR-0067).
- **Onboarding wizard:** 4-step progressive card flow (`Passphrase -> Base
  Currency -> First Account -> Starter Categories`) with an animated segmented
  progress pill at the top and a prominent "Explore Demo Profile" card on step 0
  (D-042).

### 8.4 Transactions, Accounts, Budgets, Goals, Assets and Analytics

- **Initial loading:** every data-backed screen keeps its loading surface
  invisible for the first 0.5 s and then fades it in over 0.5 s, so fast reads
  never flash an empty state or a spinner; the animation runs only on screen
  open.
- **Transactions (`EntriesScreen`):**
  - Transactions load in pages of 40 in date order; a footer spinner loads the
    next page when it scrolls into view (and auto-fills short filtered pages),
    so the full history is never loaded into memory at once. Other sort orders
    load the complete set once to keep the global order correct.
  - Expandable/frosted search and filter bar in the top app bar (search query +
    time, type, account, category, label and order pills, with Order last).
    Active pills and the selected row in a filter sheet use a muted primary
    tint; inactive pills stay neutral.
  - The order pill reads `Order: newest`, `Order: high to low`,
    `Order: accounts`, `Order: categories`, `Order: labels` and similar, with
    the second part in sentence case; the sort sheet drops the `Order:` prefix
    and capitalises the option itself (`Newest`, `Oldest`, `High to low`,
    `Low to high`, `Type`, `Accounts`, `Categories`, `Labels`, with Accounts
    before Categories).
  - Category, account and label filters are multi-select sheets with a header
    action on the title row that reads `Select all` and flips to `Deselect all`
    when every visible item is selected; each row has a checkbox and stays open
    while toggling. The category sheet carries the same Expenses/Income
    segmented switch as the calculator and reports pickers and keeps it fixed
    above the scrolling list. An empty selection shows every item.
  - Large filter and picker sheets open straight to their expanded state with a
    fixed title/header and a scrollable list, so long account, category,
    refund and label lists scroll down smoothly without the sheet jumping.
  - Tapping a label on the Labels screen opens Transactions with the filter bar
    open and only that label selected; the label filter pill shows it as active
    and can be cleared from the sheet or the empty-state Clear action.
  - The time sheet offers All time, This week, This month, This year, Custom
    period (start and end date pickers) and Single day (one date picker); the
    pill shows the chosen range or day.
  - Transactions are grouped by calendar date into **segmented card stacks**
    (`2.dp` gap between entries of the same day, `16.dp` between days) with a
    sticky or bold date header and daily net total.
  - Each row shows a category icon tile (`40.dp`, the category's colour and
    assigned icon), description + category/account/labels subtitle, and
    right-aligned signed amount (`tnum`, emerald/primary for income, `onSurface`
    for expense, muted badge for transfer and refund).
  - The entry form label field autocompletes existing labels as you type
    (prefix matches first) in a floating overlay anchored to the field, above
    it while the keyboard is open and below otherwise, without stealing focus
    or closing the keyboard; clicking a suggestion adds it as a chip
    immediately. Adding a label that does not exist yet creates it in the label
    store immediately, so it appears on the Labels screen and in label filters
    without waiting for the entry to be saved. The form preserves the observed
    label suggestions and category colours while its initial data loads.
- **Accounts & Assets (`AccountsScreen`, `AssetsScreen`, `AccountDetailScreen`):**
  - The Accounts screen opens with a gradient **Total balance** hero tile
    (28 dp shape, tonal gradient, no chart): the base-currency sum of non-archived
    accounts with **Total balance** enabled. Its **Choose** button opens a
    checkable bottom sheet of non-archived accounts with a `Select all` /
    `Deselect all` header action; each toggle updates the flag and the sum
    immediately. The tile also shows how many of the eligible accounts are
    included.
  - Account, category and label edit dialogs show the current icon in a compact
    icon field with a pencil button; tapping it opens a separate grouped icon
    sheet with Material Outlined icons (no inline grid in the dialog).
  - Account create and edit dialogs carry two switches with short hints:
    **Total balance** (only the Accounts screen Total balance) and **Analytics
    balance** (every metric and analytical view: Net worth, Capital split,
    Capital profile, Investments, Assets and liabilities, trending, cash flow,
    spending, budgets, insights, Analytics, Reports and Insights). Both default
    to on; archived accounts are always excluded from both metrics while their
    flags are kept (ADR-0060, ADR-0063).
  - Grouped by role/type into segmented stacks with group subtotals.
  - Each account row shows a type icon (checking, savings, cash, card, investment,
    loan, property, vehicle, other), derived from the account type — no extra data.
  - The account type is chosen in the same draggable bottom sheet as categories,
    both when creating and when editing an account.
  - `AccountDetailScreen` uses a large top bar with the account name and one
    three-dot action capsule (Edit, Adjust balance, Archive, Delete) on the same
    row, so no action appears twice. Like every dedicated screen, it has no
    back-arrow button; the system back gesture returns. The balance sits in a gradient hero card with type, currency
    and archived chips. The ledger history is grouped by day into the same
    segmented stacks as the Transactions screen, with date headers, a daily net
    and a tap that opens the entry or transfer editor; valuation accounts show
    their valuation history in the same rows.
- **Budgets & Goals (`BudgetsScreen`, `GoalsScreen`, `GoalDetailScreen`):**
  - Shared month stepper from Overview (`TalexMonthStepper` / `TalexMonthPickerDialog`)
    shown permanently on Budgets and Category Reports: square previous/next
    buttons around the month label and a year/month grid dialog; future months are
    disabled.
  - Rounded thick progress bars (`12.dp` height, `CircleShape` track and indicator
    with `4.dp` gap) that animate fill width via `SpatialDefault`. Over-budget
    bars shift to `error` with an explicit `+X over` badge.
- **Analytics & Category Reports (`AnalyticsScreen`, `CategoryReportsScreen`,
  `RecurringScreen`):**
  - Shared `PeriodSelector` (`Month / Year / Custom`); Category Reports uses the
    always-visible Overview month stepper instead.
  - The Accounts Total balance hero and the Assets net worth card share
    `BalanceHeroCard`: the same gradient, border, autosized amount and title row;
    the Total balance choose action is a circular tonal button with an eye icon
    only, and account-type subtotals convert mixed currencies to the base currency
    instead of disappearing.
  - Each chart lives in a `20.dp` tonal container with a bold metric headline
    (`displaySmall` `tnum`, Tomato Stats style) above the Canvas chart, a legend
    with `"tnum"` values, and accessible TalkBack summaries.
  - The category donut, its legend dots and its share bars all use each
    category's own colour, so the screen matches the transaction list.
  - Category Reports rows carry the same category-tint 36 dp icon tile (icon or
    colour dot), name, amount, transaction count, slim category-colour share bar
    and share percentage; the detail view adds the category tile to its header
    and paints the monthly series bars with the category colour and a share
    percentage. All Reports text is at least `bodyMedium` (14 sp), matching the
    capital risk rows.
  - Analytics, Category reports, Insights, Budgets progress, the Overview
    capital metrics (net worth, capital split, capital profile, investments,
    assets, trend) and flow/spending statistics use only non-archived accounts
    with **Analytics balance** enabled. The Accounts list and Transactions keep
    every account for management and history; Total balance is a separate
    selection that affects only the Accounts Total balance tile (ADR-0063). The
    Assets screen lists only analytics-included accounts, while its add-valuation
    picker still offers every non-archived valuation account.
- **List sorting (ADR-0058):**
  - Transactions, accounts, categories, goals, budgets and recurring rules keep
    their screen-specific option sets and persisted keys; transactions use the
    filter sheet's sort section, the others the shared sort menu.
  - Every comparator is deterministic (final tie-breaker by id), uses a
    locale-aware case-insensitive `Collator` for names with blank values last,
    and compares money in the active base currency using stored rates; a
    missing rate places that item last.
  - Transactions sort date groups newest/oldest, amounts by base-currency
    magnitude, type in the canonical income/expense/transfer/refund order,
    account or full category path by display name (split lines included,
    uncategorised last), and labels by locale-aware label name with unlabelled
    entries last; multiple labels order by their sorted joined names. Accounts
    keep their type-group order and sort by name or base-currency balance inside
    each group. Categories keep Expense/Income
    and parent groups; sorting orders parents and children, and unnecessary
    first promotes a parent group when the parent or any child is marked.
    Budgets sort by base-currency spent, progress or remaining; goals by exact
    progress ratio or target date with undated last; recurring rules put active
    items first, then next due date, and amount sorts by base-currency
    magnitude. Filters and pickers reuse the same name comparator.

### 8.5 Settings and Appearance (Tomato Architecture)

Settings is a clean two-level navigation tree instead of a single crowded scroll
view:

1. **Main Settings Hub (`SettingsScreen`):**
   - Large expressive title `Settings`.
   - If the active profile is the **Demo profile**, a highlighted top card offers
     one-tap `Convert to real profile` or `Delete demo profile`.
   - Three segmented groups (`2.dp` intra-group gap, `14.dp` inter-group spacing):
     - **Group 1 – Experience & Finance:**
       - **Appearance** (*Theme, Dynamic color, Pure black, Blur, Font, Haptics*) -> opens `AppearanceSettingsScreen`.
       - **Layouts** (*Overview, navigation, fan and calculator*, house icon) -> opens `LayoutsSettingsScreen`, which lists **Overview** (`OverviewLayoutScreen`, house icon), **Navigation** (`NavigationSettingsScreen`), **Quick-add fan** (`FanSettingsScreen`) and **Calculator** (`CalculatorSettingsScreen`).
       - **Currency & Rates** (*Base currency, Exchange rates, Auto-refresh*) -> opens `RatesScreen` / `ChangeBaseCurrencyScreen`.
       - **Categories** (*Create, edit, unnecessary flag, archive*) -> opens `CategoriesScreen`.
       - **Labels** (*Rename and delete labels*) -> opens `LabelsScreen`; tapping
         a label opens Transactions filtered to that label with the filter bar
         already open.
     - **Group 2 – Protection & Insights:**
       - **Security & Privacy** (*Master passphrase, Biometric unlock, Auto-lock timeout, Hide amounts, Allow screenshots*) -> opens `SecuritySettingsScreen`.
       - **Alerts & Insights** (*Proactive signals and thresholds*) -> opens `InsightsSettingsScreen`.
       - **Backup & Portability** (*Encrypted `.talex` snapshot, Restore, CSV import/export*) -> opens `BackupSettingsScreen`.
     - **Group 3 – System:**
       - **Language** (*System, English, Українська*).
       - **About Talex** (*Version, GPL-3.0 license, Offline privacy guarantee*).
2. **Appearance Screen (`AppearanceSettingsScreen`):**
   - `TalexLargeTopBar` with title `Appearance` and subtitle `Settings` on the
     same row as any trailing actions, level with the three-dot capsule; there
     is no back-arrow button, and the compact header lets the content start
     higher. The system back gesture returns to Settings on every settings
     sub-screen, account detail, goal detail, reports detail, base currency,
     entry form and transaction search; transaction search closes through the
     system back handler or the rotating close button in the search pill.
   - Grouped into four labelled sections, in order: **Colors**, **Effects**,
     **Interface**, **Motion**, using the shared `SettingsSection` heading
     (`titleLarge`, `onSurface`) that every settings sub-screen uses.
     - **Colors:** theme mode (3-segment connected pill picker `System`, `Light`,
       `Dark`), the color scheme seed swatches (with a `Dynamic` pill first when
       supported, followed by the 10 curated tonal seeds), the dynamic color
       switch, and the black theme (AMOLED) switch.
     - **Effects:** frosted blur switch with its automatic strength and opacity
       sliders.
     - **Interface:** font family (4-option connected pill/chip selector
       `Expressive`, `Jakarta`, `Manrope`, `System`) and density
       (`Comfy`, `Cozy`, `Compact`).
     - **Motion:** an animation speed slider with six stops (`0.75x`, `1x`,
       `1.25x`, `1.5x`, `2x`, `2.5x`, default `1x`) that scales every Compose
       animation in the app through the window's `MotionDurationScale`, including
       the staggered appearance delays of the quick-add fan tiles and FAB speed-dial
       items, while keeping the system animator duration scale (and its zero)
       intact. The calculator caret blink is real-time and ignores the speed.
       The haptic feedback switch is in the same section.

- **Layout editor counters and rows:** the Overview, Navigation and Quick-add
  fan editors share one scaffold and row geometry: a `Layouts` subtitle, one
  short `Drag the handle to reorder...` hint, rounded group shapes, the same
  section headers, empty rows and drag handle, and a `Reset to default` button
  with the same top gap. The 48 dp count pill fixes the trailing axis so every
  row handle centers under it, including two-digit and `count/limit` pills. In
  Fan both Sectors and Available carry handles and drag between them; an empty
  Available list shows a placeholder, and every drop rebuilds the canonical slot
  list so the placeholder returns and the last type can be dragged back out.
  Every zone header shows a `LayoutCountBadge`: Dock shows `count/3`, FAB and
  Hidden show plain counts; Fan Sectors shows `count/5` and Available shows the
  remaining count; Overview Active and Inactive show plain counts. Trying to
  push past a limit returns the extra item to another zone (or keeps a Fan
  sector in place below two), plays `Feel.Reject`, and lights the counter red
  once before fading out while shaking it horizontally with a damped decay.
  Navigation opens directly on the persisted order instead of flashing the
  default order.
- **Settings sub-screens** follow the same pattern: the shared `SettingsSection`
  heading groups each screen into labelled sections (Layouts: Overview,
  Navigation, Quick-add fan, Calculator; Calculator: Keypad, Behaviour;
  Security: Access, Privacy; Insights: Feed, Thresholds; Backup: Encrypted
  backup, CSV export and import, Danger zone; Currency: Currency; Language:
  Interface language; About: App, Developer, Support), and every card title is
  `titleMedium` with a `bodySmall` hint, matching the Appearance screen.

### 8.6 Backup and export

One polished `Backup & Portability` surface replaces scattered actions, in the
same segmented style as the rest of Settings:

- **Encrypted snapshot (`.talex`):** the complete-database backup and restore
  (ADR-0028), presented first as a tonal card with a lock badge and two wide
  actions: the filled `Export backup` and the outlined `Restore backup`.
- **CSV:** one dataset list with an export and an import action per row, in a
  tight segmented stack: budgets, goals (targets and contributions in one file),
  transactions, accounts, categories, labels and the shortened `App settings`
  row (ADR-0047, ADR-0052, ADR-0066). Each row carries a leading dataset icon and
  two tonal action buttons. The transaction file keeps its interactive column
  mapping and preview; the other datasets validate the whole file, upsert by id
  and show an import report with skipped rows. A clear plaintext warning sits
  above the list.
- **Danger zone:** a red tonal `Delete all data` button opens a dialog with a
  warning badge on `errorContainer`, three slide-to-confirm rows and a
  press-and-hold confirmation (ADR-0065, superseding ADR-0053). Releasing a
  slide in the middle springs the handle back to the start; completing one
  plays `Feel.Confirm`. The red track fill sits inside the same height and
  margins as the round handle and reaches its trailing edge; the handle itself
  gains red saturation with progress instead of a partial fill. The final
  button reads `Delete all data (Hold)` and shows a horizontal fill over five
  seconds while held with rising haptic intensity; its icon and label switch
  contrast exactly where the fill passes beneath them, so the text stays
  readable over both backgrounds. Releasing early resets the timer and fill;
  the wipe runs only after the fill completes, and closing the dialog clears
  all confirmations.

### 8.7 Feedback and undo

- **Deletion undo:** deleting a transaction, a transfer, an account, a category,
  a tag, a goal or a recurring rule shows a snackbar above the dock with an
  `Undo` action. It is app-level, so it survives the entry form closing, and it
  restores the removed data (a soft-deleted entry or a re-inserted snapshot).
- **Snackbar:** a tonal card at the dialog width, swipe-dismissible, with a thin
  timer bar on its bottom edge. A new message replaces the current one instead
  of queuing behind it. It sits a fixed gap above the dock while the dock is
  visible and follows the dock down when a scroll hides it, so its bottom offset
  splits between the dock height and the navigation bar inset.
- **Calculator window:** the calculator floats above every dialog in an opaque
  `surfaceContainerHigh` panel, matching the regular overlay; when it opens,
  the dialog lifts by the covered part of its height (capped to free space) so
  the calculator never hides its content.

---

## 9. Accessibility and Adaptive Layout Requirements

Accessibility is a release requirement (Phase 7.7):

1. **Touch targets:** every interactive control has a minimum hit target of
   `48.dp × 48.dp` (`Modifier.minimumInteractiveComponentSize()`).
2. **Contrast:** all text and essential icons meet WCAG AA (`4.5:1` for small
   text, `3:1` for large text and active UI boundaries) across Light, Dark and
   Pure Black (AMOLED) themes.
3. **TalkBack and Amount Privacy (`LocalAmountsHidden`):**
   - When `amountsHidden` is active, `formatMoney` masks the visual string
     (`*****`) **and** replaces the accessibility `contentDescription` with a
     localized `"Amount hidden"` label so TalkBack never speaks hidden balances
     aloud.
   - Canvas charts (Overview sparkline, Analytics bar/line/donut charts) expose a
     concise `semantics { contentDescription = ... }` summary of the period and
     range (or `"Chart hidden"` when amounts are masked).
   - The two-island dock and `=FABs` speed-dial expose explicit `Role.Tab` /
     `Role.Button` semantics and an `onClick` accessibility action so screen-reader
     users can open and activate every overflow destination without drag gestures.
4. **Font scaling and edge-to-edge:**
   - Every screen respects system font scaling up to `200%` without clipping sums
     or button labels (using `maxLines` with `TextAutoSize` on Hero amounts or
     responsive wrapping on rows).
   - Edge-to-edge system bar insets (`statusBars`, `navigationBars`, `ime`,
     `displayCutout`) are respected on all screens, including `SetupScreen` and
     `UnlockScreen` on Android 15+ (API 35+).
   - Scrollable lists add bottom content padding (`104.dp`) so the last item is
     never obscured by the floating dock.
