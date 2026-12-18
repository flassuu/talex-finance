# ADR-0062 – Skip passphrase setting and demo auto-unlock

- **Status:** Accepted; skip-passphrase setting superseded by ADR-0067
- **Date:** 2026-12-17
- **Deciders:** project owner
- **Related questions:** none open

## Context

Two lock-screen problems appeared in daily use:

- The demo profile (ADR-0031) opens without a passphrase, but the background
  lock timeout still closed its session. The auto-unlock ran only once when the
  app process started, so returning to the app could leave it on the passphrase
  screen; the user does not know the app-managed demo passphrase and the vault
  becomes unreachable. The first launch could also briefly flash the unlock
  screen while the demo key was being decrypted.
- Users who want no lock screen at all had no setting for it. A cold start always
  opened the passphrase screen even when they wanted the app to open directly.

## Decision

- **Demo profile never locks:** the timeout lock in `MainActivity` is skipped
  while the demo profile is active, and the shell auto-unlocks the demo whenever
  the session is locked (cold start or any other lock), showing a neutral loading
  surface instead of the passphrase screen. If the demo key is genuinely lost,
  the profile falls back to first-run setup instead of staying on an unlock
  screen the user cannot satisfy.
- **Skip passphrase setting:** Settings ▸ Security gains a `Skip passphrase`
  switch for real profiles. Turning it on stores a copy of the current database
  key wrapped by an app-private Android Keystore key (same pattern as the demo
  and biometric stores, ADR-0030/0031). With the switch on, the app opens
  directly on cold start and does not auto-lock in the background. It is hidden
  for the demo profile, which already skips the prompt.
- **Lifecycle:** turning the setting off clears the wrapped key. Changing the
  passphrase replaces the wrapped key; restoring a backup clears it and keeps
  the setting on, so the user enters the restored passphrase once and the key is
  wrapped again. Wiping data clears the key and resets the setting. The master
  passphrase remains the root of trust and still opens the file if the wrapped
  copy is lost.
- Converting the demo to a real profile (ADR-0031) and restoring a backup clear
  the demo marker before locking, so the demo auto-unlock cannot reopen or wipe
  the converted or restored profile.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Make `Lock after: Never` also skip cold-start login | Surprising: extending a background-timeout choice into storing key material silently weakens the default security model. |
| Store the passphrase in plaintext preferences | Violates the no-plaintext-key rule; the app-private Keystore-wrapped key matches existing convenience stores. |
| Only fix the demo timeout without a loading state | The unlock screen can still flash while Argon2 derives the demo key. |
| Clear the demo store only after passphrase conversion | Races with the state collector and can let auto-unlock reopen or delete the converted profile. |

## Consequences

- **Positive:** demo users always enter the app directly; users who opt out of a
  lock screen get the same cold-start behaviour; conversion and restore no longer
  race with demo auto-unlock.
- **Negative:** `Skip passphrase` trades device-level lock for convenience; the
  UI explains it and keeps the passphrase as the fallback; the setting is not
  portable to another device.
- **Follow-up:** `docs/technical/security.md` and `docs/product/ux.md` record the
  behaviour; the demo and skip key stores are cleared on wipe/restore.

## Review

Revisit if Android Keystore per-use authorization or a device-credential gate is
required for the skip-passphrase key.
