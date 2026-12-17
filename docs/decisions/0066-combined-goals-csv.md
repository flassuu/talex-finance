# ADR-0066 – Combined goals CSV and reordered dataset list

- **Status:** Accepted
- **Date:** 2026-12-18
- **Deciders:** project owner
- **Related questions:** none open

## Context

The Backup CSV list had separate `Goals` and `Goal contributions` rows, and the
owner asked to merge them into one item and reorder the list to match how
datasets are used: budgets, goals, transactions, accounts, categories, labels
and settings. Separate files made a goal export incomplete without a second
action. The list also had large gaps between rows and a truncated
`Settings and preferences` label.

## Decision

- **One goals item:** `Goals` exports and imports one CSV that carries both goal
  rows and their contribution rows, marked by a `record` column (`goal` or
  `contribution`). The importer still accepts an older goals-only CSV with the
  `GoalCsvCodec` headers, so existing exports keep working. Goal rows upsert
  first, then contributions; a contribution for a missing goal is reported as
  skipped in the import report.
- **Dataset order:** Budgets, Goals, Transactions, Accounts, Categories, Labels,
  App settings. Rows sit in a tight segmented stack instead of widely spaced
  cards, and the last row is shortened to `App settings` with a compact hint.
- The underlying `CsvDataset.GOAL_CONTRIBUTIONS` dataset remains available in
  the repository API for compatibility, but is no longer exposed in the UI.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep two rows | The owner explicitly asked to merge goals and contributions into one item. |
| Export goals and contributions as two files from one button | Android's document picker would have to be launched twice. |
| Break the old goals-only format | Existing user exports would stop importing; optional legacy decode costs little. |

## Consequences

- **Positive:** one action backs up or restores goals with their contribution
  history; the dataset list is shorter and visually even.
- **Negative:** the combined format is a new CSV header shape; tooling that
  expects only the old goal columns must use the bundle header.
- **Follow-up:** `docs/product/ux.md` 8.6 describes the list; ADR-0047 remains
  the owning decision for the dataset set and this ADR refines the goals file.

## Review

Revisit if another dataset needs a similar merged bundle or if CSV consumers
need strictly one table shape per file.
