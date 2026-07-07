## Why

The user H5 app (`web/user-h5`) does not match the source UI design in `design/商城项目UI设计.html`. In the design, buttons are plain controls whose alignment is driven by their layout — label-left / action-right rows use `space-between`, pure action buttons are centered, tab buttons are centered — and there is **no** global rule that force-centers every button's text. The current app still centers buttons that the design intends to be left / right / space-between, so button layout looks wrong. Two navigation behaviors on the home list must also match the design: tapping a product opens its detail page, and tapping the ranking badge opens the ranking list.

## What Changes

- Treat `design/商城项目UI设计.html` as the source of truth for button appearance and alignment in the user H5.
- Audit every user-h5 button family and align each to the design:
  - Label + value/arrow/count rows → `space-between` (label left, trailing element right).
  - Pure action buttons (submit / add / confirm / primary CTA) → centered.
  - List/row-style buttons the design shows left-aligned → left-aligned.
  - Tab-bar buttons → centered.
- Remove any residual global force-centering / over-bold that overrides a button's design alignment or clips its label (build on the prior readability fix).
- Home product list navigation (confirm and lock in as spec):
  - Tapping the product card body opens `/pages/product/detail?id=<productId>`.
  - Tapping the ranking badge on a card opens the ranking list page `/pages/rank/index`.
  - Tapping the cart icon adds to cart (multi-spec requires spec selection) — unchanged from the prior change and must keep working.

## Capabilities

### New Capabilities
- `user-h5-button-alignment`: Button appearance/alignment in the user H5 matches `design/商城项目UI设计.html` — per-button alignment (left / center / right / space-between), readable labels, no global force-center.
- `user-h5-home-list-nav`: Home product-list tap targets — card body → detail page, ranking badge → ranking list, cart icon → add-to-cart.

### Modified Capabilities
<!-- None in openspec/specs/ yet (prior change not archived). This change supersedes the button-alignment intent of change `fix-user-h5-button-card-ux` by binding it to the actual design file. -->

## Impact

- `web/user-h5/src/styles/app.scss` — global `button` rule and button variant classes; alignment utilities.
- User-h5 pages/components with buttons: product-list pages (`home`, `category`, `search`, `activity`, `rank`), `mine`, `order`, `aftersale`, `checkout`, `settings`, sheets (`SkuSheet`, `StationSheet`), dialogs (`ConfirmDialog`), `EmptyActionCard`, `UserTabBar`.
- `web/user-h5/src/pages/home/index.vue` — card body tap → detail, ranking badge tap → `/pages/rank/index` (already wired; verified and locked in by spec).
- Reference only: `design/商城项目UI设计.html` (not modified).
- No backend/API/data changes.
