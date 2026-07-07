## ADDED Requirements

### Requirement: Tapping the product card body opens the detail page

On product-list pages (home, category, search, activity, rank), tapping the product card anywhere other than the cart icon SHALL navigate to that product's detail page and SHALL NOT add the product to the cart.

#### Scenario: Tap card image or text area
- **WHEN** the user taps the product card's image, name, price, or any non-interactive area
- **THEN** the app navigates to `/pages/product/detail?id=<productId>`
- **AND** the cart is not modified

### Requirement: The cart icon is the only add-to-cart affordance on the card

Adding a product to the cart from a product-list card SHALL happen only when the user taps the cart icon on that card. Tapping the cart icon SHALL NOT navigate to the detail page.

#### Scenario: Tap cart icon on a single-spec product
- **WHEN** the user taps the cart icon on a product that has exactly one spec
- **THEN** the product is added to the cart
- **AND** the app does not navigate away from the current list

#### Scenario: Cart-icon tap does not bubble to the card
- **WHEN** the user taps the cart icon
- **THEN** the card body's navigation handler does not also fire (the tap is handled only by the cart icon)

### Requirement: Multi-spec products require spec selection before adding

When the user taps the cart icon on a product that has more than one spec, the app SHALL prompt for spec selection and SHALL NOT add anything to the cart until a spec is chosen and confirmed.

#### Scenario: Tap cart icon on a multi-spec product
- **WHEN** the user taps the cart icon on a product whose spec count is greater than one
- **THEN** a spec-selection sheet (or the detail page's spec selector) opens
- **AND** nothing is added to the cart until the user selects a spec and confirms

#### Scenario: Confirm a spec adds the chosen variant
- **WHEN** the user selects a spec in the selection sheet and confirms
- **THEN** the chosen spec/quantity is added to the cart
