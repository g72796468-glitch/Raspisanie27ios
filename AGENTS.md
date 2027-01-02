# Development guide for 5В

## Product priorities
- Preserve every working feature. Fix regressions before adding features.
- The Android app is the active product; do not make unrelated changes to the iPhone companion.
- Prioritize a polished, readable "iOS 27 Glass" interface: graphite surfaces, restrained purple accents, thin outlines, clear hierarchy, useful density, and purposeful motion.
- Keep the schedule and widget consistent. A selected app theme must be reflected in the widget when the widget option "Как в приложении" is active.
- Avoid empty decorative panels, clipped controls, wrapped headers, and unreadable low-contrast text.

## Privacy and offline behavior
- Homework, grades, and personal study data remain local unless the user explicitly approves a data-sharing design.
- Do not upload photos, homework, grades, or other personal data to cloud services.
- Study tools described as offline must actually work without network access.
- Do not describe deterministic templates or rules as a generative language model. Clearly disclose when a local model is not installed.
- Any change to data storage, account behavior, permissions, or privacy requires user approval.

## Android implementation
- Use the existing Kotlin/Android architecture and established helper functions where practical.
- Preserve theme indices 0 through 7. Widget theme index 8 means "follow app theme"; resolve it before choosing widget resources.
- Keep widget rendering compatible with RemoteViews limitations.
- Keep accessibility labels, touch targets, and haptic preferences consistent with existing patterns.
- Do not remove existing navigation items or working settings without approval.

## Verification
- Run unit tests before treating a change as complete.
- Build both Debug and Release APKs through the existing GitHub Actions workflow.
- Inspect workflow logs when a build fails; fix the root cause rather than masking failures.
- Verify downloaded APK artifacts are valid Android packages before sharing them.
- Do not claim a build, test, review, or device check succeeded unless the corresponding result was observed.
- Never commit APKs, signing keys, API keys, or other generated/private artifacts to the source tree.

## Change control
- Routine bug fixes, visual polish, tests, and previously approved features can proceed autonomously.
- Ask the user before major new features, architecture changes, privacy/data-sharing changes, removing features, or merging pull requests.
- Keep changes focused and explain user-visible results in concise release notes.
