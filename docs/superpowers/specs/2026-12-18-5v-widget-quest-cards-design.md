# 5В widget quest cards — design

Date: 2026-12-18
Target branch: `feature/e-diary-glass-motion`

## Intent
Make the existing 5В home-screen widget feel like a compact game HUD: lesson states should be instantly recognizable, the subject should have a restrained identity color, and the glass styling should feel more deliberate. The widget must remain useful at a glance and fit all seven lessons.

## Goals
- Distinguish the current, next, and completed lesson rows with clear visual states and short labels: `СЕЙЧАС`, `СЛЕДУЮЩИЙ`, `ГОТОВО`.
- Give subjects consistent accent colors without making the widget noisy.
- Preserve the existing day navigation, open-app, focus, homework, room visibility, progress, and theme behavior.
- Keep all seven lesson rows compact and readable.
- Support the existing dark/light widget themes.

## Non-goals
- No new libraries, Compose migration, network calls, or AI features.
- No changes to lesson data, homework semantics, or schedule navigation.
- No GTA branding or copied game assets.

## Constraints
- The widget uses Android `RemoteViews`; use only supported views, drawables, and RemoteViews operations.
- Keep row height compact; avoid increasing vertical footprint or hiding lesson rows.
- Retain existing click targets and PendingIntent actions.
- Use lightweight local XML/Kotlin drawing only.

## Approaches considered
1. **RemoteViews-compatible visual states (chosen):** improve row accents/backgrounds and concise state labels using the existing seven TextViews. Best fit for the current widget, low risk, no new dependencies.
2. Nested custom row layouts with multiple TextViews: offers more precise badge placement, but increases RemoteViews complexity and vertical pressure, risking the seven-row fit.
3. Compose/custom rendered widget: not compatible with the current AppWidget RemoteViews architecture without a larger migration, so out of scope.

## Design decisions
- Active lesson: strongest purple/coral accent and `СЕЙЧАС` state.
- Next lesson: brighter secondary accent and `СЛЕДУЮЩИЙ` state.
- Completed lessons: muted glass surface and `ГОТОВО` indication.
- Other lessons: subtle subject accent, restrained contrast.
- Preserve the existing progress summary and progress bar above the list.
- Keep row content single-line with ellipsis as a last resort.

## Acceptance criteria
- All seven lesson slots remain available and no existing widget action is removed.
- State labels/colors match the active/next/done logic for today; future-day rows are not incorrectly marked as completed.
- Existing dark/light and widget theme settings remain respected.
- Unit tests cover the pure mapping of lesson state and subject accent.
- CI unit tests and debug/release builds pass before reporting completion.
