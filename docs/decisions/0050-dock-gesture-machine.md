# ADR-0050 – One dock gesture state machine

- **Status:** Accepted; fan entry and exit superseded by [ADR-0051](0051-fan-dock-boundary.md)
- **Date:** 2026-12-11
- **Deciders:** project owner
- **Related questions:** none open

## Context

The floating dock owns four gesture surfaces at once: the pill slots, the centre
`+`, the quick-add fan and the `=FABs` speed-dial. Since Phase 7 the decision
logic lived in one imperative pointer loop in `ui/navigation/TalexDock.kt`, with
a second tap detector on the FAB island. That arrangement produced several
drifts from the written flow:

- the fan could open from an upward drift while a horizontal tab swipe passed
  over the `+`, because the plus-entry branch lacked the vertical check the
  start branch had;
- the fan release semantics diverged from [ADR-0046](0046-quick-add-fan.md): the
  dead zone and the outside of the ring did nothing, and a sector played `Tap`
  instead of `Confirm`;
- `decidePlusRelease` and the `FabMenuState` layout/hit-testing were written and
  unit-tested but never called, so the tests guarded dead code;
- the FAB had two competing handlers, so a plain long-press opened the menu and
  the parent handler closed it on release;
- the fan and the speed-dial never played the rising `cascade` the haptic
  vocabulary reserves for them.

The quick-add sheet was removed in 0.9.1, but ADR-0046 still describes a
long-press that opens it, so the accepted text no longer matches the product.

## Decision

- **One machine.** All dock gesture decisions move into a pure
  `DockGestureMachine` (`ui/navigation/DockGestureMachine.kt`). It consumes
  resolved pointer facts (`DockPoint`) and emits `DockEffect`s; the composer
  adapter only resolves the measured geometry, runs the platform hold timer and
  applies the effects. No Compose or Android types cross the machine boundary,
  so every transition is unit-tested.
- **Fan entry.** The fan opens on an upward pull of at least `18 dp` from the
  plus, either from a touch that started on the plus or after the finger enters
  the plus during a drag, when the pull is vertical-dominant **or** reaches
  `36 dp`. A horizontal tab swipe keeps its small upward drift below `36 dp` and
  never opens the fan. The second threshold exists because the outer slices of a
  `180°` half-ring are almost horizontal and a strict dominance check would make
  them unreachable.
- **Fan exit.** Pulling the finger back down out of the ring closes the fan and
  resolves by position: over the plus it keeps the tap action, over a slot that
  slot is selected on release. Releasing on a sector selects its type, the inner
  dead zone keeps the button's tap default, and releasing outside the ring
  cancels with `Feel.Fall`.
- **Haptics.** Opening the fan plays the rising `cascade` of the sector count,
  hovering between sectors plays `TickSoft`, a sector release plays `Confirm`
  and a cancel plays `Fall`.
- **Hold on `+`.** A hold that stays still shows the swipe-up hint and arms the
  same drag; releasing without movement keeps the tap action. The quick-add
  sheet stays removed, which supersedes the sheet mechanics of ADR-0046.
- **Speed-dial.** A tap on the FAB toggles the menu. A plain long-press peeks it
  and a release without a choice closes it again. One gesture spans the pill and
  the FAB, so hold-and-slide selects an item.
- **Accessibility.** The `+` exposes an explicit custom action per configured
  sector, so every type stays reachable without the gesture.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the inline pointer loop and patch the two branches | The loop already duplicates a tested model; patching leaves two sources of truth and no regression coverage. |
| Require vertical dominance for every fan opening | The outer slices of a half-ring sit at ±22°, so the finger is always more horizontal than vertical when it aims at them. |
| Axis locking: horizontal or vertical, chosen once | It makes the documented "swipe up from the slot row and back down" flow impossible without lifting the finger. |
| Move the fan to a bottom sheet | Loses the one-release accelerator and the ring the owner asked for; the sheet was already removed. |
| Use a third-party radial menu | New dependency, and its motion and haptics would drift from the shell. |

## Consequences

- **Positive:** one tested model for tap, hold, slots, fan and speed-dial; the
  horizontal swipe and the fan no longer compete; the haptic vocabulary is used
  as written; the dead helpers and the duplicate FAB detector are gone.
- **Negative:** the composer adapter still owns geometry measurement and the
  hold timer, so a change to the dock layout must keep `DockPoint` complete.
- **Follow-up:** `product/ux.md` 7.1, 7.2 and 7.5 describe the new flow; the fan
  section states the `176 dp` radius and the arm threshold.

## Review

Revisit if the fan blocks the slot swipe again, if a radial chooser is proposed
for another action, or if the dock gains a surface that the machine does not
model.
