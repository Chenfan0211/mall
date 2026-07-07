## ADDED Requirements

### Requirement: Button labels render fully and legibly

Every button in the user H5 SHALL display its label vertically centered within the control, with no clipping, overlap, or squished glyphs, across all button sizes (default, small, icon, inline action).

#### Scenario: Label fits within a default button
- **WHEN** a default button renders its text label
- **THEN** the text is vertically centered within the control's min-height
- **AND** no glyph is clipped by the control's padding, border-radius, or fixed height

#### Scenario: Label remains legible on small and dense buttons
- **WHEN** a small or dense action button (e.g. sort chip, add-to-cart, station switch) renders
- **THEN** its font-size, line-height, and padding keep the label fully visible and readable
- **AND** the label is not distorted by an overly heavy font-weight or a conflicting flex layout

### Requirement: Button text alignment is controlled per button, not globally forced

The global `button` selector SHALL NOT force horizontal centering (`justify-content: center` / `text-align: center`) on all buttons. Horizontal text alignment (left, center, or right) SHALL be determined by each button's own class per the UI design.

#### Scenario: A button designed to align left shows left-aligned text
- **WHEN** a button whose design specifies left-aligned content renders
- **THEN** its label/content is aligned to the left of the control, not centered

#### Scenario: A button designed to align right shows right-aligned text
- **WHEN** a button whose design specifies right-aligned content renders
- **THEN** its label/content is aligned to the right of the control, not centered

#### Scenario: Centered buttons still center
- **WHEN** a button whose design specifies centered content renders
- **THEN** its label is centered, achieved via that button's own class rather than a global override
