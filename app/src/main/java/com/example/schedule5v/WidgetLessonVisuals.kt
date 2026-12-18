package com.example.schedule5v

/** Pure presentation mapping for the compact RemoteViews lesson rows. */
object WidgetLessonVisuals {
    enum class State { ACTIVE, NEXT, DONE, UPCOMING }

    data class Visual(
        val state: State,
        val badge: String
    )

    fun resolve(
        lesson: LessonItem,
        activeNumber: Int?,
        nextNumber: Int?,
        isToday: Boolean,
        nowMinutes: Int
    ): Visual {
        if (isToday && activeNumber == lesson.number) return Visual(State.ACTIVE, "СЕЙЧАС")
        if (isToday && nextNumber == lesson.number) return Visual(State.NEXT, "СЛЕДУЮЩИЙ")
        if (isToday && lesson.endMin <= nowMinutes) return Visual(State.DONE, "ГОТОВО")
        return Visual(State.UPCOMING, "")
    }

    fun subjectAccent(subject: String, lightTheme: Boolean): Int {
        val key = subject.lowercase()
        val dark = when {
            "математ" in key || "геометр" in key -> 0xFFB69CFF.toInt()
            "англий" in key -> 0xFF77D8F2.toInt()
            "русск" in key -> 0xFFFF9EAE.toInt()
            "литератур" in key -> 0xFFFFC078.toInt()
            "истор" in key -> 0xFFE6B77A.toInt()
            "географ" in key || "наг. гео" in key -> 0xFF63D6B2.toInt()
            "биолог" in key -> 0xFF8DDC9A.toInt()
            "информат" in key -> 0xFF7FAEFF.toInt()
            "физкультур" in key || "физ-ра" in key -> 0xFFFF9B75.toInt()
            "изо" in key || "музык" in key -> 0xFFE6A5F5.toInt()
            "труд" in key || "технолог" in key -> 0xFFB9C4D8.toInt()
            else -> 0xFFCDBFFF.toInt()
        }
        if (!lightTheme) return dark
        return when {
            "математ" in key || "геометр" in key -> 0xFF6550B5.toInt()
            "англий" in key -> 0xFF167A9A.toInt()
            "русск" in key -> 0xFFB64E68.toInt()
            "литератур" in key -> 0xFF985A16.toInt()
            "истор" in key -> 0xFF8B5B20.toInt()
            "географ" in key || "наг. гео" in key -> 0xFF16785F.toInt()
            "биолог" in key -> 0xFF367A43.toInt()
            "информат" in key -> 0xFF315FA8.toInt()
            "физкультур" in key || "физ-ра" in key -> 0xFFB6532F.toInt()
            "изо" in key || "музык" in key -> 0xFF87469B.toInt()
            "труд" in key || "технолог" in key -> 0xFF59677E.toInt()
            else -> 0xFF5B4BB1.toInt()
        }
    }
}
