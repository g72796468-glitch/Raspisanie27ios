package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ElectronicDiaryActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE) }
    private var content: LinearLayout? = null
    private var activeTab = 0
    private var selectedSubject = "Все предметы"
    private val light get() = prefs.getInt(MainActivity.KEY_APP_THEME, 0) == 7
    private val ink get() = if (light) Color.rgb(35, 39, 59) else Color.rgb(247, 244, 255)
    private val muted get() = if (light) Color.rgb(107, 114, 137) else Color.rgb(176, 168, 202)
    private val accent get() = if (light) Color.rgb(94, 77, 180) else Color.rgb(196, 181, 253)
    private val dateFmt = SimpleDateFormat("d MMMM yyyy", Locale("ru"))
    private data class Grade(val id: Long, val subject: String, val value: Int, val date: Long, val note: String)
    private data class AttendanceEvent(val id: Long, val type: String, val date: Long)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(radius: Int = 20, strong: Boolean = false) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        if (light) {
            if (strong) intArrayOf(Color.WHITE, Color.rgb(239, 241, 251))
            else intArrayOf(Color.rgb(255,255,255), Color.rgb(246,247,252))
        } else {
            if (strong) intArrayOf(Color.rgb(65,55,112), Color.rgb(22,24,49))
            else intArrayOf(Color.rgb(45,40,78), Color.rgb(17,20,40))
        }
    ).apply {
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), if (light) Color.rgb(220,224,239) else Color.argb(110,159,143,225))
    }
    private fun label(value: String, size: Float = 13f, color: Int = ink, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    private fun animateIn(view: View, index: Int = 0) {
        UiMotion.enter(view, (index * 52L).coerceAtMost(330L), 18, 500L)
    }
    private fun grades(): MutableList<Grade> {
        val raw = prefs.getString("diary_grades_v1", "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        val result = mutableListOf<Grade>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val subject = item.optString("subject").trim()
            val value = item.optInt("value")
            val date = item.optLong("date")
            if (subject.isNotBlank() && value in 2..5 && date > 0L) {
                result.add(Grade(item.optLong("id"), subject, value, date, item.optString("note")))
            }
        }
        if (result.isEmpty()) {
            val legacy = prefs.getString("diary_local_grades_v1", "").orEmpty()
            if (legacy.isNotBlank()) {
                val parser = SimpleDateFormat("dd.MM.yyyy", Locale("ru")).apply { isLenient = false }
                val migrated = legacy.lineSequence().mapIndexedNotNull { index, line ->
                    val fields = line.split('\t', limit = 4)
                    if (fields.size < 3 || fields[0].isBlank()) return@mapIndexedNotNull null
                    val value = fields[1].toIntOrNull()?.takeIf { it in 2..5 } ?: return@mapIndexedNotNull null
                    val date = runCatching { parser.parse(fields[2])?.time }.getOrNull() ?: return@mapIndexedNotNull null
                    Grade(System.currentTimeMillis() + index, fields[0].trim(), value, date, fields.getOrNull(3).orEmpty())
                }.toList()
                if (migrated.isNotEmpty()) {
                    saveGrades(migrated)
                    return migrated.sortedByDescending { it.date }.toMutableList()
                }
            }
        }
        return result.sortedByDescending { it.date }.toMutableList()
    }
    private fun saveGrades(items: List<Grade>) {
        val array = JSONArray()
        items.forEach { g -> array.put(JSONObject().put("id", g.id).put("subject", g.subject)
            .put("value", g.value).put("date", g.date).put("note", g.note)) }
        prefs.edit().putString("diary_grades_v1", array.toString()).apply()
    }
    private fun subjects() = (Calendar.MONDAY..Calendar.FRIDAY).flatMap { day ->
        ScheduleData.getLessonsForDay(day).map { it.subject }
    }.distinct().sorted()
    private fun average(items: List<Grade>): String =
        if (items.isEmpty()) "—" else String.format(Locale.US, "%.2f", items.map { it.value }.average())

    private fun attendanceEvents(): MutableList<AttendanceEvent> {
        val raw = prefs.getString("diary_attendance_v1", "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        val events = mutableListOf<AttendanceEvent>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val type = item.optString("type")
            val date = item.optLong("date")
            if (type in listOf("absent", "late") && date > 0L) {
                events.add(AttendanceEvent(item.optLong("id"), type, date))
            }
        }
        return events.sortedByDescending { it.date }.toMutableList()
    }

    private fun saveAttendanceEvents(events: List<AttendanceEvent>) {
        val array = JSONArray()
        events.forEach { event ->
            array.put(JSONObject().put("id", event.id).put("type", event.type).put("date", event.date))
        }
        prefs.edit().putString("diary_attendance_v1", array.toString()).apply()
    }

    private fun addAttendanceEvent(type: String) {
        val selected = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            selected.set(year, month, day, 12, 0, 0)
            selected.set(Calendar.MILLISECOND, 0)
            val events = attendanceEvents()
            val eventId = maxOf(System.currentTimeMillis(), (events.maxOfOrNull { it.id } ?: 0L) + 1L)
            events.add(0, AttendanceEvent(eventId, type, selected.timeInMillis))
            saveAttendanceEvents(events)
            render()
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val addGradeOnOpen = intent.getBooleanExtra(EXTRA_ADD_GRADE, false)
        if (savedInstanceState != null) {
            activeTab = savedInstanceState.getInt("diary_active_tab", 0).coerceIn(0, 2)
            selectedSubject = savedInstanceState.getString("diary_selected_subject", "Все предметы") ?: "Все предметы"
        } else if (addGradeOnOpen) {
            activeTab = 1
        }
        window.statusBarColor = if (light) Color.rgb(246,247,252) else Color.rgb(12,13,28)
        window.navigationBarColor = window.statusBarColor
        var flags = window.decorView.systemUiVisibility
        flags = if (light) flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lightNavigation = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            flags = if (light) flags or lightNavigation else flags and lightNavigation.inv()
        }
        window.decorView.systemUiVisibility = flags

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if (light) intArrayOf(Color.rgb(246,247,252), Color.rgb(235,238,249), Color.rgb(250,250,255))
                else intArrayOf(Color.rgb(10,11,25), Color.rgb(28,22,52), Color.rgb(9,15,32)))
            setPadding(dp(15), dp(20), dp(15), dp(12))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(27, true)
            setPadding(dp(17), dp(15), dp(17), dp(16))
            elevation = dp(5).toFloat()
        }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val back = TextView(this).apply {
            text = "‹"; textSize = 30f; gravity = Gravity.CENTER
            setTextColor(ink); layoutParams = LinearLayout.LayoutParams(dp(36), dp(40))
            setOnClickListener { UiMotion.close(this@ElectronicDiaryActivity) }
        }
        top.addView(back)
        top.addView(label("Электронный дневник", 18f, ink, true).apply {
            maxLines = 1
            isSingleLine = true
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(label("5В", 13f, accent, true))
        header.addView(top)
        header.addView(label("УЧЁБА · УСПЕВАЕМОСТЬ · ПОСЕЩАЕМОСТЬ", 9f, muted, true).apply {
            letterSpacing = .11f; setPadding(dp(36), dp(3), 0, 0)
        })
        root.addView(header)

        val greeting = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(24, true)
            setPadding(dp(17), dp(15), dp(17), dp(15))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        greeting.addView(label("МОЯ ШКОЛА  ·  5 КЛАСС", 10f, accent, true))
        greeting.addView(label("Всё самое важное — здесь", 19f, ink, true).apply { setPadding(0, dp(5), 0, dp(4)) })
        greeting.addView(label("Оценки, средний балл, уроки и задания в одном месте.", 11f, muted))
        root.addView(greeting)

        val nav = LinearLayout(this).apply {
            background = panel(18); setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(9) }
        }
        val navTabs = mutableListOf<TextView>()
        listOf("Обзор", "Оценки", "Посещаемость").forEachIndexed { index, name ->
            val tab = TextView(this).apply {
                text = name; gravity = Gravity.CENTER; textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (activeTab == index) Color.WHITE else muted)
                background = if (activeTab == index) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.rgb(112,91,220), Color.rgb(153,104,220))).apply { cornerRadius = dp(14).toFloat() } else null
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                setOnClickListener {
                    activeTab = index
                    navTabs.forEachIndexed { tabIndex, tabView ->
                        val selected = tabIndex == activeTab
                        tabView.setTextColor(if (selected) Color.WHITE else muted)
                        tabView.background = if (selected) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                            intArrayOf(Color.rgb(112,91,220), Color.rgb(153,104,220))).apply { cornerRadius = dp(14).toFloat() } else null
                    }
                    render()
                }
            }
            navTabs.add(tab)
            nav.addView(tab)
        }
        root.addView(nav)

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) }
        }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll)
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = panel(20)
            setPadding(dp(6), dp(5), dp(6), dp(5))
            layoutParams = LinearLayout.LayoutParams(-1, dp(62)).apply { topMargin = dp(5) }
        }
        fun appNavItem(title: String, selected: Boolean = false, action: () -> Unit) =
            TextView(this).apply {
                text = title
                gravity = Gravity.CENTER
                textSize = 9f
                includeFontPadding = false
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (selected) Color.WHITE else muted)
                background = if (selected) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.rgb(112,91,220), Color.rgb(153,104,220))).apply {
                    cornerRadius = dp(14).toFloat()
                } else null
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                setOnClickListener { action() }
            }
        bottomNav.addView(appNavItem("▦\nРасписание") { finish() })
        bottomNav.addView(appNavItem("✦\nДЗ") {
            UiMotion.open(this@ElectronicDiaryActivity, android.content.Intent(this@ElectronicDiaryActivity, HomeworkActivity::class.java))
        })
        bottomNav.addView(TextView(this).apply {
            text = "＋"
            gravity = Gravity.CENTER
            textSize = 25f
            setTextColor(Color.WHITE)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(112,91,220), Color.rgb(193,91,210))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.argb(190,216,204,255))
            }
            elevation = dp(4).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                marginStart = dp(3); marginEnd = dp(3)
            }
            contentDescription = "Добавить оценку"
            setOnClickListener { showAddGrade() }
        })
        bottomNav.addView(appNavItem("✦\nДневник", true) { })
        root.addView(bottomNav)
        root.background = AppBackdrop.create(this, light, root.background)
        setContentView(root)
        render()
        if (addGradeOnOpen) {
            intent.removeExtra(EXTRA_ADD_GRADE)
            content?.post { showAddGrade() }
        }
        animateIn(header)
        animateIn(greeting, 1)
        animateIn(nav, 2)
        animateIn(scroll, 3)
        UiMotion.installPressFeedback(root)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("diary_active_tab", activeTab)
        outState.putString("diary_selected_subject", selectedSubject)
        super.onSaveInstanceState(outState)
    }

    private fun section(title: String, subtitle: String? = null) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(13), dp(3), dp(7))
        }
        row.addView(label(title, 15f, ink, true))
        if (subtitle != null) row.addView(label(subtitle, 10f, muted).apply { setPadding(0, dp(3), 0, 0) })
        content?.addView(row)
    }
    private fun metric(value: String, title: String, icon: String, index: Int) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = panel(19)
            setPadding(dp(12), dp(11), dp(10), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, dp(88), 1f).apply { marginEnd = dp(6) }
        }
        card.addView(label(icon, 17f))
        card.addView(label(value, 21f, accent, true).apply { setPadding(0, dp(2), 0, 0) })
        card.addView(label(title, 9f, muted, true))
        content?.addView(card); animateIn(card, index)
    }
    private fun render() {
        val target = content ?: return
        target.animate().cancel()
        target.removeAllViews()
        when (activeTab) {
            0 -> renderOverview()
            1 -> renderGrades()
            else -> renderAttendance()
        }
        target.alpha = 0f
        target.translationY = dp(9).toFloat()
        target.animate().alpha(1f).translationY(0f).setDuration(360L)
            .setInterpolator(DecelerateInterpolator()).start()
        UiMotion.installPressFeedback(target)
    }
    private fun renderOverview() {
        val all = grades()
        val now = Calendar.getInstance()
        val month = all.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.date }
            c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.MONTH) == now.get(Calendar.MONTH)
        }
        section("ТВОИ РЕЗУЛЬТАТЫ", "Личная статистика оценок")
        val metrics = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        content?.addView(metrics)
        listOf(Triple(average(all), "СРЕДНИЙ БАЛЛ", "★"), Triple(all.size.toString(), "ОЦЕНОК", "✦"),
            Triple(month.size.toString(), "ЗА МЕСЯЦ", "▦")).forEachIndexed { i, item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = panel(19)
                setPadding(dp(11), dp(10), dp(7), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, dp(88), 1f).apply { marginEnd = dp(5) }
            }
            card.addView(label(item.third, 16f, accent, true))
            card.addView(label(item.first, 20f, ink, true).apply { setPadding(0, dp(2), 0, 0) })
            card.addView(label(item.second, 8f, muted, true))
            metrics.addView(card); animateIn(card, i)
        }
        section("БЫСТРЫЕ ДЕЙСТВИЯ")
        val add = TextView(this).apply {
            text = "＋  Добавить оценку"; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); textSize = 13f; setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(111,88,220), Color.rgb(171,105,220))).apply { cornerRadius = dp(17).toFloat() }
            setPadding(dp(12), dp(14), dp(12), dp(14))
            setOnClickListener { showAddGrade() }
        }
        content?.addView(add); animateIn(add, 2)
        val schedule = TextView(this).apply {
            text = "▦  Открыть расписание и уроки"; gravity = Gravity.CENTER
            setTextColor(ink); textSize = 12f; background = panel(16)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) }
            setOnClickListener { finish() }
        }
        content?.addView(schedule); animateIn(schedule, 3)
        section("ПОСЛЕДНИЕ ОЦЕНКИ")
        if (all.isEmpty()) emptyState("Пока нет оценок", "Добавляй оценки — здесь появится история и средний балл.")
        else all.take(4).forEachIndexed { i, grade ->
            content?.addView(gradeCard(grade, i))
        }

        val dateParser = SimpleDateFormat("yyyyMMdd", Locale.US).apply { isLenient = false }
        val homeworkPattern = Regex("^hw_(\\d{8})_(\\d+)$")
        val upcoming = prefs.all.mapNotNull { (key, value) ->
            if (value !is String || value.isBlank() || prefs.getBoolean(key + "_done", false)) return@mapNotNull null
            val match = homeworkPattern.matchEntire(key) ?: return@mapNotNull null
            val date = runCatching { dateParser.parse(match.groupValues[1]) }.getOrNull() ?: return@mapNotNull null
            val number = match.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            val calendar = Calendar.getInstance().apply { time = date }
            val lesson = ScheduleData.getLessonsForDay(calendar.get(Calendar.DAY_OF_WEEK)).firstOrNull { it.number == number }
                ?: return@mapNotNull null
            Triple(lesson, value.trim(), calendar)
        }.sortedWith(compareBy<Triple<LessonItem, String, Calendar>> { it.third.timeInMillis }.thenBy { it.first.number })

        section("БЛИЖАЙШАЯ ДОМАШКА", "Незавершённые задания по срокам")
        if (upcoming.isEmpty()) {
            emptyState("Нет активных заданий", "Добавь домашнюю работу — сроки и предметы появятся здесь.")
        } else {
            val subjectCounts = upcoming.groupingBy { it.first.subject }.eachCount()
            subjectCounts.entries.sortedByDescending { it.value }.take(4).forEachIndexed { index, entry ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = panel(15)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) }
                }
                tile.addView(label(ScheduleData.subjectEmoji(entry.key) + "  " + entry.key, 12f, ink, true),
                    LinearLayout.LayoutParams(0, -2, 1f))
                tile.addView(label("${entry.value} задания", 10f, accent, true))
                content?.addView(tile)
                animateIn(tile, index)
            }
            upcoming.take(3).forEachIndexed { index, item ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = panel(16)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) }
                }
                card.addView(label(item.first.subject + "  ·  " + dateFmt.format(item.third.time), 11f, accent, true))
                card.addView(label(item.second, 12f, ink).apply { setPadding(0, dp(4), 0, 0); maxLines = 2 })
                content?.addView(card)
                animateIn(card, index + 2)
            }
        }
        val openHomework = label("Открыть все домашние задания  ↗", 12f, accent, true).apply {
            gravity = Gravity.CENTER
            background = panel(15)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            setOnClickListener { startActivity(android.content.Intent(this@ElectronicDiaryActivity, HomeworkActivity::class.java)) }
        }
        content?.addView(openHomework)
    }
    private fun renderGrades() {
        val all = grades()
        section("ЖУРНАЛ ОЦЕНОК", "Добавляй оценки вручную и следи за динамикой")
        val add = TextView(this).apply {
            text = "＋  Новая оценка"; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); textSize = 13f; setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(111,88,220), Color.rgb(171,105,220))).apply { cornerRadius = dp(16).toFloat() }
            setPadding(dp(12), dp(13), dp(12), dp(13))
            setOnClickListener { showAddGrade() }
        }
        content?.addView(add)
        val filter = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectronicDiaryActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Все предметы") + subjects())
            setSelection((listOf("Все предметы") + subjects()).indexOf(selectedSubject).coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedSubject = parent?.getItemAtPosition(position)?.toString() ?: "Все предметы"
                    renderGradeList()
                }
            }
        }
        content?.addView(filter, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "grade_list" }
        content?.addView(list)
        renderGradeList()
    }
    private fun renderGradeList() {
        val list = content?.findViewWithTag<LinearLayout>("grade_list") ?: return
        list.removeAllViews()
        val filtered = grades().filter { selectedSubject == "Все предметы" || it.subject == selectedSubject }
        if (filtered.isEmpty()) {
            list.addView(label("Здесь появятся твои оценки.", 12f, muted).apply { setPadding(dp(8), dp(20), 0, dp(20)) })
        } else filtered.forEachIndexed { i, g ->
            val card = gradeCard(g, i)
            list.addView(card)
        }
    }
    private fun gradeCard(g: Grade, index: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = panel(17); setPadding(dp(13), dp(11), dp(13), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) }
            setOnClickListener { showGradeActions(g) }
        }
        val value = label(g.value.toString(), 22f,
            when (g.value) { 5 -> Color.rgb(41,181,125); 4 -> Color.rgb(65,151,213); 3 -> Color.rgb(220,164,63); else -> Color.rgb(220,91,105) }, true)
        value.gravity = Gravity.CENTER
        value.background = panel(13, true)
        card.addView(value, LinearLayout.LayoutParams(dp(42), dp(44)))
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(11), 0, 0, 0)
        }
        details.addView(label(ScheduleData.subjectEmoji(g.subject) + "  " + g.subject, 13f, ink, true))
        details.addView(label(dateFmt.format(g.date) + if (g.note.isNotBlank()) "  ·  " + g.note else "", 10f, muted).apply { setPadding(0, dp(3), 0, 0) })
        card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(label("›", 24f, muted))
        animateIn(card, index)
        return card
    }
    private fun renderAttendance() {
        val events = attendanceEvents()
        val legacyAbsent = prefs.getInt("diary_absent_count", 0)
        val legacyLate = prefs.getInt("diary_late_count", 0)
        val absent = legacyAbsent + events.count { it.type == "absent" }
        val late = legacyLate + events.count { it.type == "late" }
        section("ПОСЕЩАЕМОСТЬ", "Личный учёт пропусков и опозданий")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        content?.addView(row)
        listOf(Triple(absent.toString(), "ПРОПУСКИ", "⚠"), Triple(late.toString(), "ОПОЗДАНИЯ", "◷")).forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = panel(20); setPadding(dp(14), dp(13), dp(14), dp(13))
                layoutParams = LinearLayout.LayoutParams(0, dp(95), 1f).apply { marginEnd = dp(7) }
            }
            card.addView(label(item.third, 17f, accent))
            card.addView(label(item.first, 24f, ink, true))
            card.addView(label(item.second, 9f, muted, true))
            row.addView(card)
        }
        section("ОТМЕТИТЬ СОБЫТИЕ")
        listOf("＋  Добавить пропуск" to "absent", "＋  Добавить опоздание" to "late").forEach { pair ->
            val button = TextView(this).apply {
                text = pair.first; gravity = Gravity.CENTER; background = panel(16); setTextColor(ink)
                setPadding(dp(12), dp(14), dp(12), dp(14))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) }
                setOnClickListener { addAttendanceEvent(pair.second) }
            }
            content?.addView(button); animateIn(button)
        }
        section("ИСТОРИЯ ОТМЕТОК", "Новые записи сохраняются с датой")
        if (events.isEmpty()) {
            emptyState("Пока нет записей", "Добавь пропуск или опоздание — запись появится здесь с выбранной датой.")
        } else {
            events.take(20).forEachIndexed { index, event ->
                val isAbsent = event.type == "absent"
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = panel(15)
                    setPadding(dp(12), dp(11), dp(12), dp(11))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) }
                }
                card.addView(label(if (isAbsent) "⚠  Пропуск" else "◷  Опоздание", 12f, ink, true),
                    LinearLayout.LayoutParams(0, -2, 1f))
                val date = Calendar.getInstance().apply { timeInMillis = event.date }
                card.addView(label(dateFmt.format(date.time), 10f, muted))
                card.setOnClickListener {
                    AlertDialog.Builder(this).setTitle(if (isAbsent) "Пропуск" else "Опоздание")
                        .setMessage(dateFmt.format(date.time) + "\nУдалить эту отметку?")
                        .setNegativeButton("Оставить", null)
                        .setPositiveButton("Удалить") { _, _ ->
                            saveAttendanceEvents(attendanceEvents().filterNot { it.id == event.id })
                            render()
                        }.show()
                }
                content?.addView(card)
                animateIn(card, index)
            }
        }
        if (legacyAbsent > 0 || legacyLate > 0) {
            content?.addView(label("Ранее сохранённые счётчики оставлены без изменения; у новых отметок есть отдельная история дат.", 10f, muted).apply {
                background = panel(15); setPadding(dp(12), dp(12), dp(12), dp(12))
            })
        }
        content?.addView(label("Это личный учёт. Данные не отправляются в школу и не синхронизируются с Госуслугами.", 10f, muted).apply {
            background = panel(15); setPadding(dp(12), dp(12), dp(12), dp(12))
        })
    }
    private fun emptyState(title: String, subtitle: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = panel(19); setPadding(dp(18), dp(22), dp(18), dp(22))
        }
        card.addView(label("✦  $title", 16f, ink, true).apply { gravity = Gravity.CENTER })
        card.addView(label(subtitle, 11f, muted).apply { gravity = Gravity.CENTER; setPadding(0, dp(7), 0, 0) })
        content?.addView(card); animateIn(card)
    }
    private fun showAddGrade() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), 0)
        }
        val subject = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectronicDiaryActivity, android.R.layout.simple_spinner_dropdown_item, subjects())
        }
        val grade = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectronicDiaryActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("5", "4", "3", "2"))
        }
        val note = EditText(this).apply { hint = "Комментарий (необязательно)" }
        var date = Calendar.getInstance()
        val dateButton = Button(this).apply {
            text = "Дата: " + dateFmt.format(date.time)
            setOnClickListener {
                DatePickerDialog(this@ElectronicDiaryActivity, { _, y, m, d ->
                    date.set(y, m, d); text = "Дата: " + dateFmt.format(date.time)
                }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
        box.addView(label("Предмет", 12f, muted, true)); box.addView(subject)
        box.addView(label("Оценка", 12f, muted, true)); box.addView(grade)
        box.addView(dateButton); box.addView(note)
        AlertDialog.Builder(this).setTitle("Новая оценка").setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val subjectName = subject.selectedItem?.toString().orEmpty()
                val value = grade.selectedItem?.toString()?.toIntOrNull() ?: 5
                val currentGrades = grades()
                val gradeId = maxOf(System.currentTimeMillis(), (currentGrades.maxOfOrNull { it.id } ?: 0L) + 1L)
                currentGrades.add(0, Grade(gradeId, subjectName, value, date.timeInMillis, note.text.toString().trim()))
                saveGrades(currentGrades)
                render()
            }.show()
    }
    private fun showGradeActions(g: Grade) {
        AlertDialog.Builder(this).setTitle(g.subject + " · " + g.value)
            .setItems(arrayOf("Удалить оценку", "Отмена")) { _, which ->
                if (which == 0) {
                    saveGrades(grades().filterNot { it.id == g.id })
                    render()
                }
            }.show()
    }

    companion object {
        const val EXTRA_ADD_GRADE = "com.example.schedule5v.EXTRA_ADD_GRADE"
    }
}
