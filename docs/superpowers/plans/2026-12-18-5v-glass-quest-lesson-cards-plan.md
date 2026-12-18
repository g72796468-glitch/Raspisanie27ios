# Glass Quest Lesson Cards Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Upgrade the existing 5В schedule lesson cards with clearer game-like states, subject accents, and polished animations without changing homework behavior.

**Architecture:** Keep the existing dynamic Android View cards in `MainActivity`; extract only small pure presentation helpers where unit tests add value. Reuse native GradientDrawable, ValueAnimator, and existing click listeners.

**Tech Stack:** Kotlin, Android Views/LinearLayout, GradientDrawable, ObjectAnimator/ValueAnimator, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-18-5v-glass-quest-lesson-cards-design.md`

## Global Constraints

- No new dependencies, network calls, or AI features.
- Preserve all schedule, homework, save, autosave, completion, date selection, and widget refresh behavior.
- Keep dark/light themes and compact mode functional.
- Do not change widget implementation in this task.
- Do not merge PR #24 without explicit approval.

## Review Focus

- No lesson cards/day with zero lessons: preserve existing empty-day rendering and avoid null assumptions.
- Future and non-today dates: never show an active or completed state for them.
- Lesson time boundaries: start is active, end is completed; remaining time never becomes negative.
- Unknown or newly added subjects: use a readable fallback accent.
- Compact mode and hidden room/number/progress preferences: no controls or content become inaccessible.

---

### Task 1: Pure lesson-card presentation mapping

**Files:**
- Create: `app/src/main/java/com/example/schedule5v/LessonCardVisuals.kt`
- Test: `app/src/test/java/com/example/schedule5v/LessonCardVisualsTest.kt`

**Interfaces:**
- Produces `LessonCardVisuals.state(isToday: Boolean, nowMinutes: Int, lesson: LessonItem): State`.
- Produces `LessonCardVisuals.subjectAccent(subject: String, lightTheme: Boolean): Int`.

- [ ] **Step 1: Write failing tests** for active at start/interior, completed at end, future date upcoming, and known/unknown subject accents.
- [ ] **Step 2: Run focused unit tests** and verify they fail because the helper is not defined.
- [ ] **Step 3: Implement** `LessonCardVisuals` with `ACTIVE`, `COMPLETED`, and `UPCOMING` states; use stable subject-name matching and a safe fallback.
- [ ] **Step 4: Run focused tests** and verify all pass.
- [ ] **Step 5: Commit** the helper and tests.

### Task 2: Integrate subject accents and clear state badges

**Files:**
- Modify: `app/src/main/java/com/example/schedule5v/MainActivity.kt`

**Interfaces:**
- Consume `LessonCardVisuals.state` and `LessonCardVisuals.subjectAccent` from Task 1.

- [ ] **Step 1: Update card construction** to use a narrow subject-colored side accent and a consistent card stroke/fill for active, completed, and upcoming states.
- [ ] **Step 2: Update state badge copy** to show `СЕЙЧАС`, `ГОТОВО`, or a countdown to the start, preserving current time details.
- [ ] **Step 3: Keep all existing homework editor, save, autosave, checkbox, and widget refresh listeners unchanged.**
- [ ] **Step 4: Verify** cards for active, completed, future date, and no-lessons day manually or via existing test/build workflow.
- [ ] **Step 5: Commit** the card state and accent integration.

### Task 3: Polish motion and compact layout

**Files:**
- Modify: `app/src/main/java/com/example/schedule5v/MainActivity.kt`

- [ ] **Step 1: Refine expand/collapse motion** using existing animation helpers; preserve expanded preference per lesson.
- [ ] **Step 2: Add a restrained completion feedback animation** to the card/checkbox interaction, without changing persistence.
- [ ] **Step 3: Keep compact mode padding and progress/room/number visibility preferences intact.**
- [ ] **Step 4: Run all unit tests and the Android Debug/Release CI builds.**
- [ ] **Step 5: Review the final diff** for accidental changes to homework persistence and existing listeners, then commit.

