# Third-party agent skills

Read this when you update or audit the vendored skills under
`.opencode/skills/`, or when you need to know what their licenses allow.

These skills are development-time references for the agent. They are not part of
the APK, do not run at runtime and do not add network access to the app.

| Skill | Source | Commit | License |
|---|---|---|---|
| `m3-expressive` | [abhixv/google-m3-expressive-design-skill](https://github.com/abhixv/google-m3-expressive-design-skill) | `797764c` | MIT, plus Google terms |
| `material-design-3-ui` | [skydashnet/material-design-3-ui-skill](https://github.com/skydashnet/material-design-3-ui-skill) | `82783f7` | MIT |
| `gestures` | [emilkowalski/skills](https://github.com/emilkowalski/skills) | `64eb3de` | MIT |

Each skill directory keeps its upstream `LICENSE` and a `PROVENANCE.md` with the
exact commit, the installed file set, the exclusions and the local mapping rules.
Do not edit vendored upstream files; record local adjustments in
`PROVENANCE.md` and prefer project rules over the skill text.

`m3-expressive` includes guidance derived from Google's Material Design
documentation (CC BY 4.0), Compose token values (Apache 2.0) and names that are
Google trademarks. Attribution is kept in `m3-expressive/NOTICE.md`. The
2,587 upstream reference images are excluded: they are Google-owned, about
300 MB, and optional according to the upstream notice.

## Runtime assets and libraries

These ship inside the APK.

| Asset | Source | License | Notices |
|---|---|---|---|
| `dev.chrisbanes.haze` `haze` 1.6.10 | [chrisbanes/haze](https://github.com/chrisbanes/haze) | Apache-2.0 | Maven POM / project license |
| Outfit (variable) | [google/fonts `ofl/outfit`](https://github.com/google/fonts/tree/main/ofl/outfit) | OFL-1.1 | `licenses/fonts/OFL-Outfit.txt` |
| Plus Jakarta Sans (variable) | [google/fonts `ofl/plusjakartasans`](https://github.com/google/fonts/tree/main/ofl/plusjakartasans) | OFL-1.1 | `licenses/fonts/OFL-PlusJakartaSans.txt` |
| Manrope (variable) | [google/fonts `ofl/manrope`](https://github.com/google/fonts/tree/main/ofl/manrope) | OFL-1.1 | `licenses/fonts/OFL-Manrope.txt` |

The fonts are bundled in `app/src/main/res/font/`. Do not replace them with
proprietary families such as Google Sans (ADR-0040).
