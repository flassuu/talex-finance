# Compose mapping

Maps the web-specific parts of `SKILL.md` to Jetpack Compose. Read this when
implementing a gesture in this project instead of the web snippets.

## The same model, different APIs

| Upstream | Compose |
|---|---|
| `useMotionValue` (track phase) | `detectDragGestures` writing to an `Animatable`, or an `AnchoredDraggableState` |
| Release spring with velocity | `Animatable.animateTo(target, spring(initialVelocity = dragVelocity))` |
| `dragElastic` rubber band | Compute yourself: hold at the boundary plus `overshoot * 0.2` |
| `onDragEnd` offset and velocity | `AnchoredDraggableState` thresholds: `positionalThreshold` and `velocityThreshold` |
| Interruptibility | `Animatable` retargets keep velocity; `AnchoredDraggable` is catchable by construction |
| Vaul / Motion drag props | `ModalBottomSheet`, `SwipeToDismissBox`, `AnchoredDraggable` |
| Linked overlay opacity | Derive from `state.offset` / `Animatable.value` fraction; one source of truth |

## Building blocks

- Sheets: prefer `ModalBottomSheet` (Material3). It already handles drag,
  velocity, snapping and dismissal. Hand-roll only for custom interactions.
- Swipe-to-dismiss rows: `SwipeToDismissBox` with `rememberSwipeToDismissBoxState`
  and `positionalThreshold`.
- Custom drags: `AnchoredDraggable` for snap points; `Modifier.draggable` with a
  `DraggableState` for free motion; `detectDragGestures` when you need the raw
  pointer and the release velocity.

## Track phase

While the finger is down, apply every delta with `offset.snapTo(...)`. No
`animateTo`, no `tween`. On release, hand over to the spring below with the
measured velocity.

## Release spring

```kotlin
val velocity = ... // from onDragStopped or detectDragGestures onDragEnd
scope.launch {
    offset.animateTo(
        targetValue = if (shouldDismiss) end else start,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
            initialVelocity = velocity,
        ),
    )
}
```

Dismiss on distance or velocity; the spring is seeded with the release velocity
so a fast flick lands differently from a slow drag.

## Hold gestures

Use `pointerInput { detectTapGestures(onPress = { ... }) }` to get the press
start, advance a `LinearEasing` progress over the remaining hold time, and snap
back fast with `ease-out` on early release.

## Project notes

- Targets at least 48dp; enlarge a small visual hit area with
  `Modifier.minimumInteractiveComponentSize()`.
- Reduced motion: keep tracking, skip flings and bounce. There is no
  `prefers-reduced-motion`; gate on the system animation scale instead.
- Enter and exit on the same axis, as `SKILL.md` requires.
- See `PROVENANCE.md` for the upstream commit and update steps.
