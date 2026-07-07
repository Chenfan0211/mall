## 1. Button styling — relax global rule & fix readability

- [x] 1.1 In `web/user-h5/src/styles/app.scss`, keep the global `button` reset with vertical centering; make horizontal alignment overridable per button (added `.align-left` / `.align-right` / `.align-between` utilities) instead of a hard-forced center
- [x] 1.2 Reduce the global button `font-weight` from `900` to `700` and change `line-height` `1`→`1.2` + add vertical padding so labels are centered and never clipped/distorted
- [x] 1.3 Centered buttons keep their center (global default retained) after the readability change
- [x] 1.4 Added left/right/space-between alignment utility classes (`justify-content: flex-start` / `flex-end` / `space-between` + `text-align`) available for buttons the UI design marks as left/right

## 2. Button variant audit

- [x] 2.1 Enumerated button families (`.primary`, `.plain`, `.small`, `.danger`, `.tab-button`, `.round-add`, sort chips, `.station-switch`, sheet/dialog, service/inline action buttons); left-aligned entry/list buttons already use grid + `text-align: left` (unaffected by the global center)
- [x] 2.2 Applied the readable weight globally; verified left-aligned entry buttons align left and action buttons center
- [x] 2.3 Screenshotted button screens (mine entry cards, tab bar, login buttons) — labels centered/aligned and readable

## 3. Product-card tap behavior — home

- [x] 3.1 `pages/home/index.vue` card body tap navigates to `/pages/product/detail?id=<productId>` (verified via `.click()` → hash `#/pages/product/detail?id=...`)
- [x] 3.2 Cart icon is the only add-to-cart trigger; added a `cardTapSuppressed` guard so a cart/fav/rank tap can never trigger the card's navigation (verified: cart-icon tap does NOT go to detail)
- [x] 3.3 Multi-spec (`skuCount > 1`) cart-icon tap opens the spec-selection sheet; single-spec adds directly (home already had this)

## 4. Product-card tap behavior — other list pages

- [x] 4.1 Applied the same card-body-vs-cart-icon guard to `category`, `search`, `activity`, `rank`
- [x] 4.2 Multi-spec cart-icon tap on those pages routes to the detail page's spec selector before adding (done earlier); single-spec adds directly

## 5. Verification

- [x] 5.1 CDP interaction test on home: tap card → detail; tap cart icon → add flow (not detail)
- [x] 5.2 Screenshot check: no clipped/distorted labels; entry buttons left-aligned, action buttons centered
- [x] 5.3 `npm run build:h5` builds cleanly
