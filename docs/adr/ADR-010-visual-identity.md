# ADR-010 — Visual identity: SST Hub mark, teal palette and record-page patterns

- **Status:** Accepted. Refines ADR-005, which keeps the visual direction and its rules.
- **Date:** 2026-12-04

## Context

ADR-005 set the visual direction and left the tokens provisional. The product owner then:
- created an SST Hub mark (a teal flame with light stripes);
- reviewed occupational-health record forms that work well for long medical records: a record header with the person's name and actions, anchored navigation between sections, segmented choices (such as "Sim · Não · Não informado"), and teal section titles.

## Decision

- **Brand:**
  - the SST Hub mark is used in the shell, the favicon and the media;
  - the "SST Hub" wordmark uses the mark's teal (`#32ADB4`). Logotypes are exempt from text-contrast rules.
- **Palette:** teal primary `#2D7890` (about 5:1 contrast with white) on light grey pages and white surfaces. A dedicated `title` token (`#2D7890`, or `#6CC3D8` in the dark theme) keeps teal titles readable in both themes.
- **Typography:** Open Sans (variable, OFL-1.1), a humanist sans that reads well in dense forms.
- **Record pages** (company, employee, exam, ASO):
  - a header that sticks and condenses on scroll, with the kind of record, the name in uppercase teal, an identifier, context chips and the primary actions;
  - anchored section navigation on wide screens.
- **Controls:**
  - segmented controls for a few mutually exclusive options;
  - the select (`SelectField`) for longer lists;
  - a floating "back to top" button on long pages.
- **No copying:** the reviewed forms inform these patterns only. ADR-005's rule stands: no third-party logos, proprietary icons, texts, illustrations or exact screen compositions.

## Consequences

- The tokens in `docs/design-system/visual-guidelines.md` are no longer provisional.
- Record pages share `RecordHeader` and `SectionNav`, and a new record page follows the same structure.
- Previous screenshots and media must be refreshed (README and demo video).

## Alternatives considered

- **Keep the green palette:** it does not match the brand mark the owner created.
- **Use the mark's teal (`#32ADB4`) for actions:** its contrast with white text (about 2.6:1) fails WCAG AA. It stays reserved for the mark and the wordmark.
