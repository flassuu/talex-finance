# ADR-0068 – Transfer rate strip and 0.9.4 form refinements

- **Status:** Accepted
- **Date:** 2026-12-18
- **Deciders:** project owner
- **Related questions:** none open

## Context

The transfer editor used a plain received-amount text field with no visible
rate control, transfer payees and labels were not saved, and the refund and
entry forms placed Description above Date. The owner asked for a clearer rate
strip and one consistent field order across the entry, refund and transfer
forms.

## Decision

- **Field order:** Description moves below Date on entry, transfer and
  recurring forms. The refund selector (`Refund for`) sits above the account
  field, renamed `To account` on the refund form. The split total becomes a
  non-clickable `HeroAmountCard` labelled `Total amount` in the normal amount
  card style (no grey alpha overlay).
- **Transfer layout:** `Amount sent` → `From account` → rate strip →
  `Amount received` → `To account` → `Date` → `Description` → `Payee` →
  `Labels`. Both amounts use `HeroAmountCard`.
- **Rate strip:** full-width strip `| ⌄ [1 FROM = rate TO] ✕ |`. The arrow
  activates linked mode (default); the cross activates independent amounts.
  The rate field auto-fills from stored rates when accounts/date are chosen and
  can be edited only in this form; changing either amount recalculates the
  other by the entered rate. Same-currency transfers hide the rate window.
  When unlinked, the sent badge uses the expense colour and the received badge
  uses the income colour; linked transfers keep both badges in transfer violet.
- **Transfer extras:** transfer payee and labels are saved on both linked
  entries, and both account pickers show the account balance.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the received amount as a plain tonal field | The owner asked for matching amount cards and a visible editable rate. |
| Derive the rate only from stored rates | A transfer may use a manual rate; the strip lets the user correct it locally. |
| Keep Description above Date | The owner asked for one consistent sequence across entry, refund and transfer forms. |

## Consequences

- **Positive:** transfers are understandable at a glance, same-currency and
  cross-currency behaviour is explicit, and all entry forms share one order.
- **Negative:** the transfer editor has one extra editable field (rate) and
  keeps one more row of state; older tests expecting the previous order need
  updating in later test maintenance.
- **Follow-up:** `docs/product/ux.md` 8.2 records the order and strip; extends
  ADR-0064.

## Review

Revisit if transfers need multiple rate sources or a rate history picker inside
the form.
