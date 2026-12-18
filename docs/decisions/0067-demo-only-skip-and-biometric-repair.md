# ADR-0067 – Skip passphrase is demo-only and biometric unlock repairs its key

- **Status:** Accepted
- **Date:** 2026-12-18
- **Deciders:** project owner
- **Related questions:** none open

## Context

The `Skip passphrase` switch (ADR-0062) could be enabled on real
passphrase-protected profiles. On a cold start the stored key path could crash
or fail to load the database, leaving the user stuck. Separately, biometric
unlock failed with "Biometric unlock failed" because unlocking from a wrapped
key shared and then zeroed the live session key array, and a stale wrapped
biometric key was never refreshed.

## Decision

- **Demo-only auto-unlock:** the `Skip passphrase` item is removed from
  Settings ▸ Security. Only the passphrase-less demo profile opens without the
  lock screen; real profiles always require the passphrase or biometric unlock.
- **Cleanup:** on startup, a real profile clears any leftover skip key and
  skip-passphrase preference; converting demo to real clears them too.
- **Key ownership:** `unlockWithKey` copies the supplied key before opening the
  database, so callers can wipe their own buffer without zeroing the live
  session key.
- **Biometric refresh:** setup and every successful passphrase unlock wrap a
  fresh copy of the database key when biometric unlock is enabled and available.
  If a stored wrapped key no longer decrypts, the stale copy is discarded
  without turning the biometric setting off; the next passphrase unlock wraps
  it again.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep Skip passphrase for real profiles | It broke loading and contradicted the passphrase-as-root model; the owner asked to remove it. |
| Disable biometric unlock automatically on decrypt failure | Loses the user's preference and requires re-enabling; clearing only the stale key lets the next passphrase unlock repair it. |
| Store the session key without copying | Zeroing the caller's buffer corrupts the live session and breaks later unlock flows. |

## Consequences

- **Positive:** real profiles cannot lose access through a broken skip key;
  biometric unlock survives a corrupt wrapped key and self-heals on the next
  passphrase unlock; the demo profile still opens directly.
- **Negative:** users who relied on Skip passphrase for real profiles must use
  the passphrase or biometrics.
- **Follow-up:** `docs/technical/security.md` and `docs/product/ux.md` 8.3
  record the demo-only behaviour; the skip-passphrase setting part of ADR-0062
  is superseded by this ADR.

## Review

Revisit if a real-profile no-lock mode is requested again, with a design that
does not zero the live session key and handles corrupt wrapped keys safely.
