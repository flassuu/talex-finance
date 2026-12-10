# ADR-0044 – Screen transitions and predictive back

- **Status:** Superseded by ADR-0048
- **Date:** 2026-12-10
- **Deciders:** project owner
- **Related questions:** none open

## Context

The shell already animates the dock, the sheets, the calculator and the speed-dial,
but the `NavHost` swaps screens instantly, and the app did not opt into the Android
13+ predictive-back preview. Phase 9 asks for consistent screen motion and for the
system back gesture to preview the destination while staying compatible with the
flat top-level stack.

## Decision

- The `NavHost` gains enter, exit, pop-enter and pop-exit transitions built on the
  `TalexMotion` springs: a short shared-axis slide (`width / 14`) plus a cross-fade.
  Forward pushes slide from the right, pops slide back to the right.
- When the system asks to remove animations (`animator_duration_scale == 0`), every
  navigation transition becomes `None`, so the change is instant.
- `android:enableOnBackInvokedCallback="true"` is set on the application. The
  AndroidX Navigation 2.9 `NavHost` then shows the predictive back preview on
  Android 13+; older devices keep the plain back behaviour.
- Top-level switches keep the flat `navigateTopLevel` stack; the transition is
  purely visual and never changes routing, saves tab state or restores a pushed
  form.
- The calculator window, bottom sheets and dialogs keep their own dismissal paths;
  the back gesture reaches them before the `NavHost`, as before.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Per-screen hand-written transitions | Drift between screens and no shared token source. |
| Material shared-element transitions | The Navigation Compose shared-element API is still experimental and needs stable composable keys. |
| Leave predictive back off | The system gesture would keep the old slide-out of the whole app instead of a destination preview. |
| Disable transitions everywhere for simplicity | Loses the tactile continuity the design system is built on. |

## Consequences

- **Positive:** one motion vocabulary for the shell and the screens; predictive
  back previews the destination on modern Android without extra code.
- **Negative:** transition duration must stay short enough not to fight the dock;
  the reduced-motion path needs a device check.
- **Follow-up:** shared-element card morphs remain a separate, later refinement;
  `docs/product/ux.md` 7.4 already describes the intended motion.

## Review

Revisit if the Navigation library changes the predictive-back contract or if
shared-element transitions become stable and are adopted.
