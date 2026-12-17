# ADR-0063 – Analytics balance governs every metric except Total balance

- **Status:** Accepted
- **Date:** 2026-12-17
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0060 introduced two account flags: Total balance and Analytics balance. The
first implementation kept the Overview capital metrics (net worth, capital split,
capital profile, investments, assets, trend) over all non-archived accounts even
when Analytics balance was off. In use, disabling both flags for a property
account still left it in Net worth and other capital metrics, which contradicted
the expected meaning of "Analytics balance" as "include everywhere except the
Total balance tile".

## Decision

- **Analytics balance** controls every metric and analytical view: Net worth,
  the net-worth trend, Capital split, Capital profile, Investments, Assets and
  liabilities, net assets, Overview cash flow/spending/categories/budgets/
  insights, Analytics, Category Reports, Insights and Budgets progress.
- **Total balance** remains an independent selection that affects only the
  Accounts screen Total balance tile.
- Archived accounts stay excluded from both flags. The Accounts list and
  Transactions keep every account so flags can be changed and individual history
  remains reachable; individual account detail is not an aggregate metric.
  Account group subtotals in Accounts count only analytics-included accounts.
  The Assets screen lists only analytics-included accounts, while its
  add-valuation picker still offers every non-archived valuation account for
  management.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep capital metrics over all accounts | Confusing: a user disabling both flags still sees the account in Net worth. |
| Reuse Total balance for capital metrics | Then the Accounts headline and Net worth could diverge from the analytics scope; the owner asked for one flag to cover "everywhere except Total balance". |
| Hide excluded accounts from the Accounts list | Removes the only place to view history and change the flag back. |

## Consequences

- **Positive:** one flag cleanly removes an account from all metrics; Total balance
  stays a dedicated selection.
- **Negative:** a property excluded from analytics disappears from the Assets
  screen lists (its management entry stays in Accounts and in the valuation
  picker).
- **Follow-up:** `docs/product/ux.md` 8.4 records the rule; new metrics must use
  `countsTowardAnalytics` / `analyticsAccountIds()`.

## Review

Revisit if a separate capital-inclusion scope is requested.
