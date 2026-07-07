## ADDED Requirements

### Requirement: Button alignment matches the source UI design

Each button in the user H5 SHALL use the horizontal alignment defined for its equivalent in `design/商城项目UI设计.html`. There SHALL be no global rule that force-centers every button's content and overrides a button's designed alignment.

#### Scenario: Label + trailing element row aligns as space-between
- **WHEN** a button/row shows a leading label and a trailing element (value, arrow, or count) as in the design
- **THEN** the label is aligned to the left and the trailing element to the right (space-between), not both centered

#### Scenario: Pure action button is centered
- **WHEN** a primary/confirm/add/submit action button renders
- **THEN** its label is horizontally centered per the design

#### Scenario: List/row style button aligns left
- **WHEN** a button the design shows as a left-aligned list/row item renders (e.g. option rows, entry rows)
- **THEN** its content is left-aligned, not centered

#### Scenario: Tab-bar button is centered
- **WHEN** a bottom tab-bar button renders
- **THEN** its icon/label are centered per the design

### Requirement: Button labels remain readable

Button labels SHALL be fully visible, vertically centered, and not clipped or distorted by weight, height, or line-height, at all sizes.

#### Scenario: Dense button label is legible
- **WHEN** a small/dense button renders its label
- **THEN** the text is not clipped, squished, or over-bold to the point of distortion
