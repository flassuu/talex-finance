# Roadmap

Read this when you are planning the next phase, sequencing work, or checking
what "done" means for a milestone.

**Status:** directional. The sequence is tentative, has no dates and is not a
commitment. Resolve blocking questions before starting a phase. Decisions live in
the [decision log](decisions/README.md); unresolved choices live in
[open-questions.md](open-questions.md).

## How to read this roadmap

- A **phase** is a shippable milestone, not a folder or a sprint.
- Each phase lists its goal, workstreams, decisions, blockers, exit criteria and
  what is explicitly out of scope.
- A workstream is done only when its observable criteria are met and its rules
  have tests.
- A decision that changes behavior must be recorded as an ADR before code; do not
  silently diverge from an accepted decision.
- Features marked **Later** are not designed or estimated yet.

## Decision map

| Area | Decision | Phase |
|---|---|---|
| Money | Integer minor units, signed; direction is explicit (D-010) | 1-2 |
| Module strategy | One `:app` module with package boundaries (ADR-0014) | 1 |
| Design | Material 3 + dynamic color, configurable bottom bar, onboarding wizard (D-039–D-043) | 1 |
| Identifiers | UUIDv7 (D-033, ADR-0006) | 1 |
| Encryption | Portable encrypted database, master passphrase, Argon2id, biometric convenience (D-020, D-021, D-034; ADR-0004, ADR-0007) | 1 |
| Accounts | One account model with types and valuation entries (D-025); opening balance as a system entry (ADR-0012) | 2 |
| Categories | One level of subcategories; archive instead of nulling history (ADR-0011) | 2 |
| Splits | One purchase across one category tree, exact sum (ADR-0008) | 2 |
| Transfers | Explicit pair (D-024); cross-currency uses both amounts and a stored rate (ADR-0013) | 2 |
| Recurring | Catch-up generation on unlock, summary dialog, idempotent (D-017, ADR-0009) | 2 |
| Capital overview | Works / idle / lost, simple model (D-016, ADR-0016); assets in works, liabilities in net worth (ADR-0025) | 2-3 |
| Budgets | Monthly, effective-dated limits, no rollover (ADR-0010) | 3 |
| Goals | Contribution log, independent of accounts; one currency per goal (ADR-0017, ADR-0026) | 3 |
| Liabilities | Negative-balance accounts; repayment transfer, interest expense (ADR-0018) | 3 |
| Assets | Valuation-based account types and manual dated valuations (ADR-0023) | 3 |
| Lost metric | Subscriptions plus spending in categories flagged unnecessary (ADR-0016, ADR-0024) | 2-3 |
| Analytics | Income/expenses, category breakdown, cash flow, net-worth trend (D-028); base-currency reporting, hand-drawn Compose Canvas | 4 |
| Capital roles and risk | Asset roles (income/neutral/drain) and risk tiers (low/medium/high) with the 80/20 rule, as a second axis on the capital dashboard (ADR-0035) | 6 |
| Insights | Local alerts and advice, computed on read, configurable thresholds, no background or network (ADR-0036) | 6 |
| Insights feed | A dedicated screen with alerts, advice, motivation and forecasts; goals and budgets feed it (ADR-0041) | 8 |
| Search | Full-history transaction search with a jump back to the month | 6 |
| Subscriptions view | Recurring overview: total monthly cost, next due, status | 6 |
| Category reports | Drill-down of one category over time and a ranking across categories | 6 |
| Quick add | Inline calculator in the amount field | 6 |
| Expressive design system | Frosted blur (`Haze`), two-island floating dock with drag-to-select and `=FABs` speed-dial, semantic haptics, segmented cards, selectable fonts and AMOLED theme (ADR-0039) | 7 |
| Navigation zones | Dock (exactly three), FAB menu and Hidden zones with drag reordering; Settings stays reachable (amends ADR-0034) | 8 |
| Lock convenience | A Never re-lock timeout keeps the session in memory; the passphrase is still required on a cold start (amends ADR-0030) | 8 |
| Screenshot switch | A user switch may allow screenshots; protection stays on by default (new ADR) | 8 |
| Category and tag surfaces | Nested subcategories and a tag editor with autosuggest | 8 |
| Customizable overview | A block-based Overview dashboard (net worth, capital, cash flow, categories, budgets, goals, assets, subscriptions) with reorder and show/hide; the layout lives in plaintext preferences | 9 |
| Screen transitions | NavHost enter/exit transitions on the shared spring tokens, honouring reduced motion | 9 |
| Predictive back | The Android back gesture previews the destination (on-back-invoked callback); older APIs fall back to a plain back | 9 |
| Category and account icons | Account icons derived from the account type; assignable category icons stored in a new `categories.icon` column (schema v6) | 9 |
| Extended export | Full-fidelity CSV (accounts, categories, transactions, budgets, goals) plus the encrypted `.talex` snapshot; supersedes ADR-0027 | 9 |
| Delete all data | A danger-zone wipe of the entire database behind a triple confirmation | 9 |
| Quick-add fan | A configurable half-ring of two to five transaction types opened by holding and swiping up from the centre `+` (ADR-0046) | 9 |
| CSV format | Transactions and categories; one row per split line, linked transfer pairs, stable id or content-hash dedup (ADR-0027) | 4 |
| Backup | Single-file encrypted snapshot container (ADR-0028) | 4 |
| Portability | Encrypted snapshot backup, CSV import/export, migration (D-032) | 4 |
| Crypto | Portfolios, trades, live prices | Later |
| ROI calculator | Standalone payback and compounding tool | Later |
| Profiles | Multiple profiles on one database (D-027) | Later |

## Phase 0 – Documentation foundation

**Status:** complete (2026-11-05). The documentation set, decision log and
question register exist. Q-017 is answered by ADR-0014.

**Work items**

- Repository structure and documentation set.
- Preliminary architecture, data and security direction.
- Decision log, ADR process and open-question register.
- REF01 disposition and the ledger behavior specification.
- Decisions for splits, recurring generation, budgets, categories, opening
  balance and cross-currency transfers.

**Exit criteria**

- The documentation is reviewed.
- Q-017 is answered: start with one `:app` module (ADR-0014).
- Every Phase 1 decision has an accepted ADR.

## Phase 1 – Technical foundation

**Goal:** prove the risky parts before building product features.

**Status:** implemented (2026-11-10). All work items have code; unit tests, lint
and instrumentation tests (SQLCipher open, wrong key, Argon2id, opening entry)
pass on a physical device. P1-05 is verified on a clean install; a second physical
device was not available for the final check.

| # | Work item | Done when |
|---|---|---|
| P1-01 | Gradle project and baseline configuration | `:app` builds; application ID, minSdk 26 and compile/target are applied (ADR-0001, ADR-0002). |
| P1-02 | Package boundaries | `core`, `data`, `domain`, `feature`, `ui` packages exist; the domain package has no Android imports. |
| P1-03 | Encrypted database | Room over SQLCipher opens with the master passphrase; the key is derived with Argon2id (ADR-0004, ADR-0007). |
| P1-04 | Unlock and lock | Passphrase and biometric unlock work; the app re-locks on the defined policy; no biometric hardware falls back to the passphrase. |
| P1-05 | Portable file | The same database file opens on a clean install or a second device with the passphrase. |
| P1-06 | Vertical slice | Create an account with a starting balance, list it, close the app and see it again after unlock. |
| P1-07 | Commands | Real, verified build, test and lint commands are recorded in `AGENTS.md`. |
| P1-08 | Tests | At least one unit test per domain rule and one instrumentation test for opening the encrypted database. |
| P1-09 | Design system and navigation shell | Material 3 theme with dynamic color, the bottom bar with a center + and a trailing …, and the onboarding wizard skeleton (D-039–D-043). |

**Decisions:** D-001–D-006, D-020–D-021, D-033–D-043; ADR-0001–0004, ADR-0006,
ADR-0007, ADR-0014, ADR-0015.

**Blockers:** none.

**Exit criteria:** the app opens an encrypted database, survives restart,
re-locks and unlocks by passphrase and biometric, the same file opens on a second
device, and the key scheme is documented and reviewed.

**Not in scope:** any transaction feature, import, budgets, assets, crypto.

## Phase 2 – Core ledger and capital overview

**Goal:** a complete, honest history of money in and out, across accounts and
currencies, with a first capital view.

**First demo:** encrypted database, accounts with opening balance, income, expense
and transfer entries, categories and tags, and the overview with a capital
summary. Splits, multi-currency, recurring and the full capital view complete the
phase.

**Status:** implemented for the cash side (2026-11-11). Accounts (2.1), categories
and tags (2.3), income/expense entries (2.2), transfers (2.5), splits (2.4),
recurring generation (2.6) and the cash-side capital overview (2.7) are in place.
Section 2.8 is met: unit and property tests, migration tests `v1 -> v3`, a
10,000-entry check, no financial values in logs, and a top-categories roll-up with
children and split shares. Descriptions are optional, accounts can be deleted with
confirmation, balance adjustments are system entries, and transactions can be
sorted and filtered by category. Known follow-ups: the "unnecessary" category flag
for the lost metric is deferred; the overview has no per-category drill-down
screen. Assets, liabilities and budgets remain Phase 3.

### 2.1 Accounts

- Account types: checking, savings, cash, credit card, investment, loan, other.
- One currency per account; changing it after entries exist is not allowed.
- Starting balance at creation, stored as a system `opening` entry (ADR-0012).
- Archive is the safe default; deletion is allowed with explicit confirmation and
  removes the account, its entries and both sides of linked transfers (ADR-0022).
- A balance adjustment writes a system `adjustment` entry (ADR-0022).
- Negative balances are valid and represent debt.

**Done when:** a card created with 500 € shows 500 €; the opening entry is not
counted as income; archiving hides the account but keeps its history; a credit
card with a debt reduces total capital.

### 2.2 Entries

- Signed integer minor units; income positive, expense negative.
- Entry types: income, expense, transfer, opening.
- Date is a calendar day, independent of the device time zone at read time.
- Description, payee, notes, category and tags.
- Soft deletion with tombstones; audit fields.
- Validation matrix from `technical/ledger.md`.
- Editing revalidates the resulting state, not only the changed fields.

**Done when:** the ledger rules have unit tests; a deleted entry disappears from
balances and reports but remains in storage; a type change that would violate a
rule is rejected.

### 2.3 Categories and tags

- Two kinds: income and expense; kind is fixed at creation.
- One level of subcategories (ADR-0011).
- Default categories seeded on first run; stable keys for translation.
- Archive referenced categories; hard delete only unused ones.
- Child spending rolls up into the parent.
- Tags are many-to-many, case-insensitive de-duplicated and orthogonal to
  categories.

**Done when:** a parent total includes direct and child entries; an archived
category disappears from pickers but stays in old reports; a duplicate tag is not
created.

### 2.4 Splits

- One income or expense entry divided into two or more lines.
- One top-level parent; parent itself or direct children only.
- Exact sum in minor units.
- No splits on transfers.
- Atomic replacement of the line set (ADR-0008).
- Split-aware category filters, reports and budgets.

**Done when:** a 100 € receipt split 70/30 shows as one transaction, one parent
total with a child breakdown, and both leaf categories see their share.

### 2.5 Transfers

- Two linked entries, written atomically (D-024).
- Same currency: equal magnitudes, rate 1.
- Different currencies: both amounts and a stored rate from the local table
  (ADR-0013); the user can edit the destination and the rate.
- No category, no splits; excluded from income, expenses, budgets and the capital
  metrics.
- Credit-card payment is a transfer from a depository account to the card.

**Done when:** a 100 € → 110 $ transfer leaves −100 € and +110 $, the rate is
stored, later rate-table changes do not rewrite it, and total cash is unchanged
for a same-currency transfer.

### 2.6 Recurring transactions

- Rule template: account, type, amount, description, category or transfer
  destination, frequency, anchor date, active flag.
- Frequencies: weekly, monthly, yearly; month-end clamping and 29 February.
- Catch-up generation on unlock, before the main screen (ADR-0009).
- Generated entry is dated on the scheduled due date.
- All missed occurrences are generated; a summary dialog reports them.
- Idempotent by rule and schedule period.
- Paused rules generate nothing; resuming does not backfill paused periods.
- Archived accounts or categories skip generation and are reported.
- Recurring transfers create both entries atomically.
- No splits or tags on recurring rules in the first version.

**Done when:** opening the app after three missed months creates three correct
entries with a summary; opening again creates none; a paused rule creates none; a
month-end rule clamps correctly.

### 2.7 Capital overview (cash side)

- Works / idle / lost, simple model: works = investment accounts, idle = cash
  accounts, lost = subscriptions + unnecessary spending (ADR-0016).
- Cash side only at this phase; assets and liabilities arrive in Phase 3.
- Savings rate on the overview.
- Net-worth trend for the cash side, with a daily series that fills gaps forward.
- Transfers do not change total cash.

**Done when:** the overview shows the three numbers and the savings rate with a
drill-down; changing an account type or category changes the metrics as defined;
the trend matches the underlying balances.

### 2.8 Quality gates

**Status:** complete (2026-11-11). Migration tests, property tests and the
10,000-entry check run on a physical device; `lintDebug` is clean.

- Unit tests for balances, transfers, splits, category roll-up and opening
  balance.
- Property-style tests for "balance is the sum of entries" and "split sum equals
  parent".
- Migration tests for every transition and one `v1 -> latest` path, following
  [ADR-0021](decisions/0021-migration-policy.md).
- Large-data check on at least 10,000 entries without floating-point money.
- No financial values in logs.

**Exit criteria:** a user can record and review a complete multi-currency history
offline, with correct balances, splits, transfers and recurring entries, and see
the first works/idle/lost view.

**Blockers:** none.

**Not in scope:** budgets, goals, assets, liabilities, import UI, crypto, ROI.

## Phase 3 – Planning and balance sheet

**Goal:** turn the ledger into a planning tool and make net worth complete.

**Status:** implemented (2026-11-12). Budgets, goals, valuation-based assets,
liabilities and the full capital overview are in place. Schema v4 adds the tables
and covers the migration; unit and repository tests cover the new rules. The
budget screen gained month navigation in 4.1. Known follow-up: cross-currency
budget spending is marked incomplete until a rate exists.

### 3.1 Budgets

- Monthly limit per expense category, effective-dated (ADR-0010).
- No rollover; unused money expires.
- Parent budget includes children; child budget counts only itself.
- Split-aware.
- Spending converted to the base currency using the transaction-date rate.
- Missing rate makes the status incomplete, not silently wrong.
- Over-budget is strictly greater than the limit; percent is not clamped.

**Done when:** changing a limit does not rewrite past months; a parent and child
budget can coexist; a split contributes to both; a missing rate is visible.

### 3.2 Goals

- Target amount, optional date, contribution log.
- Current amount is the sum of contributions.
- Negative contribution is a withdrawal; zero is invalid.
- Goals are independent of accounts (ADR-0017); they never change the ledger.

**Done when:** the model has tests; deleting a goal removes its contributions;
a goal never changes the ledger by accident.

### 3.3 Assets and liabilities

- One account model with types and valuation entries (D-025).
- Valuation-based accounts use the latest dated valuation.
- Liabilities are negative-balance accounts (ADR-0018): repayment is a transfer,
  interest and fees are expenses.
- Asset value dynamics are shown over time.
- Net worth includes assets and subtracts liabilities.

**Done when:** a mortgage or car loan reduces net worth; a property valuation
changes the trend from its date; a credit-card payment is a transfer, not an
expense.

### 3.4 Full capital overview

- Extend works / idle / lost to assets and liabilities.
- Keep the three metrics stable; do not add REF01-style roles or risk tiers in
  this phase.
- The net-worth trend includes cash, assets and liabilities.

**Done when:** the overview reconciles with account balances plus latest
valuations; the three metrics have written definitions and tests.

**Blockers:** none.

## Phase 4 – Insight and portability

**Goal:** make the data understandable outside the app and safe to move.

**Status:** implemented (2026-11-12). All workstreams have code and unit tests.
CSV import/export uses the entry `id` column for idempotency (ADR-0027); the backup
is a single `.talex` container (ADR-0028). Known follow-ups: CSV columns are mapped
by header name only (no interactive remap), and the optional `external_id` column is
carried for interoperability while dedup relies on the entry id or a content hash.

### 4.1 Basic analytics

- Replaces the `ANALYTICS` placeholder screen (reached from the "More" sheet).
- Charts are drawn with Compose Canvas; no chart library is added.
  - Income and expenses over time, grouped by month.
  - Category breakdown with subcategory roll-up: a parent total includes direct
    entries, child categories and split shares.
  - Cash flow by month (income minus expenses).
  - Net-worth trend, reusing the daily series built in Phase 2 and extended in
    Phase 3.
- All charts report in the base currency; foreign amounts convert at the
  transaction-date rate, as budgets do. A missing rate marks the affected period
  incomplete instead of silently wrong.
- A shared period selector (month / year / custom range) drives every chart. The
  same selector is reused on the budget screen, which gains month navigation and
  closes the Phase 3 follow-up (current month only).
- Transfers, opening and adjustment entries are excluded; empty periods render as
  zero, not as gaps.

**Done when:** each chart reconciles with the ledger and the capital overview;
transfers are excluded; empty periods render as zero; the budget screen navigates
across months with the shared selector.

### 4.2 CSV import and export

- Export covers transactions (income, expense, transfer) and categories; budgets,
  goals, assets and accounts are out of scope for the first version.
- Splits expand to one row per split line; transfers export as a linked pair with
  a shared group identifier. Opening and adjustment system entries are not
  exported.
- Format is UTF-8, RFC 4180, ISO 8601 dates and signed decimal amounts in major
  units with an ISO 4217 currency column (ADR-0027).
- Import offers generic column mapping, a preview, a skipped-row report with a
  human-readable reason, and duplicate detection.
- Duplicate detection uses a stable import hash or an optional external
  identifier; text matching alone is not enough.
- Import is atomic: one database transaction, and a malformed row rejects the
  whole batch.
- Bank-specific profiles are a later addition.

**Done when:** a malformed row rejects the whole batch; a repeated import does
not duplicate entries; skipped rows carry reasons; a split round-trips to its
lines and a transfer round-trips to its pair.

### 4.3 Backup, restore and migration

- Backup is an encrypted snapshot packaged as a single file that holds the
  database and its KDF sidecar (ADR-0028).
- Export writes the snapshot to a user-chosen location through the Storage Access
  Framework; import reads it back and validates the format version before writing
  anything.
- Restore replaces all data atomically; a version mismatch or a corrupt file
  changes nothing.
- CSV is the plaintext export and carries a clear warning (D-032).
- Migration between app versions (Room) is separate from moving between devices
  via export/import (D-035).
- Restore is tested on a clean install and on another device.

**Done when:** a backup restores on a clean install; a corrupt file changes
nothing; a schema migration preserves every entry, split line and transfer pair.

### 4.4 Quality gates and release

- Instrumentation tests run on a physical device.
- New tests: CSV round-trip, duplicate detection, backup/restore round-trip,
  corrupt-file handling, and a migration that preserves splits and transfers.
- `lintDebug` and the debug/release builds stay green.
- Release `v0.4.0` (versionCode 4) with a changelog and a signed APK.

**Blockers:** none after ADR-0027 and ADR-0028.

**Not in scope:** bank-specific CSV profiles, forecast, crypto, ROI, profiles.

## Phase 5 – Product completion

**Goal:** close the gap between accepted decisions and the shipped app, so the
release does not promise what it does not deliver. This phase adds security
settings, completes onboarding, turns the stored rates into a usable feature and
makes the shell configurable.

**Status:** complete (2026-11-24). 5.1 security and privacy settings, 5.2
onboarding with the demo profile, 5.3 multi-currency management, 5.4
personalization and 5.5 data polish are implemented; ADR-0029 to ADR-0034 are
accepted.

### 5.1 Security and privacy settings

**Status:** implemented and verified (2026-11-24). Passphrase change, lock
timeout, the biometric switch and amount masking are in place; unit tests and
all instrumentation tests pass on a physical device, including the rekey export.

- Change the master passphrase: re-key the database atomically and rewrite the
  KDF sidecar; rotate or clear the Keystore-wrapped biometric key.
- Configurable re-lock timeout (immediately, 1, 5, 15 minutes) applied when the
  app leaves the foreground.
- Biometric unlock can be turned on and off in Settings; disabling it clears the
  stored key and falls back to the passphrase.
- A hide-amounts toggle masks balances, charts and reports until it is turned
  off again.

**Done when:** the database opens with a changed passphrase on a clean install;
the shortest timeout locks the app after backgrounding; disabling biometrics
leaves the passphrase as the only path; hidden amounts leave no financial value
visible on any screen.

### 5.2 Onboarding

**Status:** implemented and verified (2026-11-24). The wizard covers passphrase,
base currency, first account and categories; the demo profile is seeded by a
use case, opens without a passphrase and converts or deletes through the rekey
path. The demo lifecycle is covered by an instrumentation test.

- First run offers a choice: create a profile or open the demo profile (D-042).
- The create path is the full wizard: passphrase, base currency, accounts and
  categories.
- The demo profile seeds example data, is visibly marked and can be deleted.

**Done when:** the demo profile is browsable immediately after install, deleting
it leaves an empty database, and the wizard creates the first account and the
starter categories.

### 5.3 Multi-currency management

**Status:** implemented (2026-11-24); extended with scheduled and per-currency
refresh (2026-11-26). The rates screen lists the pairs in use, adds or overrides
a dated rate, shows history and deletes a point; the base currency can be changed
with a budget-conversion preview. ADR-0032, ADR-0033 and ADR-0037 are accepted.
Unit tests cover date-aware conversion, the budget conversion plan, the opt-in
refresh, the fallback merge and the rate precision; `lintDebug` and the debug
build are green. The instrumentation suite was not re-run because no device was
attached.

- A rate screen lists stored pairs, adds or overrides a rate and records the
  date it applies to.
- Refresh is user-controlled: an explicit action, or an opt-in schedule
  (on launch, weekly, monthly or a custom interval) evaluated on unlock with no
  background service. The explicit path, the opt-in fetch and the ECB plus
  open.er-api fallback are available (ADR-0032, ADR-0037).
- Each pair can be switched to manual-only, and one global precision controls
  the stored decimals (ADR-0037).
- The base currency can be changed with a preview of the effect on reports; open
  budget limits are converted atomically (ADR-0033).

**Done when:** budgets and analytics convert using the stored rates; changing
the base currency rescales every report consistently; a rate is fetched only
after a user action or an opted-in schedule.

### 5.4 Personalization

**Status:** implemented (2026-11-24). The bottom bar has three configurable
slots; any main destination, including Settings, can fill one, and the center
quick-add and More stay fixed. The choice lives in plaintext SharedPreferences
outside the encrypted database. ADR-0034 is accepted; unit tests cover the
preference sanitisation.

- Configure the three bottom bar slots, with Overview, Transactions and Accounts
  as defaults (D-039).
- The configuration is stored outside the encrypted database so the shell is
  available before unlock.

**Done when:** any supported screen can occupy a slot, the center quick-add and
the trailing menu stay fixed, and the choice survives a restart.

### 5.5 Data polish

**Status:** implemented (2026-11-24). The CSV import offers an interactive column
mapping when required headers are missing, and a tags screen renames or deletes
tags in place. Unit tests cover the mapping helpers and a custom-header round
trip; `lintDebug` and the debug/release builds are green.

- Interactive CSV column remapping before an import runs.
- A tags screen with rename and delete.

**Done when:** a file with unknown headers imports after a manual mapping, and
renaming a tag updates every entry that uses it.

**Blockers:** none.

**Exit criteria:** every rule in `technical/security.md`, D-039 and D-042 is
implemented or explicitly superseded, with tests for the new data paths.

**Not in scope:** accessibility and performance, store readiness and release
hardening (Phases 7 and 9), separate profiles, crypto, ROI and attachments.

## Phase 6 – Insights and capital depth

**Goal:** make Talex proactive, not just descriptive. Add the missing insight
layer (alerts and advice), open the capital roles and risk axis, close the
search gap, give subscriptions a first-class view, add category reports and
speed up entry with an inline calculator.

**Status:** complete (2026-11-26, 0.6.2). Capital roles and risk (6.2), alerts
and advice (6.3, 6.4), full-history search (6.5), the subscriptions overview
(6.6), category reports (6.7), the inline calculator (6.8) and the quality-of-life
items (6.1) are implemented; 0.6.2 polished daily entry with a calculator sheet,
an inline transfer form, a Refund type and a top-bar save. ADR-0035, ADR-0036 and
ADR-0038 are accepted; schema v5 ships.

### 6.1 Quality-of-life improvements

**Status:** implemented (2026-11-26, 0.6.2). Transactions are editable, the entry
form switches type between expense, income, split, refund and transfer, a refund
can be created from an expense, the demo banner left the main screens, and
Settings is grouped into General, Finance and About.

Small, high-value changes that make daily use faster and quieter. The Settings
structure in item 6 is owned by `product/ux.md`; visual details are a Phase 7
task.

1. **Edit transactions.** Every entry type can be opened, changed and saved in
   place with full revalidation. **Done when:** income, expense, transfer and
   split entries are all editable from the transaction list.
2. **Faster entry flow.** The center + opens the expense form directly instead
   of a type picker; a segmented control at the top switches between Expense,
   Income, Split, Transfer and Refund. **Done when:** + lands on the expense
   form and switching type keeps the entered amount.
3. **Refunds.** A refund reverses an earlier transaction (for example a 6 EUR
   Amazon expense refunded three days later): it links to the original, returns
   the amount to the account, stays in the history and is excluded from income,
   expense, budgets and reports. Whether it also nets the original out of
   statistics, and whether it is a new entry type, is an open decision (Q-042)
   that likely changes the schema. **Done when:** a refunded expense no longer
   inflates spending; the refund appears in history but not in income or
   category totals.
4. **Realistic demo profile.** Spread the seeded demo transactions across
   several weeks so the charts and trends are readable. **Done when:** the demo
   shows activity across multiple days, not one cluster.
5. **Quiet demo banner.** Remove the persistent demo-profile banner from the
   main screens; keep convert/delete in Settings only. **Done when:** the demo
   is marked only in Settings, not as a permanent banner.
6. **Restructured Settings.** Group the flat settings list into sections
   following `product/ux.md`; labels and order are finalized in Phase 7.
   **Done when:** Settings follows the agreed sections and every setting is
   reachable from its group.

### 6.2 Capital roles and risk

**Status:** implemented (2026-11-26). Schema v5 adds the columns; the overview
shows the role and risk breakdowns and the 80/20 risky share. Roles and risk are
edited on the asset account screen.

- Supersedes ADR-0016: works / idle / lost stays the primary metric; roles and
  risk become a second axis on valuation-based accounts (ADR-0035).
- Each valuation account gains a user-assigned role (income / neutral / drain)
  and a risk tier (low / medium / high), plus an optional reference monthly cash
  flow that does not affect balances or reports.
- New capital breakdowns on the overview: by role (three fixed buckets, always
  present) and by risk (three tiers; cash counts as low). Cash has no role.
- The 80/20 rule: the medium+high share drives the risky-allocation alert.
- Schema v5 adds the columns; the migration is additive and tested `v4 -> v5`.

**Done when:** assigning a role and risk to an asset shows it in the breakdown;
cash stays low-risk; the three role buckets render even when empty; the
works / idle / lost numbers are unchanged by roles and risk.

### 6.3 Alerts

**Status:** implemented (2026-11-26). Pure domain function with unit tests; the
overview shows a banner and Settings holds the thresholds and per-signal
switches.

- Five signals, computed on read with no background task and no network
  (ADR-0036): negative cash-flow streak, net-worth decline streak, budget
  exceeded, risky allocation, idle cash.
- Only completed months count for the streak signals; the budget signal uses the
  current month so the user can react in time.
- Thresholds are configurable in Settings; each signal can be switched off.
- A banner on the overview lists active alerts; the risky-allocation alert is
  muted there and shown on the capital screen (design detail for Phase 7).

**Done when:** two months of negative net raise the streak alert and one month
does not; an over-budget current month raises it; the thresholds come from
Settings; disabling a signal removes it.

### 6.4 Advice

**Status:** implemented (2026-11-26). Shown on the overview with the three tones;
split- and subcategory-aware.

- Three generators (ADR-0036): rising category, top unbudgeted category, and
  savings-rate trend.
- A dedicated advice list with positive / neutral / warning tones and an empty
  state when there is nothing to say.
- Advice respects splits and subcategory roll-up, unlike the reference.

**Done when:** a category up 30% on its 3-month average is flagged; a top
category without a budget is suggested; the savings-rate trend uses the last two
completed months.

### 6.5 Search across the full history

**Status:** implemented (2026-11-26). A search field on the transactions screen
filters by description, payee and notes; results open the entry.

- Search transactions by description, payee and notes (case-insensitive).
- Results open the matching entry in its month, with a clear path back.
- Works offline over the local database; a normal index is enough.

**Done when:** a query from any period finds old transactions; tapping a result
jumps to the correct month; clearing the query restores the transaction list.

### 6.6 Subscriptions and recurring overview

**Status:** implemented (2026-11-26, 0.6.1). The recurring screen shows the active
count and the monthly expense and income totals, and each row names its type.

- A dedicated screen lists recurring rules: amount, frequency, next due date and
  status (due, overdue, paused), grouped by income / expense / transfer.
- A monthly total of recurring expenses feeds the "lost" narrative on the
  overview.
- Reuses the existing recurring-rule model; no schema change.

**Done when:** the monthly total reconciles with the active rules; next-due
dates match the schedule rules; pausing a rule removes it from the total.

### 6.7 Category reports

**Status:** implemented (2026-11-26, 0.6.1). A ranking by expense or income and a
per-month drill-down, reached from the More menu and reusing the period selector.

- Drill-down: one category (with its children) over a chosen period, with total,
  per-month series and transaction count; empty months render as zero.
- Ranking: top categories by expense or income for a period, split-aware.
- Reuses the shared period selector from Phase 4.

**Done when:** a parent category total includes its children and split shares;
the ranking matches the category breakdown; transfers and system entries are
excluded.

### 6.8 Inline calculator in the amount field

**Status:** implemented (2026-11-26, 0.6.2). Amount fields open a calculator
sheet with digits, operators, parentheses, percent and a movable cursor; the
sheet can be dragged between a compact and a large layout. The parser is a pure
function with unit tests.

- The amount fields (quick add and the entry form) accept a small expression
  such as `20,10-12` or `20+5*2` and reduce it to one amount.
- A small safe decimal parser handles `+ - * /` and the locale decimal
  separator; no code evaluation, no new dependency.
- The reduced amount is what is stored; the expression is not saved.

**Done when:** `20,10-12` yields 8,10 in the field; an invalid expression falls
back to plain number entry; the parser is a pure function with unit tests.

**Decisions:** ADR-0035 (capital roles and risk), ADR-0036 (local insights).

**Blockers:** none after the two ADRs.

**Exit criteria:** the overview shows the roles/risk breakdowns and the insight
surfaces; alerts and advice fire on the defined rules; search finds any entry;
the subscriptions screen and category reports reconcile with the ledger; the
amount field evaluates expressions.

**Not in scope:** crypto, ROI calculator, attachments, forecast, bank-specific
CSV profiles, German localization.

## Phase 7 – Design and accessibility

**Goal:** transform Talex into a cohesive, tactile Material 3 Expressive
application with frosted matte blur, a two-island floating navigation dock,
spring-driven gestures, semantic haptics, segmented card containment, and full
accessibility compliance, governed by the written specification in
[product/ux.md](product/ux.md) and
[ADR-0039](decisions/0039-expressive-design-system.md).

**Status:** implemented (2026-12-01). 7.1 design tokens, theme engine, fonts,
haptics and frosted blur, 7.2 the two-island floating dock (final five-block
layout with a screen-centred `+` and shared pill/FAB width), 7.3 the shared
primitives plus the Settings / Appearance restructuring, 7.4 the Overview
capital dashboard, 7.5 the entry form and spring calculator, 7.6 the secondary
screens and the expressive Setup/Unlock flow, and 7.7 accessibility are in
place; ADR-0039 is accepted and ADR-0040 replaces its font choice. 0.7.0 was
released on 2026-12-01. The 7.8-7.10 dock correction and unified gesture ship
as 0.7.1, and 0.7.2 refines the entry form and the calculator.

### 7.1 Design tokens, theme engine, fonts and haptics (`ui/theme`, `ui/haptics`)

**Status:** implemented (2026-11-28). `AppearancePreferences`, the expanded
`TalexTheme` (seed palettes, AMOLED, selectable Outfit / Jakarta / Manrope /
System fonts with `tnum`), `TalexMotion`, `TalexHaptics` and
`Modifier.frostedGlass` are in place; unit tests and `lintDebug` are green and
the debug APK builds.

- Add `dev.chrisbanes.haze` (Apache-2.0) to `gradle/libs.versions.toml` and bundle
  the three open-source font families (`Outfit`, `Plus Jakarta Sans`,
  `Manrope`) in `app/src/main/res/font/` alongside `System Sans`.
- Build `AppearancePreferences` (plaintext `SharedPreferences`, available before
  unlock): theme mode (`System / Light / Dark`), dynamic color toggle, custom seed
  color swatches (`Emerald`, `Ocean`, `Violet`, `Rose`, `Amber`, `Slate`), Pure
  Black (`AMOLED`) toggle, font family choice, frosted blur toggle and haptic
  feedback toggle.
- Expand `TalexTheme` with role-based typography (`tnum` enforced on all monetary
  and numeric styles, heavy display/headline weights for top bars and section
  headers), the 10-step M3 Expressive shape tokens, and `Modifier.frostedGlass`
  backed by `Haze` with an opaque tonal fallback when blur is off.
- Implement `TalexMotion` (spatial vs. effects springs, `Modifier.tactilePressable`
  card sink, `LiquidStretch` velocity squash-and-stretch, and automatic `Calm`
  damping clamp when system animations are disabled).
- Implement `TalexHaptics` (`Feel`: `Tap`, `Press`, `Tick`, `ToggleOn`,
  `ToggleOff`, `Confirm`, `Reject`, `Rise`, `Fall`, `Cascade`) using Android
  `VibrationEffect.Composition` primitives (API 30+) with `View` fallbacks and
  debounce throttling.

**Done when:** changing theme, dynamic/seed color, AMOLED mode, font family, blur
or haptics in preferences updates the entire app immediately (including before
unlock); monetary styles render with tabular numerals (`tnum`); `TalexHaptics` and
`AppearancePreferences` have unit tests.

### 7.2 Two-island floating dock and `=FABs` speed-dial (`ui/navigation`)

**Status:** implemented (2026-11-28; refined 2026-11-29). The two-island frosted
dock now uses five equal blocks — the two left slots, the screen-centred `+`,
the third slot, and the FAB — with the pill and FAB sharing the width (the FAB
expands into an icon + label pill and the pill compresses). The `=FABs` speed-dial
supports tap and hold-and-slide, drag-to-select, scroll auto-hide and caps itself
to the space above the dock so every item stays on screen; `FabMenuState`
hit-testing has unit tests, and unit tests, `lintDebug` and the debug APK are
green.

- Replace the full-width flat bottom bar and `MoreSheet` with the two-island
  floating frosted dock (`[( #Page  #  (+)  # )]  [ = ]`):
  - **Left pill island:** three configurable slots around the circular contrast
    `(+)` button; only the active slot expands its text label (`#Page`) with
    `SpatialDefault` and an icon micro-animation while inactive slots show only
    their icon (`#`).
  - **Interactive pill drag-to-select:** holding and dragging horizontally across
    the pill slides and stretches (`LiquidStretch`) the active indicator across
    the three slots with `Feel.Tick` feedback and navigates on release.
  - **Right `[ = ]` FAB island and drop-up `=FABs` speed-dial:** shows the active
    overflow destination icon when on an overflow route; rotates `90°` to `×` when
    opened; fans frosted item cards upward with staggered spring entrance and
    `Haptics.cascade`; supports both tap-to-open and single-gesture
    hold-and-slide selection with magnetic hover zoom (`SpatialFast`) and
    `Feel.Tick` / `Feel.Confirm`.
  - **Scroll auto-hide:** connect a `NestedScrollConnection` so the floating dock
    slides and scales down on downward scroll and springs back on upward scroll.

**Done when:** the floating dock renders with frosted blur over scrolling content;
only the active slot shows its label; horizontal drag switches slots smoothly;
both tap and hold-and-slide work reliably on `[ = ]` with unit tests for
`FabMenuState` hit-testing; scrolling down hides the dock and scrolling up
restores it.

### 7.3 Core primitives and Settings / Appearance restructuring (`feature/settings`, `ui/component`)

**Status:** implemented (2026-11-28). The Settings hub and its Appearance,
Navigation, Currency, Security, Insights, Backup, Language and About
sub-screens are in place; the shared primitives are `TalexSegmentedGroup`,
`SegmentedListItem`, `TalexSegmentedPicker`, `MetricTile` and `EmptyStateCard`.
Unit tests, `lintDebug` and the debug APK are green.

- Build reusable M3 Expressive primitives in `ui/component/`:
  - `TalexSegmentedGroup` / `SegmentedListItem` (`2.dp` gap, `20.dp` outer corners,
    `4.dp` inner corners, spring corner morph on press/selection).
  - `TalexTopBar` and `TalexLargeTopBar` with frosted blur on scroll, expressive
    title typography, subtitle support and circular `FilledTonalIconButton` back
    navigation.
  - `MetricTile` (high-contrast paired containers) and `EmptyStateCard` (icon,
    title, explanation and primary CTA pill).
- Restructure `SettingsScreen` into a clean Tomato-style hub of segmented navigation
  rows (`Appearance`, `Navigation`, `Currency & Rates`, `Categories`, `Tags`,
  `Security & Privacy`, `Alerts & Insights`, `Backup & Portability`, `Language`,
  `About`) and dedicated sub-screens, including the new `AppearanceSettingsScreen`.

**Done when:** `SettingsScreen` has no flat clutter or raw dropdowns; every
sub-screen uses `TalexLargeTopBar` and `TalexSegmentedGroup`; all appearance
controls work end-to-end.

### 7.4 Hero Moment #1 – Overview capital dashboard redesign (`feature/overview`)

**Status:** implemented (2026-11-28). The Overview now has the interactive Net
Worth hero with a scrubable 30-day sparkline, the Works / Idle / Lost trio, the
segmented role/risk profile with the 80/20 marker, paired cash-flow tiles, top
spending categories and tonal advice.

- Redesign `OverviewScreen` around the new visual hierarchy:
  - Interactive **Net Worth Hero Card** (`28.dp` shape) with `displayMedium` Bold
    `tnum` balance, 30-day delta & savings-rate pills, and an interactive 30-day
    sparkline that supports press-and-scrub inspection with `Feel.Press` and
    `Feel.Tick`.
  - High-contrast **`Works / Idle / Lost` Trio Tiles** (`primaryContainer`,
    `secondaryContainer`, `surfaceContainerHigh` / `error` accent) with share bars.
  - Segmented **Capital Profile stack** (`By Role` and `By Risk` with stacked
    distribution bars and the `80/20` risky-share indicator).
  - Paired **Monthly Cash Flow (`Income / Expenses`)** tiles, segmented **Top 5
    Categories** with progress bars, and tonal **Advice** rows.

**Done when:** Overview visually distinguishes the Hero Net Worth card, the three
capital buckets, the role/risk distribution and monthly cash flow; pressing/scrubbing
the Hero sparkline inspects historical points with haptics.

### 7.5 Hero Moment #2 – Quick Add, Entry Form and Spring Calculator (`feature/entries`, `ui/component/Calculator.kt`)

**Status:** implemented (2026-11-28). The connected `EntryTypeBar`, the Hero
Amount card, tonal bottom-sheet pickers and the velocity-seeded, haptic
calculator are in place; unit tests, `lintDebug` and the debug APK are green.

- Upgrade `EntryEditScreen` and `TransferEditScreen`:
  - Connected expressive `EntryTypeBar` (`Expense`, `Income`, `Split`, `Transfer`,
    `Refund`) with shape morphing (`8.dp -> CircleShape`) and `Feel.ToggleOn`.
  - Prominent Hero Amount trigger card with currency badge.
  - Replace all `OutlinedButton + DropdownMenu` pickers (account, destination
    account, category, refund target, date) with frosted/tonal bottom-sheet
    pickers and horizontal filter chip strips.
- Upgrade `CalculatorSheet`:
  - Replace fixed `tween(220)` animations with velocity-seeded `SpatialDefault`
    springs (`initialVelocity` from drag release) while keeping `1:1` (`snapTo`)
    tracking during drag.
  - Add tactile press scaling (`0.92f`) and semantic haptics (`Feel.Tap` on keys,
    `Feel.Tick` on caret move, `Feel.Rise`/`Fall` on snap, `Feel.Confirm` on
    commit, `Feel.Reject` + shake spring on error).

**Done when:** creating or editing any transaction type uses zero legacy dropdown
buttons; the calculator sheet tracks 1:1 and settles with a velocity-aware spring
and haptics.

### 7.6 Secondary screens visual pass and Hero Moment #3 (`feature/*`)

**Status:** implemented (2026-12-01). Setup and Unlock use the expressive
wizard/unlock layout with semantic haptics, a rejection shake and safe-area
padding; Transactions group by day into segmented stacks; Accounts, Assets,
Budgets, Goals, Analytics, Reports and Recurring use the shared segmented
containment, animated bars and chart headers.

- **Setup & Unlock (`SetupScreen`, `UnlockScreen`):** expressive welcome layout,
  segmented wizard progress indicator, `Feel.Confirm` on unlock, `Feel.Reject` +
  horizontal shake spring on wrong passphrase, and full edge-to-edge safe-area /
  IME padding on API 26–35+.
- **Transactions (`EntriesScreen`):** frosted search/filter header, date-grouped
  segmented transaction stacks (`2.dp` intra-day gap) with daily net headers and
  tonal category icon tiles.
- **Accounts, Assets, Budgets, Goals, Analytics, Reports, Recurring:** apply
  `TalexSegmentedGroup`, expressive `PeriodSelector` pills, animated `12.dp`
  rounded progress bars, Tomato-style chart summary headers (`displaySmall`
  `tnum`), and bottom list padding (`104.dp`) for the floating dock.

**Done when:** every screen in the app shares the same segmented containment,
typography, frosted top bar, empty states and floating-dock clearance.

### 7.7 Accessibility and self-audit (`material-design-3-ui`)

**Status:** implemented (2026-12-01). Amounts and charts expose masked TalkBack
labels, chart summaries are localized, the dock exposes tab and button roles
with a non-gesture action, and hero amounts auto-size instead of clipping at
large font scales. Physical-device TalkBack and 200% font verification remain
part of the release smoke test.

- Enforce `>= 48.dp` touch targets across all custom controls (dock slots, FAB
  speed-dial, period selector, chips).
- Wire `LocalAmountsHidden` into semantics so hidden money amounts and charts
  never leak financial values to TalkBack (`"Amount hidden"` / `"Chart hidden"`).
- Add descriptive `contentDescription` summaries to all Canvas charts (Overview
  sparkline and Analytics charts) and full `Role.Tab` / `Role.Button` accessibility
  actions to the floating dock and `=FABs` menu.
- Verify `200%` font scaling without clipping and run the 8-category
  `material-design-3-ui` self-audit across all screens.

**Done when:** TalkBack navigates every screen and the `=FABs` speed-dial in
logical order without leaking masked amounts; `200%` font scale does not clip
amounts; unit tests, `lintDebug` and physical-device instrumentation tests pass.

### 7.8 Dock correctness (`ui/navigation/TalexDock.kt`)

**Status:** implemented (2026-12-02); ships in 0.7.1.

- Animate the slot label colour from `onPrimaryContainer` to
  `onSurfaceVariant` when the highlight leaves, so the closing label never fades
  out as dark text over the frosted pill.
- Measure the `=FABs` items in root coordinates and hit-test the real bands, so
  the item under the finger is the item that is selected.
- Pin the add button to the screen centre: the left slot group has a fixed width
  and the right group absorbs the FAB growth, so a long FAB label squeezes only
  the third slot down to its minimum before the label ellipsizes.
- Hide the dock only on consumed scroll, so a screen whose content fits no
  longer hides the dock on a swipe.

**Done when:** switching slots leaves no dark label on the frosted pill; the
speed-dial selects the item under the finger; the add button stays centred at
every FAB width; a non-scrolling screen never hides the dock.

### 7.9 Unified dock gesture (`ui/navigation/TalexDock.kt`)

**Status:** implemented (2026-12-02); ships in 0.7.1.

- One gesture handler spans the pill and the FAB. A still finger is detected
  through a timeout, so a plain long-press opens the speed-dial.
- The finger can travel from a slot into the fan and back onto the pill without
  lifting; dragging back onto a slot resumes slot selection.
- A long-press without sliding leaves the menu open; a slide selects on release.

**Done when:** a long-press opens the menu without moving; the finger can move
from a slot to a speed-dial item and back; unit tests cover the slot and band
hit-testing.

### 7.10 Dock visual polish (`ui/navigation/TalexDock.kt`)

**Status:** implemented (2026-12-02); ships in 0.7.1.

- Tab icons default to `22.dp` and shrink to `0.9f` while pressed.
- The active slot label uses `titleMedium` with step auto-size down to `11.sp`
  and word-boundary wrapping, so it is visibly larger without clipping.
- The overflow FAB uses the three-line menu icon when it is not showing an
  active overflow destination.

**Done when:** icons and labels are larger at rest, shrink on press, and the
FAB shows the menu glyph on a pill slot.

**Decisions:** D-039–D-043, ADR-0034, ADR-0039.

**Blockers:** none.

**Not in scope:** new ledger or analytics domain features beyond Phase 6;
post-release refractive liquid-glass shaders; post-release custom motion preset
sliders; store listing graphics.

## Phase 8 – Product polish and settings depth

**Goal:** finish the daily-use surfaces that Phase 7 left functional but plain:
settings depth, a reorderable navigation model, the remaining dialogs, the
category and tag workflows, and a short list of quality-of-life additions.
Everything stays local: no new network and no new data model.

**Status:** implemented (2026-12-03, 0.8.0). 8.1 appearance, 8.2 navigation zones,
8.3 screenshot switch and `Never` timeout, 8.4 language sheet, 8.5 About, 8.6
nested categories, 8.7 tags editor and autosuggest, 8.8 shared dialogs and
menus, 8.9 quality-of-life additions and the new 8.10 insights feed are in
place. ADR-0041 and ADR-0042 are accepted. Unit tests, `lintDebug` and the
debug/release builds are green; the instrumentation suite waits for a device.
0.8.1 (2026-12-08) ships the Phase 8 follow-up bugfixes: deletion undo across
entries, transfers, accounts, categories, tags, goals and recurring rules;
category colours in the transaction list and the analytics legend; localized
language names; the renamed Insights surface; and a real window blur behind the
calculator on Android 12+. 0.8.2 (2026-12-08) adds tunable blur strength and
opacity, the dock confirmation check, the three-dot form action capsule, restores
the calculator's frosted backdrop by rendering it in-window, and fixes the
calculator fling twitch. 0.8.3 (2026-12-08) consolidates the follow-up work:
the blur options open automatically with no duplicate switch, Transfer and Refund
swapped, a quieter three-dot form action, the dock returns on setting changes,
the account screen was redesigned with a balance hero and a day-grouped history,
the account type picker moved to a draggable sheet, and the calculator now opens
above amount dialogs without closing them or dimming the screen.

### 8.1 Appearance: expanded palettes and a dynamic-first row

- Add curated seed colours next to the current six, and put the **Dynamic**
  swatch first when the platform supports it.
- The dynamic swatch and the switch are one control: enabling the switch selects
  the first swatch, and picking another swatch turns the switch off and applies
  the chosen seed.

**Done when:** the swatch row leads with Dynamic; the switch and the swatch stay
in sync in both directions; a chosen seed survives a restart.

### 8.2 Navigation: three zones with drag reordering

- Replace the slot-picker sheet with one reorderable list split into **Dock**
  (exactly three), **FAB menu** (the overflow speed-dial) and **Hidden**
  (screens that keep their routes but leave the chrome).
- Each row has a drag handle; dragging reorders it inside its zone, and the
  handle menu moves it between zones. Dock order follows list order.
- Settings stays reachable in the Dock or the FAB menu and cannot be moved to
  Hidden.
- Amends ADR-0034; the choice stays in plaintext preferences.

**Done when:** dragging reorders a row inside its zone; the handle menu moves a
row between zones; the dock reflects the order; Settings cannot be hidden; the
choice survives a restart.

### 8.3 Security: screenshots and unlock convenience

- Add an **Allow screenshots** switch, off by default, so `FLAG_SECURE` stays on
  unless the user opts out (shipped in 0.7.3).
- Add a **Never** re-lock timeout that keeps the open session in memory; the
  passphrase is still required after a cold start and the key is not persisted.
  Amends ADR-0030.

**Done when:** the screenshot switch flips `FLAG_SECURE` at runtime; the Never
timeout keeps the app open until a manual lock or a process restart.

### 8.4 Language: bottom-sheet picker

- Open the language choice as a bottom sheet with segmented styling, instead of
  filter chips.

**Done when:** tapping Language opens the sheet, choosing a language applies it
and recreates the activity, and the sheet follows the theme.

### 8.5 About: license, contributions and developer

- Expand About with the GPL-3.0 license, placeholders for donations and
  translation help, and a developer card with contact and source links.

**Done when:** About shows version, license, the two placeholder actions and the
developer card, with no emojis and no external network calls.

### 8.6 Categories: nested subcategories

- Replace the `-` prefix with a nested presentation: parent rows, indented
  children and a clear parent-child affordance, reusing the segmented stacks.

**Done when:** a parent lists its children indented; archiving and the
unnecessary flag stay reachable; long names wrap without clipping.

### 8.7 Tags: full editor and autosuggest

- Redesign the tags screen with create, rename and delete in one place.
- Add tag input to the entry form with autosuggest from existing tags and a
  quick list, keeping case-insensitive de-duplication.

**Done when:** a tag can be created on the tags screen and added to an entry
through autosuggest without leaving the form.

### 8.8 Dialogs and remaining windows

- Bring the remaining raw `DropdownMenu` and `AlertDialog` call sites to the
  shared expressive patterns: tonal containers, sheet pickers and segmented
  lists.

**Done when:** screens use the shared `TalexMenu` and `TalexDialog` wrappers
instead of raw Material menus and dialogs.

### 8.9 Quality-of-life additions

- Open a quick-entry chooser from a long-press on the centre add button.
- Draw a circular (donut) breakdown in analytics next to the existing charts.
- Add a sort control to the transaction list (date, amount, category).
- Make the demo profile realistic, with data spread across several months.

**Done when:** the add button opens the chooser; analytics shows the donut; the
transaction list sorts by the chosen key; the demo reads like real history.

### 8.10 Insights feed: alerts, advice, motivation and forecasts

- Move alerts and advice off the overview into one dedicated **Insights** screen,
  reachable from the dock or the FAB menu.
- Four ordered sections: alerts, advice, motivation and forecasts.
- Motivation: completed and in-progress goals, budget and savings streaks,
  current-month budget headroom and net-worth growth.
- Forecasts: goal completion pace, budget month-end projection and recurring
  payments due in the next seven days.
- Everything is computed on read from existing data; no schema change, no
  background task and no network (ADR-0041). Settings gains motivation and
  forecast switches.

**Done when:** the feed shows the four sections with correct messages; the
overview no longer renders alerts or advice; the screen appears in the FAB menu
and can fill a dock slot; the calculations are pure functions with unit tests.

**Decisions:** ADR-0034 amendment (navigation zones), ADR-0030 amendment (Never
timeout), ADR-0041 (insights feed), ADR-0042 (navigation zones and session
convenience). The screenshot switch shipped in 0.7.3 and is captured by
ADR-0042.

**Blockers:** none.

**Not in scope:** device synchronization, crypto portfolios, separate profiles,
desktop and web clients.

## Phase 9 – Feature completeness for release

**Goal:** add the remaining product features that make 1.0.0 feel complete: a
customizable block-based Overview, expressive screen transitions with the Android
back-gesture preview, category and account icons, full sorting, a rich realistic
demo profile, a rebuilt full-fidelity export/import surface, better analytics, a
guarded delete-all-data action and German localization. Nothing here changes the
core ledger model; the only schema change is the additive category-icon column
(v6).

**Status:** complete (2026-12-10, 0.9.0). 9.1 the customizable Overview with
eleven blocks (the five shipped ones plus investments, budgets, goals, assets,
subscriptions and insights; ADR-0043), 9.2 screen transitions and predictive
back (ADR-0044), 9.3 assignable category icons with schema v6, 9.4 the shared
sort control, 9.5 the multi-currency demo with cross-currency transfers and
subscriptions, 9.6 the full-fidelity CSV dataset set (ADR-0047, supersedes
ADR-0027), 9.7 the account redesign and analytics summaries, 9.8 the
triple-confirmed wipe (ADR-0045), 9.9 the German translation and 9.10 the
quick-add fan (ADR-0046).

### 9.1 Customizable Overview dashboard

**Status:** implemented (2026-12-10). All eleven blocks are available; the six
extra ones ship hidden so the default install keeps the five-block hierarchy.

- The Overview becomes a reorderable stack of blocks, each a self-contained
  metric or chart: Net Worth hero, Capital (works/idle/lost), Expenses by
  category, Income vs expenses, Budgets, Goals, Assets and liabilities,
  Subscriptions and a compact Insights summary.
- An edit mode (a pencil action or a long-press) reveals the block list with
  drag handles, a per-block visibility switch and a reset-to-default action.
- The layout is UI chrome, not financial data, so it lives in plaintext
  preferences outside the encrypted database (amends the ADR-0034 pattern).
- Each block computes from the existing repositories; the capital and category
  math is reused from the current Overview.

**Done when:** blocks can be reordered and hidden, the choice survives a
restart, every block reconciles with the ledger, and the default layout matches
the current Overview hierarchy.

### 9.2 Screen transitions and predictive back

**Status:** implemented (2026-12-10, refined in 0.9.2). Top-level switches use
the Material fade-through and hierarchy pushes use the platform
fade-while-sliding pattern with M3 duration easing (ADR-0048, supersedes the
spring mechanics of ADR-0044); reduced motion keeps short fades.

- The NavHost gains enter/exit transitions: a clean fade-through for top-level
  destinations and a short fade while sliding for hierarchy pushes and pops.
- Shared-element transitions were dropped from the first release: the account,
  category and goal cards stay static while their detail screens slide in.
- The Android back gesture previews the destination on Android 13+ through the
  on-back-invoked callback; older devices keep a plain back. The flat
  `navigateTopLevel` stack and the calculator, sheet and dialog back paths are
  verified against it.

**Done when:** switching top-level destinations, opening and closing a detail
screen and the back gesture all animate consistently; reduced motion disables
them; back navigation never breaks the flat stack.

### 9.3 Category and account icons

- Account icons are derived from the account type, so no data changes.
- Categories gain an assignable icon from a small curated set next to their
  colour; the icon key is stored in a new nullable `categories.icon` column
  (schema v6, additive migration with tests).

**Done when:** every account type and category renders a stable icon; the
category icon round-trips through migration and export; the migration `v5 -> v6`
is tested.

### 9.4 Full sorting

- A consistent sort control covers transactions, accounts, categories, goals,
  budgets and recurring rules with sensible keys per list; the choice is
  remembered per screen.

**Done when:** every list sorts by its chosen key and the choice survives
navigation.

### 9.5 Realistic demo profile

- The demo becomes a believable multi-currency history: several accounts across
  currencies, entries spread over four or more months, active subscriptions,
  realistic budget limits, multiple goals including a completed one, assets with
  a valuation history and cross-currency transfers.

**Done when:** the demo drives the Overview blocks, analytics and reports with
realistic, readable charts and no placeholder clusters.

### 9.6 Export, import and backup rebuilt

**Status:** implemented (2026-12-10). Six CSV datasets with idempotent upserts
and an import report; ADR-0027 is superseded by ADR-0047.

- A single polished Backup & Portability surface replaces the scattered actions.
- The CSV format is rebuilt to full fidelity: accounts, categories,
  transactions, budgets and goals, keeping the idempotency and validation rules;
  this supersedes ADR-0027 (pre-1.0, so no format migration is required).
- The encrypted `.talex` snapshot (ADR-0028) stays the complete-database
  artifact and is presented next to the CSV options with clear plaintext
  warnings.

**Done when:** a full round-trip through CSV preserves accounts, categories,
transactions, budgets and goals; the surface explains each option; restore of
the `.talex` snapshot is still tested on a clean install.

### 9.7 Accounts redesign and analytics polish

- The accounts list and detail screens are brought fully into the segmented,
  frosted style of the rest of the shell. The detail was redesigned in 0.8.3:
  large top bar, balance hero, one action capsule and a day-grouped history.
- Analytics and category reports are polished: the donut already uses category
  colours, and the charts gain clearer legends, empty states and any missing
  TalkBack summaries.

**Done when:** accounts share the shell's visual language, and every chart has
an empty state and an accessible summary.

### 9.8 Delete all data

- A danger-zone action wipes the whole database behind a triple confirmation
  (three explicit toggles), consistent with `technical/security.md`; it is never
  offered silently and is covered by tests.

**Done when:** three toggles are required to proceed, the wipe clears every
table, and the app returns to the setup flow.

### 9.9 German localization

**Status:** implemented (2026-12-10). `values-de` carries every string and
plural; the language picker lists German next to English and Ukrainian.

- A complete German translation ships alongside English and Ukrainian. It is a
  Phase 9 deliverable but not a 1.0.0 gate; the release proceeds without it if
  the translation is incomplete.

**Done when:** every user-facing string has a German value and the language
picker lists the three languages localized to the active language.

### 9.10 Quick-add fan

- Hold the centre `+` and swipe up to open a half-ring of transaction types above
  the button; release on a sector to open the entry form with that type selected
  (ADR-0046).
- Two to five sectors from Expense, Income, Split, Transfer and Refund; the
  default set is Transfer, Expense, Income and Refund, matching the sketch. The
  set is reordered and toggled in **Settings ▸ Navigation ▸ Quick-add fan** and
  stored in plaintext preferences.
- The plain long-press sheet stays as the discoverable and screen-reader path;
  the entry route learns `SPLIT` and `REFUND` so the fan can land on them.

**Done when:** a hold-and-swipe release on a sector opens the right form; the
dead zone opens an Expense and an outside release cancels; the configured set
survives a restart; the hit test is covered by unit tests.

**Decisions:** a dashboard-block ADR (model and plaintext layout), a transitions
and predictive-back ADR, an extended-CSV ADR superseding ADR-0027, a
delete-all-data ADR, the `categories.icon` migration under ADR-0021, and
ADR-0046 for the quick-add fan.

**Blockers:** none; the decisions above are recorded before their code.

**Not in scope:** device synchronization, crypto portfolios, separate profiles,
ROI calculator, attachments, desktop and web clients.

## Phase 10 – Release hardening

**Goal:** make the application ready to ship as 1.0.0.

**Status:** planned.

- Security review against `technical/security.md` (the checklist at the end).
- Performance and large-data testing (10,000+ entries).
- Release signing and store readiness (listing, screenshots, Data Safety form).
- GPL-3.0 compliance and license notices.
- Documentation review: commands, ADRs and open questions are current.
- Instrumentation run and a full smoke path on a physical device.

**Exit criteria:** the release checklist is satisfied, the license obligations
are met, and a fresh install passes the full smoke path.

## Later

These are deliberately outside the first release:

| Item | Why later | Related |
|---|---|---|
| Separate profiles | One user first; profiles affect storage and UI. | D-027 |
| Crypto portfolios and prices | External provider dependency; not core to the first release. | – |
| ROI calculator | Useful, but independent of the ledger and capital model. | – |
| Attachments and receipts | Not in the data model yet. | – |

**Dropped from the plan:** forecast and planned expenses, and bank-specific CSV
profiles.

**Explicitly out of the first release:** bank integrations or aggregators (D-019),
device synchronization (D-035), a mandatory server, cloud accounts, telemetry,
and web or desktop clients.

## Critical path

1. **Phases 0-6 are complete (0.6.2).** Phase 7 is implemented; 0.7.0 is
   released and 0.7.1 ships the dock correctness, unified gesture and visual
   polish.
2. **Phase 1 proves** encryption, portability, the design shell and the vertical
   slice.
3. **Phase 2 builds** the ledger and the cash-side capital view.
4. **Phase 3 adds** budgets, goals, assets and liabilities.
5. **Phase 4 makes** the data portable and understandable.
6. **Phase 5 completes** security settings, onboarding, multi-currency
   management, personalization and the remaining data polish.
7. **Phase 6 adds** the insight layer (alerts, advice), capital roles and risk,
   search, subscriptions, category reports, the calculator sheet, the refund type
   and the inline transfer form.
8. **Phase 7 rebuilds** the expressive design system: frosted blur chrome, the
   two-island floating dock, segmented containment, selectable fonts and themes,
   semantic haptics, spring gestures and accessibility.
9. **Phase 8 polishes** settings depth, navigation zones, security switches,
   categories, tags, dialogs and the remaining quality-of-life items, and adds
   the dedicated insights feed (alerts, advice, motivation, forecasts).
10. **Phase 9 completes** the release feature set: the customizable Overview
    blocks, screen transitions and predictive back, category and account icons,
    full sorting, a realistic demo profile, the rebuilt export/import surface,
    analytics polish, delete-all-data, German localization and the quick-add fan
    (0.9.0).
11. **Phase 10 hardens** security, performance and release, then ships 1.0.0.

Do not start a phase before its blockers are closed. If a decision changes after
code exists, write a superseding ADR and a migration plan; do not rewrite an
accepted ADR.
