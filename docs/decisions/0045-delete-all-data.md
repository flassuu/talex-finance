# ADR-0045 – Delete all data behind three confirmations

- **Status:** Accepted; guard mechanics superseded by [ADR-0053](0053-slide-to-confirm-wipe.md)
- **Date:** 2026-12-10
- **Deciders:** project owner
- **Related questions:** none open

## Context

The product has no server recovery: the master passphrase plus a backup are the
only ways back (D-031, ADR-0004). Until now a user could delete the demo profile
but had no way to wipe a real profile from inside the app, so a forgotten
passphrase or a device handover left no safe local reset path.

`technical/security.md` requires that any destructive action be explicit and
never silent. The database is already removed atomically for the demo lifecycle
(`wipeProfile()` closes the database, wipes the key and deletes the files).

## Decision

- **Surface:** a `Danger zone` block at the end of **Settings ▸ Security &
  Privacy** offers `Delete all data`.
- **Guard:** the action requires three independent switches to be on at once:
  the user understands that every account, transaction, budget, goal, asset and
  attachment-free record will be gone; they have a backup or accept the loss;
  and they know the action cannot be undone. The destructive button is disabled
  until all three are on.
- **Execution:** the wipe closes the database, zeroes the in-memory key, deletes
  the database, its WAL/SHM files and the KDF sidecar, clears the demo state and
  moves the app to first-run setup. No confirmation dialog replaces the three
  switches, and no undo is offered.
- **Scope:** the action is available on a real profile, not on the demo profile,
  which already has its own delete path.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| A single switch plus a dialog | Too easy to trigger on a device in the wrong hands. |
| A typed passphrase confirmation | Leaks the passphrase into an input field and is slower than switches. |
| Deleting rows through the DAOs | Leaves the sidecar and file metadata behind and can fail half-way. |
| Hiding the action in About | Destructive actions belong with security, not product info. |

## Consequences

- **Positive:** a local reset exists without a computer, and the three switches
  make the consequence explicit.
- **Negative:** one more irreversible path to test; the user can still lose data
  if they ignore the warning.
- **Follow-up:** `docs/product/ux.md` 8.6 lists the danger zone; the security
  checklist gains the wipe test.

## Review

Revisit if profiles are introduced (D-027) or if a per-account deletion is added;
both change what "all data" means.
