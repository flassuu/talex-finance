# Database

Read this when you are modeling financial data, planning a migration, or
designing export and backup. This document describes constraints and candidates;
it is not a schema.

**Status:** schema v8 exists (ADR-0020, ADR-0021, ADR-0049, ADR-0060); migrations
`v1 -> v2 -> v3 -> v4 -> v5 -> v6 -> v7 -> v8` are implemented and the migration
tests cover each step. This document describes constraints and direction; the
generated Room schema in `app/schemas/` is the authoritative shape. Phase 2,
Phase 3 and Phase 6 tables and columns are added by migration.

## Storage direction

Room over SQLite, encrypted with SQLCipher. All financial data lives in a single
encrypted, portable database file (D-011, D-020) opened with the master
passphrase. The database is the local source of truth for the initial product.
Backups use consistent encrypted snapshots; export is a logical operation, not a
copy of an open database.

Technology choice is provisional; see [architecture.md](architecture.md) and
[storage-and-portability.md](storage-and-portability.md).

## Phase 1 schema

Schema version 1 ships with the Phase 1 vertical slice (ADR-0020):

| Table | Notes |
|---|---|
| `accounts` | ID is UUIDv7 text; one currency per account; archived instead of deleted. |
| `entries` | `income`, `expense`, `transfer`, `opening`, `adjustment`; signed minor units; `deleted_at` tombstone. |
| `categories` | Income/expense kinds; one optional parent; stable keys for seeded defaults. |
| `labels` | `name_normalized` unique index gives case-insensitive de-duplication; `icon` holds a shared icon key. |
| `entry_labels` | Composite primary key `(entry_id, label_id)`. |
| `settings` | Key-value rows; the base currency lives here so it stays encrypted. |

Phase 2 accounts, categories and simple income/expense entries fit schema v1
unchanged, because v1 already reserved `archived`, `parent_id`, `stable_key` and
`deleted_at`. Schema v2 adds `transfer_groups`, `rates` and an
`entries.transfer_group_id` column. Schema v3 adds `entry_lines`,
`recurring_rules` and the `entries.source_rule_id` / `entries.schedule_period`
columns with a unique index that makes recurring generation idempotent. The
generated definitions are
`app/schemas/io.github.flassuu.talex.data.db.TalexDatabase/1.json`, `2.json` and
`3.json`.

Migrations `v1 -> v2`, `v2 -> v3`, `v3 -> v4` and `v4 -> v5` live in
`TalexMigrations.ALL` and are covered by `MigrationInstrumentedTest`, including a
`v1 -> v5` path that preserves an account, its opening entry and a category.
There is no destructive fallback in any build.

Schema v4 adds the Phase 3 tables: `budget_limits` (effective-dated limits,
ADR-0010), `goals` and `goal_contributions` (ADR-0017, ADR-0026), and `valuations`
(ADR-0023), plus the `categories.unnecessary` flag (ADR-0024). The generated
definition is
`app/schemas/io.github.flassuu.talex.data.db.TalexDatabase/4.json`.

Schema v5 adds the Phase 6 columns: `accounts.role` and `accounts.risk` (ADR-0035),
`accounts.reference_cash_flow_minor` (ADR-0035, display only) and
`entries.refunded_entry_id` with an index (ADR-0038). Every added column is
nullable, so the migration is additive and no row is rewritten. The generated
definition is
`app/schemas/io.github.flassuu.talex.data.db.TalexDatabase/5.json`.

Schema v6 adds `categories.icon`, and v7 renames tags to labels and adds icon
columns on labels and accounts (ADR-0049). Schema v8 adds the account inclusion
flags `accounts.include_in_total_balance` and `accounts.include_in_analytics`,
both `NOT NULL DEFAULT 1`, so existing accounts stay in Total balance and
analytics (ADR-0060). The generated definitions are `6.json`, `7.json` and
`8.json`.

Multi-currency management (Phase 5.3) needs no schema change. `rates` already
stores one row per `(base_currency, quote_currency, date)` plus `source`, and the
base currency is a `settings` row. `rates.source` is `manual` or `fetched`
(ADR-0032). Open `budget_limits` rows are kept in the base currency; changing the
base currency converts them in one transaction and leaves closed limits untouched
(ADR-0033).

## Design rules

These are working rules for any future schema. Several are established as
decisions in the [decision log](../decisions/README.md): integer minor units and
currency (D-010), multiple accounts (D-008), transfers treated separately
(D-009), and a single encrypted database (D-011).

1. **Never store money as floating point.** Use signed integer minor units
   together with an ISO 4217 currency code. The sign carries direction; the type
   explains it.
2. **Separate the user-facing date from audit timestamps.** Grouping by
   calendar day must not depend on the device timezone at read time.
3. **Identifiers are stable and opaque.** Use UUIDv7 values (D-033) that survive
   export and import.
4. **Financial records are not silently destroyed.** Decide soft deletion and
   audit behavior before writing delete paths.
5. **Migrations are versioned and tested.** A destructive fallback is not
   acceptable for financial data.
6. **Encryption belongs to the storage boundary.** Repositories must not
   reimplement key handling.

## Candidate entities

The list is a starting point for modeling discussions, not a commitment.

| Candidate | Purpose | Open dependency |
|---|---|---|
| Account | A place where money is held | One account model with types, including assets and liabilities (D-025) |
| Transaction | Income, expense or transfer with date, amount and category | Single-entry ledger with explicit transfers (D-024) |
| Transaction split | One category's share of a split transaction | One parent tree, exact sum (ADR-0008) |
| Transfer group | Links the two entries of a transfer and stores cross-currency data | Both amounts and a stored rate (ADR-0013) |
| Category | User-defined classification for reporting and budgets | Hierarchy and archival behavior (ADR-0011) |
| Budget | A monthly limit for a category | Effective-dated, no rollover (ADR-0010) |
| Budget limit | One effective-dated limit row for a budget | History must not rewrite past months (ADR-0010) |
| Savings goal | A target amount with progress | Whether it links to a specific account |
| Asset | A holding with a value that changes over time | Valuation history (D-025); update cadence open |
| Liability | A debt with a balance and repayment terms | Whether repayments are transactions or separate entries |
| Transfer | Movement between two accounts | Represented as a linked pair (D-024) |
| Recurring rule | A schedule that generates future transactions | Catch-up generation on unlock (ADR-0009) |

## Ledger model

The ledger is **single-entry with explicit transfer pairs** (D-024). Each entry
belongs to an account; a transfer creates two linked entries that are written
atomically. Amounts are signed integer minor units, so an account balance is the
sum of its entries. This affects balances, liabilities, corrections and
reporting, but it avoids the complexity of a full double-entry system. Revisit
only if accounting needs outgrow this model.

A transaction is either simple (one optional category) or split (two or more
lines under one top-level category); the rules are in
[ledger.md](ledger.md) and ADR-0008. Splits are not a property of transfers.

## Relationships to settle

No entity-relationship diagram is drawn yet. The following relationships need a
decision:

- Transactions and categories: resolved – one category for a simple entry, or
  split lines under one top-level category (ADR-0008).
- Transfers: a linked pair written atomically (D-024); both amounts and a stored
  rate for cross-currency transfers (ADR-0013).
- Assets and liabilities: one account model with types and valuation entries
  (D-025); valuation-based account types and manual valuations are resolved
  (ADR-0023); liabilities are negative-balance accounts (ADR-0018).
- Budgets: resolved – monthly limit with effective-dated history and no rollover
  (ADR-0010); Q-008 is closed. Open limits are stored in the base currency.
- Exchange rates: resolved – one direction per pair and date in `rates`, entered
  manually or fetched on an explicit action; the inverse is derived at read time
  (ADR-0032).
- Base currency: a `settings` value; changing it converts open budget limits
  atomically and leaves closed history and other money untouched (ADR-0033).
- Savings goals: resolved – independent contribution log, one currency per goal
  (ADR-0017, ADR-0026).
- Categories: one level, archived when referenced (ADR-0011); an expense category
  can be flagged unnecessary for the lost metric (ADR-0024).
- Opening balances: a system opening entry created from the starting-balance
  field (ADR-0012).
- Attachments or notes: not in scope unless requested.

The behavioral rules for entries, transfers, splits, balances and deletion live
in [ledger.md](ledger.md). Do not derive a Room schema from this summary alone.

## Migration policy

Defined in [ADR-0021](../decisions/0021-migration-policy.md). The rules that every
schema change follows:

- **One step per version.** Each schema change bumps `version` by one, commits the
  new `app/schemas/.../N.json`, and registers a migration in the same change.
- **Hybrid mechanism.** Room `@AutoMigration` for purely additive changes; a
  hand-written `Migration` for backfills, seeding or `NOT NULL` columns with a
  computed value. All migrations are listed in `TalexMigrations.ALL` and passed to
  `.addMigrations(...)` in `DatabaseFactory`.
- **No destructive fallback.** `fallbackToDestructiveMigration()` is never used.
  A file whose schema is newer than the app supports is refused on open with a
  message asking to update the app; nothing is deleted.
- **Forward-only.** A newer app migrates an older file; an older app cannot open a
  newer file. This is part of the portable-file contract (ADR-0004).
- **Seeding is runtime.** Default categories are seeded idempotently on unlock
  behind a `settings` flag, not inside a migration, so fresh installs and upgrades
  share one path.
- **Tested on a device.** `room-testing` with `MigrationTestHelper` and SQLCipher's
  `SupportOpenHelperFactory`; every transition and one `v1 -> latest` path.

## Backup, export and migration

- Backup is an encrypted snapshot of the database file (D-032).
- CSV is the plaintext import/export format; it is user-initiated and must carry
  a warning.
- Import must validate before writing and must report rejected records.
- Migration between app versions is separate from migration between devices.
  The version rules are above and in [ADR-0021](../decisions/0021-migration-policy.md).

## Explicit non-goals

- No splits, transfer groups, recurring rules or budgets in v1; they are Phase 2
  migrations.
- No synchronization metadata or conflict-resolution fields (there is no device
  synchronization; D-035).
- No decision on server-side storage; the initial product has none.
