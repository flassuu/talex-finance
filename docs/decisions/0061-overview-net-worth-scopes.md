# ADR-0061 – Net worth chart scopes and shared block icons

- **Status:** Accepted
- **Date:** 2026-12-17
- **Deciders:** project owner
- **Related questions:** none open

## Context

The Overview net-worth hero had a single fixed 30-day sparkline with no axes or
scope choice, so it could not answer "how did the balance move this month, over
half a year or across the year?". The block tiles also carried icons while the
layout editor listed only labels, so the editor did not match the dashboard.

## Decision

- The net-worth hero offers a `Days / Weeks / Months` dropdown:
  - **Days** plots every day of the current month through today.
  - **Weeks** plots the last six months sampled weekly, ending today.
  - **Months** plots the current year month by month through today.
- The hero shows `Balance – <date>` and the balance on the left, and
  `from previous day/week/month` with the signed relative change on the right.
  Scrubbing moves the marker and updates all three values; releasing returns to
  the latest point.
- The chart draws a smooth line with gradient fill, three dashed horizontal grid
  lines with compact `K / M` labels, date or month labels below, and a dot with a
  dashed vertical guide at the active point. A flat series is padded so it stays
  visible.
- The Net worth hero keeps its gradient shell and gains the block icon. Capital
  split loses the descriptive hints; the tiles are ordered `Works / Lost / Idle`
  (Lost beside Works, Idle full-width) with each metric keeping its semantic
  colour.
- Every Overview block has one icon mapping (`overviewBlockIcon`) used by both
  the tiles and the Overview layout editor rows.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Rolling 12 months for Months | The owner asked for the whole year; the calendar year reads more naturally next to the month picker. |
| A separate placeholder for a flat series | Padding the value range keeps the chart visible and honest without a second chart mode. |
| Separate icon sets for tiles and editor | One mapping guarantees the editor previews the dashboard exactly. |

## Consequences

- **Positive:** the hero answers range questions at a glance, the chart carries
  readable axes, and the layout editor mirrors the tiles.
- **Negative:** the trend is computed three ways per state update; the series are
  small (at most about 27 weekly points) so the cost stays bounded.
- **Follow-up:** `docs/product/ux.md` 8.1 owns the visual spec; adding a block
  requires an entry in `overviewBlockIcon`.

## Review

Revisit if the Overview gains a custom date range or per-account net-worth
filters.
