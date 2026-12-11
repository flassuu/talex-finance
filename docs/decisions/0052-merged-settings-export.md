# ADR-0052 – One settings-and-preferences CSV export

- **Status:** Accepted
- **Date:** 2026-12-12
- **Deciders:** project owner
- **Related questions:** none open

## Context

The CSV surface (ADR-0047) listed `Settings` (the settings stored in the
encrypted database) and `Preferences` (the plaintext appearance, navigation, fan
and language files) as two separate rows, each with its own export and import.
They are both small, both non-financial, and both are restored together after a
reinstall, so two rows and two files for one mental object made the list longer
and the restore path easier to get half-right.

## Decision

- **One item.** The dataset list offers a single `Settings and preferences` row
  with one export and one import action; the separate rows are gone.
- **One file.** The export is a single `talex-app-settings.csv` with the columns
  `scope,key,type,value`. The database settings use the reserved scope
  `settings`; every other scope is the name of a plaintext SharedPreferences
  file, exactly as the preferences export already wrote them.
- **One import.** The import reads the file, routes the `settings` rows to the
  encrypted database in one transaction and every other allowed scope to its
  preferences file. Unknown scopes are ignored, as before.
- **Compatibility.** `CsvDataset.SETTINGS` and `CsvDataset.PREFERENCES` stay in
  the repository API for the merged export, so no data format and no migration
  change is needed.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep two rows | The owner asked for one item, and the two files are always restored together. |
| One action that writes two files | SAF writes one document per picker; two files would mean two consecutive dialogs. |
| Fold both into the `.talex` snapshot | The snapshot is the encrypted full backup; the CSV set must stay readable plaintext. |

## Consequences

- **Positive:** one row, one file and one import for everything that is not
  financial data; the plaintext warning already covers both contents.
- **Negative:** the merged file mixes the database settings into the plaintext
  CSV, so the warning must stay on the surface; a malformed `scope` column now
  rejects the file instead of importing half of it.
- **Follow-up:** `product/ux.md` 8.6 and `technical/storage-and-portability.md`
  name the merged file; the codec is covered by `AppSettingsCsvTest`.

## Review

Revisit if the settings export grows attachments or secrets, or if a per-device
preference must be excluded from the merged file.
