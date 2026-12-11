# ADR-0051 – The fan boundary is the dock row's top edge

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** project owner
- **Related questions:** none open

## Context

[ADR-0050](0050-dock-gesture-machine.md) opened the quick-add fan on an upward
pull measured from the plus: `18 dp` when the pull was vertical-dominant, or
`36 dp` when it was not. On the device that made the transition from a dock tab
swipe into the fan impossible: after the finger leaves the plus and enters the
pill's top area, the plus is no longer hovered, so neither threshold can fire
before the finger is already above the dock. The transition back worked, but
only downward, and the slot highlight did not resume.

Two surfaces meet on one touch. The thresholds were a proxy for the real
boundary and could not express "this finger is now in the fan".

## Decision

- **One boundary.** The dock row owns the space up to its top edge; the fan owns
  the space above it. Any non-FAB dock gesture that leaves the row upward by
  `2 dp` opens the fan; a fan gesture that drops `10 dp` back below that edge
  closes it. The gap between the two values is the hysteresis band that stops a
  finger on the boundary from flickering between the surfaces.
- **Both directions are continuous.** A tab swipe that slides up becomes the
  fan without lifting the finger, and a fan that slides back down becomes the
  slot drag again: the highlight follows the finger and a release selects the
  slot under it. Dropping onto the plus keeps the tap action.
- **Fast flick.** A vertical-dominant `18 dp` pull from the plus still opens the
  fan before the finger reaches the edge, so a quick flick keeps its speed.
- **No fan from the speed-dial.** A gesture that started on the `=FABs` island
  never opens the fan; the row boundary rule applies only to pill gestures.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the `18`/`36 dp` pull thresholds | They are invisible, and once the finger leaves the plus they can never fire, so the swipe-to-fan transition is dead. |
| Axis locking on the first movement | The owner's flow explicitly moves from horizontal to vertical mid-gesture; a lock would force lifting the finger. |
| A separate "fan mode" entered only from the plus | Breaks the one continuous touch and the "slide back down to pick a tab" behaviour. |
| Give the fan its own separate touch layer above the dock | A sibling layer would steal the drag and make the reverse transition impossible. |

## Consequences

- **Positive:** the two surfaces flow into each other in both directions, the
  fan is discoverable from a tab swipe, and the slot highlight resumes without a
  lift.
- **Negative:** the row edge is a real trigger boundary, so the fan opens as
  soon as a finger rises `2 dp` above the dock; the `10 dp` return keeps it from
  flickering.
- **Follow-up:** `product/ux.md` 7.5 states the boundary rule; ADR-0050 keeps its
  machine decision and its fan-entry thresholds are superseded here.

## Review

Revisit if the boundary triggers the fan during an ordinary tab swipe, or if the
dock geometry changes so that the row edge is no longer the fan's lower edge.
