# Provenance

Vendored copy of the upstream `material-design-3-ui` skill. Read this before
updating it or when a rule in the skill seems to conflict with this repository.

- Source: <https://github.com/skydashnet/material-design-3-ui-skill>
- Commit: `82783f76de4a5b08a60421cae935cf8de7ca1ee8`
- Vendored: 2026-11-28
- License: MIT. See `LICENSE`.
- Installed: `SKILL.md`, `references/`
- Not installed: tests, CI, installers and the long repository README. They are
  packaging and regression material, not part of the skill body.

## Use in Talex

- Load for flows and screens: information architecture, component selection by
  behavior, states and recovery, adaptive layout, accessibility review.
- Load for an audit of an existing screen or a "does this look Material?"
  review; `references/anti-patterns.md` and the self-audit table are the point.
- This skill is process-oriented and does not carry exact dp tokens. For exact
  numbers use `m3-expressive`.

## Local rules that override the skill

- `docs/product/ux.md` owns the visual direction and navigation layout.
- The project is one Android phone module. Adaptive guidance applies only when
  a change actually introduces large-window or foldable behavior.
- Accessibility checks use Android targets (48dp minimum), Compose semantics
  and `androidx.compose.ui.test`, not web conventions.

## Update

```sh
git clone --depth 1 --filter=blob:none --sparse \
  https://github.com/skydashnet/material-design-3-ui-skill.git /tmp/m3ui
git -C /tmp/m3ui sparse-checkout set --skip-checks SKILL.md references LICENSE
```

Copy the same files over this directory, then update the commit above.
