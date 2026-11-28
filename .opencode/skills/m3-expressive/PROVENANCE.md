# Provenance

Vendored copy of the upstream `m3-expressive` skill. Read this before updating
it or when a rule in the skill seems to conflict with this repository.

- Source: <https://github.com/abhixv/google-m3-expressive-design-skill>
- Commit: `797764c24eb5f96d601f022bb9d3c8167140af7f`
- Vendored: 2026-11-28
- License: MIT for the skill text, selection and scripts; Google-derived
  material keeps its own terms. See `LICENSE` and `NOTICE.md`.
- Installed: `SKILL.md`, `references/`, `scripts/`
- Not installed: `visuals/` (2,587 Google-owned images, about 300 MB). The
  upstream notice says the images are optional and every value lives in the
  markdown. They can be regenerated from `visuals/INDEX.tsv` when needed.
  `references/visuals.md` documents the excluded set; its image paths do not
  resolve in this repository.

## Use in Talex

- Load for exact M3 values: type scale, shape steps, spring tokens, component
  geometry, color roles, breakpoints.
- Load before speccing or changing a Material component, because the
  sibling-choice rules are the part that is easiest to get wrong.
- Do not load for general engineering work or for non-UI refactors.

## Local rules that override the skill

- `docs/product/ux.md` is the agreed visual direction: restrained motion,
  dynamic color, minimal decoration. The skill describes the full expressive
  range; Talex uses a small part of it.
- The project uses stable Compose APIs unless an ADR accepts otherwise. Check
  `androidx.compose.material3` availability in the resolved Compose BOM before
  naming `MotionScheme` or `MaterialShapes`; the upstream text describes the
  ecosystem as of Compose 1.5.0 and may be ahead of this project.
- Money, forms and settings screens stay calm; expressive tactics belong on
  onboarding and one or two hero moments at most.

## Update

```sh
git clone --depth 1 --filter=blob:none --sparse \
  https://github.com/abhixv/google-m3-expressive-design-skill.git /tmp/m3x
git -C /tmp/m3x sparse-checkout set --skip-checks \
  skills/m3-expressive/references skills/m3-expressive/scripts \
  skills/m3-expressive/SKILL.md LICENSE NOTICE.md
```

Copy the same files over this directory, then update the commit above.
