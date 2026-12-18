# Decision Log

Read this when you are making a significant decision, checking whether a choice
is already settled, or superseding an old decision.

**Status:** active. Baseline decisions below come from the project brief. New
decisions use an ADR.

## How decisions are recorded

1. Copy [../templates/adr.md](../templates/adr.md) to
   `NNNN-short-title.md` in this folder, using the next number.
2. Set the status to `Proposed`, `Accepted`, `Rejected` or `Superseded`.
3. State the context, the decision and its consequences. Include alternatives
   that were considered.
4. Add a row to the index below.
5. Never rewrite an accepted ADR to change its meaning. Write a new one that
   supersedes it.

Small, easily reversible choices do not need an ADR. If a choice is hard to
reverse, affects data, security or public contracts, or would surprise a future
contributor, record it.

## Baseline decisions

These are established by the project brief and are binding until superseded.

| ID | Decision | Status |
|---|---|---|
| D-001 | Talex is local-first: core features work fully offline with no mandatory account or server. | Accepted |
| D-002 | Android is the first platform; desktop and web may follow. | Accepted |
| D-003 | Financial data is encrypted at rest and access is protected by biometric authentication. | Accepted |
| D-004 | The user controls backup, restore, export and migration of their complete data. | Accepted |
| D-005 | There is no device synchronization; export/import of the snapshot replaces it. | Accepted |
| D-006 | The domain model stays independent of Android to allow future clients. | Accepted |
| D-007 | REF01 is a functional reference only; no code, structure or implementation is copied. | Accepted |
| D-008 | Multiple accounts are first-class; balances are computed from initial balances and financial entries. | Accepted |
| D-009 | Transfers are treated separately from ordinary income and expenses. | Accepted |
| D-010 | Monetary amounts are stored as integers in minor units and always associated with a currency. | Accepted |
| D-011 | All financial data lives in a single encrypted local SQLite database. | Accepted |
| D-012 | Primary stance: a personal tool first, to be shared with others later. | Accepted |
| D-013 | Product core: the capital dashboard, simple by default with depth for power users. | Accepted |
| D-014 | MVP core: accounts, transactions, categories and financial overview on the security and portability foundation. | Accepted |
| D-015 | Distribution model: free and open source. | Accepted |
| D-016 | The capital dashboard shows idle, working and lost money from the first version. | Accepted |
| D-017 | Subscriptions are recurring transactions with a category, not a separate entity. | Accepted |
| D-018 | Multiple currencies are supported from the first release. | Accepted |
| D-019 | No bank integrations; manual entry and CSV import only in the initial product. | Accepted |
| D-020 | All financial data lives in one portable encrypted database file, openable on any device with the master passphrase. | Accepted |
| D-021 | The master passphrase is the root of trust; biometric unlock is a local convenience. | Accepted |
| D-022 | Backups are encrypted copies or consistent snapshots; there is no server-side recovery. | Accepted |
| D-023 | Future sync is file-level local sync of consistent encrypted snapshots, not a live WAL database. | Superseded by D-035 |
| D-024 | The ledger uses single-entry accounting with explicit transfer pairs. | Accepted |
| D-025 | Accounts, assets and liabilities share one account model with types and valuation entries. | Accepted |
| D-026 | UI languages: English base, Ukrainian translation, German next; no Russian UI. | Accepted |
| D-027 | One user profile now; future versions may allow separate profiles against one database. | Accepted |
| D-028 | First-release analytics: income/expenses, category breakdown and net-worth trend. | Accepted |
| D-029 | License: GNU GPL v3.0. | Accepted |
| D-030 | Exchange rates are stored locally; selected currencies refresh on explicit user action; a per-transaction override is optional. | Accepted |
| D-031 | No separate recovery key in the first version; the master passphrase plus an encrypted backup is the recovery path. | Accepted |
| D-032 | Backup is an encrypted database snapshot; CSV is the plaintext import/export format. | Accepted |
| D-033 | Persistent entity identifiers are UUIDv7, stored as text. | Accepted |
| D-034 | The database key is derived from the master passphrase with Argon2id. | Accepted |
| D-035 | No device synchronization; portability is export/import of the encrypted snapshot. | Accepted |
| D-036 | The encrypted database lives in the app's internal storage and is not exposed to other apps. | Accepted |
| D-037 | No Android system or cloud backup; the database is excluded from automatic backup. | Accepted |
| D-038 | Backups are manual exports with a reminder; no scheduled background backup. | Accepted |
| D-039 | Navigation: a configurable bottom bar with a center quick-add button and a trailing animated FAB menu. | Accepted |
| D-040 | Visual style: Material 3 with dynamic color, in light and dark themes. | Accepted |
| D-041 | Quick add: the center button opens a fast transaction form. | Accepted |
| D-042 | Onboarding: a wizard (passphrase, currency, accounts, categories) with a create-or-demo choice. | Accepted |
| D-043 | Overview: capital cards with small inline charts. | Accepted |

## Index

| ADR | Title | Status |
|---|---|---|
| [ADR-0001](0001-application-id.md) | Application ID `io.github.flassuu.talex` | Accepted |
| [ADR-0002](0002-android-baseline.md) | Android baseline: minSdk 26, latest stable compile/target SDK | Accepted |
| [ADR-0003](0003-authentication-fallback.md) | Biometric authentication with an app-specific PIN fallback | Superseded by ADR-0004 |
| [ADR-0004](0004-portable-encrypted-database.md) | Portable encrypted database with a master passphrase | Accepted |
| [ADR-0005](0005-license-gpl-3.0.md) | License: GNU GPL v3.0 | Accepted |
| [ADR-0006](0006-uuidv7-identifiers.md) | UUIDv7 identifiers | Accepted |
| [ADR-0007](0007-argon2id-kdf.md) | Argon2id key derivation | Accepted |
| [ADR-0008](0008-split-transactions.md) | Split transactions across one category tree | Accepted |
| [ADR-0009](0009-recurring-generation.md) | Catch-up generation of recurring transactions | Accepted |
| [ADR-0010](0010-budget-model.md) | Monthly budget with effective-dated limits | Accepted |
| [ADR-0011](0011-category-hierarchy.md) | One-level category hierarchy with archival | Accepted |
| [ADR-0012](0012-opening-balance.md) | Opening balance as a system entry | Accepted |
| [ADR-0013](0013-cross-currency-transfer.md) | Cross-currency transfer with both amounts and a stored rate | Accepted |
| [ADR-0014](0014-single-app-module.md) | Start with a single `:app` module | Accepted |
| [ADR-0015](0015-no-synchronization.md) | No synchronization; export/import portability | Accepted |
| [ADR-0016](0016-capital-metrics.md) | Capital metrics: simple works / idle / lost model | Superseded by ADR-0035 |
| [ADR-0017](0017-goals-independent.md) | Savings goals are independent of accounts | Accepted |
| [ADR-0018](0018-liabilities-negative-accounts.md) | Liabilities as negative-balance accounts | Accepted |
| [ADR-0019](0019-kdf-metadata-sidecar.md) | KDF metadata sidecar for the encrypted database | Accepted |
| [ADR-0020](0020-phase-1-schema.md) | Phase 1 database schema v1 | Accepted |
| [ADR-0021](0021-migration-policy.md) | Database migration policy | Accepted |
| [ADR-0022](0022-account-deletion-and-adjustment.md) | Account deletion and balance adjustment | Accepted |
| [ADR-0023](0023-valuation-accounts.md) | Valuation-based asset accounts and manual valuations | Accepted |
| [ADR-0024](0024-unnecessary-category-flag.md) | The "unnecessary" category flag for the lost metric | Accepted |
| [ADR-0025](0025-assets-liabilities-metrics.md) | Assets in works, liabilities in net worth only | Accepted |
| [ADR-0026](0026-goal-currency.md) | Each savings goal has one currency | Accepted |
| [ADR-0027](0027-csv-format.md) | CSV import/export format | Superseded by ADR-0047 |
| [ADR-0028](0028-backup-container.md) | Single-file encrypted snapshot container | Accepted |
| [ADR-0029](0029-change-master-passphrase.md) | Changing the master passphrase | Accepted |
| [ADR-0030](0030-lock-policy.md) | Lock timeout and biometric control | Accepted |
| [ADR-0031](0031-demo-profile.md) | Demo profile lifecycle | Accepted |
| [ADR-0032](0032-exchange-rate-refresh.md) | Manual and opt-in exchange-rate refresh | Accepted; scheduled refresh added by ADR-0037 |
| [ADR-0033](0033-change-base-currency.md) | Changing the base currency | Accepted |
| [ADR-0034](0034-configurable-bottom-bar.md) | Configurable bottom bar slots | Accepted |
| [ADR-0035](0035-capital-roles-risk.md) | Capital roles and risk tiers as a second axis | Accepted |
| [ADR-0036](0036-local-insights.md) | Local proactive insights (alerts and advice) | Accepted |
| [ADR-0037](0037-scheduled-rate-refresh.md) | Scheduled and per-currency rate refresh | Accepted |
| [ADR-0038](0038-refunds.md) | Refunds linked to an original expense | Accepted |
| [ADR-0039](0039-expressive-design-system.md) | Expressive design system, frosted blur and floating dock | Accepted; font choice superseded by ADR-0040 |
| [ADR-0040](0040-font-family-outfit.md) | Outfit replaces Google Sans Flex as the expressive font | Accepted |
| [ADR-0041](0041-insights-feed.md) | Dedicated insights feed with motivation and forecasts | Accepted |
| [ADR-0042](0042-navigation-zones-and-session.md) | Navigation zones, Never timeout and screenshot opt-out | Accepted |
| [ADR-0043](0043-overview-block-layout.md) | Customizable Overview block layout | Accepted |
| [ADR-0044](0044-screen-transitions.md) | Screen transitions and predictive back | Superseded by ADR-0048 |
| [ADR-0045](0045-delete-all-data.md) | Delete all data behind three confirmations | Accepted |
| [ADR-0046](0046-quick-add-fan.md) | Quick-add fan of transaction types | Accepted |
| [ADR-0047](0047-full-csv-datasets.md) | Full-fidelity CSV dataset set | Accepted; supersedes ADR-0027 |
| [ADR-0048](0048-screen-transition-patterns.md) | Material transition patterns for screen changes | Accepted; supersedes the motion mechanics of ADR-0044 |
| [ADR-0049](0049-labels-and-icons.md) | Labels replace tags, and one shared icon set | Accepted |
| [ADR-0050](0050-dock-gesture-machine.md) | One dock gesture state machine | Accepted; fan entry and exit superseded by ADR-0051 |
| [ADR-0051](0051-fan-dock-boundary.md) | The fan boundary is the dock row's top edge | Accepted; supersedes the fan entry and exit rules of ADR-0050 |
| [ADR-0052](0052-merged-settings-export.md) | One settings-and-preferences CSV export | Accepted |
| [ADR-0053](0053-slide-to-confirm-wipe.md) | Slide-to-confirm wipe guard | Superseded by ADR-0065; supersedes the guard mechanics of ADR-0045 |
| [ADR-0054](0054-fan-tiles-and-lifted-plus.md) | Fan tiles anchor on a lifted plus | Accepted; tile geometry and lift motion superseded by ADR-0055 |
| [ADR-0055](0055-fan-tiles-and-finger-lift.md) | Fan tiles follow the finger with a constant gap | Accepted; supersedes the tile geometry and lift motion of ADR-0054 |
| [ADR-0056](0056-dock-enabled-on-form.md) | The dock stays enabled on the transaction form | Accepted; supersedes the form lock of ADR-0055 |
| [ADR-0057](0057-layouts-hub-and-calculator-preferences.md) | Layouts hub and calculator preferences | Accepted |
| [ADR-0058](0058-list-sorting-rules.md) | Shared list sorting rules | Accepted |
| [ADR-0059](0059-overview-tile-system.md) | Overview tile system | Accepted; extends ADR-0043 with the tile system and the merged spending block |
| [ADR-0060](0060-account-balance-flags.md) | Account inclusion flags for Total balance and analytics | Accepted |
| [ADR-0061](0061-overview-net-worth-scopes.md) | Net worth chart scopes and shared block icons | Accepted; extends ADR-0059 with the hero scopes and the block icon mapping |
| [ADR-0062](0062-skip-passphrase-and-demo-unlock.md) | Skip passphrase setting and demo auto-unlock | Accepted; extends ADR-0030 and ADR-0031; skip-passphrase setting superseded by ADR-0067 |
| [ADR-0063](0063-analytics-balance-scope.md) | Analytics balance governs every metric except Total balance | Accepted; supersedes the capital-metric exception of ADR-0060 |
| [ADR-0064](0064-money-form-field-order.md) | Canonical money-form field order and rate-backed currency pickers | Accepted |
| [ADR-0065](0065-wipe-dialog-hold-to-confirm.md) | Danger zone dialog with press-and-hold confirmation | Accepted; supersedes the guard mechanics of ADR-0053 |
| [ADR-0066](0066-combined-goals-csv.md) | Combined goals CSV and reordered dataset list | Accepted; refines ADR-0047 for the goals file |
| [ADR-0067](0067-demo-only-skip-and-biometric-repair.md) | Skip passphrase is demo-only and biometric unlock repairs its key | Accepted; supersedes the skip-passphrase setting of ADR-0062 |
| [ADR-0068](0068-transfer-rate-strip-and-form-refinements.md) | Transfer rate strip and 0.9.4 form refinements | Accepted; extends ADR-0064 |

## Open decisions

See [../open-questions.md](../open-questions.md) for questions that do not yet
have an accepted answer.
