# 5В Local-Date Streak Fix Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make streak day identity follow the user's local calendar date and add a regression test that runs in CI.

**Architecture:** Keep `ScheduleData` as the owner of streak bookkeeping. Add a pure calendar-based day-key function and route the existing streak code through it. Use JUnit 4 for JVM unit tests and run them in the existing Android build workflow.

**Tech Stack:** Kotlin, Android Gradle Plugin, Gradle 8.11.1, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-18-5v-stability-design.md`

## Global Constraints
- Preserve existing SharedPreferences keys and streak semantics.
- Do not change schedule, homework, reminders, or UI behavior beyond the date-key correction.
- Keep work on `feature/e-diary-glass-motion`; do not merge to main.
- No AI functionality in the shipped app.

## Review Focus
- Local midnight east of UTC must map to the correct local date.
- Spring DST transition must not split one local day into two streak keys.
- The next local calendar date must produce a different key.
- Existing streak continuity rules (today/yesterday) must remain unchanged.
- JVM tests must not invoke Android framework methods.

---

### Task 1: Add a regression test and enable JVM unit tests

**Files:**
- Modify: `app/build.gradle`
- Create: `app/src/test/java/com/example/schedule5v/ScheduleDataDateKeyTest.kt`
- Modify: `.github/workflows/build.yml`

**Interfaces:**
- Produces: `ScheduleData.localDayKey(calendar: Calendar): Long`

- [ ] Add JUnit 4.13.2 as a test-only dependency.
- [ ] Add a test asserting that 00:30 and 03:30 on 2026-03-29 in Europe/Berlin have the same local day key.
- [ ] Add a test asserting that 2026-03-30 has a different key from 2026-03-29.
- [ ] Add `gradle :app:testDebugUnitTest --stacktrace` to the build workflow before APK assembly.
- [ ] Run the test before implementation and confirm it fails because `localDayKey` is not implemented yet.

### Task 2: Implement the minimal date-key correction

**Files:**
- Modify: `app/src/main/java/com/example/schedule5v/ScheduleData.kt`

- [ ] Implement `localDayKey` using `Calendar.YEAR` and `Calendar.DAY_OF_YEAR`.
- [ ] Replace the milliseconds-based calculation in `todayDayKey()` with the new helper.
- [ ] Re-run the regression test and confirm it passes.
- [ ] Run the full JVM unit-test task and both Debug and Release APK builds.

### Task 3: Review and report

- [ ] Inspect the final diff for unrelated changes.
- [ ] Confirm the feature branch head and GitHub Actions results.
- [ ] Report exact commit/PR links and distinguish CI-verified results from device-only checks.
- [ ] Do not merge the PR.
