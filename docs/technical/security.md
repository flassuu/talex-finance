# Security and Privacy

Read this when you touch storage, authentication, backups, logging, permissions
or any network boundary.

**Status:** security requirements are established at the product level; the
implementation is provisional and has not been reviewed.

## Assets

- Transaction history, balances, budgets, goals, assets and liabilities.
- Account names and any identifiers the user enters.
- Encryption keys and authentication material.
- Backup and export files, including temporary files.
- Metadata that reveals financial behavior, such as timestamps and file names.

## Threat model

| Threat | Consideration |
|---|---|
| Lost or stolen device | Data at rest must remain unreadable without the master passphrase. |
| Another person using an unlocked device | App-level authentication is required, not only device unlock. |
| Offline extraction | ADB backup, rooted devices and copied app data must not yield plaintext. |
| Copied database file | The portable file can be attacked offline; passphrase strength and KDF choice matter. |
| Screenshots and recents | Financial screens may be captured by the system or other apps. |
| Logs and crash reports | Logs must never contain amounts, account names or keys. |
| Over-broad permissions | The app should request only what a feature needs. |
| Export leakage | The user chooses where exported data goes; the app must warn about plaintext. |

Physical coercion, compromised operating systems and malicious system-level
actors are not solved by this document. A dedicated review is required before
release.

## Requirements

- Financial data is encrypted at rest.
- The root secret is a master passphrase; biometric unlock is a local
  convenience, not the root of trust.
- The database file is portable and can be opened on another device with the
  passphrase.
- The app is fully functional without a network connection.
- No network call happens without an explicit user action.
- No silent telemetry, analytics or cloud backup.
- Secrets, keystores and real financial data never enter the repository.
- Backup and export are explicit user actions.

## Proposed controls

All controls below are provisional until implemented and tested.

| Area | Direction |
|---|---|
| Database encryption | SQLCipher; the database key is derived from the master passphrase via a memory-hard KDF. |
| Key storage | The passphrase is never stored in plaintext; Keystore-protected key material enables biometric unlock and the demo profile (ADR-0030, ADR-0031, ADR-0062, ADR-0067). |
| Authentication | Master passphrase; AndroidX Biometric as a local convenience (ADR-0004). |
| App switching | Re-lock after the configurable timeout (immediately, 30 s, 1 min, 5 min, 15 min; default 1 min) and on process restart (ADR-0030); only the demo profile opens directly without the lock screen (ADR-0062, ADR-0067). |
| Screenshots | `FLAG_SECURE` is on by default in release; an "Allow screenshots" switch lets the user opt out. |
| Android backup | Exclude the database and key material from automatic system backup; user backups are explicit file copies. |
| Logging | Redact amounts, identifiers and keys; disable verbose logs in release. |
| Network | The `INTERNET` permission is used only for the explicit "Update rates" action; no background access and no third-party trackers (ADR-0032). |
| Window blur | While the calculator sits above a dialog, its window may blur the content behind it on Android 12+ (`BLUR_BEHIND`, a normal permission). It is a visual effect only; no data leaves the app. |
| Export | User-initiated, with a clear warning when the output is unencrypted. |

## Key management

The root of trust is a user-chosen **master passphrase**. A memory-hard KDF
derives the database key; the passphrase itself is never stored in plaintext.
The encrypted file is portable and can be opened on another device with the same
passphrase (ADR-0004).

On Android, after a successful passphrase entry, Keystore-protected key material
may enable biometric unlock on later launches. Biometric authentication is a
user-presence convenience; it does not replace the root secret. If biometrics
fail or the key is invalidated, the passphrase still opens the file.

The passphrase can be changed in Settings: the database is re-encrypted with a
new key and the wrapped biometric copy is replaced (ADR-0029). Biometric unlock
is offered by default on supported devices and can be turned off; turning it off
clears the wrapped key and leaves the passphrase as the only path (ADR-0030).
The re-lock timeout is configurable and stored outside the encrypted database so
the decision can be taken before the database is opened.

The demo profile (ADR-0031) is a normal encrypted database whose passphrase is
generated randomly and wrapped by an app-private Keystore key without user
authentication. It contains synthetic data only; Settings can convert it to a
real profile or delete it. Demo sessions never auto-lock in the background and
auto-unlock on every cold start; if the Keystore-wrapped copy is lost, the app
falls back to first-run setup rather than leaving the user on an unlock screen
they cannot satisfy (ADR-0062).

Real profiles always require the passphrase or biometric unlock; there is no
skip-passphrase setting (ADR-0067 supersedes the skip-passphrase part of
ADR-0062). A leftover skip key or preference from an earlier build is cleared
on launch. Biometric unlock keeps the Keystore-wrapped database key refreshed
after setup and after every successful passphrase unlock; if a wrapped key no
longer decrypts, the stale copy is discarded without disabling the biometric
option, and the next passphrase unlock wraps it again. The master passphrase
remains the recovery path if the wrapped copy is lost.

A short PIN is not acceptable as the root secret: the portable file can be
attacked offline, regardless of the KDF. A PIN may only be a local quick-unlock
that wraps an already-derived key.

In the Phase 1 implementation the wrapped key is encrypted with an app-private
Android Keystore key, and `BiometricPrompt` gates its use inside the app. This is
convenience, not a hardware per-use binding: per-use authorization
(`setUserAuthenticationRequired` with a CryptoObject) is a release-hardening
candidate, and the passphrase still opens the file if the wrapped copy is lost.

The KDF is **Argon2id** (D-034). The exact parameters and the passphrase policy
are set during implementation and recorded with the storage format. No separate
recovery key is offered in the first version (D-031). Do not implement the key
scheme until it is designed and reviewed.

## Recovery

- The app has no server-side recovery, escrow or reset.
- The master passphrase plus an encrypted backup is the recovery path.
- No separate recovery key is offered in the first version (D-031).
- The setup flow must state clearly that a forgotten passphrase without a backup
  means permanent loss.
- Restoring a backup on a clean install and on another device must be tested.

## Network boundary

The app requests the `INTERNET` permission for exchange rates only. It
contacts `frankfurter.dev` (ECB) and, when that source lacks a currency,
`open.er-api.com`; both receive only the base and target currency codes. There
is no background service, telemetry or third-party SDK.

By default the app fetches only on the explicit "Update rates" action. The user
may opt into a schedule (on launch, weekly, monthly or a custom number of days);
it is evaluated on unlock while the app is open, and it can be turned off at any
time (ADR-0037). A failed request leaves the stored rate table untouched.

## Backup and export

- A backup is an encrypted copy or consistent snapshot of the database; it is
  only as safe as the passphrase.
- Keep more than one generation; do not let a corrupt latest copy destroy the
  previous one.
- Never upload automatically.
- Test restore, not only backup.
- CSV export is the plaintext import/export format and is user-initiated; warn
  before writing it (D-032).
- Delete temporary export files after use where the platform allows it.
- A live SQLite database with WAL must not be copied as a backup; checkpoint or
  snapshot first.

## Security review checklist

- [ ] Database file and side files are unreadable without the master passphrase.
- [ ] The passphrase is not stored in plaintext; KDF parameters are documented.
- [ ] Biometric unlock does not replace the root secret.
- [ ] Authentication is enforced on cold start and after timeout.
- [ ] System backup excludes the database and key material.
- [ ] User backup and restore are tested on a clean install and another device.
- [ ] Screenshots and recents are considered.
- [ ] Logs and crash reports are redacted.
- [ ] No unexpected network calls or third-party SDKs.
- [ ] Export and backup behavior is explained to the user.
