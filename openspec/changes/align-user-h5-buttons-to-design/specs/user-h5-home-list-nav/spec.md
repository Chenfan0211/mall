## ADDED Requirements

### Requirement: Tapping a home product opens its detail page

On the home product list, tapping the product card body SHALL navigate to that product's detail page and SHALL NOT add the product to the cart.

#### Scenario: Tap product card
- **WHEN** the user taps a product card's image, name, or price area on the home list
- **THEN** the app navigates to `/pages/product/detail?id=<productId>`
- **AND** the cart is not modified

### Requirement: Tapping the ranking badge opens the ranking list

On the home product list, tapping the ranking badge on a card SHALL navigate to the ranking list page and SHALL NOT open the product detail or add to cart.

#### Scenario: Tap ranking badge
- **WHEN** the user taps the ranking badge (e.g. "鲜果榜 N") on a home product card
- **THEN** the app navigates to `/pages/rank/index`
- **AND** the product detail page is not opened and the cart is not modified

### Requirement: The cart icon remains the only add-to-cart trigger

Adding to cart from a home card SHALL happen only via the cart icon; the cart icon tap SHALL NOT open the detail page, and multi-spec products SHALL require spec selection before adding.

#### Scenario: Tap cart icon (single spec)
- **WHEN** the user taps the cart icon on a single-spec product
- **THEN** the product is added to the cart and the app does not navigate to detail

#### Scenario: Tap cart icon (multi spec)
- **WHEN** the user taps the cart icon on a multi-spec product
- **THEN** a spec selector opens and nothing is added until a spec is chosen and confirmed
