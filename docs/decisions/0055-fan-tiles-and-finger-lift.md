# ADR-0055 – Fan tiles follow the finger with a constant gap

- **Status:** Accepted; form lock superseded by [ADR-0056](0056-dock-enabled-on-form.md)
- **Date:** 2026-12-15
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0054 gave the fan rounded tiles and a lifted plus, but three things did not
hold on the device:

- the tiles used an angular gap and quadratic corners, which made two-sector
  tiles look lopsided and left the gap narrow near the centre and wide at the
  rim;
- the label width was measured at the tile's mid radius, not at the radius where
  the label is drawn, so five sectors pushed the text out of the narrow inner
  part of the slice;
- the lifted button was played by a fixed animation instead of being pulled by
  the finger, and the dock could still be swiped on the transaction form.

## Decision

- **Constant gap.** Each tile is bounded by the inner and outer arcs and by two
  straight edges parallel to its slice's radial edges, inset by half of a `6 dp`
  gap. Neighbours keep the same perpendicular gap everywhere, and the ring is
  centred half a gap above the dock's top edge so the tiles end one gap above the
  dock. The four corners are exact fillets computed in `FanGeometry.tileOutline`,
  clamped for narrow slices, sampled into a plain polygon that is unit-tested.
- **Finger-driven lift.** The lifted button follows the finger's height between
  the dock button and the ring centre through a spring, so it trails the finger
  instead of being played; the ring reveal stays a separate spring on the fan
  state. The button detaches at the dock boundary with a dedicated `Detach`
  haptic. Releasing, selecting or cancelling returns the button to the dock.
- **Labels fit their slice.** The tile block sits at 62% of the band and the
  label's width is measured at the label's own radius; the font steps down to
  9 sp before ellipsis, so five sectors and long translations stay inside.
- **Form lock.** On the transaction form the dock drag and the fan are disabled:
  taps keep their meaning (the plus saves or opens the calculator, a slot opens
  its screen) but a swipe cannot navigate away from an unsaved entry.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep angular gaps and quadratic corners | The gap scales with radius and the corner cuts looked wrong on 2 and 5 slices. |
| Keep the fixed open/close animation for the plus | The owner asked for a physical button that follows and detaches with the finger. |
| Hide overflowing labels on 5 sectors | Loses the type name exactly where the slices are the most ambiguous. |
| Lock the whole dock on the form | The plus has to stay tappable to save; only drags are blocked. |

## Consequences

- **Positive:** even spacing at every radius, clean rounded tiles for 2–5
  sectors, labels stay inside their slice, the button feels attached to the
  finger, and the form cannot be swiped away.
- **Negative:** the tile outline is sampled rather than true arc primitives, and
  the lift depends on the adapter feeding the finger height into the shared
  progress.
- **Follow-up:** `product/ux.md` §6 (`Detach`), 7.1 and 7.5 describe the model;
  `FanGeometryTest` covers the outlines and `DockGestureMachineTest` the lock.

## Review

Revisit if the fan gains a non-radial layout or if the lift origin stops being
the dock's button centre.
