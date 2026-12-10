# ADR-0048 – Material transition patterns for screen changes

- **Status:** Accepted; supersedes the motion mechanics of ADR-0044
- **Date:** 2026-12-11
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0044 introduced screen transitions on the `TalexMotion` springs: every
change used a short lateral slide plus a cross-fade, and reduced motion removed
the transition entirely. On a device the result reads as janky: full-screen
slides with a bouncing spring overshoot, and a lateral slide between top-level
destinations implies a swipe relationship the shell does not have.

Material 3 separates the patterns: **top level** destinations use a
**fade-through** (the old screen fades out, then the new one fades in, with no
shared elements), while **forward and backward** navigation in a hierarchy uses
the platform "fade as screens slide" pattern. Full-screen transitions are not
receptive to bouncy springs; duration-based easing is the documented system for
transitions.

## Decision

- **Top-level switch** (both routes live in the dock/FAB destinations): exit
  fades out in `120 ms` with the standard accelerate curve; the incoming screen
  fades in over `200 ms` after a `60 ms` delay with the standard decelerate
  curve. No slide, no scale, no shared elements.
- **Hierarchy push/pop** (any other route pair): the M3 forward/backward pattern
  — the incoming screen slides one fifth of the width and fades in over `300 ms`
  with the emphasized decelerate curve; the outgoing screen fades out over
  `120–160 ms` and slides a small fraction the same direction. Pop mirrors the
  direction.
- **Reduced motion:** every transition becomes a short fade (`120–140 ms`), never
  a slide or scale. Motion is reduced, not removed, so the change stays legible.
- Durations and curves are the M3 legacy transition tokens (`emphasized
  decelerate` `cubic-bezier(0.05, 0.7, 0.1, 1)`, `standard accelerate`
  `cubic-bezier(0.3, 0, 1, 1)`); springs stay for component-level motion such as
  the dock, sheets and the calculator.
- The flat `navigateTopLevel` stack and predictive back are unchanged; a
  top-level switch still replaces the stack instead of stacking tabs.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep springs for full-screen motion | Overshoot on a full-screen slide reads as a jump, and M3 documents duration-based easing for transitions. |
| Lateral slide between top-level tabs | Implies swiping between tabs, which the dock does not support and M3 explicitly discourages. |
| No transitions | Loses the spatial model and makes the app feel unfinished. |
| Remove all motion under reduced motion | A jump cut without any fade is harder to follow; short fades preserve meaning. |

## Consequences

- **Positive:** top-level switches read as quick and neutral; detail screens
  move with the platform; reduced motion is honoured without losing context.
- **Negative:** two patterns to keep consistent; a future shared-element hero
  would need its own decision.
- **Follow-up:** `docs/product/ux.md` 7.4 records the patterns; ADR-0044 stays in
  the log but its spring mechanics are superseded here.

## Review

Revisit if the Navigation library changes the transition contract or if shared
element transitions are adopted for a hero moment.
