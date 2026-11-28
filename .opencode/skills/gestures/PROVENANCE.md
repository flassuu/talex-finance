# Provenance

Vendored copy of the `gestures` skill from the `emilkowalski/skills` collection.
Read this before updating it or when the skill refers to a web API.

- Source: <https://github.com/emilkowalski/skills>, directory `skills/gestures`
- Commit: `64eb3deb9a5fbfa041faf783e0bc3fd635872e9c`
- Vendored: 2026-11-28
- License: MIT. See `LICENSE`.
- Installed: `SKILL.md`, `COMPOSE.md` (local Compose mapping)
- Not installed: the rest of the collection, including `pick-ui-library`, which
  `SKILL.md` mentions. That sibling covers web libraries and does not apply to
  Compose.

## Use in Talex

- Load when building or fixing drag, swipe, fling, sheet, hold or dismiss
  interactions, or when a gesture feels laggy, jumps on release, or cannot be
  caught mid-animation. The calculator sheet, the drop-up FAB menu and any
  swipe-to-dismiss row are candidates.
- The transferable part is the model, not the code: 1:1 tracking while the
  finger is down, physics after release, velocity-aware dismissal,
  interruptibility, linked overlay progress, and enter/exit on the same axis.

## Local rules that override the skill

The skill is written for the web. Map it to Compose, do not copy it literally:

- `dragElastic` (rubber band) maps to a resisted offset at drag bounds; Compose
  has no built-in elastic modifier.
- Release springs use `Animatable.animateTo(..., spring(initialVelocity = ...))`
  or `AnchoredDraggable`; never a fixed `tween` for a flung element.
- Use `ModalBottomSheet`, `AnchoredDraggable`, `SwipeToDismissBox` or
  `detectDragGestures` instead of Vaul or Motion.
- Touch targets are at least 48dp, not 44px. `touch-action` and hover media
  queries do not exist here.
- Reduced motion comes from the system animator duration scale; tracking stays,
  flings and bounce do not.

## Update

```sh
git clone --depth 1 --filter=blob:none --sparse \
  https://github.com/emilkowalski/skills.git /tmp/emil-skills
git -C /tmp/emil-skills sparse-checkout set --skip-checks skills/gestures LICENSE
```

Copy `skills/gestures/SKILL.md` and `LICENSE` over this directory, then update
the commit above.
