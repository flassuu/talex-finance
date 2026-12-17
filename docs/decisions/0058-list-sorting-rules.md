# ADR-0058 – Shared list sorting rules

- **Status:** Accepted
- **Date:** 2026-12-17
- **Deciders:** project owner
- **Related questions:** none open

## Context

Phase 9.4 added a sort control to transactions, accounts, categories, goals,
budgets and recurring rules, but each screen owned its own comparator in a
Composable. The labels promised list-wide ordering while some screens sorted
only inside structural groups, mixed currencies were compared by raw minor
units, text used case-sensitive locale-neutral ordering, signed recurring
amounts inverted the apparent expense order, and ties could reorder unpredictably.

## Decision

- **One shared sorting core** in `core/sort/Sorting.kt`: locale-aware `Collator`
  at secondary strength, missing/blank text always last in both directions,
  nullable numeric/date comparators that put missing or unconvertible values
  last, and an explicit comparator chain helper.
- **Labels are exact:** every option names the primary key and direction it
  applies. The option sets and persisted preference keys stay as they are; no
  screen gains options outside its own data.
- **Scope:** transactions, accounts, categories, goals, budgets and recurring
  rules use pure, unit-tested sorters. Groups stay structural (account type
  groups, category kind and parent/child hierarchy) and sorting applies inside
  them.
- **Money:** comparisons happen in the active base currency using the stored
  rates (`convertAtDate`); balances and recurring rules use today's rate,
  transactions the entry date. Amount options sort by magnitude in both
  transactions and recurring rules. A missing rate places the item last.
- **Transactions:** date options group by day; type uses the canonical filter
  order (income, expense, transfer, refund, adjustment, opening); account and
  category compare locale-aware display names, with split categories joined
  from all lines and uncategorised entries last; labels compare their sorted
  names with unlabelled entries last. Ties fall back to date newest and id.
  Transaction periods include all time, week, month, year, a custom date range
  and a single day.
- **Accounts:** fixed type groups keep their order; name and balance sort only
  inside each group. Balances compare in base currency.
- **Categories:** Expense and Income sections and parent groups stay fixed;
  sorting orders parents and children within a kind. Unnecessary first promotes
  a group when the parent or any child is marked.
- **Budgets, goals and recurring:** budgets keep base-currency spent, progress
  and remaining sorts with name tie-breaks; goals use an exact BigDecimal
  progress ratio with undated goals last; recurring puts active rules before
  paused ones, sorts next due by date inside that split, and compares amount
  magnitudes in base currency.
- **Pickers and filters** use the same locale-aware name comparator instead of
  `.lowercase()` sorting.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Leave comparators in each Composable | Labels, currencies and tie-breaks keep drifting between screens; hard to test. |
| Sort accounts and categories globally | Breaks the type and hierarchy grouping that is part of their screens. |
| Sort amounts by signed value | Mixed income/expense lists make "high to low" surprising; magnitude is the common finance-list expectation and matches the existing transaction behavior. |
| Convert currencies only in budgets | Leaves accounts, transactions and recurring lists ordering mixed currencies by raw minor units. |

## Consequences

- **Positive:** every sort option matches its visible result, mixed currencies
  and locales behave correctly, ties are stable, and the rules have direct
  unit tests.
- **Negative:** sorting needs base currency and rates in the affected UI
  states; lists recompute when rates change.
- **Follow-up:** extend the same comparator helpers to other lists if they gain
  a sort control.
