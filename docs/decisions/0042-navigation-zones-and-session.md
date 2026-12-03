# ADR-0042 – Navigation zones and session convenience

- **Status:** Accepted
- **Date:** 2026-12-03
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0034 limited personalization to three bottom-bar slots chosen from a
picker; every other screen lived in the overflow speed-dial. Phase 8 asks for a
single reorderable model with three zones, and for two session controls that the
owner uses daily: a `Never` re-lock timeout and an explicit screenshot opt-out.
The screenshot switch already shipped in 0.7.3 without a written decision.

## Decision

- **Navigation:** replace the slot picker with one ordered model split into
  **Dock** (exactly three), **FAB menu** and **Hidden**. Rows reorder inside a
  zone and move between zones; the dock order follows list order. Settings must
  stay in the Dock or the FAB menu and cannot be hidden. The choice stays in
  plaintext preferences (amends ADR-0034).
- **Session:** add a `Never` lock timeout that keeps the open session in memory
  until a manual lock or a process restart; the passphrase is still required on a
  cold start and the key is never persisted. Keep the "Allow screenshots" switch
  off by default (amends ADR-0030).

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep the three-slot picker | Cannot hide screens and cannot reorder the overflow menu. |
| Allow Hidden to hold Settings | Would make the settings hub unreachable from the chrome. |
| Persist the session key for `Never` | Weakens the security model; the in-memory session is enough. |
| Enable screenshots by default | Leaks financial data to the recents preview and screen capture. |

## Consequences

- **Positive:** the shell matches how the owner actually navigates; `Never` and
  screenshots are explicit, reversible choices.
- **Negative:** the dock layout still assumes three slots, so moving a screen
  into a full dock displaces its last entry to the FAB menu.
- **Follow-up:** keep `docs/product/ux.md` and ADR-0034/ADR-0030 consistent with
  this amendment.

## Review

Revisit if the dock gains a variable slot count or if a persisted session key is
proposed; both would change this decision.
