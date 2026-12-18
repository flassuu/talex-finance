# ADR-0065 – Danger zone dialog with press-and-hold confirmation

- **Status:** Accepted; interaction details refined in 0.9.4 (ux.md 8.6)
- **Date:** 2026-12-18
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0053 put the three slide-to-confirm rows inline on the Backup screen. In
use the inline card made the page long and the destructive button could stay
below the fold, the slider release in the middle sometimes left the handle
halfway, and the owner asked for the danger zone to be a dialog opened from a
button, with a stronger sense of intent before the wipe.

## Decision

- **Dialog:** the Backup screen shows a red tonal `Delete all data` button under
  the `Danger zone` heading. Tapping it plays a strong double warning haptic
  (`Feel.Warning`) and opens a dialog with the warning, the three slide rows and
  the final confirmation button. Closing the dialog resets all confirmations.
- **Slide rows:** each row tracks the finger 1:1, releasing in the middle
  springs the handle all the way back to the start, completion plays
  `Feel.Confirm`, and a completed row stays completed until the dialog closes.
- **Press-and-hold button:** once all three rows are complete, the final button
  must be held for five seconds. The error fill grows left-to-right over the
  button while a rising haptic pulses with the progress; releasing earlier
  resets the timer and the fill instantly. The wipe runs only when the fill
  reaches the end.
- **Accessibility:** the slide rows stay switches for TalkBack; the hold button
  keeps the standard `Button` semantics with its label.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the inline card | The owner asked for a dialog triggered by a button; the inline card stretched the Backup page. |
| A single tap button after the three rows | Too easy to trigger by accident; the owner asked for a 5-second hold with rising haptics. |
| Replace the rows with the hold button | The three consents still make the consequences explicit. |

## Consequences

- **Positive:** one deliberate destructive flow with a clear timeline; the
  dialog cannot be opened by accident and closing it clears the state.
- **Negative:** the wipe takes three slides plus a five-second hold.
- **Follow-up:** `docs/product/ux.md` 8.6 records the dialog and hold rules;
  supersedes the guard mechanics of ADR-0053.

## Review

Revisit if the hold duration proves too long on small screens or if TalkBack
users need an alternative timed path.
