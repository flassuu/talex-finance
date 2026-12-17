# ADR-0053 – Slide-to-confirm wipe guard

- **Status:** Superseded by ADR-0065
- **Date:** 2026-12-12
- **Deciders:** project owner
- **Related questions:** none open

## Context

[ADR-0045](0045-delete-all-data.md) guards the wipe behind three switches that
must all be on. The switches are fast to tap, look like ordinary preferences and
can be toggled back and forth, which does not match how deliberate the action
is. The owner asked for the reference pattern: three rows the user has to drag,
an arrow that turns into a check, and a delete button that only unlocks when all
three are completed.

## Decision

- **Three slide-to-confirm rows.** The danger zone keeps the same three consents
  (the data will be erased, a backup exists or the loss is accepted, the action
  cannot be undone), but each is confirmed by dragging a round handle across the
  row. The handle tracks the finger 1:1; releasing before the threshold springs
  back, a fast flick completes it, and the arrow crossfades into a check.
- **One-way.** A completed row stays completed until the screen is left; there
  is no accidental un-confirm.
- **Unlock.** The destructive button stays disabled until all three rows are
  complete, exactly as `WipeState.armed` defines it. The wipe itself is
  unchanged: close, zero the key, delete the files, return to setup.
- **Haptics.** A drag start plays `Feel.Press` and a completed row plays
  `Feel.Confirm`; a failed drag is silent and quick.
- **Accessibility.** Each row is a switch for TalkBack with the consent as its
  description, and TalkBack activation completes the step, so the gesture is
  never the only path.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep three switches | Too close to a normal preference, and easy to tap through. |
| A hold-to-confirm button | One long press is a single gesture; three separate statements are clearer about what is being accepted. |
| A typed passphrase | Repeats the passphrase into a field and is slower. |
| A slider plus a dialog | The three rows already carry the consent; a dialog would only add a step. |

## Consequences

- **Positive:** the guard is physical and unambiguous, the button visibly
  unlocks, and the three consents stay individual.
- **Negative:** a slide is harder for some motor patterns; the TalkBack switch
  action and a wide hit area mitigate it.
- **Follow-up:** `product/ux.md` 8.6 and the danger-zone section describe the
  rows; ADR-0045 keeps the execution mechanics and loses only the switch guard.

## Review

Revisit if the reference pattern changes or if a hold-to-confirm proves easier
for accessibility testing.
