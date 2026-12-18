# 5В widget quest cards — implementation plan

Date: 2026-12-18
Branch: `feature/e-diary-glass-motion`
Design: `docs/superpowers/specs/2026-12-18-5v-widget-quest-cards-design.md`

## Tasks

1. Add a pure Kotlin widget-visual mapping helper for lesson row state and subject accent colors.
2. Add unit tests for active/next/completed/ordinary/future-day state mapping and representative subject colors.
3. Run the focused tests and confirm they fail before implementation.
4. Implement the helper and integrate it into `ScheduleWidgetProvider` using RemoteViews-supported background and text color operations.
5. Preserve all seven existing row IDs, click actions, homework markers, day navigation, and theme variants.
6. Verify dark/light theme colors and ensure future selected days are not incorrectly marked complete.
7. Run the full unit test suite and debug/release CI builds.
8. Review the PR diff and report exact changed files, test/build status, and remaining limitations.

## Guardrails

- No Compose migration, new dependencies, network calls, or AI features.
- Do not increase row height or remove existing widget functionality.
- Do not merge PR #24 without explicit approval.
- Do not claim APK download links until a release asset is verified.
