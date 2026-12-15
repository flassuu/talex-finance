# ADR-0056 – The dock stays enabled on the transaction form

- **Status:** Accepted
- **Date:** 2026-12-15
- **Deciders:** project owner
- **Related questions:** none open

## Context

[ADR-0055](0055-fan-tiles-and-finger-lift.md) locked the dock drag and the fan
on the transaction form. The owner clarified that this was the wrong fix: the
navigation model must be the same on every screen, and the original report was
about the dock not working there, not about it needing a guard. The entry form
keeps the focus state from ADR-0054 (no dock section highlighted while the plus
is the screen's action) but must not disable any gesture.

## Decision

- **No form lock.** The `DockGestureMachine` has no locked mode: taps, the slot
  drag, the fan, the slot highlight and the `=FABs` menu work on the transaction
  form exactly as on other screens.
- **Focus stays visual.** On the entry form the dock highlights no section, the
  plus is the enlarged focused control and the FAB island shows its neutral
  icon; these are presentation choices only and never block input.
- **Existing rule keeps.** The fan still does not open while the form is ready
  to save, because the plus is a confirmation check in that state; that rule is
  independent of the screen.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the drag locked on the form | The owner rejected it; the dock must behave identically everywhere. |
| Lock only navigation but allow the fan | Splits one gesture into screen-specific cases and still surprises the user. |

## Consequences

- **Positive:** one gesture model everywhere; no screen-specific gesture state.
- **Negative:** a swipe on the form can navigate away from an unsaved entry; the
  form's own save flow and the plus check remain the primary path.
- **Follow-up:** `product/ux.md` 7.1 describes the focus state without the lock.

## Review

Revisit if an unsaved-changes prompt is introduced for the entry form.
