# ADR-0039 – Expressive design system, frosted blur and floating dock

- **Status:** Accepted; font choice superseded by [ADR-0040](0040-font-family-outfit.md)
- **Date:** 2026-11-28
- **Deciders:** project owner
- **Related questions:** –

## Context

Phases 1 to 6 built the complete functional surface of Talex on default Material 3
components: a full-width flat bottom bar, a modal bottom sheet for the More menu,
standard `TopAppBar` headers, plain cards and `OutlinedButton` dropdown pickers.
Phase 7 turns that surface into a cohesive, tactile interface.

Reference analysis across nine open-source apps used by the owner (Metrolist,
ClearPDF/Artefact, OpenNutriTracker, Morphe Manager, Animite, Traffic Light,
Mihon, Dantotsu and Tomato) plus the owner's `idle-android` prototype established
the target qualities:

- Material 3 Expressive hierarchy, segmented containment, shape tension and
  spring physics;
- frosted matte blur under floating navigation chrome and top bars (with liquid
  glass reserved as a post-release evolution);
- a floating two-island bottom dock (`[( #Page  #  (+)  # )]  [ = ]`) that
  auto-hides on downward scroll, expands only the active destination label,
  supports drag-to-select across slots, and pairs with a hold-and-slide or tap
  drop-up FAB speed-dial on the right;
- a rich haptic vocabulary and configurable appearance (theme mode, Material You
  dynamic color, custom seed palette, Pure Black AMOLED dark mode, frosted blur
  toggle, haptic toggle and selectable font families with role-based weights).

Real-time frosted blur behind scrolling Compose content requires capturing and
blurring the underlying layer; `dev.chrisbanes.haze` (Apache-2.0) is the
established Compose library used by Traffic Light and Morphe Manager and is
compatible with GPL-3.0 (D-029).

## Decision

1. **Expressive theme and appearance preferences.** Talex adopts Material 3
   Expressive tokens and tactics (`docs/product/ux.md`). Appearance settings are
   stored in plaintext `SharedPreferences` alongside the existing navigation and
   lock preferences so they apply before database unlock:
   - Theme mode: System, Light, Dark.
   - Dynamic color (Material You on Android 12+) or a user-chosen seed color
     from a curated tonal palette.
   - Pure Black (AMOLED) toggle for dark theme (`background` and `surface` pinned
     to `#000000`, containers stepped cleanly in dark tones).
   - Frosted blur toggle (default on; falls back to an opaque tonal surface when
     disabled or unsupported).
   - Haptic feedback toggle (default on).
   - Font family choice: **Google Sans Flex** (default expressive variable font),
     **Plus Jakarta Sans**, **Manrope**, and **System Sans**, bundled in
     `res/font/` under OFL-1.1 / Apache-2.0 licenses, with role-specific weights
     and `tnum` (tabular numerals) enforced on all monetary amounts.
2. **Frosted matte blur via `dev.chrisbanes.haze`.** We add `dev.chrisbanes.haze`
   (Apache-2.0) to `:app`. Content roots register as `hazeSource`; the floating
   bottom dock, the drop-up FAB speed-dial items and the top app bar apply
   frosted blur with a translucent tonal tint and a `1.dp` rim border
   (`outline.copy(alpha = 0.25f..0.45f)`).
3. **Two-island floating navigation dock.** The bottom bar (D-039, ADR-0034) is
   rendered as two floating frosted islands above the navigation bar inset:
   - **Left pill island `[( #Page  #  (+)  # )]`:** holds the three configurable
     page slots around a circular contrast `+` quick-add button. Only the active
     slot displays its icon and text label inside an active pill indicator;
     inactive slots show their icon only. Pressing and dragging horizontally
     across the pill stretches and slides the active indicator between slots with
     spring physics and haptic ticks.
   - **Right FAB island `[ = ]`:** a separate floating button to the right of the
     main pill. When an overflow destination is active, it displays that
     destination's icon; when opened, it rotates 90 degrees into a close icon
     and unfolds a vertical frosted speed-dial menu (`=FABs`) with staggered
     spring entrance. It supports both a simple tap (open, then tap an item) and
     a single-gesture hold-and-slide (press, slide up across items with magnetic
     hover enlargement and haptic ticks, release to navigate).
   - **Scroll behavior:** the entire floating dock slides and scales down out of
     view when scrolling down a list, and springs back on upward scroll.
4. **Motion and haptic engines.** All geometric animations use spatial springs
   (balanced M3 Expressive profile by default; calm fallback when system
   animator scale is disabled; future presets documented for post-release). All
   opacity and color animations use non-bouncing effects springs (`dampingRatio =
   1.0f`). A unified `TalexHaptics` engine provides semantic feedback (`Tap`,
   `Press`, `Tick`, `ToggleOn`, `ToggleOff`, `Confirm`, `Reject`, `Rise`, `Fall`)
   using Android `VibrationEffect.Composition` primitives with view fallbacks and
   throttling.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the full-width flat bottom bar and modal More sheet | Lacks the spatial depth, one-handed speed-dial flow and M3 Expressive feel of the reference apps. |
| Put the overflow `=` button inside the main pill | Separating `[ = ]` as a right-hand island (as in Metrolist and Idle) gives a distinct thumb anchor for the hold-and-slide speed-dial gesture and keeps the main pill balanced around `(+)` (`2 slots + (+) + 1 slot`). |
| Hand-roll blur without `haze` | Android's raw `Modifier.blur` blurs the composable itself rather than the background scrolling underneath it; `haze` solves cross-API backdrop blurring cleanly under Apache-2.0. |
| Expose multiple motion presets in Settings now | Increases testing surface before release; shipping one tuned Expressive profile now (with `Calm` for reduced motion) and reserving custom physics presets for post-release keeps Phase 7 focused. |

## Consequences

- **Positive:** Talex gains a distinct, cohesive visual and tactile identity
  combining the strongest patterns of the nine reference apps; one-handed
  navigation becomes faster via drag-to-select and the hold-and-slide FAB menu;
  settings, cards and typography follow strict, reusable tokens.
- **Negative:** adds one UI dependency (`dev.chrisbanes.haze`) and bundled font
  assets (~1–2 MB in the APK); custom gesture handling on the dock requires
  careful accessibility (`Semantics`) and hit-testing tests.
- **Follow-up:** `docs/product/ux.md` is expanded into the complete UX/UI design
  specification; `docs/roadmap.md` Phase 7 is broken into concrete implementation
  workstreams.

## Review

Revisit when post-release work adds refractive liquid-glass shaders on top of the
frosted blur layer or introduces user-selectable motion physics presets.
