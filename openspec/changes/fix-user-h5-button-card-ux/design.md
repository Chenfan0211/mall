## Context

`web/user-h5` is a uni-app (Vue 3) H5 app. Two defect clusters were reported:

1. **Buttons.** `src/styles/app.scss` has a single global selector that all `<button>`s inherit:
   ```scss
   button { display: flex; align-items: center; justify-content: center; font-weight: 900; line-height: 1; min-height: 76rpx; padding: 0 28rpx; ... }
   ```
   `justify-content: center` forces horizontal centering on every button, so buttons the design wants left- or right-aligned still render centered. `font-weight: 900` combined with `line-height: 1` and tight heights makes some labels look distorted/clipped and hard to read on small or dense buttons.

2. **Product card tap.** On product-list pages the card root is `<view @click="openProduct(id)">` and the cart icon is a nested `<button class="round-add" @click.stop="...">`. The intended separation (card → detail, cart icon → add) exists in markup, but in the uni-app H5 runtime the reported behavior is that tapping the card adds to cart / does not reliably open detail, and multi-spec products can be added without choosing a spec.

Constraints: uni-app H5 event model (native `<button>` tap + Vue event modifiers); no backend/API/data changes; must stay consistent across home / category / search / activity / rank which share the `.shop-product` / `.cat-product` card pattern.

## Goals / Non-Goals

**Goals:**
- Button labels are always vertically centered and never clipped or distorted; weight is readable.
- Horizontal text alignment of buttons is driven by each button's class (left/center/right), not a global override.
- Card body tap opens detail; cart-icon tap is the only add-to-cart trigger; multi-spec requires spec selection — reliably, on every product-list page.

**Non-Goals:**
- No redesign of the card visual layout or the button color palette (that was done earlier and is unchanged here).
- No backend, API, or seed-data changes.
- No change to the checkout/cart-page buttons' business logic.

## Decisions

### D1 — Relax the global `button` selector; make alignment class-driven

Keep the global selector for *safe* resets only (box-sizing, margin, border reset, min-height, base font-size, vertical centering via `align-items: center`) and **remove the forced `justify-content: center`** from the global rule. Provide explicit alignment on the button variant classes / utilities:
- Default/most buttons: an explicit `justify-content: center` on their own class (e.g. a base `.btn`/existing variant classes) so centered buttons stay centered.
- Left/right buttons: `justify-content: flex-start` / `flex-end` (plus `text-align`) on the classes the design marks as left/right.

Also reduce `font-weight` from `900` to a readable weight (≈700) and ensure `line-height` + `min-height` + small vertical padding keep labels centered and un-clipped.

*Alternative considered:* keep the global center and only patch the few misaligned buttons. Rejected because the report is "many" buttons and the systemic cause is the global `justify-content: center`; patching case-by-case leaves the trap in place.

### D2 — Audit button variants after relaxing the global

Because relaxing the global affects all buttons, enumerate the button families (`.primary`, `.plain`, `.small`, `.danger`, `.tab-button`, `.round-add`, sort chips, `.station-switch`, sheet/dialog buttons, service/inline action buttons) and set each one's horizontal alignment + weight to match the design, verifying no button loses its intended centering.

### D3 — Reliable card-tap vs cart-icon-tap in uni-app H5

Do not rely solely on `@click.stop` bubbling. Make the split explicit and robust:
- The **cart icon** handler calls the add/sheet logic and stops propagation (`@click.stop`); if H5 bubbling remains unreliable, additionally guard the card handler with a short-lived "handled by child" flag set by the cart icon so the card's navigation is suppressed for that tap.
- The **card body** navigation is attached so that a tap on the cart icon cannot reach it (either via reliable `.stop` or the guard flag).
- Apply the same pattern uniformly to home / category / search / activity / rank.

### D4 — Multi-spec add requires selection

On cart-icon tap: if `skuCount > 1`, open the spec-selection sheet (home's existing `SkuSheet`) or route to the detail page's spec selector (category/search/activity, per current behavior), and add nothing until a spec is confirmed. Single-spec adds directly. This aligns the pages with the already-correct home behavior.

## Risks / Trade-offs

- **Relaxing the global button rule can regress buttons that silently depended on the global center.** → Mitigation: D2 audit of every button family + visual verification (screenshot each product-list page and key button screens) before sign-off.
- **uni-app H5 `@click.stop` reliability varies.** → Mitigation: D3 guard-flag fallback so navigation is suppressed even if propagation leaks.
- **Five pages share the card pattern; a fix on one may not cover all.** → Mitigation: apply and verify the tap behavior on every product-list page, not just home.

## Migration Plan

Frontend-only, no data migration. Deploy via the normal `web/user-h5` build. Rollback = revert the `app.scss` + page/component edits. Verify by driving each product-list page (card tap → detail, cart icon → add, multi-spec → sheet) and screenshotting representative buttons for alignment/readability.

## Open Questions

- Confirm the exact per-button intended alignment against the source UI design for any button whose left/right/center intent is ambiguous after the global is relaxed.
