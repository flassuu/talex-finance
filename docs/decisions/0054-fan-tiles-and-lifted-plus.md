# ADR-0054 – Fan tiles anchor on a lifted plus

- **Status:** Accepted; tile geometry and lift motion superseded by [ADR-0055](0055-fan-tiles-and-finger-lift.md)
- **Date:** 2026-12-15
- **Deciders:** project owner
- **Related questions:** none open

## Context

The quick-add fan (ADR-0046, ADR-0051) was a half-ring of flat wedges drawn
above the dock, with the dock's static plus left in place and the ring centred
on the dock's top edge. The owner asked for the reference design: large rounded
glass tiles with a coloured rim, an icon badge and a bold label, radiating from
the plus itself, with the plus lifting to the ring's centre while the dock below
does not move. The ring also had a fixed `176 dp` radius that did not follow the
screen or the app's standard tile width, and labels could not adapt to five
sectors or long translations.

The entry form exposed a related problem: opening it kept the last section
highlighted in the dock, even though the plus is the screen's action there.

## Decision

- **Lifted plus.** Opening the fan lifts the centre button out of the dock to
  the ring's centre at the dock's top edge; the dock keeps its layout and hides
  its own copy of the button for that span. The lifted button is a separate
  visual layer above the dock, so the dock never reflows. One shared animated
  progress drives both the ring reveal and the lift with the M3 spatial spring;
  closing returns the button to its dock position with the same motion. Reduced
  motion swaps the spring for a short tween.
- **Ring size.** The outer radius is the standard content half-width (the screen
  minus its `16 dp` side margins), capped by the space above the dock, and the
  fan shares the type colour palette already in use. The geometry follows the
  sector count.
- **Tiles.** Each sector is a rounded annular tile with a small angular gap,
  drawn as frosted glass tinted with its type accent and an accent rim that turns
  white on hover. The icon sits in a round badge tinted from the accent and the
  bold label sits below it, kept horizontal; the label steps down in font size
  when the slice is too narrow.
- **Entry form focus.** While the transaction form is open, the dock highlights
  no section, shows no slot label and the plus is the focused, enlarged control;
  the FAB island falls back to its neutral icon. Leaving the form restores the
  previous section highlight.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the fixed `176 dp` ring | It ignored the screen width and the app's tile margins. |
| Translate the real dock button in place | The button would be clipped or covered by the dock's own layer; a separate overlay keeps the dock untouched. |
| Keep the plus stationary and draw the ring around the dock edge | Does not match the reference and the ring ends up hidden behind the pill. |
| Rotate labels along the slice | Worse readability and inconsistent with the rest of the app. |
| Highlight the previous section on the entry form | The plus is the action there; a section highlight competes with it. |

## Consequences

- **Positive:** the ring matches the app's width and palette, the plus is the
  clear anchor, the two motions are one continuous animation, and the entry form
  has a single focused action in the dock.
- **Negative:** the lifted button is a second visual layer that must stay in sync
  with the measured dock button; the shared progress and the `plusLifted` span
  are the contract that keeps them together.
- **Follow-up:** `product/ux.md` 7.1 and 7.5 describe the ring, the lift and the
  entry-form focus; the gesture geometry already anchors on the lifted centre.

## Review

Revisit if the dock layout changes so its button centre is no longer the lift
origin, or if the fan gains a non-radial arrangement.
