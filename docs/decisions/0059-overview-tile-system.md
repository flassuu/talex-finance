# ADR-0059 – Overview tile system

- **Status:** Accepted
- **Date:** 2026-12-17
- **Deciders:** project owner
- **Related questions:** none open

## Context

ADR-0043 made the Overview an ordered stack of twelve blocks, but the rendered
cards drifted apart: the hero and the Works / Idle / Lost trio sat beside bare
`MetricTile`s, profile segments and an uncontained category stack. Some blocks
repeated the same numbers (`Top categories` and `Spending breakdown` both read
the same top five categories; `Investments` overlapped `Assets` and `Works`),
several optional blocks showed only one figure, and no tile opened its owning
screen even though every section exists as a destination.

## Decision

- The Overview has two explicit tiers. **Hero tier:** the net-worth hero card
  and the Works / Idle / Lost trio. **Card tier:** every other block uses one
  shared `OverviewTile` container: `24 dp` shape, `surfaceContainerLow` fill,
  `1 dp` `outlineVariant` rim at `0.35` alpha, a header row with an optional
  icon, a title, an optional trailing caption (period or count) and a chevron
  when the tile is a door, followed by the block content.
- Every card-tier tile is clickable and opens its owning screen with `Feel.Tap`
  and the `0.97f` tactile press; the hero opens Analytics. The three capital
  tiles open Assets, Accounts and Recurring.
- `Top categories` and `Spending breakdown` merge into one **Spending** tile
  with an in-card `List / Donut` segmented toggle. The persisted block key stays
  `categories`; the separate `donut` block is removed from the block enum.
  Existing layouts drop the unknown `donut` key safely.
- Optional blocks carry a real preview instead of a single figure: Investments
  lists up to three accounts, Budgets shows the total plus top three limits,
  Goals shows the combined saved amount and up to three goals with due dates,
  Assets adds net assets, Subscriptions lists the next three charges and
  Insights shows the first alert or advice message beside the four counters.
- Monthly tiles state the selected month in the header; the cash flow tile
  compares income and expenses with the previous month.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Leave the blocks as they were and only add click targets | Leaves the duplicated numbers, empty previews and four card styles in place. |
| Make every tile, including the hero, an identical card | Removes the dashboard's intentional hierarchy; the net worth stays the anchor. |
| Keep both the category list and the donut as separate blocks | Double counting the same expense data and two blocks that compete for the same niche. |
| Persist the Spending list/donut choice in preferences | The choice is a lightweight view preference; a session-scoped toggle is enough. |

## Consequences

- **Positive:** one visual language across the dashboard, each tile fills a
  distinct niche, and every block leads to its screen.
- **Negative:** the layout editor's "Top categories" label becomes "Spending",
  and a user who hid the old donut block simply loses that separate block.
- **Follow-up:** `docs/product/ux.md` 8.1 and 8.1b own the tile spec; new blocks
  render through `OverviewTile` and register their navigation target.

## Review

Revisit when a block needs its own configuration (period, account filter) or
the Overview gains a compact mode.
