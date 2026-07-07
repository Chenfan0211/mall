## Context

`design/商城项目UI设计.html` is the source-of-truth prototype. Its buttons are plain controls (`.btn` sets border/padding/size/color only) with **no** `display:flex; justify-content:center` forcing; alignment comes from the surrounding layout: label+trailing rows use `justify-content: space-between`, pure actions are centered, list/option rows are `text-align:left`, and the bottom tab uses a centered grid. The current `web/user-h5` still carries a heavier button baseline and, before the prior change, force-centered everything. A prior change (`fix-user-h5-button-card-ux`) reduced weight and added `.align-left/.align-right/.align-between` utilities but did not apply them per the actual design (the design file was not available then). This change binds the user-h5 buttons to the design and locks in the home tap-navigation behaviors.

## Goals / Non-Goals

**Goals:**
- Every user-h5 button family's horizontal alignment matches its design equivalent (space-between / center / left / tab-center).
- Labels stay readable (no clip/distortion) — carry over the weight/line-height fix.
- Home: card body → detail, ranking badge → ranking list, cart icon → add (multi-spec selects first) — verified and locked.

**Non-Goals:**
- Not editing `design/商城项目UI设计.html`.
- No re-theming of colors, no card-layout redesign, no backend/API/data changes.

## Decisions

### D1 — Derive a button-alignment taxonomy from the design and map each user-h5 button to it
Read the design's button/row patterns and classify each user-h5 button family into one of: **space-between** (label + value/arrow/count), **center** (primary/confirm/add CTA), **left** (option/entry rows), **tab-center** (bottom nav). Apply using the existing `.align-left / .align-right / .align-between` utilities and per-variant classes; do not reintroduce a global force-center.

*Alternative considered:* keep global center and only patch outliers. Rejected — the design has no global center; matching it structurally is cleaner and prevents recurrence.

### D2 — Keep the readable baseline
Retain the prior fix (font-weight ~700, line-height ~1.2, vertical padding) so labels are centered vertically and never clipped, and verify against the design's lighter button weight.

### D3 — Home tap navigation is already wired; verify and preserve
`openProduct` → `/pages/product/detail?id=...`, ranking badge `openRank` → `/pages/rank/index`, cart icon → `handleAddProduct` with the `cardTapSuppressed` guard that prevents cross-firing. This change verifies these against the specs (CDP tap tests) and must not regress the guard.

### D4 — Verify by comparing rendered user-h5 to the design
Use headless-Chrome screenshots of the key user-h5 screens and compare button alignment to the corresponding design frames; run CDP tap tests for the three home tap targets.

## Risks / Trade-offs

- **The design is a large multi-surface prototype (admin + mobile); mapping the wrong frame's buttons.** → Mitigation: map only the mobile/user frames to user-h5; when a button's design intent is ambiguous, confirm with the user before applying.
- **Relaxing/adjusting alignment can regress a button that looked fine.** → Mitigation: screenshot each button screen before/after and diff against the design.
- **Five list pages share the card/guard pattern.** → Mitigation: verify tap behavior on every product-list page.

## Migration Plan

Frontend-only, no data migration. Build via `web/user-h5`. Rollback = revert the `app.scss` + page/component edits. Verify with screenshots vs the design and CDP tap tests, then `npm run build:h5`.

## Open Questions

- For any button whose left/right/center/space-between intent is not obvious from the design frame, confirm the intended alignment with the user before applying.
