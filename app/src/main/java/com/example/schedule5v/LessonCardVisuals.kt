package com.example.schedule5v

import java.util.Locale

/** Pure presentation rules for schedule lesson cards. */
object LessonCardVisuals {
    enum class State { ACTIVE, COMPLETED, UPCOMING }

    fun state(isToday: Boolean, nowMinutes: Int, lesson: LessonItem): State {
        if (!isToday) return State.UPCOMING
        return when {
            nowMinutes >= lesson.endMin -> State.COMPLETED
            nowMinutes >= lesson.startMin -> State.ACTIVE
            else -> State.UPCOMING
        }
    }

    fun subjectAccent(subject: String, lightTheme: Boolean): Int {
        val normalized = subject.trim().lowercase(Locale.ROOT)
        val dark = when {
            "матем" in normalized -> 0xFFB69CFF.toInt()
            "англ" in normalized -> 0xFF77D8F2.toInt()
            "русск" in normalized -> 0xFFFF9EAE.toInt()
            "геогр" in normalized || "наг.гео" in normalized -> 0xFF63D6B2.toInt()
            "истор" in normalized -> 0xFFFFC078.toInt()
            "литер" in normalized -> 0xFFC6A5FF.toInt()
            "инф" in normalized -> 0xFF7DB7FF.toInt()
            "биол" in normalized -> 0xFF8EDB9D.toInt()
            "физ" in normalized -> 0xFFFFA477.toInt()
            "изо" in normalized -> 0xFFFF8FC7.toInt()
            "музык" in normalized -> 0xFF8ED7E8.toInt()
            "труд" in normalized -> 0xFFE0C17A.toInt()
            else -> 0xFFA99BCB.toInt()
        }
        if (!lightTheme) return dark
        return when (normalized) {
            else -> when {
                "матем" in normalized -> 0xFF6550B5.toInt()
                "англ" in normalized -> 0xFF167A9A.toInt()
                "русск" in normalized -> 0xFFB44862.toInt()
                "геогр" in normalized || "наг.гео" in normalized -> 0xFF237B60.toInt()
                "истор" in normalized -> 0xFF9A5A18.toInt()
                "литер" in normalized -> 0xFF7045A6.toInt()
                "инф" in normalized -> 0xFF285F9D.toInt()
                "биол" in normalized -> 0xFF34764A.toInt()
                "физ" in normalized -> 0xFFA34E27.toInt()
                "изо" in normalized -> 0xFFA33E78.toInt()
                "музык" in normalized -> 0xFF286B80.toInt()
                "труд" in normalized -> 0xFF80651F.toInt()
                else -> 0xFF665A83.toInt()
            }
        }
    }
}
