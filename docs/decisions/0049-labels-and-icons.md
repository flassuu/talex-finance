# ADR-0049 – Labels replace tags, and one shared icon set

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** project owner
- **Related questions:** none open

## Context

The app called its cross-category markers "tags" while the owner uses "labels",
and icons existed only for categories. Phase 9.3 introduced `categories.icon`;
the owner now wants the same icon affordance on accounts and labels, a larger
grouped catalogue, and one consistent word for labels.

The database is still pre-1.0, so a rename can be carried by one migration
instead of living as a permanent alias.

## Decision

- **Naming:** tags become **labels** everywhere: UI strings in all three
  languages, Kotlin types and packages (`Label`, `LabelEntity`, `LabelDao`,
  `LabelRepository`, `feature.labels`), the navigation route, the CSV dataset and
  the database tables. Schema v7 renames `tags` to `labels` and `entry_tags` to
  `entry_labels` with `tag_id` to `label_id`; the indexes are recreated with the
  names Room expects. A stored navigation choice of `tags` is migrated to
  `labels` on load.
- **Icons:** one shared `TalexIcon` catalogue with nine groups (food, home,
  transport, shopping, health, leisure, finance, work, other) and stable string
  keys. The key is stored in the encrypted database so it survives backup and
  CSV round trips: `categories.icon` (v6), `accounts.icon` and `labels.icon`
  (v7). An account without an icon falls back to its type glyph; a category or
  label without one keeps the colour tile.
- **Pickers:** one grouped `TalexIconPicker` is used by the category, account
  and label dialogs, both on create and on edit. "No icon" is always available.
- **Exports:** the CSV set gains `labels` (id, name, icon), `settings` (key,
  value) and `preferences` (scope, key, type, value). Security and session
  preferences are excluded from the preferences export.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Rename only the UI text | Leaves code and data speaking two languages. |
| Keep the DB table `tags` | A permanent mismatch for a pre-1.0 app with a migration path available. |
| Store icons in plaintext preferences | They must round-trip through backup and CSV with the entity. |
| Per-entity icon catalogues | Three pickers drift; one catalogue keeps the visual language. |
| Export security preferences | Lock timeout and screenshot choices are device policy, not data. |

## Consequences

- **Positive:** one word, one icon language, and icons survive a restore.
- **Negative:** a schema migration renames tables and indexes, so the v6 to v7
  test is mandatory; old CSV files with a `tags` column need the header mapped.
- **Follow-up:** `docs/technical/database.md` lists the new tables;
  `docs/product/ux.md` uses "label chips".

## Review

Revisit if a label needs multiple icons, or if tags return as a separate concept
from labels.
