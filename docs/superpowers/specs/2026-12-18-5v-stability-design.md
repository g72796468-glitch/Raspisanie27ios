# 5В Stability Foundation — Design

**Date:** 2026-12-18

## Intent
Improve the existing 5В Android app incrementally without replacing working features. Preserve the current Kotlin/Android architecture, local-first data storage, dark graphite/purple glass direction, and the user's priority order: reliable functionality first, visual polish second.

## Goals
- Prevent streak counters from changing at the wrong local time around UTC offsets and daylight-saving transitions.
- Add a repeatable unit-test path and run it in GitHub Actions before APK builds.
- Keep existing schedule, homework, diary, gradebook, English, reminders, themes, and widget behavior intact.

## Non-goals
- No AI features in the shipped app.
- No rewrite of MainActivity or migration to a new UI framework.
- No merge to main.
- No claims that visual mockups are implemented in the APK.

## Approaches
1. **Large redesign in one pass:** rejected because the 2,800-line MainActivity and multiple shared-preference flows make regressions hard to isolate.
2. **Only visual changes:** rejected because it does not address correctness and can hide broken behavior.
3. **Small verified vertical slices (chosen):** add tests, fix a concrete date/streak defect, then continue with reminder/widget and screen-specific improvements. Each slice must build and preserve existing behavior.

## First slice
The streak key currently derives a local calendar midnight from milliseconds divided by 86,400,000. In time zones east of UTC this can map local midnight to the previous UTC day, and DST can make day boundaries inconsistent. Replace it with a calendar-local key based on year and day-of-year. Add a regression test around the Europe/Berlin spring DST transition.

## Constraints
- Android/Kotlin project; compile/target SDK 36, Java 17.
- Existing PR branch: `feature/e-diary-glass-motion`.
- All work remains on a feature branch; never merge to `main` without explicit approval.
- Test first, observe the expected failure, then implement the smallest fix.
