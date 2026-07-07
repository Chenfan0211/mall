## Why

The user-facing H5 app (`web/user-h5`) has UI defects that hurt usability and misrepresent the intended design:

- A global `button` rule in `styles/app.scss` forces **every** button to flex‑center its text with `font-weight: 900`, overriding buttons that are meant to be left/right aligned and, on tight buttons, clipping or distorting the label so it is hard to read.
- On the home product list a tap anywhere on the card is perceived as (and in cases behaves as) "add to cart" instead of opening the product detail, so users cannot reliably browse into a product, and multi‑spec products can be added without choosing a spec.

## What Changes

- Stop the global `button` selector from imposing centered, ultra‑bold text on all buttons. Buttons default to a sensible baseline, and text alignment (left / center / right) is driven by each button's own class per the UI design, not forced globally.
- Fix button label rendering so text is vertically centered within the control and never clipped or squished (line‑height, min‑height, padding, and weight are consistent and readable across sizes).
- Audit the user‑h5 button variants (primary / plain / small / icon / inline action buttons, sort chips, station switch, add‑to‑cart, etc.) and correct any whose alignment or text no longer matches the design after the global rule is relaxed.
- Product card interaction on the home list (and other product‑list pages that share the card): **tapping the card body opens the product detail page**; **only tapping the cart icon adds to cart**. Tapping the cart icon on a **multi‑spec** product opens the spec‑selection sheet and requires a spec to be chosen before adding. This tap separation must be reliable in the uni‑app H5 runtime (event propagation from the cart icon must not trigger the card's navigation, and vice versa).

## Capabilities

### New Capabilities
- `user-h5-button-ui`: Rules for how buttons render in the user H5 — readable, non‑clipped labels and per‑button text alignment (left/center/right) instead of a globally forced center.
- `user-h5-product-card-tap`: Rules for product‑card tap behavior on product‑list pages — card body navigates to detail, cart icon adds to cart, multi‑spec requires spec selection.

### Modified Capabilities
<!-- None: openspec/specs/ has no existing specs for these areas. -->

## Impact

- `web/user-h5/src/styles/app.scss` — global `button` selector and button variant classes (`.primary`, `.plain`, `.small`, `.danger`, tab/round/inline action buttons).
- `web/user-h5/src/pages/home/index.vue` and other product‑list pages sharing the card markup (`category`, `search`, `activity`, `rank`) — card root tap vs cart‑icon tap handlers and multi‑spec sheet trigger.
- Shared components with buttons (`ProductCard.vue`, `SkuSheet.vue`, `UserTabBar.vue`, `ConfirmDialog.vue`, `EmptyActionCard.vue`).
- No backend or API changes; no data changes. Visual/interaction only.
