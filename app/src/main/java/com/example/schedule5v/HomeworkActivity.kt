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
    private var dueFilter = "Все сроки"
    private var progressView: ProgressBar? = null
    private var progressLabel: TextView? = null
    private var activeHomeworkInput: EditText? = null
    private var pendingCountView: TextView? = null
    private var doneCountView: TextView? = null
    private val lightTheme get() = prefs.getInt(MainActivity.KEY_APP_THEME, 0) == 7
    private val white get() = if (lightTheme) Color.parseColor("#25283D") else Color.parseColor("#F4F0FF")
    private val muted get() = if (lightTheme) Color.parseColor("#6C7288") else Color.parseColor("#AAA2C4")
    private val purple get() = if (lightTheme) Color.parseColor("#5E4DB4") else Color.parseColor("#C4B5FD")
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 812 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) activeHomeworkInput?.setText(spoken)
        }
    }

    private fun applySystemBarTheme() {
        val barColor = if (lightTheme) Color.rgb(246, 247, 252) else Color.rgb(9, 10, 20)
        window.statusBarColor = barColor
        window.navigationBarColor = barColor
        var flags = window.decorView.systemUiVisibility
        val lightStatus = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        flags = if (lightTheme) flags or lightStatus else flags and lightStatus.inv()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val lightNavigation = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            flags = if (lightTheme) flags or lightNavigation else flags and lightNavigation.inv()
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(radius: Int = 18) = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        if (lightTheme) intArrayOf(Color.parseColor("#FFFFFFFF"), Color.parseColor("#FFF2F4FB"))
        else intArrayOf(Color.parseColor("#D52B2850"), Color.parseColor("#E10D1228"))).apply {
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), if (lightTheme) Color.parseColor("#FFD9DDED") else Color.parseColor("#668F82D8"))
    }
    private fun text(value: String, size: Float = 13f, color: Int = white, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            statusFilter = savedInstanceState.getString("homework_status_filter", "Все") ?: "Все"
            filter = savedInstanceState.getString("homework_subject_filter", "Все предметы") ?: "Все предметы"
            query = savedInstanceState.getString("homework_query", "").orEmpty()
            dueFilter = savedInstanceState.getString("homework_due_filter", "Все сроки") ?: "Все сроки"
        }
        ScheduleData.migrateLegacyHomework(prefs)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if (lightTheme) intArrayOf(Color.parseColor("#FFF6F7FC"), Color.parseColor("#FFEDF0F8"), Color.parseColor("#FFFAFBFE"))
                else intArrayOf(Color.parseColor("#090A14"), Color.parseColor("#17132B"), Color.parseColor("#0B1020")))
            setPadding(dp(15), dp(24), dp(15), dp(12))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = panel(25)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val headerRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        headerRow.addView(text("✦  Домашние задания", 22f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        headerRow.addView(Button(this).apply {
            text = "‹ Назад"; textSize = 11f; setTextColor(white); background = panel(13)
            setOnClickListener { UiMotion.close(this@HomeworkActivity) }
        })
        header.addView(headerRow)
        header.addView(text("Предметы · ближайшие уроки · выполненные задания", 11f, muted).apply {
            setPadding(0, dp(7), 0, 0)
        })
        root.addView(header)

        val stats = LinearLayout(this).apply {
            background = panel(); setPadding(dp(13), dp(12), dp(13), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) }
        }
        pendingCountView = text("📚 Осталось: 0", 13f, purple, true)
        doneCountView = text("✓ Готово: 0", 13f, if (lightTheme) Color.parseColor("#168253") else Color.parseColor("#86E5B4"), true)
        stats.addView(pendingCountView, LinearLayout.LayoutParams(0, -2, 1f))
        stats.addView(doneCountView)
        root.addView(stats)
        val progressRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(13)
            setPadding(dp(11), dp(7), dp(11), dp(7))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
        }
        progressLabel = text("Прогресс выполнения · 0%", 10f, muted, true)
        progressRow.addView(progressLabel)
        progressView = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(if (lightTheme) Color.parseColor("#6B59C7") else Color.parseColor("#B9A5FF"))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(if (lightTheme) Color.parseColor("#E2E5F0") else Color.parseColor("#493F68"))
        }
        progressRow.addView(progressView, LinearLayout.LayoutParams(-1, dp(5)).apply { topMargin = dp(6) })
        root.addView(progressRow)

        val statusTabViews = mutableListOf<TextView>()
        val statusTabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = panel(16)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) }
        }
        listOf("Активные", "Все", "Готово").forEach { tab ->
            val tabView = TextView(this).apply {
                text = tab
                gravity = Gravity.CENTER
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (statusFilter == tab) Color.WHITE else muted)
                background = if (statusFilter == tab) GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.parseColor("#805BEA"), Color.parseColor("#B05BCE"))
                ).apply { cornerRadius = dp(12).toFloat() } else null
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                setOnClickListener {
                    statusFilter = tab
                    renderTasks()
                    statusTabViews.forEach { child ->
                        val selected = child.text.toString() == statusFilter
                        child.setTextColor(if (selected) Color.WHITE else muted)
                        child.background = if (selected) GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            intArrayOf(Color.parseColor("#805BEA"), Color.parseColor("#B05BCE"))
                        ).apply { cornerRadius = dp(12).toFloat() } else null
                    }
                }
            }
            statusTabViews.add(tabView)
            statusTabs.addView(tabView)
        }
        root.addView(statusTabs)

        val dueTabViews = mutableListOf<TextView>()
        val dueTabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = panel(15)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(7) }
        }
        listOf("Все сроки", "Сегодня", "7 дней", "Просрочено").forEach { tab ->
            val tabView = TextView(this).apply {
                text = tab; gravity = Gravity.CENTER; textSize = 9f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                fun paint() {
                    val selected = dueFilter == tab
                    setTextColor(if (selected) Color.WHITE else muted)
                    background = if (selected) GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.parseColor("#805BEA"), Color.parseColor("#B05BCE"))
                    ).apply { cornerRadius = dp(11).toFloat() } else null
                }
                paint()
                setOnClickListener {
                    dueFilter = tab
                    dueTabViews.forEach { it.setTextColor(if (it.text == dueFilter) Color.WHITE else muted); it.background =
                        if (it.text == dueFilter) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                            intArrayOf(Color.parseColor("#805BEA"), Color.parseColor("#B05BCE"))).apply { cornerRadius = dp(11).toFloat() } else null }
                    renderTasks()
                }
            }
            dueTabViews.add(tabView); dueTabs.addView(tabView)
        }
        root.addView(dueTabs)

        val homeworkActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(9) }
        }
        homeworkActions.addView(Button(this).apply {
            text = "＋  Записать ДЗ"; textSize = 13f; setTextColor(Color.WHITE)
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#805BEA"), Color.parseColor("#B05BCE"))).apply { cornerRadius = dp(15).toFloat() }
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(6) }
            setOnClickListener { showAddDialog(null, null, null) }
        })
        homeworkActions.addView(Button(this).apply {
            text = "↗  Поделиться"; textSize = 12f; setTextColor(white)
            background = panel(15)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(6) }
            setOnClickListener { shareHomework() }
        })
        root.addView(homeworkActions)

        root.addView(Button(this).apply {
            text = "🌐  Общая домашка класса 5В"
            textSize = 12f
            setTextColor(white)
            background = panel(15)
            layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(7) }
            setOnClickListener {
                UiMotion.open(this@HomeworkActivity, Intent(this@HomeworkActivity, ClassHubActivity::class.java))
            }
        })

        val subjects = allSubjects()
        val subjectOptions = listOf("Все предметы") + subjects
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, subjectOptions)
            background = panel(12)
            setSelection(subjectOptions.indexOf(filter).coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    filter = parent?.getItemAtPosition(position)?.toString() ?: "Все предметы"; renderTasks()
                }
            }
        }
        root.addView(spinner, LinearLayout.LayoutParams(-1, dp(43)).apply { topMargin = dp(9) })
        root.addView(EditText(this).apply {
            hint = "⌕  Поиск по предмету или заданию"; setText(query); setTextColor(white); setHintTextColor(muted)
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
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(7) }
        }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list); root.addView(scroll)

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = panel(18); setPadding(dp(6), dp(5), dp(6), dp(5))
            layoutParams = LinearLayout.LayoutParams(-1, dp(62)).apply { topMargin = dp(7) }
        }
        fun navItem(title: String, selected: Boolean = false, action: () -> Unit) =
            TextView(this).apply {
                text = title; gravity = Gravity.CENTER; textSize = 9f
                includeFontPadding = false
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (selected) white else muted)
                background = if (selected) panel(13) else null
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                setOnClickListener { action() }
            }
        nav.addView(navItem("▦\nРасписание") { finish() })
        nav.addView(navItem("✦\nДЗ", true) { })
        nav.addView(TextView(this).apply {
            text = "＋"; gravity = Gravity.CENTER; textSize = 25f; setTextColor(Color.WHITE)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#805BEA"), Color.parseColor("#B05BCE"))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.parseColor("#BBD8CCFF"))
            }
            elevation = dp(4).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                marginStart = dp(3); marginEnd = dp(3)
            }
            contentDescription = "Добавить домашнее задание"
            setOnClickListener { showAddDialog(null, null, null) }
        })
        nav.addView(navItem("✦\nДневник") {
            UiMotion.open(this@HomeworkActivity, Intent(this@HomeworkActivity, ElectronicDiaryActivity::class.java))
        })
        root.addView(nav)
        root.background = AppBackdrop.create(this, lightTheme, root.background)
        setContentView(root)
        applySystemBarTheme()
        renderTasks()
        UiMotion.cascade(root, 25L, 42L)
        UiMotion.installPressFeedback(root)
        root.alpha = 0f; root.translationY = dp(10).toFloat()
        root.animate().alpha(1f).translationY(0f).setDuration(420L)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("homework_status_filter", statusFilter)
        outState.putString("homework_subject_filter", filter)
        outState.putString("homework_query", query)
        outState.putString("homework_due_filter", dueFilter)
        super.onSaveInstanceState(outState)
    }

    private data class Task(
        val date: Calendar, val lesson: LessonItem, val key: String,
        val body: String, val done: Boolean, val priority: Int
    )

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
            result.add(Task(date, lesson, key, value.trim(), prefs.getBoolean(key + "_done", false), prefs.getInt(key + "_priority", 1).coerceIn(0, 2)))
        }
        return result.sortedWith(compareBy<Task> { it.date.timeInMillis }.thenBy { it.lesson.number })
    }

    override fun onResume() {
        super.onResume()
        renderTasks()
    }

    private fun startOfDay(source: Calendar): Calendar = (source.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    private fun isSameDay(first: Calendar, second: Calendar): Boolean =
        first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
            first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)

    private fun renderTasks() {
        val target = list ?: return
        val allTasks = tasks()
        val pending = allTasks.count { !it.done }
        val completed = allTasks.count { it.done }
        val progress = if (allTasks.isEmpty()) 0 else (completed * 100 / allTasks.size)
        pendingCountView?.text = "📚 Осталось: $pending"
        doneCountView?.text = "✓ Готово: $completed"
        val overdueCount = allTasks.count { !it.done && it.date.before(startOfDay(Calendar.getInstance())) }
        val importantCount = allTasks.count { !it.done && it.priority == 2 }
        progressLabel?.text = "Прогресс · $progress%   ·   Просрочено: $overdueCount   ·   Важно: $importantCount"
        progressView?.setProgress(progress, true)
        target.removeAllViews()
        val hideCompleted = prefs.getBoolean(MainActivity.KEY_HOMEWORK_HIDE_DONE, false)
        val filtered = allTasks.filter {
            (statusFilter == "Все" || (statusFilter == "Активные" && !it.done) || (statusFilter == "Готово" && it.done)) &&
                (statusFilter == "Готово" || !hideCompleted || !it.done) &&
                (filter == "Все предметы" || it.lesson.subject == filter) &&
                when (dueFilter) {
                    "Сегодня" -> isSameDay(it.date, Calendar.getInstance())
                    "7 дней" -> {
                        val today = startOfDay(Calendar.getInstance())
                        val end = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) }
                        !it.date.before(today) && it.date.before(end)
                    }
                    "Просрочено" -> it.date.before(startOfDay(Calendar.getInstance())) && !it.done
                    else -> true
                } &&
                (query.isBlank() || it.body.contains(query, true) || it.lesson.subject.contains(query, true))
        }
        if (filtered.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = panel(20)
                setPadding(dp(20), dp(28), dp(20), dp(28))
                addView(text("✨ Пока нет заданий", 18f, white, true))
                addView(text("Выбери предмет — приложение найдёт ближайший урок и предложит дату.", 12f, muted).apply {
                    gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0)
                })
            }
            target.addView(empty); return
        }
        var previous = ""
        filtered.forEach { task ->
            val dayLabel = dateFormat.format(task.date.time).replaceFirstChar { it.uppercase() }
            if (previous != dayLabel) {
                target.addView(text(dayLabel, 12f, purple, true).apply {
                    setPadding(dp(4), dp(12), 0, dp(6))
                })
                previous = dayLabel
            }
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            if (task.date.before(todayStart) && !task.done) {
                target.addView(text("⚠  ПРОСРОЧЕНО", 9f, if (lightTheme) Color.parseColor("#B23D54") else Color.parseColor("#FFB4A8"), true).apply {
                    setPadding(dp(4), 0, 0, dp(4))
                })
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = panel(16)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) }
            }
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            row.addView(text(ScheduleData.subjectEmoji(task.lesson.subject) + "  " + task.lesson.subject, 13f, white, true),
                LinearLayout.LayoutParams(0, -2, 1f))
            val priorityLabel = when (task.priority) { 2 -> "ВАЖНО"; 1 -> "ОБЫЧНО"; else -> "НЕ СПЕШИТЬ" }
            val priorityColor = when (task.priority) {
                2 -> if (lightTheme) Color.parseColor("#B23D54") else Color.parseColor("#FF9AAB")
                1 -> purple
                else -> muted
            }
            val priorityBadge = text(priorityLabel, 8f, priorityColor, true).apply {
                setPadding(dp(8), dp(5), dp(8), dp(5))
                background = panel(9)
                isClickable = true
                isFocusable = true
                contentDescription = "Приоритет $priorityLabel. Нажми, чтобы изменить"
                setOnClickListener {
                    val nextPriority = (task.priority + 1) % 3
                    prefs.edit().putInt(task.key + "_priority", nextPriority).apply()
                    // Priority is reflected by the widget's urgent-homework marker.
                    ScheduleWidgetProvider.refreshAll(this@HomeworkActivity)
                    animate().cancel()
                    animate().scaleX(0.9f).scaleY(0.9f).setDuration(90L).withEndAction {
                        renderTasks()
                    }.start()
                    Toast.makeText(this@HomeworkActivity,
                        "Приоритет: " + when (nextPriority) { 2 -> "Важно"; 1 -> "Обычное"; else -> "Не срочно" },
                        Toast.LENGTH_SHORT).show()
                }
            }
            row.addView(priorityBadge)
            val deleteTask = {
                val remove = {
                    prefs.edit().remove(task.key).remove(task.key + "_done")
                        .remove(task.key + "_priority").apply()
                    ScheduleWidgetProvider.refreshAll(this@HomeworkActivity)
                    renderTasks()
                    Toast.makeText(this@HomeworkActivity, "Задание удалено", Toast.LENGTH_SHORT).show()
                }
                if (prefs.getBoolean(MainActivity.KEY_HOMEWORK_CONFIRM_DELETE, true)) {
                    AlertDialog.Builder(this@HomeworkActivity).setTitle("Удалить задание?")
                        .setMessage(task.lesson.subject + " · " + task.body)
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Удалить") { _, _ -> remove() }.show()
                } else remove()
            }
            row.addView(TextView(this).apply {
                text = "✕"
                gravity = Gravity.CENTER
                textSize = 14f
                setTextColor(if (lightTheme) Color.parseColor("#B23D54") else Color.parseColor("#FF9AAB"))
                background = panel(9)
                contentDescription = "Удалить задание"
                isFocusable = true
                setPadding(dp(10), dp(6), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(-2, dp(32)).apply { marginStart = dp(7) }
                setOnClickListener { deleteTask() }
            })
            card.addView(row)
            if (prefs.getBoolean(MainActivity.KEY_HOMEWORK_SHOW_TIME, true)) {
                card.addView(text("Срок · ${dateFormat.format(task.date.time)}  ·  ${task.lesson.timeLabel}", 9f, muted).apply {
                    setPadding(0, dp(4), 0, 0)
                })
            }
            card.addView(CheckBox(this).apply {
                text = task.body; textSize = 13f; setTextColor(if (task.done) muted else white)
                autoLinkMask = android.text.util.Linkify.WEB_URLS
                linksClickable = true
                buttonTintList = android.content.res.ColorStateList.valueOf(purple)
                isChecked = task.done; setPadding(0, dp(5), 0, 0)
                setOnCheckedChangeListener { button, checked ->
                    prefs.edit().putBoolean(task.key + "_done", checked).apply()
                    if (checked) {
                        button.animate().scaleX(1.04f).scaleY(1.04f).setDuration(110L).withEndAction {
                            button.animate().scaleX(1f).scaleY(1f).setDuration(150L).start()
                        }.start()
                    }
                    ScheduleWidgetProvider.refreshAll(this@HomeworkActivity)
                    renderTasks()
                }
            })
            card.setOnClickListener { showAddDialog(task.date, task.lesson, task.body) }
            card.setOnLongClickListener {
                deleteTask()
                true
            }
            target.addView(card)
            UiMotion.enter(card, (target.childCount * 28L).coerceAtMost(260L), 10, 420L)
            UiMotion.press(card, prefs.getBoolean(MainActivity.KEY_HAPTICS, true))
        }
    }

    private fun shareHomework() {
        val allTasks = tasks()
        if (allTasks.isEmpty()) {
            Toast.makeText(this, "Пока нечего отправлять — сначала добавь домашнее задание.", Toast.LENGTH_SHORT).show()
            return
        }
        val dateLabel = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))
        val body = buildString {
            append("📚 Домашние задания · 5В\n\n")
            allTasks.forEach { task ->
                val mark = if (task.done) "✓" else "○"
                append("$mark ${dateLabel.format(task.date.time)} · ${task.lesson.subject}\n")
                append("${task.lesson.timeLabel} — ${task.body}\n\n")
            }
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(send, "Поделиться домашними заданиями"))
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
        fun existingDateIndex(): Int {
            val existing = existingDate ?: return -1
            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(existing.time)
            val preferLesson = existingLesson?.takeIf {
                subjectSpinner.selectedItem?.toString() == it.subject
            }?.number
            val exact = dates.indices.firstOrNull { index ->
                SimpleDateFormat("yyyyMMdd", Locale.US).format(dates[index].time) == stamp &&
                    (preferLesson == null || lessons[index].number == preferLesson)
            }
            return exact ?: dates.indexOfFirst {
                SimpleDateFormat("yyyyMMdd", Locale.US).format(it.time) == stamp
            }
        }
        val dateSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, labels)
            background = panel(12)
        }
        subjectSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                fillDates()
                dateSpinner.adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item, labels)
                val matchingDate = existingDateIndex()
                if (matchingDate >= 0) dateSpinner.setSelection(matchingDate)
            }
        }
        val initialDateSelection = existingDateIndex()
        if (initialDateSelection >= 0) dateSpinner.setSelection(initialDateSelection)
        content.addView(dateSpinner, LinearLayout.LayoutParams(-1, dp(45)).apply { topMargin = dp(7) })
        val prioritySpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HomeworkActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Не срочно", "Обычное", "Важно"))
            background = panel(12)
            val oldKey = if (existingDate != null && existingLesson != null)
                ScheduleData.homeworkKey(existingDate.get(Calendar.DAY_OF_WEEK), existingLesson.number, existingDate)
            else null
            setSelection(oldKey?.let { prefs.getInt(it + "_priority", 1).coerceIn(0, 2) } ?: 1)
        }
        content.addView(text("Приоритет задания", 11f, muted, true).apply { setPadding(0, dp(8), 0, dp(3)) })
        content.addView(prioritySpinner, LinearLayout.LayoutParams(-1, dp(42)))
        val input = EditText(this).apply {
            hint = "Напиши задание, заметку или вставь ссылку…"; setText(existingText.orEmpty())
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
                val priority = prioritySpinner.selectedItemPosition.coerceIn(0, 2)
                val wasDone = oldKey?.let { prefs.getBoolean(it + "_done", false) } ?: false
                val editor = prefs.edit()
                    .putString(key, body)
                    .putBoolean(key + "_done", wasDone)
                    .putInt(key + "_priority", priority)
                if (oldKey != null && oldKey != key) {
                    editor.remove(oldKey).remove(oldKey + "_done").remove(oldKey + "_priority")
                }
                editor.apply()
                ScheduleWidgetProvider.refreshAll(this@HomeworkActivity)
                renderTasks()
                Toast.makeText(this, "✓ " + lesson.subject + " · " + dateFormat.format(date.time), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}
