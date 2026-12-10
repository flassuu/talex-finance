# ADR-0043 – Customizable Overview block layout

- **Status:** Accepted
- **Date:** 2026-12-10
- **Deciders:** project owner
- **Related questions:** none open

## Context

The Overview is the product's emotional core (D-013): a capital dashboard that is
simple by default and deeper for power users. Today it is a fixed stack of five
blocks – the net-worth hero, the works/idle/lost trio, the role and risk profile,
the monthly cash flow and the top categories. Phase 9 asks the user to decide
what matters first.

The layout is presentation chrome, not financial data, and the same conclusion
was already reached for navigation (ADR-0034) and the quick-add fan (ADR-0046):
it lives in plaintext preferences and is available before the encrypted database
opens.

## Decision

- The Overview becomes an ordered stack of **blocks**: net worth, capital split,
  capital profile, monthly cash flow and top categories are the shipped set; the
  order and per-block visibility are user choices.
- An **edit sheet** is opened from a pencil action in the Overview top bar. It
  lists every block in order with a drag handle, a visibility switch and a
  `Reset to default` action. Reordering uses the same drag physics as the
  navigation editor; a row can be hidden but not deleted.
- The layout lives in plaintext `SharedPreferences` as an ordered key list plus
  a hidden key set. Unknown or duplicate keys are dropped and missing blocks are
  appended in the default order, so a future block ships visible without a
  migration.
- The **default order** is exactly the shipped hierarchy, so an untouched install
  looks unchanged. Hiding every block shows an empty state with a shortcut back
  to the editor.
- Every block keeps computing from the existing repositories; the layout never
  changes money math or the ledger.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Per-block sizes or a grid | Adds layout complexity before the block set is stable. |
| Store the layout in the encrypted database | It is UI chrome, not financial data, and must survive an unlock. |
| Free-form drag on the dashboard itself | Conflicts with scrolling and the scrub gesture of the hero card. |
| Delete blocks instead of hiding them | A block that was removed could not be added back from the sheet. |

## Consequences

- **Positive:** the dashboard fits each user without a new data model; the
  default install is unchanged.
- **Negative:** two places define the block list (the enum and the renderer), so
  a new block needs both; hidden blocks still subscribe to their data.
- **Follow-up:** `docs/product/ux.md` 8.1b describes the editor; adding blocks
  such as budgets, goals or subscriptions extends the enum and the renderer only.

## Review

Revisit when the block set grows beyond the five shipped blocks or if per-block
configuration (period, account filter) is proposed.
