# ADR-005 — Visual direction and product design system

- **Status:** Accepted (direction); visual tokens provisional
- **Date:** 2026-12-02

## Context

SST Hub needs an operational interface for occupational-health
workflows. A legacy enterprise reference screenshot reviewed during product definition
shows a legacy enterprise form with a green top band, compact fields,
section grouping and dense tables. The product owner wants to preserve
the efficient, data-oriented character while making the experience more
modern and consistent.

## Decision

Adopt a desktop-first enterprise SaaS/ERP visual direction with:

- a compact top bar and persistent/collapsible left navigation;
- structured forms grouped into titled panels;
- compact, legible controls and aligned labels;
- data-first tables with filtering, pagination and clear row actions;
- subtle neutral surfaces, borders and semantic status colors;
- restrained green/teal brand accents;
- responsive behavior and accessibility as baseline requirements.

The screenshot is a high-level reference for information density and
workflow organization only. SST Hub must use its own brand identity and
must not copy third-party logos, proprietary icons, text, illustrations
or exact screen composition.

## Consequences

- A reusable component vocabulary and provisional design tokens are
  documented in `docs/design-system/visual-guidelines.md`.
- Screens should prioritize forms, tables, records and operational
  status over oversized decorative KPI cards.
- Exact colors, typography and spacing values remain provisional until
  the first implemented screens are reviewed.

## Alternatives considered

1. **Pixel-perfect recreation of the reference:** rejected because SST
   Hub needs an independent identity and a more contemporary UX.
2. **Generic modern dashboard aesthetic:** rejected because it can
   reduce the information density and operational efficiency required
   by enterprise workflows.
