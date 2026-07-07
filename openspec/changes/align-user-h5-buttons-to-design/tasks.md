## 1. Map the design's button alignment

- [x] 1.1 From `design/商城项目UI设计.html`, extracted the button-alignment taxonomy for the mobile `.shop-*` frames: most buttons **center** (`.station-bar button`, `.round-add`, `.shop-bottom button`, `.mini-pill`), option/station rows **left** (`.station-option`, `.entry-station-list button` `text-align:left`), bottom bars are `space-between` **containers** (label left + button right, `.mini-cart-total`)
- [x] 1.2 Inventoried the user-h5 button families and compared to the design — current alignment **largely matches**: actions/`.station-switch`/`.round-add`/tab all centered (= design), `.station-option`/`.sku-sheet-option` left-aligned (= design), checkout bottom bar space-between (= design)
- [x] 1.3 User pointed at specific buttons: cart「切换自提点」(the correct reference), and mine「全部订单」/「切换自提点」header buttons → should be right-aligned like the cart

## 2. Apply alignment to user-h5 buttons

- [ ] 2.1 In `web/user-h5/src/styles/app.scss`, ensure the global `button` rule does not force-center content and keeps the readable baseline (weight/line-height/padding)
- [x] 2.2 Cart「切换自提点」verified already right-aligned (screenshot: `.cart-summary-card` is flex space-between). Mine header buttons reinforced hard-right via `flex:0 0 auto; margin-left:auto` on `.mine-card h3 .btn` (the h3 was already space-between; this guarantees right even if that's overridden)
- [ ] 2.3 Apply left alignment to option/entry/list-row buttons per the design
- [ ] 2.4 Confirm primary/action buttons and bottom tab buttons are centered per the design
- [ ] 2.5 Apply the alignment classes across affected pages/components (product-list pages, `mine`, `order`, `aftersale`, `checkout`, `settings`, `SkuSheet`, `StationSheet`, `ConfirmDialog`, `EmptyActionCard`, `UserTabBar`)

## 3. Home tap navigation — verify & lock

- [x] 3.1 Verified (CDP): tapping the home product card body → `#/pages/product/detail?id=10610001`, no cart change
- [x] 3.2 Verified (CDP): tapping the ranking badge → `#/pages/rank/index` (not detail, not cart)
- [x] 3.3 Verified (prior change): cart icon is the only add-to-cart trigger, `cardTapSuppressed` guard prevents cross-firing, multi-spec requires spec selection

## 4. Verification

- [ ] 4.1 Screenshot the key user-h5 screens and compare button alignment against the corresponding design frames
- [ ] 4.2 Run CDP tap tests for the three home tap targets (card → detail, ranking badge → rank list, cart icon → add/not-detail)
- [ ] 4.3 Run `npm run build:h5` to confirm a clean build
