# SST Hub — Visual Guidelines

> **Status:** Draft 0.1  
> **Scope:** Frontend visual direction and reusable UI principles

## 1. Product character

SST Hub is an operational occupational-health management application.
Its interface should feel reliable, clear, efficient and contemporary.
It should look like a carefully modernized enterprise system, not a
consumer social app and not a generic analytics dashboard.

## 2. Reference interpretation

A reference screen reviewed during product definition shows a legacy
enterprise form with a green top band, compact fields, multiple
well-defined sections and a dense equipment table. The useful qualities
to preserve are:

- high information density;
- related fields grouped into titled sections;
- compact controls suited to repetitive data entry;
- clear distinction between form groups;
- operational tables with inline row actions.

The modernization should improve typography, spacing, alignment,
contrast, component consistency and feedback. The reference is not to be
reproduced literally. Do not reuse third-party branding, logo, icons,
proprietary illustrations, copy or exact page composition.

## 3. Layout principles

### Application shell

- Persistent left sidebar for primary modules; collapsible on smaller
  screens.
- Compact top bar for product identity, environment/context and user
  actions.
- Main content area with breadcrumb, page title, concise description
  and contextual primary action.
- Neutral page background with clear content surfaces.

### Forms

- Group related fields into titled section panels.
- Use a consistent label position and field spacing.
- Use two-column layouts when fields are related and space permits.
- Keep controls compact but comfortable to operate; do not sacrifice
  readability to fit more fields.
- Show required, optional, disabled and invalid states consistently.
- Place validation feedback close to the affected field.
- Use progressive disclosure only when it meaningfully reduces
  complexity.

### Tables

- Use clear column headers, compact rows and subtle row dividers.
- Provide filters and search near the table heading.
- Align dates, identifiers and numeric values consistently.
- Keep row actions predictable and visually secondary.
- Support pagination and horizontal overflow on narrow screens.
- Use semantic status indicators with text, not color alone.

### Dashboard

- Prioritize operational queues, pending work and recent activity.
- Use summary indicators only when they help users understand workload
  or act on an exception.
- Avoid oversized KPI cards and decorative charts without a business
  purpose.

## 4. Initial design tokens (provisional)

These values are a starting point for the SST Hub identity. They are not
official colors or measurements from any other product and should be
validated in the implemented interface.

| Token | Initial value | Use |
|---|---|---|
| `color-primary` | `#147A59` | Primary actions and restrained brand accents |
| `color-primary-hover` | `#0F6248` | Hover/active primary controls |
| `color-page` | `#F4F7F5` | Main application background |
| `color-surface` | `#FFFFFF` | Panels, forms and tables |
| `color-text` | `#202A25` | Main text |
| `color-muted` | `#68756E` | Secondary text and labels |
| `color-border` | `#DCE4DE` | Dividers and control borders |
| `color-success` | `#21865A` | Successful states |
| `color-warning` | `#B7791F` | Attention states |
| `color-danger` | `#C43D3D` | Errors and destructive states |

Typography should use a modern, highly legible sans-serif system stack.
Use a restrained type scale with clear page titles, section headings,
field labels and supporting text. Avoid very small text in dense forms.

Spacing should follow a consistent scale (for example 4, 8, 12, 16, 24
and 32 px). Border radii should be modest and consistent. Shadows
should be subtle and reserved for elevation that needs to be perceived.

## 5. Component vocabulary

Initial reusable components:

- `AppShell`
- `Sidebar` / `SidebarItem`
- `TopBar`
- `Breadcrumbs`
- `PageHeader`
- `SectionPanel`
- `FormField` and shared form controls
- `DataTable` / `TableToolbar` / `Pagination`
- `StatusBadge`
- `InlineAlert` / `Toast`
- `EmptyState`
- `ConfirmDialog`

Components should be introduced when repeated use or consistent
behavior justifies them. Avoid building a large component framework
before the first real screens establish the patterns.

## 6. Accessibility and responsive behavior

- Maintain sufficient text and control contrast.
- Provide visible keyboard focus.
- Ensure forms and dialogs are keyboard operable.
- Never communicate status through color alone.
- Use semantic HTML and accessible names.
- On mobile widths, collapse navigation and allow data tables to scroll
  horizontally or switch to an explicitly designed compact presentation.

## 7. Visual acceptance checklist

A screen is visually acceptable when:

- the user can identify the page purpose and primary action quickly;
- related data is grouped logically;
- labels, inputs and table columns align consistently;
- statuses and validation messages are unambiguous;
- the screen remains usable at narrower widths;
- the design feels consistent with the rest of SST Hub;
- no third-party branding or exact screen copy has been reproduced.

## 8. Change control

This document is the visual source of truth. If implementation reveals a
better pattern, update this guide and the relevant specification before
introducing a divergent one-off style. Exact colors, typography and
component details remain provisional until the first frontend screens
are reviewed.
