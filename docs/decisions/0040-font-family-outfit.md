# ADR-0040 – Outfit replaces Google Sans Flex as the expressive font

- **Status:** Accepted
- **Date:** 2026-11-28
- **Deciders:** project owner
- **Related questions:** –
- **Amends:** the font-family choice in [ADR-0039](0039-expressive-design-system.md)

## Context

ADR-0039 selected **Google Sans Flex** as the default expressive variable font
under an assumed OFL-1.1 license. Google Sans / Product Sans is a proprietary
brand typeface and has no official OFL release, so bundling it would conflict
with the GPL-3.0 distribution (D-029) and the repository's licensing rule. Phase
7 needs a concrete, redistributable default before the theme engine is built.

## Decision

Use **Outfit** (variable, OFL-1.1) as the `Expressive (Default)` interface font
instead of Google Sans Flex. The other options are unchanged: **Plus Jakarta
Sans** (OFL-1.1), **Manrope** (OFL-1.1) and **System Sans**.

Only the font-family choice in ADR-0039 is superseded; the frosted blur, floating
dock, motion, haptics and appearance-preference decisions remain in force. Font
files are recorded in `THIRD-PARTY-NOTICES`.

## Alternatives considered

| Alternative | Why it was not chosen |
|---|---|
| Keep Google Sans Flex | Proprietary license; not redistributable under GPL-3.0. |
| Roboto Flex | OFL-1.1, but visually neutral and close to the system font, so it loses the expressive character the phase targets. |
| Ship without a bundled default | Leaves the expressive identity to the device font and contradicts ADR-0039. |

## Consequences

- **Positive:** every bundled font is OFL-1.1; the expressive default is legally
  distributable; the change is behavior-neutral outside appearance.
- **Negative:** a small APK increase for the bundled font assets; Outfit is not
  the exact Google Sans look.
- **Follow-up:** update `docs/product/ux.md` and `docs/roadmap.md`; the theme
  engine binds the four families behind one `FontFamily` switch.

## Review

Revisit if an OFL-licensed Google Sans release appears or the owner chooses a
different expressive default.
