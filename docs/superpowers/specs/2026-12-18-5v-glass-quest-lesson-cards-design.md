# 5В — Glass Quest Lesson Cards Design

Date: 2026-12-18
Branch: `feature/e-diary-glass-motion`

## Intent

Make the lesson cards on the main schedule screen feel like a polished, game-inspired glass interface while keeping homework and schedule actions easy to use.

## Approved visual direction

- Each lesson card has a thin subject-colored side/accent strip.
- The active lesson has a clear `СЕЙЧАС` badge, remaining-time label, and animated progress.
- The next lesson has a distinct `СЛЕДУЮЩИЙ` state and subject accent.
- Completed lessons use a calm muted treatment and `ГОТОВО` state.
- Lesson number, subject, time, room, homework editor, save action, and done checkbox remain legible.
- Card expand/collapse and homework completion retain smooth, restrained animations.
- Compact mode remains supported and must not hide existing functionality.

## Approaches considered

1. **Improve the existing programmatic cards (chosen):** extend the existing LinearLayout/GradientDrawable card construction in MainActivity. This preserves current click listeners, autosave, theme and compact-mode logic with minimal risk.
2. Replace cards with XML layouts or Compose: rejected because it would be a larger migration and risk breaking the existing dynamic homework controls.
3. Add a third-party animation/UI library: rejected because the current native Android animation APIs already cover the requested motion and avoid new dependencies.

## Constraints and non-goals

- Keep Kotlin, Android Views, and current SDK configuration.
- No new dependencies, network calls, or AI features in the shipped app.
- Preserve all schedule, homework, save, autosave, completion, date selection, and widget refresh behavior.
- Keep the existing dark/light theme behavior; do not make pure black the default.
- Respect the existing compact setting and lesson-number/room/progress preferences.
- Do not change widget implementation in this task.
- Do not merge PR #24 without explicit user approval.

## Builder decisions

Use a narrow subject-colored edge accent, a more consistent state palette, and existing ValueAnimator/ObjectAnimator patterns. Avoid large card height increases; keep homework controls in the expandable details section.
