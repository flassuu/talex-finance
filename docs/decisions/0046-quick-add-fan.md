# ADR-0046 – Quick-add fan of transaction types

- **Status:** Accepted
- **Date:** 2026-12-10
- **Deciders:** project owner
- **Related questions:** none open

## Context

The centre `+` button already opens the expense form on tap (D-041, ADR-0039)
and, since Phase 8, a bottom-sheet chooser on long-press. Daily entry still costs
two steps for anything that is not an expense: tap `+`, then pick the type in the
form's segmented bar.

The owner proposed a radial "pizza slice" fan above the button (see the sketch in
the project vault): hold `+`, swipe up and release on a sector to land directly
on that transaction type. The fan is a presentation and gesture feature; it adds
no financial data and touches no ledger rule.

## Decision

- **Gesture.** The centre `+` gains one continuous gesture: a downward touch,
  then either a quick upward drag or a hold followed by an upward drag. A short
  upward drag (past the touch slop) opens the fan immediately, so a fast flick
  works without waiting; holding still for the long-press timeout and then
  dragging up opens it too. A plain tap keeps its current behaviour and a plain
  long-press without movement keeps the existing quick-add sheet, so both the
  fast path and the discoverable path stay available.
- **Shape.** The fan is a half-ring of equal sectors spanning `180°` above the
  button, drawn from the button centre between an inner dead-zone radius and an
  outer radius capped by the free space above the dock. Sectors are ordered
  left-to-right and match the sketch: the default set is Transfer, Expense,
  Income, Refund.
- **Selection.** The sector under the finger highlights with magnetic feedback
  and a soft tick; releasing there opens the entry form with that type already
  selected. Releasing in the inner dead zone opens an Expense (matching the
  button's tap default), and releasing outside the fan cancels.
- **Configuration.** The sector set is configurable in **Settings ▸ Navigation ▸
  Quick-add fan**: two to five sectors, reordered by drag and toggled on or off
  from the five available types (Expense, Income, Split, Transfer, Refund). The
  default is the four live sectors of the sketch. The choice is UI chrome and
  lives in plaintext `SharedPreferences`, following the ADR-0034 pattern.
- **Reachability.** The fan is an accelerator, never the only path. Tap `+` and
  the form's type bar remain the accessible route; TalkBack gets explicit
  actions and the fan never traps the gesture.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Replace the long-press sheet with the fan | Removes a discoverable menu and the TalkBack-friendly path; the owner asked to keep both. |
| Full `360°` wheel | Sectors would sit under the dock and the finger, and the sketch is a half-ring. |
| Require a long-press before opening | Makes the "fast flick" the owner asked for impossible. |
| Store sectors in the encrypted database | The set is presentation chrome, not financial data; preferences are available before unlock. |
| Draw the fan with a third-party radial menu | New dependency and visual language would drift from the shell; the ring is a small Canvas. |

## Consequences

- **Positive:** one gesture and one release create any type, including split and
  refund, without opening the sheet; the fan reuses the dock's position and
  motion/haptic vocabulary.
- **Negative:** one more gesture surface to keep consistent with the dock's
  horizontal drag and the form's type bar; the fan must be verified at large font
  scales and with TalkBack.
- **Follow-up:** `docs/product/ux.md` gains the fan section, `docs/roadmap.md`
  records workstream 9.10, and the entry route accepts `SPLIT` and `REFUND` so the
  fan can land on them.

## Review

Revisit if the fan blocks a dock gesture or if a radial chooser is proposed for
another action; both would change the gesture ownership recorded here.
