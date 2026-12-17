# ADR-0060 – Account inclusion flags for Total balance and analytics

- **Status:** Accepted
- **Date:** 2026-12-17
- **Deciders:** project owner
- **Related questions:** none open

## Context

The Accounts screen had no single headline figure, and the Overview net-worth hero
led to Analytics instead of the accounts it summarises. Users also need to keep
some accounts (for example a shared card, a business account or an archived
account) out of the headline balance and out of analytical statistics without
deleting them or hiding their history. Two different jobs are involved: a simple
chosen total of accounts, and the scope of analytics, reports, insights and
statistics.

## Decision

- Accounts gain two persisted boolean flags (schema v8):
  - `include_in_total_balance` — counts toward the **Total balance** tile at the
    top of the Accounts screen. It affects only that tile.
  - `include_in_analytics` — counts in **Analytics**, **Category reports**,
    **Insights**, the **Budgets** progress, and the flow/spending statistics on
    the Overview (cash flow, categories/spending, lost, monthly bars and budget
    preview).
- **Archived accounts are always excluded** from both metrics and from analytics,
  regardless of the stored flags. The flags are preserved if the account is
  unarchived.
- All existing and new accounts default to both flags on; migration `v7 -> v8`
  adds two `NOT NULL DEFAULT 1` columns so existing data does not change.
- **Responsibilities stay separate:** Total balance is a selected base-currency
  sum of non-archived accounts with the Total balance flag (negative balances
  included). Net worth, the Capital split, the capital profile, investments,
  assets and the net-worth trend remain capital metrics over all accounts. The
  Overview net-worth hero navigates to Accounts.
- The Accounts screen gains a gradient hero tile **Total balance** without a
  chart. Its **Choose** button opens a checkable bottom sheet of non-archived
  accounts with `Select all` / `Deselect all`; toggling writes the flag
  immediately. The same two switches are available in the create-account and
  edit-account dialogs.
- The flags travel in the accounts CSV (`include_in_total_balance`,
  `include_in_analytics`); older files without those columns import with both
  flags on. The encrypted snapshot carries the columns through the schema.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Store the selection only in plaintext preferences | It is account data that belongs in backups, CSV and restores, and it must stay consistent after account deletion. |
| One flag for both metrics | Total balance and analytical scope answer different questions; a user may want an account in the total but not in spending statistics, or the reverse. |
| Auto-exclude archived accounts only by UI filtering | Flags would still leak archived accounts into analytics; the shared effective rule is applied in computation instead. |
| Make Net worth use the Total balance selection | Net worth is the capital-dashboard metric including liabilities; keeping the two separate preserves its meaning. |

## Consequences

- **Positive:** one honest headline figure on Accounts, a clear choice of what
  enters analytics, and flags survive export, import and restore.
- **Negative:** schema version 8 and the accounts CSV format change, and every
  analytical computation must filter accounts through the shared helper.
- **Follow-up:** `docs/product/ux.md` 8.4 and `docs/technical/database.md` own the
  UI and schema description; new analytical screens must use
  `countsTowardAnalytics` / `analyticsAccountIds()`.

## Review

Revisit if a third accounting scope (for example per-budget account filters) is
introduced or if Total balance needs its own currency display.
