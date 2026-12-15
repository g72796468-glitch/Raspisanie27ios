package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HomeworkActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE) }
    private var list: LinearLayout? = null
    private var query = ""
    private var filter = "Все предметы"
    private var statusFilter = "Все"
    private var activeHomeworkInput: EditText? = null
    private var pendingCountView: TextView? = null
    private var doneCountView: TextView? = null
    private var completionProgressView: ProgressBar? = null
    private var completionProgressLabel: TextView? = null
    private val white = Color.parseColor("#F4F0FF")
    private val muted = Color.parseColor("#AAA2C4")
    private val themeIndex: Int get() = prefs.getInt(MainActivity.KEY_APP_THEME, 0).coerceIn(0, 16)
    private fun palette(): IntArray = (when (themeIndex) {
        1 -> listOf("#071923", "#0D2C40", "#17445A", "#102C42", "#668FC4E8", "#8BDCF5", "#3B9CCB")
        2 -> listOf("#1B0D1B", "#32152D", "#51213F", "#2B1429", "#88FFB5D9", "#FFB5D9", "#D65B9D")
        3 -> listOf("#071B16", "#0D3025", "#174B39", "#102C22", "#779CEBC7", "#9CEBC7", "#35A879")
        4 -> listOf("#101114", "#1B1D22", "#303238", "#1D2026", "#779EA4B2", "#D8D8E5", "#8D929D")
        5 -> listOf("#05070C", "#111722", "#202B3A", "#111925", "#778D9FB5", "#E2E8F0", "#8796A8")
        6 -> listOf("#000000", "#050505", "#171717", "#080808", "#66FFFFFF", "#FFFFFF", "#B8B8B8")
        7 -> listOf("#211008", "#3B1C10", "#63311A", "#32190F", "#88FFC49A", "#FFC49A", "#E47A42")
        8 -> listOf("#10091F", "#21103B", "#39205E", "#1D1235", "#88DCB8FF", "#DCB8FF", "#7A4BE0")
        9 -> listOf("#071722", "#102B3B", "#1B465B", "#102C3C", "#88BDEEFF", "#BDEEFF", "#4AABC9")
        10 -> listOf("#210B15", "#3B1024", "#5A1C35", "#321222", "#88FFC0D6", "#FFC0D6", "#D64C7D")
        11 -> listOf("#160F24", "#2B1D42", "#473366", "#241A38", "#88E0C8FF", "#E0C8FF", "#9A72D5")
        12 -> listOf("#201707", "#38280D", "#5B4218", "#30220B", "#88FFE0A3", "#FFE0A3", "#D99B3E")
        13 -> listOf("#071E1A", "#10382F", "#1B5547", "#102F29", "#889DEBD8", "#9DEBD8", "#35A88D")
        14 -> listOf("#210D12", "#3B151E", "#5B202C", "#32131B", "#88FFB5BC", "#FFB5BC", "#D94D60")
        15 -> listOf("#1F170F", "#382A1C", "#59432D", "#302317", "#88E9D0AE", "#E9D0AE", "#B88B5C")
        16 -> listOf("#111923", "#1E2A38", "#30445A", "#1A2633", "#88DCE8F5", "#DCE8F5", "#829DBB")
        else -> listOf("#090A14", "#17132B", "#2B2850", "#0D1228", "#889F92F2", "#C4B5FD", "#805BEA")
    }).map { Color.parseColor(it) }.toIntArray()
    private val purple: Int get() = palette()[5]
    private fun panelAccent(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(palette()[5], palette()[6])
    ).apply { cornerRadius = dp(16).toFloat() }
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 812 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) activeHomeworkInput?.setText(spoken)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(radius: Int = 18) = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        intArrayOf(palette()[2], palette()[3])).apply {
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), palette()[4])
    }
    private fun text(value: String, size: Float = 13f, color: Int = white, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }


    private fun animateEntrance(view: View, delay: Long = 0L, distance: Int = 12) {
        if (!prefs.getBoolean(MainActivity.KEY_ANIMATIONS, true)) return
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = dp(distance).toFloat()
        view.scaleX = 0.975f
        view.scaleY = 0.975f
        view.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setStartDelay(delay)
            .setDuration(420L)
            .setInterpolator(android.view.animation.OvershootInterpolator(0.65f))
            .start()
    }

    private fun installPressMotion(view: View) {
        if (view.isClickable) {
            view.setOnTouchListener { target, event ->
                when (event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        if (prefs.getBoolean(MainActivity.KEY_ANIMATIONS, true)) {
                            target.animate().scaleX(0.975f).scaleY(0.975f).setDuration(90L).start()
                        }
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        if (prefs.getBoolean(MainActivity.KEY_ANIMATIONS, true)) {
                            target.animate().scaleX(1f).scaleY(1f).setDuration(220L)
                                .setInterpolator(android.view.animation.OvershootInterpolator(1.1f)).start()
                        }
                    }
                }
                false
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) installPressMotion(view.getChildAt(index))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ScheduleData.migrateLegacyHomework(prefs)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(palette()[0], palette()[1], palette()[0]))
            setPadding(dp(15), dp(12), dp(15), dp(8))
        }
        val bodyScroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(14))
        }
        bodyScroll.addView(body)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = panel(25)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val headerRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        headerRow.addView(text("✦  Домашние задания", 22f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        headerRow.addView(Button(this).apply {
            text = "‹ Назад"; textSize = 11f; setTextColor(white); background = panel(13)
            setOnClickListener { finish() }
        })
        headerRow.addView(Button(this).apply {
            text = "⋯"; textSize = 20f; isAllCaps = false; setTextColor(white); background = panel(13)
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(38)).apply { marginStart = dp(6) }
            contentDescription = "Дополнительные действия с домашними заданиями"
            setOnClickListener { showHomeworkActions() }
        })
        header.addView(headerRow)
        header.addView(text("Предметы · ближайшие уроки · выполненные задания", 11f, muted).apply {
            setPadding(0, dp(7), 0, 0)
        })
        body.addView(header)

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel()
            setPadding(dp(13), dp(12), dp(13), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) }
        }
        val statsRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        pendingCountView = text("📚 Осталось: 0", 13f, purple, true)
        doneCountView = text("✓ Готово: 0", 13f, Color.parseColor("#86E5B4"), true)
        statsRow.addView(pendingCountView, LinearLayout.LayoutParams(0, -2, 1f))
        statsRow.addView(doneCountView)
        stats.addView(statsRow)
        completionProgressLabel = text("Прогресс выполнения · 0%", 10f, muted, true).apply {
            setPadding(0, dp(10), 0, dp(5))
        }
        stats.addView(completionProgressLabel)
        completionProgressView = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#86E5B4"))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(palette()[2])
            minHeight = dp(7)
            progressDrawable = progressDrawable?.mutate()
        }
        stats.addView(completionProgressView, LinearLayout.LayoutParams(-1, dp(7)))
        body.addView(stats)

        body.addView(Button(this).apply {
            text = "＋  Записать ДЗ по предмету"; textSize = 14f; setTextColor(Color.WHITE)
            background = panelAccent()
            layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(9) }
            setOnClickListener { showAddDialog(null, null, null) }
        })

        val upcomingPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(20)
            elevation = dp(7).toFloat()
            setPadding(dp(13), dp(12), dp(13), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        upcomingPanel.addView(text("✦  БЛИЖАЙШИЙ УРОК", 10f, purple, true))
        upcomingPanel.addView(text("Выбери предмет — покажу его ближайшие уроки, даже если ДЗ ещё не записано.", 11f, muted).apply {
            setPadding(0, dp(4), 0, dp(8))
        })
        val upcomingSubjects = allSubjects()
        val upcomingSubjectSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, upcomingSubjects)
            background = panel(12)
        }
        upcomingPanel.addView(upcomingSubjectSpinner, LinearLayout.LayoutParams(-1, dp(44)))
        val upcomingMatches = mutableListOf<Pair<Calendar, LessonItem>>()
        val upcomingDateSpinner = Spinner(this).apply { background = panel(12) }
        upcomingPanel.addView(upcomingDateSpinner, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(7) })
        val upcomingInfo = text("Ближайший урок появится здесь", 12f, white, true).apply {
            setPadding(dp(2), dp(8), dp(2), dp(6))
        }
        upcomingPanel.addView(upcomingInfo)
        fun refreshUpcomingLessons() {
            upcomingMatches.clear()
            val subject = upcomingSubjectSpinner.selectedItem?.toString().orEmpty()
            val start = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val now = Calendar.getInstance()
            val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            for (offset in 0..30) {
                val date = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
                ScheduleData.getLessonsForDay(date.get(Calendar.DAY_OF_WEEK))
                    .filter { it.subject == subject && (offset > 0 || it.endMin > currentMinutes) }
                    .forEach { lesson -> upcomingMatches.add((date.clone() as Calendar) to lesson) }
            }
            val labels = upcomingMatches.map { (date, lesson) ->
                dateFormat.format(date.time).replaceFirstChar { it.uppercase() } + " · урок ${lesson.number}"
            }
            upcomingDateSpinner.adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item,
                if (labels.isEmpty()) listOf("В ближайшие 30 дней урока нет") else labels)
            val chosen = upcomingMatches.firstOrNull()
            upcomingInfo.text = if (chosen == null) "В ближайшие 30 дней этого предмета нет в расписании" else
                "📍 ${chosen.second.subject} · ${chosen.second.timeLabel}"
        }
        upcomingSubjectSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                refreshUpcomingLessons()
            }
        }
        upcomingDateSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val chosen = upcomingMatches.getOrNull(position)
                upcomingInfo.text = if (chosen == null) "В ближайшие 30 дней этого предмета нет в расписании" else
                    "📍 ${chosen.second.subject} · ${chosen.second.timeLabel}"
            }
        }
        upcomingPanel.addView(Button(this).apply {
            text = "＋  Записать ДЗ на выбранный урок"
            setTextColor(Color.WHITE)
            background = panelAccent()
            setOnClickListener {
                val chosen = upcomingMatches.getOrNull(upcomingDateSpinner.selectedItemPosition)
                if (chosen == null) Toast.makeText(this@HomeworkActivity, "Нет ближайших уроков этого предмета", Toast.LENGTH_SHORT).show()
                else showAddDialog(chosen.first, chosen.second, null)
            }
        }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(5) })
        body.addView(upcomingPanel)
        refreshUpcomingLessons()

        val subjects = allSubjects()
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Все предметы") + subjects)
            background = panel(12)
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    filter = parent?.getItemAtPosition(position)?.toString() ?: "Все предметы"; renderTasks()
                }
            }
        }
        body.addView(spinner, LinearLayout.LayoutParams(-1, dp(43)).apply { topMargin = dp(9) })
        body.addView(EditText(this).apply {
            hint = "⌕  Поиск по предмету или заданию"; setTextColor(white); setHintTextColor(muted)
            textSize = 13f; setSingleLine(true); background = panel(13)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(-1, dp(43)).apply { topMargin = dp(7) }
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString()?.trim().orEmpty(); renderTasks()
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
        })
        val quickFilterButtons = mutableListOf<Button>()
        val quickFilters = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listOf("Все", "Сегодня", "Завтра", "Неделя", "Просрочено", "Не готово", "Готово").forEach { label ->
            quickFilters.addView(Button(this).apply {
                text = label
                textSize = 10f
                isAllCaps = false
                minWidth = 0
                setPadding(dp(11), 0, dp(11), 0)
                setTextColor(if (statusFilter == label) Color.WHITE else muted)
                background = if (statusFilter == label) panelAccent().apply { cornerRadius = dp(12).toFloat() } else panel(12)
                layoutParams = LinearLayout.LayoutParams(-2, dp(36)).apply {
                    if (label != "Все") marginStart = dp(6)
                }
                setOnClickListener {
                    statusFilter = label
                    quickFilterButtons.forEach { chip ->
                        val selected = chip.tag == statusFilter
                        chip.setTextColor(if (selected) Color.WHITE else muted)
                        chip.background = if (selected) panelAccent().apply { cornerRadius = dp(12).toFloat() } else panel(12)
                    }
                    renderTasks()
                }
                tag = label
            }.also { quickFilterButtons.add(it) })
        }
        body.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(quickFilters)
            layoutParams = LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) }
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(list, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })

        val nav = LinearLayout(this).apply {
            background = panel(16); setPadding(dp(6), dp(5), dp(6), dp(5))
            layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(7) }
        }
        nav.addView(Button(this).apply {
            text = "▦  Расписание"; setTextColor(muted); background = null
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f); setOnClickListener { finish() }
        })
        nav.addView(Button(this).apply {
            text = "✦  ДЗ"; setTextColor(Color.WHITE); background = panel(12)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f); isEnabled = false
        })
        root.addView(bodyScroll)
        root.addView(nav)
        setContentView(root)
        if (prefs.getBoolean(MainActivity.KEY_ANIMATIONS, true)) {
            listOf(header, stats, upcomingPanel, quickFilters).forEachIndexed { index, panel ->
                animateEntrance(panel, 70L + index * 75L, 10 + index * 2)
            }
        }
        installPressMotion(root)
        renderTasks()
        val widgetDay = intent.getIntExtra(EXTRA_WIDGET_DAY, -1)
        val widgetLessonNumber = intent.getIntExtra(EXTRA_WIDGET_LESSON, -1)
        if (widgetDay in Calendar.SUNDAY..Calendar.SATURDAY && widgetLessonNumber > 0) {
            val lesson = ScheduleData.getLessonsForDay(widgetDay).firstOrNull { it.number == widgetLessonNumber }
            if (lesson != null) {
                val date = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    var delta = (widgetDay - get(Calendar.DAY_OF_WEEK) + 7) % 7
                    val now = Calendar.getInstance()
                    val minutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                    if (delta == 0 && lesson.endMin <= minutes) delta = 7
                    add(Calendar.DAY_OF_YEAR, delta)
                }
                root.post { showAddDialog(date, lesson, null) }
            }
        }
        root.alpha = 0f; root.translationY = dp(10).toFloat()
        root.animate().alpha(1f).translationY(0f).setDuration(380).start()
    }

    companion object {
        const val EXTRA_WIDGET_DAY = "com.example.schedule5v.EXTRA_WIDGET_DAY"
        const val EXTRA_WIDGET_LESSON = "com.example.schedule5v.EXTRA_WIDGET_LESSON"
    }

    private data class Task(val date: Calendar, val lesson: LessonItem, val key: String, val body: String, val done: Boolean)

    private fun allSubjects(): List<String> {
        val scheduled = (0..20).flatMap { offset ->
            val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.get(Calendar.DAY_OF_WEEK)
            ScheduleData.getLessonsForDay(day).map { it.subject }
        }
        return (scheduled + tasks().map { it.lesson.subject }).distinct().sorted()
    }

    private fun tasks(): List<Task> {
        val result = mutableListOf<Task>()
        val dateParser = SimpleDateFormat("yyyyMMdd", Locale.US).apply { isLenient = false }
        val keyPattern = Regex("^hw_(\\d{8})_(\\d+)$")
        prefs.all.forEach { (key, value) ->
            if (value !is String || value.isBlank()) return@forEach
            val match = keyPattern.matchEntire(key) ?: return@forEach
            val dateValue = runCatching { dateParser.parse(match.groupValues[1]) }.getOrNull() ?: return@forEach
            val lessonNumber = match.groupValues[2].toIntOrNull() ?: return@forEach
            val date = Calendar.getInstance().apply { time = dateValue }
            val day = date.get(Calendar.DAY_OF_WEEK)
            val lesson = ScheduleData.getLessonsForDay(day).firstOrNull { it.number == lessonNumber } ?: return@forEach
            result.add(Task(date, lesson, key, value.trim(), prefs.getBoolean(key + "_done", false)))
        }
        return result.sortedWith(compareBy<Task> { it.date.timeInMillis }.thenBy { it.lesson.number })
    }

    override fun onResume() {
        super.onResume()
        renderTasks()
    }

    private fun renderTasks() {
        val target = list ?: return
        val allTasks = tasks()
        val pendingCount = allTasks.count { !it.done }
        val doneCount = allTasks.count { it.done }
        val completionPercent = if (allTasks.isEmpty()) 0 else (doneCount * 100 / allTasks.size)
        pendingCountView?.text = "📚 Осталось: $pendingCount"
        doneCountView?.text = "✓ Готово: $doneCount"
        completionProgressLabel?.text = "Прогресс выполнения · $completionPercent%"
        completionProgressView?.let { bar ->
            if (prefs.getBoolean(MainActivity.KEY_ANIMATIONS, true)) {
                android.animation.ObjectAnimator.ofInt(bar, "progress", bar.progress, completionPercent).apply {
                    duration = 420L
                    interpolator = android.view.animation.DecelerateInterpolator()
                    start()
                }
            } else bar.progress = completionPercent
        }
        target.removeAllViews()
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val filtered = allTasks.filter {
            val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val dayAfterTomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 2) }
            val matchesStatus = when (statusFilter) {
                "Сегодня" -> !it.done && !it.date.before(today) && it.date.before(tomorrow)
                "Завтра" -> !it.done && !it.date.before(tomorrow) && it.date.before(dayAfterTomorrow)
                "Неделя" -> !it.done && !it.date.before(today) &&
                    it.date.before((today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) })
                "Просрочено" -> !it.done && it.date.before(today)
                "Не готово" -> !it.done
                "Готово" -> it.done
                else -> true
            }
            matchesStatus &&
                !(prefs.getBoolean(MainActivity.KEY_HOMEWORK_HIDE_DONE, false) && it.done) &&
                (filter == "Все предметы" || it.lesson.subject == filter) &&
                (query.isBlank() || it.body.contains(query, true) || it.lesson.subject.contains(query, true))
        }
        if (filtered.isEmpty()) {
            val hasActiveFilters = statusFilter != "Все" || filter != "Все предметы" || query.isNotBlank()
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = panel(20)
                setPadding(dp(20), dp(26), dp(20), dp(22))
                addView(text(
                    if (hasActiveFilters) "⌕  Ничего не найдено" else "✦  Пока нет заданий",
                    18f, white, true
                ).apply { gravity = Gravity.CENTER })
                addView(text(
                    if (hasActiveFilters)
                        "По этому поиску и фильтрам заданий нет. Попробуй изменить условия или добавь новое."
                    else
                        "Запиши первое задание — выбери предмет, а приложение подскажет ближайший урок и дату.",
                    12f, muted
                ).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(8), 0, dp(13))
                })
                addView(Button(this@HomeworkActivity).apply {
                    text = if (hasActiveFilters) "＋  Добавить задание" else "＋  Записать первое ДЗ"
                    isAllCaps = false
                    textSize = 12f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    background = panelAccent().apply { cornerRadius = dp(14).toFloat() }
                    setPadding(dp(16), dp(8), dp(16), dp(8))
                    setOnClickListener { showAddDialog(null, null, null) }
                })
            }
            target.addView(empty)
            animateEntrance(empty, 30L, 14)
            return
        }
        val todayEnd = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val weekEnd = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) }
        fun bucket(task: Task): String = when {
            task.done -> "Выполнено"
            task.date.before(today) -> "Просрочено"
            task.date.before(todayEnd) -> "Сегодня"
            task.date.before(weekEnd) -> "На этой неделе"
            else -> "Позже"
        }
        val bucketOrder = listOf("Просрочено", "Сегодня", "На этой неделе", "Позже", "Выполнено")
        val grouped = filtered.groupBy(::bucket)
        bucketOrder.filter { grouped[it].orEmpty().isNotEmpty() }.forEach { groupName ->
            val groupTasks = grouped[groupName].orEmpty()
            val accent = when (groupName) {
                "Просрочено" -> Color.parseColor("#FF9A9A")
                "Сегодня" -> Color.parseColor("#FFC878")
                "Выполнено" -> Color.parseColor("#86E5B4")
                else -> purple
            }
            val groupHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(13), dp(4), dp(7))
            }
            groupHeader.addView(text(groupName.uppercase(Locale("ru")), 10f, accent, true),
                LinearLayout.LayoutParams(0, -2, 1f))
            groupHeader.addView(text("${groupTasks.size} заданий", 10f, muted))
            target.addView(groupHeader)

            var previousDay = ""
            groupTasks.forEach { task ->
                val dayLabel = dateFormat.format(task.date.time).replaceFirstChar { it.uppercase() }
                if (previousDay != dayLabel) {
                    target.addView(text(dayLabel, 11f, muted, true).apply {
                        setPadding(dp(4), dp(3), 0, dp(5))
                    })
                    previousDay = dayLabel
                }
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = panel(17)
                    elevation = dp(5).toFloat()
                    clipToOutline = true
                    setPadding(dp(13), dp(11), dp(13), dp(10))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
                }
                val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
                row.addView(text(ScheduleData.subjectEmoji(task.lesson.subject) + "  " + task.lesson.subject, 13f, white, true),
                    LinearLayout.LayoutParams(0, -2, 1f))
                if (prefs.getBoolean(MainActivity.KEY_HOMEWORK_SHOW_TIME, true)) {
                    row.addView(text(task.lesson.timeLabel, 10f, muted))
                }
                val deleteButton = TextView(this).apply {
                    text = "✕"
                    textSize = 14f
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#FFFF9DAD"))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(10).toFloat()
                        setColor(Color.parseColor("#33FF647C"))
                        setStroke(dp(1), Color.parseColor("#66FF8294"))
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(34), dp(30)).apply { marginStart = dp(8) }
                    contentDescription = "Удалить задание"
                    setOnClickListener {
                        val remove = {
                            prefs.edit().remove(task.key).remove(task.key + "_done").apply()
                            renderTasks()
                            Toast.makeText(this@HomeworkActivity, "Задание удалено", Toast.LENGTH_SHORT).show()
                        }
                        if (prefs.getBoolean(MainActivity.KEY_HOMEWORK_CONFIRM_DELETE, true)) {
                            AlertDialog.Builder(this@HomeworkActivity).setTitle("Удалить задание?")
                                .setMessage(task.lesson.subject + " · " + task.body)
                                .setNegativeButton("Оставить", null)
                                .setPositiveButton("Удалить") { _, _ -> remove() }.show()
                        } else remove()
                    }
                }
                row.addView(deleteButton)
                card.addView(row)
                card.addView(text("УРОК ${task.lesson.number}  ·  ${dayLabel}", 9f, purple, true).apply {
                    setPadding(0, dp(5), 0, dp(2))
                })
                card.addView(CheckBox(this).apply {
                    text = task.body
                    textSize = 13f
                    setTextColor(if (task.done) muted else white)
                    buttonTintList = android.content.res.ColorStateList.valueOf(accent)
                    isChecked = task.done
                    setPadding(0, dp(5), 0, 0)
                    setOnCheckedChangeListener { _, checked ->
                        prefs.edit().putBoolean(task.key + "_done", checked).apply()
                        renderTasks()
                    }
                })
                card.setOnClickListener { showAddDialog(task.date, task.lesson, task.body) }
                card.isFocusable = true
                card.isClickable = true
                card.setOnLongClickListener {
                    showAddDialog(task.date, task.lesson, task.body)
                    true
                }
                target.addView(card)
                if (prefs.getBoolean(MainActivity.KEY_ANIMATIONS, true)) {
                    val speed = prefs.getInt(MainActivity.KEY_ANIMATION_SPEED, 1).coerceIn(0, 2)
                    val duration = when (speed) { 0 -> 390L; 2 -> 190L; else -> 280L }
                    card.alpha = 0f
                    card.translationY = dp(if (speed == 0) 14 else 9).toFloat()
                    card.animate().alpha(1f).translationY(0f)
                        .setStartDelay(target.childCount.coerceAtMost(9) * if (speed == 2) 14L else 28L)
                        .setDuration(duration)
                        .setInterpolator(android.view.animation.DecelerateInterpolator())
                        .start()
                } else {
                    card.alpha = 1f
                    card.translationY = 0f
                }
            }
        }
    }

    private fun showHomeworkActions() {
        val options = arrayOf("Поделиться списком ДЗ", "Удалить все выполненные")
        AlertDialog.Builder(this)
            .setTitle("Действия с заданиями")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val all = tasks()
                        val message = if (all.isEmpty()) "Домашних заданий пока нет." else all.joinToString("\n") { task ->
                            val date = dateFormat.format(task.date.time).replaceFirstChar { it.uppercase() }
                            (if (task.done) "✓" else "○") + " " + date + " · " + task.lesson.subject + ": " + task.body
                        }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Schedule 5В — домашние задания\n\n" + message)
                        }
                        startActivity(Intent.createChooser(share, "Поделиться домашними заданиями"))
                    }
                    1 -> {
                        val completed = tasks().filter { it.done }
                        if (completed.isEmpty()) {
                            Toast.makeText(this, "Выполненных заданий нет", Toast.LENGTH_SHORT).show()
                        } else {
                            val clear = {
                                val editor = prefs.edit()
                                completed.forEach { task ->
                                    editor.remove(task.key).remove(task.key + "_done").remove(task.key + "_expanded")
                                }
                                editor.apply()
                                renderTasks()
                                Toast.makeText(this, "Удалено заданий: ${completed.size}", Toast.LENGTH_SHORT).show()
                            }
                            if (prefs.getBoolean(MainActivity.KEY_HOMEWORK_CONFIRM_DELETE, true)) {
                                AlertDialog.Builder(this)
                                    .setTitle("Очистить выполненные?")
                                    .setMessage("Будет удалено заданий: ${completed.size}. Это действие нельзя отменить.")
                                    .setNegativeButton("Отмена", null)
                                    .setPositiveButton("Удалить") { _, _ -> clear() }
                                    .show()
                            } else clear()
                        }
                    }
                }
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showAddDialog(existingDate: Calendar?, existingLesson: LessonItem?, existingText: String?) {
        val subjects = allSubjects()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = panel(18)
            setPadding(dp(13), dp(10), dp(13), dp(6))
        }
        content.addView(text("Выбери предмет — даты ближайших уроков подберутся автоматически.", 12f, muted))
        val subjectSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, subjects)
            background = panel(12)
            val index = existingLesson?.subject?.let { subjects.indexOf(it) } ?: -1
            if (index >= 0) setSelection(index)
        }
        content.addView(subjectSpinner)
        val dates = mutableListOf<Calendar>()
        val lessons = mutableListOf<LessonItem>()
        val labels = mutableListOf<String>()
        fun fillDates() {
            dates.clear(); lessons.clear(); labels.clear()
            val subject = subjectSpinner.selectedItem?.toString() ?: return
            val start = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            for (offset in 0..20) {
                val date = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
                val matches = ScheduleData.getLessonsForDay(date.get(Calendar.DAY_OF_WEEK)).filter { it.subject == subject }
                matches.forEach { lesson ->
                    dates.add(date); lessons.add(lesson)
                    labels.add(dateFormat.format(date.time).replaceFirstChar { it.uppercase() } + " · урок " + lesson.number)
                }
            }
            if (existingDate != null && existingLesson != null && subject == existingLesson.subject) {
                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(existingDate.time)
                val alreadyIncluded = dates.indices.any { index ->
                    SimpleDateFormat("yyyyMMdd", Locale.US).format(dates[index].time) == stamp &&
                        lessons[index].number == existingLesson.number
                }
                if (!alreadyIncluded) {
                    dates.add(0, existingDate.clone() as Calendar)
                    lessons.add(0, existingLesson)
                    labels.add(0, "Ранее · " + dateFormat.format(existingDate.time) + " · урок " + existingLesson.number)
                }
            }
        }
        fillDates()
        val dateSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, labels)
            background = panel(12)
        }
        subjectSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val wantedDate = existingDate?.let { SimpleDateFormat("yyyyMMdd", Locale.US).format(it.time) }
                fillDates()
                dateSpinner.adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, labels)
                val matchingDate = wantedDate?.let { stamp ->
                    dates.indexOfFirst { SimpleDateFormat("yyyyMMdd", Locale.US).format(it.time) == stamp }
                } ?: -1
                if (matchingDate >= 0) dateSpinner.setSelection(matchingDate)
            }
        }
        if (existingDate != null) {
            val existingStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(existingDate.time)
            val matching = dates.indexOfFirst { SimpleDateFormat("yyyyMMdd", Locale.US).format(it.time) == existingStamp }
            if (matching >= 0) dateSpinner.setSelection(matching)
        }
        content.addView(dateSpinner, LinearLayout.LayoutParams(-1, dp(45)).apply { topMargin = dp(7) })
        val input = EditText(this).apply {
            hint = "Напиши домашнее задание…"; setText(existingText.orEmpty())
            minLines = 3; maxLines = 6; gravity = Gravity.TOP
            setTextColor(white); setHintTextColor(muted); background = panel(12)
            setPadding(dp(11), dp(9), dp(11), dp(9))
        }
        activeHomeworkInput = input
        content.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
        content.addView(Button(this).apply {
            text = "🎙  Продиктовать задание"
            setOnClickListener {
                val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Продиктуй домашнее задание")
                }
                try { startActivityForResult(speech, 812) }
                catch (_: Exception) { Toast.makeText(this@HomeworkActivity, "Голосовой ввод недоступен", Toast.LENGTH_SHORT).show() }
            }
        }, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(6) })
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existingText == null) "＋ Новое ДЗ" else "Изменить задание")
            .setView(content).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val body = input.text.toString().trim()
                if (body.isBlank()) { input.error = "Введи задание"; return@setOnClickListener }
                if (dates.isEmpty()) { Toast.makeText(this, "Для предмета нет уроков в ближайшие 20 дней", Toast.LENGTH_LONG).show(); return@setOnClickListener }
                val index = dateSpinner.selectedItemPosition.coerceIn(dates.indices)
                val date = dates[index]; val lesson = lessons[index]
                val key = ScheduleData.homeworkKey(date.get(Calendar.DAY_OF_WEEK), lesson.number, date)
                val oldKey = if (existingDate != null && existingLesson != null) {
                    ScheduleData.homeworkKey(existingDate.get(Calendar.DAY_OF_WEEK), existingLesson.number, existingDate)
                } else null
                val editor = prefs.edit().putString(key, body).putBoolean(key + "_done", false)
                if (oldKey != null && oldKey != key) editor.remove(oldKey).remove(oldKey + "_done")
                editor.apply()
                renderTasks()
                Toast.makeText(this, "✓ " + lesson.subject + " · " + dateFormat.format(date.time), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}
