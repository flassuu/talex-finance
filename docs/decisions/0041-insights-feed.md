# ADR-0041 – Insights feed: motivation and forecasts

- **Status:** Accepted
- **Date:** 2026-12-03
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0036 added local alerts (five signals) and advice (three generators). They
are rendered inline on the overview, which mixes proactive content with the
capital dashboard and makes the feed hard to scan. Phase 8 also asks for
positive reinforcement and forward-looking forecasts drawn from goals, budgets
and recurring rules, none of which ADR-0036 covers. All the inputs already exist
in the database, so no schema change is required.

## Decision

Replace the inline overview surfaces with one dedicated **Insights** screen,
reachable from the dock or the FAB menu, with four ordered sections:

- **Alerts** – the five ADR-0036 signals (warning tone).
- **Advice** – the three ADR-0036 generators (neutral / warning).
- **Motivation** – goal completion and progress, budget and savings streaks,
  current-month budget headroom and net-worth growth (positive tone).
- **Forecasts** – goal completion pace, budget month-end projection and
  recurring payments due in the next seven days.

Everything stays a pure domain function (`computeInsights`) computed on read;
no background task, no network, no persistence and no schema change. The overview
no longer renders alerts or advice. Insights settings gain two master switches
(`motivationEnabled`, `predictionsEnabled`) next to the existing two.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep alerts and advice on the overview | The dashboard becomes a mixed feed; the owner asked for a separate screen and menu item. |
| Add motivation and forecasts as new alert kinds | They are positive or forward-looking, not warnings; a fourth section keeps the tone honest. |
| Persist a message history or unread state | Adds schema and a background-ish model; the signals are cheap to recompute on read. |
| Call an external model for phrasing | Contradicts local-first and privacy; strings are localized resources. |

## Consequences

- **Positive:** one scannable, honest feed; goals and budgets finally speak back;
  the overview returns to being a capital dashboard.
- **Negative:** more strings to localize and more calculations to test; risk of
  noise when many goals exist (progress is capped to the two most advanced).
- **Follow-up:** extend `product/ux.md` and the roadmap; keep ADR-0036 as the
  source for the underlying alert and advice rules.

## Review

Revisit if the feed feels noisy or if forecasts prove misleading; the per-section
switches and the capped goal progress are the safety valves.
