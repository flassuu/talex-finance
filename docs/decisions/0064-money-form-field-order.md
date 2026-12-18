# ADR-0064 – Canonical money-form field order and rate-backed currency pickers

- **Status:** Accepted; field order extended by ADR-0068
- **Date:** 2026-12-18
- **Deciders:** project owner
- **Related questions:** none open

## Context

Money forms drifted apart over time. The transaction form leads with the
amount right after the type bar, while budgets put the category first, goals
put the name first, and recurring rules swapped account and description.
Several dialogs (goal contributions, valuations, refund, balance adjustment,
reference cash flow) still asked for the amount in a plain text field with a
decimal keyboard instead of the shared calculator, so typing arithmetic was
only possible on the transaction form.

Currency pickers were also inconsistent: account creation offered every ISO
4217 code in a searchable dialog, while goals showed six hardcoded common
currencies. Picking a currency with no stored rate produced balances that
could not be converted into the base currency.

## Decision

- **Amount first:** every money form starts with the amount, immediately after
  the type selector when one exists, before name, description, account or
  category. Target order: transaction (type → amount → description → account →
  category → date → payee → labels), budget (amount → category), goal (amount
  → name → currency → target date), recurring (type → amount → description →
  account → category → frequency → anchor date → active), account create
  (amount → name → type → currency → switches → icon), valuation (amount →
  account → date), goal contribution (amount → hint → date → note), adjust
  balance (amount), refund dialog (amount), and account edit reference cash
  flow.
- **Amounts always use the calculator:** primary amounts use
  `HeroAmountCard`; secondary amounts use `TonalAmountField`. Both open the
  shared calculator. No amount field uses the system decimal keyboard. The
  onboarding setup wizard is the only exception because it runs before the
  shell that hosts the calculator exists.
- **Currency pickers only list pickable currencies:** account and goal
  currency pickers offer the base currency plus every currency with a stored
  rate against it (`pickableCurrencies`), and show a hint pointing to
  Settings → Currency → Exchange rates. The Change base currency screen and
  the Add rate dialog keep the full ISO 4217 list because they are where new
  currencies enter the app. Editing an existing goal keeps showing its stored
  currency even if the rate was later removed.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the API keyboard for small dialogs (contribution, valuation, refund) | The owner wants every amount to go through the calculator; dialogs already support the shared calculator window (ADR-0057). |
| Put object names first on every form and amount second | The owner chose the transaction form as the single reference where amount follows the type selector. |
| Show every ISO currency and let the user pick without a rate | Produces unconvertible amounts and empty budget/analytics totals; the owner asked that a currency be added in Settings first. |
| Restrict the rates and base-currency screens too | Those screens are where new currencies are added, so they need the full list. |

## Consequences

- **Positive:** one predictable order across every form and one input surface
  for all numbers; users cannot pick a currency the app cannot convert.
- **Negative:** the goal contribution, valuation, adjust-balance and refund
  dialogs open the calculator in its own window above the dialog, which needs
  the existing `DialogLayer` count; `HeroAmountCard` is slightly taller than a
  single text field inside compact dialogs.
- **Follow-up:** `docs/product/ux.md` 8.2 records the field order and picker
  rule; new forms with a money field must follow it. Setup stays keyboard-only
  until the calculator host is lifted above the shell.

## Review

Revisit if a non-money numeric form needs the calculator, or if currency
pickers gain an inline "add rate" shortcut that removes the need to restrict
the list.
