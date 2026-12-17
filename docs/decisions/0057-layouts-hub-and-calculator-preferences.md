# ADR-0057 – Layouts hub and calculator preferences

- **Status:** Accepted
- **Date:** 2026-12-16
- **Deciders:** project owner
- **Related questions:** none open

## Context

Settings had two appearance-adjacent entries, Navigation and Quick-add fan,
next to Appearance, while the Overview layout editor sat behind a top-bar pencil
on the Overview itself and the calculator had no user choices. Those layout
surfaces are all presentation chrome and are easier to find in one place.

## Decision

- **Layouts hub:** Settings gets one **Layouts** entry that opens a sub-screen
  listing Overview layout, Navigation, Quick-add fan and Calculator. The
  Overview top bar drops its edit action; the editor and empty-state hint point
  to Settings ▸ Layouts. Navigation and Quick-add fan leave the Settings hub.
- **Calculator preferences:** the calculator keeps per-user choices in the
  plaintext `talex.calculator` SharedPreferences file, next to the other layout
  preferences and included in the settings-and-preferences export:
  - digit rows in **Normal** (`1 2 3` first) or **Reversed** (`7 8 9` first,
    the shipped default);
  - opening size **Smaller** (compact) or **Larger** (expanded), default
    Smaller; dragging still switches freely;
  - **Auto-open on new transaction**, off by default, opens the calculator when
    a new non-split entry form becomes ready; editing an existing entry does
    not auto-open.
- **Calculator panel:** one `CalculatorHost` renders the shared overlay at every
  entry point (in-window or above an amount dialog) with the same settings. Its
  header is 96 dp with 6 dp key-row gaps so both sizes clear the transaction
  card; the digit layout picker is a horizontal list of digit-only keypad
  schematic cards. The layout editors share one count badge component, with
  limits shown as `count/limit` and a one-shot red flash with a damped
  horizontal shake when the user tries to exceed one. The handle's release velocity chooses the snap point before drag position,
  seeded into the spring, and catching the handle cancels the previous
  animation. Reduced motion keeps tracking but skips the fling and bounce; the
  caret blink runs in real time independent of the animation speed.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep Navigation and Quick-add fan as top-level Settings rows | Three overlapping layout entries scattered around Appearance make the hierarchy noisy. |
| Store calculator preferences in the encrypted database | They are UI chrome with no financial data; plaintext preferences are available before unlock and follow ADR-0034. |
| Reuse Appearance preferences for calculator options | Keeps unrelated scopes mixed and makes the settings export harder to reason about. |
| Keep the Overview pencil and add Layouts as a duplicate path | Two entry points for one editor invite drift and clutter the Overview top bar. |

## Consequences

- **Positive:** one discoverable place for all layout editors; calculator
  choices persist, export and import with the rest of the UI preferences.
- **Negative:** one more settings screen and one more plaintext preferences
  scope to keep in the export allow-list; removing the Overview pencil adds one
  navigation step to the editor.
- **Follow-up:** update `product/ux.md` 7.1, 7.5, 8.1b, 8.2 and 8.5 when layout
  or calculator choices change.

## Review

Revisit if per-account calculator settings, keypad haptics or a real-time theme
preference sync are proposed.
