# ADR-0047 – Full-fidelity CSV dataset set

- **Status:** Accepted; supersedes ADR-0027
- **Date:** 2026-12-10
- **Deciders:** project owner
- **Related questions:** Q-011, D-032

## Context

ADR-0027 defined a CSV pair: transactions and categories. Accounts, budgets,
goals and goal contributions could only leave the app inside the encrypted
snapshot. Phase 9 asks for a full-fidelity CSV surface, and because the app is
pre-1.0 no format migration is required.

A CSV file cannot hold the whole database safely in one table, and a single
sheet mixing five entity shapes would be unreadable. The existing transaction
file also keeps its interactive column mapping, which the other datasets do not
need.

## Decision

- The CSV surface is a **set of datasets**, one file each: accounts, categories,
  transactions, budgets, goals and goal contributions. Each file has a fixed
  header row, UTF-8 and RFC 4180 rules from ADR-0027.
- **Identity:** every file carries an `id` column using the entity UUIDv7. An
  import is an idempotent upsert by id, so re-importing the same export changes
  nothing. Accounts, categories, budgets and goals use `INSERT OR UPDATE`
  (Room `@Upsert`), never a delete-and-insert, so foreign keys never cascade.
- **References:** transactions keep account and category names plus the
  `group_id`; categories use their `Parent/Child` path; budgets use the category
  path; goal contributions use the goal id. A reference that cannot be resolved
  skips that row with a reason instead of creating an orphan.
- **Validation:** each import parses and validates the whole file first and then
  writes one Room transaction. A malformed file imports nothing; a valid file
  reports imported and skipped rows with a localized reason. Changing an
  existing account's type or currency, or a category's kind, is rejected per row
  because it would rewrite history.
- **Money:** major-unit decimal strings tied to an ISO 4217 currency, matching
  ADR-0027. Goal contributions may be negative (a withdrawal).
- **Ordering:** the backup surface lists the datasets and expects the user to
  import accounts, categories and goals before the rows that reference them.
- The encrypted `.talex` snapshot (ADR-0028) remains the complete artifact; CSV
  stays the plaintext, interoperable export with a visible warning.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| One file for every entity with a `kind` column | Unreadable, and each shape needs its own validation anyway. |
| Keep ADR-0027 and add only exports | Does not round-trip accounts, budgets or goals. |
| Delete-and-insert on import | Cascades through entries and transfers on accounts and categories. |
| Match by name | Names are not unique and change; ids are stable. |
| A ZIP of CSVs | Loses the single-click plaintext file a spreadsheet opens. |

## Consequences

- **Positive:** a plaintext backup can rebuild a profile across all five
  domains; re-imports are safe; skipped rows are visible.
- **Negative:** the user must import several files in a sensible order; the
  surface is longer than one button.
- **Follow-up:** `docs/product/ux.md` 8.6 lists the datasets; a future bank-
  specific profile can pre-map columns without changing this contract.

## Review

Revisit when a sixth domain is exported, when CSV import needs to create
missing accounts or categories automatically, or before 1.0.0 if the format
must freeze.
