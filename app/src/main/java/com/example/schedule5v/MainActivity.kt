package com.example.schedule5v

import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.app.AlertDialog
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.graphics.Color
import java.text.SimpleDateFormat
import java.util.Locale
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.Switch
import java.util.Calendar

class MainActivity : Activity() {

    private var selectedDay = Calendar.MONDAY
    private var dayTabsRow: LinearLayout? = null
    private var lessonsContainer: LinearLayout? = null
    private var departureBtn: Button? = null
    private var departureEditorRow: LinearLayout? = null
    private var departureInput: EditText? = null
    private var lessonSearchInput: EditText? = null
    private var lessonCountTv: TextView? = null
    private var lessonSearchQuery: String = ""
    private var streakTv: TextView? = null
    private var dayTitleTv: TextView? = null
    private var homeworkSummaryTv: TextView? = null
    private var pendingHomeworkInput: EditText? = null
    private var dashboardLessonsTv: TextView? = null
    private var dashboardHomeworkTv: TextView? = null
    private var dashboardProgressTv: TextView? = null
    private var dashboardProgressBar: ProgressBar? = null
    private var weeklyDashboardView: View? = null
    private var ambientAnimator: ValueAnimator? = null
    private var heroPulseAnimator: ValueAnimator? = null
    private var heroStatusCardView: View? = null
    private var avatarView: ImageView? = null
    private var avatarPulseAnimator: ValueAnimator? = null
    private var appRoot: View? = null
    private val motionTargets = mutableListOf<Pair<View, Boolean>>()
    private val motionAnimators = mutableListOf<ValueAnimator>()

    private var timelineStatusTv: TextView? = null
    private var timelineRemainingTv: TextView? = null
    private var timelineProgressBar: ProgressBar? = null
    private var breakStatusTv: TextView? = null
    private var breakRemainingTv: TextView? = null
    private var breakProgressBar: ProgressBar? = null
    private var nextLessonTitleTv: TextView? = null
    private var nextLessonInfoTv: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private val tickerRunnable = object : Runnable {
        override fun run() {
            updateTimelineBar()
            updateBreakBar()
            updateNextLessonCard()
            handler.postDelayed(this, 30_000L)
        }
    }

    private val days = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_KEEP_SCREEN_ON, false)) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        try {
            val preferredStartDay = if (getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_START_TODAY, false)) Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                else ScheduleData.getDefaultDisplayDay()
            selectedDay = intent.getIntExtra(ScheduleWidgetProvider.EXTRA_OPEN_DAY, preferredStartDay)

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(
                    themedColor("#090A14"), themedColor("#17132B"), themedColor("#0B1020")
                ))
                setPadding(dp(12), dp(12), dp(12), dp(10))
            }

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassBox("#B83C3475", "#C0121428", "#AAB9A7FF", 28)
                elevation = dp(7).toFloat()
                setPadding(dp(16), dp(14), dp(16), dp(14))
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val titleTv = TextView(this).apply {
                text = "Расписание"
                setTextColor(Color.parseColor("#F7F4FF"))
                textSize = 19f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                includeFontPadding = false
                letterSpacing = -0.035f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            ScheduleData.migrateLegacyHomework(prefs)
            val depText = ScheduleData.formatMinutes(ScheduleData.getDepartureMinutes(prefs))

            departureBtn = Button(this).apply {
                text = "↗ $depText"
                maxLines = 1
                setTextColor(Color.parseColor("#F2EDFF"))
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox("#963B397A", "#B9161C36", "#88C4B5FF", 20)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                setOnClickListener { toggleDepartureEditor() }
            }
            addPressAnimation(departureBtn!!)

            val eyebrow = TextView(this).apply {
                text = SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Calendar.getInstance().time).uppercase(Locale("ru")) + "  ·  5В"
                setTextColor(Color.parseColor("#AFA0E8"))
                textSize = 9f
                letterSpacing = 0.12f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(2), 0, 0, dp(8))
            }
            header.addView(eyebrow)
            avatarView = ImageView(this).apply {
                setImageResource(R.drawable.schedule_avatar)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#342A5D"))
                    setStroke(dp(1), Color.parseColor("#B99BFF"))
                }
                clipToOutline = true
                contentDescription = "Аватар Schedule 5V"
                elevation = dp(5).toFloat()
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                    marginEnd = dp(10)
                }
                setOnClickListener {
                    Toast.makeText(this@MainActivity, "Schedule 5V · твой школьный помощник", Toast.LENGTH_SHORT).show()
                }
                addPressAnimation(this)
            }
            topRow.addView(avatarView)
            topRow.addView(titleTv)
            topRow.addView(departureBtn)
            val settingsButton = TextView(this).apply {
                text = "⚙"
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.parseColor("#F2EDFF"))
                background = glassBox("#A83B397A", "#D9161C36", "#88C4B5FF", 16)
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginStart = dp(7) }
                setOnClickListener { showSettingsDialog() }
            }
            val quickUpdateButton = TextView(this).apply {
                text = "↻"
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.parseColor("#F2EDFF"))
                contentDescription = "Проверить обновления"
                background = glassBox("#885B55A8", "#A20D1025", "#88A99BFF", 16)
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(42)).apply { marginStart = dp(6) }
                setOnClickListener { GithubUpdater.checkForUpdates(this@MainActivity) }
            }
            topRow.addView(quickUpdateButton)
            addPressAnimation(quickUpdateButton)
            topRow.addView(settingsButton)
            addPressAnimation(settingsButton)

            val infoRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, 0)
            }

            dayTitleTv = TextView(this).apply {
                text = "${ScheduleData.dayFullName(selectedDay).uppercase()}  ·  ТВОЙ ПЛАН"
                setTextColor(Color.parseColor("#C4B5FD"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            streakTv = TextView(this).apply {
                text = "🔥 ${ScheduleData.getStreak(prefs)} дн."
                setTextColor(Color.parseColor("#FBBF24"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
            }

            infoRow.addView(dayTitleTv)
            infoRow.addView(streakTv)

            header.addView(topRow)
            header.addView(infoRow)

            departureEditorRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }

            departureInput = EditText(this).apply {
                hint = "ЧЧ:ММ (07:40)"
                setText(depText)
                setTextColor(Color.parseColor("#F7F4FF"))
                setHintTextColor(Color.parseColor("#8B849F"))
                textSize = 13f
                background = glassBox("#BD17152A", "#D60D0B1B", "#667F78B8", 16)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(8)
                }
            }

            val saveDepBtn = Button(this).apply {
                text = "OK"
                setTextColor(Color.parseColor("#F7F4FF"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox("#D36BDE", "#6546A4", "#D8CCFF", 16)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener { saveDepartureTime() }
            }

            departureEditorRow?.addView(departureInput)
            departureEditorRow?.addView(saveDepBtn)
            header.addView(departureEditorRow)
            root.addView(header)
            addPressAnimation(header)

            val mainNavigation = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = glassBox("#A52D294B", "#A5161830", "#667F78B8", 17)
                setPadding(dp(5), dp(5), dp(5), dp(5))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply { topMargin = dp(8) }
            }
            val scheduleTab = TextView(this).apply {
                text = "▦  Расписание"
                gravity = Gravity.CENTER
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = glassBox("#B83B397A", "#C0161C36", "#88C4B5FF", 13)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginEnd = dp(4) }
            }
            val homeworkTab = TextView(this).apply {
                text = "✦  Домашние задания"
                gravity = Gravity.CENTER
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#D8CCFF"))
                background = glassBox("#552D294B", "#55151630", "#447F78B8", 13)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(4) }
                setOnClickListener {
                    animate().scaleX(0.96f).scaleY(0.96f).setDuration(90L).withEndAction {
                        startActivity(Intent(this@MainActivity, HomeworkActivity::class.java))
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                        animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
                    }.start()
                }
            }
            mainNavigation.addView(scheduleTab)
            mainNavigation.addView(homeworkTab)
            root.addView(mainNavigation)

            // Единая компактная карточка статуса дня: урок, перемена или следующий шаг.
            val heroStatusCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassBox("#A83A326D", "#C00C1023", "#99A99BFF", 28)
                elevation = dp(8).toFloat()
                setPadding(dp(17), dp(16), dp(17), dp(16))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            heroStatusCardView = heroStatusCard

            val heroTop = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            timelineStatusTv = TextView(this).apply {
                text = "✦  СЕЙЧАС"
                setTextColor(Color.parseColor("#F7F4FF"))
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            timelineRemainingTv = TextView(this).apply {
                text = ""
                setTextColor(Color.parseColor("#C4B5FD"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
            }

            heroTop.addView(timelineStatusTv)
            heroTop.addView(timelineRemainingTv)
            heroStatusCard.addView(heroTop)

            timelineProgressBar = ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = 0
                progressDrawable = progressDrawable("#9B8CFF", "#35304F", 8)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(8)
                ).apply { topMargin = dp(11) }
            }
            heroStatusCard.addView(timelineProgressBar)

            val heroDivider = View(this).apply {
                setBackgroundColor(Color.parseColor("#3D3858"))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
                ).apply { topMargin = dp(12); bottomMargin = dp(9) }
            }
            heroStatusCard.addView(heroDivider)

            val breakRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            breakStatusTv = TextView(this).apply {
                text = "☕ Перемена"
                setTextColor(Color.parseColor("#C4B5FD"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            breakRemainingTv = TextView(this).apply {
                text = "По расписанию"
                setTextColor(Color.parseColor("#B9A7FF"))
                textSize = 11f
            }
            breakRow.addView(breakStatusTv)
            breakRow.addView(breakRemainingTv)
            heroStatusCard.addView(breakRow)

            breakProgressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 0
                progressDrawable = progressDrawable("#A78BFA", "#35304F", 6)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(5)
                ).apply { topMargin = dp(7) }
            }
            heroStatusCard.addView(breakProgressBar)

            nextLessonTitleTv = TextView(this).apply {
                text = "СЛЕДУЮЩЕЕ СОБЫТИЕ  ·  ДАЛЬШЕ"
                setTextColor(Color.parseColor("#C4B5FD"))
                textSize = 10f
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.08f
                setPadding(0, dp(12), 0, 0)
            }
            nextLessonInfoTv = TextView(this).apply {
                text = "Загружаем расписание..."
                setTextColor(Color.parseColor("#EAE5FF"))
                textSize = 13f
                setPadding(0, dp(3), 0, 0)
                maxLines = 2
            }
            heroStatusCard.addView(nextLessonTitleTv)
            heroStatusCard.addView(nextLessonInfoTv)
            root.addView(heroStatusCard)
            addPressAnimation(heroStatusCard)

            homeworkSummaryTv = TextView(this).apply {
                text = "✦  ДОМАШНИЕ ЗАДАНИЯ  ·  ПРОВЕРЯЕМ..."
                setTextColor(Color.parseColor("#D8CCFF"))
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox("#A51B2A49", "#8A10182D", "#556B5B9C", 16)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(9) }
            }
            root.addView(homeworkSummaryTv)
            animateEntrance(homeworkSummaryTv!!, 260L, 10)
            addPressAnimation(homeworkSummaryTv!!)

            // Weekly command center: real progress, not decorative counters.
            val dashboard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassBox("#ED37345F", "#F10D1228", "#A58F82E8", 24)
                elevation = dp(6).toFloat()
                setPadding(dp(14), dp(12), dp(14), dp(13))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            val dashboardHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            dashboardHeader.addView(TextView(this).apply {
                text = "✦  НЕДЕЛЯ В ЦИФРАХ"
                setTextColor(Color.parseColor("#E9E1FF"))
                textSize = 10f
                letterSpacing = 0.12f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            dashboardProgressTv = TextView(this).apply {
                text = "0%"
                setTextColor(Color.parseColor("#C4B5FD"))
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            }
            dashboardHeader.addView(dashboardProgressTv)
            dashboard.addView(dashboardHeader)

            val dashboardMetrics = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
            }
            fun metricTile(label: String, accent: String, setter: (TextView) -> Unit): TextView {
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = glassBox("#7D282747", "#6B171A32", "#554F477A", 15)
                    setPadding(dp(10), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                        marginEnd = dp(6)
                    }
                }
                val value = TextView(this).apply {
                    text = "—"
                    setTextColor(Color.parseColor(accent))
                    textSize = 17f
                    setTypeface(typeface, Typeface.BOLD)
                }
                tile.addView(value)
                tile.addView(TextView(this).apply {
                    text = label
                    setTextColor(Color.parseColor("#AFA7C9"))
                    textSize = 9f
                    setPadding(0, dp(1), 0, 0)
                })
                dashboardMetrics.addView(tile)
                setter(value)
                return value
            }
            dashboardLessonsTv = metricTile("УРОКОВ", "#F0EAFE") {}
            dashboardHomeworkTv = metricTile("АКТИВНЫХ ДЗ", "#C4B5FD") {}
            dashboard.addView(dashboardMetrics)

            dashboardProgressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 0
                progressDrawable = progressDrawable("#B49AFF", "#35304F", 7)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(6)
                ).apply { topMargin = dp(10) }
            }
            dashboard.addView(dashboardProgressBar)
            weeklyDashboardView = dashboard
            root.addView(dashboard)
            animateEntrance(dashboard, 300L, 16)
            addPressAnimation(dashboard)

            val quickActions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8); bottomMargin = dp(4) }
            }
            fun quickAction(label: String, onClick: () -> Unit): TextView =
                TextView(this).apply {
                    text = label
                    gravity = Gravity.CENTER
                    textSize = 10f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.parseColor("#EDE7FF"))
                    background = glassBox("#A52D294B", "#A5161830", "#667F78B8", 15)
                    setPadding(dp(5), dp(11), dp(5), dp(11))
                    layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                        marginEnd = dp(5)
                    }
                    setOnClickListener { onClick() }
                    addPressAnimation(this)
                }
            quickActions.addView(quickAction("📝 Заметка", ::showDayNoteDialog))
            quickActions.addView(quickAction("🎒 Рюкзак", ::showBagChecklistDialog))
            quickActions.addView(quickAction("↗ Поделиться", ::shareSelectedDaySchedule))
            root.addView(quickActions)
            animateEntrance(quickActions, 320L, 8)

            val smartActions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(2); bottomMargin = dp(5) }
            }
            smartActions.addView(quickAction("📊 Моя статистика", ::showWeeklyStatsDialog))
            smartActions.addView(quickAction("⏱ Фокус · 25 мин", ::showFocusTimerDialog))
            root.addView(smartActions)
            animateEntrance(smartActions, 390L, 8)

            val studyActions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = dp(2); bottomMargin = dp(7) }
            }
            studyActions.addView(quickAction("＋ Добавить ДЗ", ::showQuickHomeworkDialog))
            studyActions.addView(quickAction("⚡ Список ДЗ", ::showHomeworkSprintDialog))
            studyActions.addView(quickAction("📚 ГДЗ", ::showGdzDialog))
            root.addView(studyActions)
            animateEntrance(studyActions, 420L, 8)

            val tabsScroll = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                clipToPadding = false
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            dayTabsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, dp(10))
            }
            tabsScroll.addView(dayTabsRow)
            root.addView(tabsScroll)
            animateEntrance(tabsScroll, 430L, 12)

            val searchRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            lessonSearchInput = EditText(this).apply {
                hint = "⌕  Найти предмет или урок..."
                setTextColor(Color.parseColor("#F2EDFF"))
                setHintTextColor(Color.parseColor("#8B849F"))
                textSize = 12f
                setSingleLine(true)
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
                background = glassBox("#BD17152A", "#D60D0B1B", "#667F78B8", 18)
                setPadding(dp(13), dp(10), dp(13), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    marginEnd = dp(8)
                }
                addTextChangedListener(object : android.text.TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        lessonSearchQuery = s?.toString()?.trim().orEmpty()
                        applyLessonSearch()
                    }
                    override fun afterTextChanged(s: android.text.Editable?) = Unit
                })
            }
            lessonCountTv = TextView(this).apply {
                text = "0 уроков"
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#D8CCFF"))
                textSize = 10f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox("#A52C2348", "#A51A1730", "#557E70B8", 14)
                setPadding(dp(9), dp(8), dp(9), dp(8))
            }
            searchRow.addView(lessonSearchInput)
            searchRow.addView(lessonCountTv)
            root.addView(searchRow)
            animateEntrance(searchRow, 500L, 10)

            val scroll = ScrollView(this).apply {
                isFillViewport = false
                isNestedScrollingEnabled = false
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            lessonsContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            scroll.addView(lessonsContainer)
            root.addView(scroll)

            appRoot = root
            // Закреплённая нижняя навигация: вкладки всегда доступны и не прокручиваются вместе с уроками.
            root.removeView(mainNavigation)
            mainNavigation.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)
            ).apply {
                marginStart = dp(10)
                marginEnd = dp(10)
                topMargin = dp(5)
                bottomMargin = dp(8)
            }
            val pageScroll = ScrollView(this).apply {
                isFillViewport = true
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val screenShell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.TRANSPARENT)
            }
            screenShell.addView(pageScroll, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            ))
            screenShell.addView(mainNavigation)
            setContentView(screenShell)
            applyThemeToViewTree(root)
            applyPersonalizationSettings()
            startAmbientAnimation(root)
            avatarView?.let { startAvatarPulse(it) }
            root.alpha = 0f
            root.translationY = dp(10).toFloat()
            root.animate().alpha(1f).translationY(0f).setDuration(650L)
                .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
            header.animate().cancel()
            header.alpha = 0f
            header.translationY = dp(12).toFloat()
            header.animate().alpha(1f).translationY(0f).setStartDelay(90L)
                .setDuration(620L).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
            eyebrow.alpha = 0f
            eyebrow.translationX = -dp(12).toFloat()
            eyebrow.animate().alpha(1f).translationX(0f).setStartDelay(170L)
                .setDuration(680L).setInterpolator(android.view.animation.OvershootInterpolator(0.8f)).start()
            titleTv.alpha = 0f
            titleTv.scaleX = 0.92f
            titleTv.scaleY = 0.92f
            titleTv.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(230L)
                .setDuration(620L).setInterpolator(android.view.animation.OvershootInterpolator(0.9f)).start()
            departureBtn?.alpha = 0f
            departureBtn?.translationX = dp(14).toFloat()
            departureBtn?.animate()?.alpha(1f)?.translationX(0f)?.setStartDelay(300L)
                ?.setDuration(560L)?.setInterpolator(android.view.animation.DecelerateInterpolator())?.start()
            heroStatusCard.alpha = 0f
            heroStatusCard.translationY = dp(22).toFloat()
            heroStatusCard.animate().alpha(1f).translationY(0f).setStartDelay(180L)
                .setDuration(680L).setInterpolator(android.view.animation.OvershootInterpolator(0.55f)).start()
            startHeroPulse(heroStatusCard)
            renderTabs()
            renderLessons()
            updateTimelineBar()
            updateBreakBar()
            updateNextLessonCard()
            if (intent.getBooleanExtra(EXTRA_START_FOCUS, false)) {
                intent.removeExtra(EXTRA_START_FOCUS)
                handler.postDelayed({ if (!isFinishing) showFocusTimerDialog() }, 420L)
            }
        } catch (e: Exception) {
            val fallback = TextView(this).apply {
                text = "Schedule 5V\nОшибка: ${e.javaClass.simpleName}: ${e.message ?: "неизвестно"}"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#081326"))
                setPadding(48, 96, 48, 48)
            }
            setContentView(fallback)
        }
    }

    override fun onResume() {
        super.onResume()
        val permissionPrefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 &&
            permissionPrefs.getBoolean(ReminderScheduler.KEY_ENABLED, true) &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !permissionPrefs.getBoolean("notification_permission_prompted", false)
        ) {
            permissionPrefs.edit().putBoolean("notification_permission_prompted", true).apply()
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
        }
        updateTimelineBar()
        updateBreakBar()
        updateNextLessonCard()
        handler.removeCallbacks(tickerRunnable)
        handler.postDelayed(tickerRunnable, 30_000L)
        if (animationsEnabled()) {
            if (ambientAnimator?.isStarted != true) appRoot?.let { startAmbientAnimation(it) }
            if (heroPulseAnimator?.isStarted != true) heroStatusCardView?.let { startHeroPulse(it) }
            if (avatarPulseAnimator?.isStarted != true) avatarView?.let { startAvatarPulse(it) }
            startCardMotionAnimations()
        } else {
            ambientAnimator?.cancel()
            heroPulseAnimator?.cancel()
            avatarPulseAnimator?.cancel()
            avatarView?.rotation = 0f
            avatarView?.scaleX = 1f
            avatarView?.scaleY = 1f
            stopCardMotionAnimations()
        }
        ScheduleWidgetProvider.refreshAll(this)
        ReminderScheduler.scheduleUpcoming(this)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 702 && resultCode == Activity.RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                val target = pendingHomeworkInput
                if (target != null) {
                    val existing = target.text.toString().trim()
                    target.setText(if (existing.isBlank()) spoken else existing + "\n" + spoken)
                    target.setSelection(target.text.length)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tickerRunnable)
        ambientAnimator?.cancel()
        ambientAnimator = null
        heroPulseAnimator?.cancel()
        heroPulseAnimator = null
        avatarPulseAnimator?.cancel()
        avatarPulseAnimator = null
        stopCardMotionAnimations()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val requestedDay = intent.getIntExtra(ScheduleWidgetProvider.EXTRA_OPEN_DAY, selectedDay)
        if (intent.getBooleanExtra(EXTRA_START_FOCUS, false)) {
            intent.removeExtra(EXTRA_START_FOCUS)
            handler.postDelayed({ if (!isFinishing) showFocusTimerDialog() }, 350L)
        }
        if (requestedDay in days) {
            selectedDay = requestedDay
            renderTabs()
            renderLessons()
            updateTimelineBar()
            updateHomeworkSummary()
        }
    }

    private fun animateEntrance(view: View, delay: Long = 0L, distanceDp: Int = 14) {
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = dp(distanceDp).toFloat()
        view.scaleX = 0.92f
        view.scaleY = 0.92f
        view.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setStartDelay(delay)
            .setDuration(720L)
            .setInterpolator(android.view.animation.OvershootInterpolator(0.95f))
            .start()
    }

    private fun addPressAnimation(view: View) {
        if (!getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_PRESS_ANIMATIONS, true)) return
        view.isHapticFeedbackEnabled = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTICS, true)
        view.setOnTouchListener { target, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    if (target.isHapticFeedbackEnabled) {
                        target.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    target.animate().scaleX(0.985f).scaleY(0.985f).setDuration(100L)
                        .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    target.animate().scaleX(1f).scaleY(1f).setDuration(280L)
                        .setInterpolator(android.view.animation.OvershootInterpolator(1.15f)).start()
                }
            }
            false
        }
    }

    private fun stopCardMotionAnimations() {
        motionAnimators.forEach { it.cancel() }
        motionAnimators.clear()
    }

    private fun startCardMotionAnimations() {
        stopCardMotionAnimations()
        if (!animationsEnabled() || !getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_CARD_FLOAT, true)) return
        motionTargets.forEachIndexed { index, target ->
            val view = target.first
            val isBadge = target.second
            val animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = animationDuration(if (isBadge) 2100L + (index % 4) * 170L else 3200L + (index % 5) * 190L)
                startDelay = (index % 7) * 95L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = android.view.animation.AccelerateDecelerateInterpolator()
                addUpdateListener { animation ->
                    val wave = animation.animatedValue as Float
                    if (isBadge) {
                        val scale = 1f + 0.055f * wave
                        view.scaleX = scale
                        view.scaleY = scale
                        view.alpha = 0.82f + 0.18f * wave
                        view.rotation = -1.2f + 2.4f * wave
                    } else {
                        view.translationY = -dp(3).toFloat() * wave
                        view.scaleX = 1f + 0.009f * wave
                        view.scaleY = 1f + 0.009f * wave
                        view.elevation = dp(3).toFloat() + dp(4).toFloat() * wave
                    }
                }
            }
            motionAnimators.add(animator)
            animator.start()
        }
    }

    private fun startHeroPulse(view: View) {
        heroPulseAnimator?.cancel()
        if (!animationsEnabled()) return
        heroPulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = animationDuration(2600L)
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener { animation ->
                val t = animation.animatedValue as Float
                view.elevation = dp(5).toFloat() + dp(5).toFloat() * t
                view.scaleX = 1f + 0.012f * t
                view.scaleY = 1f + 0.012f * t
            }
            start()
        }
    }

    private fun startAvatarPulse(view: View) {
        avatarPulseAnimator?.cancel()
        if (!animationsEnabled()) {
            view.rotation = 0f
            view.scaleX = 1f
            view.scaleY = 1f
            return
        }
        avatarPulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = animationDuration(3400L)
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { animation ->
                val phase = animation.animatedValue as Float
                val scale = 1f + 0.025f * phase
                view.scaleX = scale
                view.scaleY = scale
                view.rotation = -2f + 4f * phase
            }
            start()
        }
    }

    private fun startAmbientAnimation(view: View) {
        ambientAnimator?.cancel()
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val theme = prefs.getInt(KEY_APP_THEME, 0)
        if (!animationsEnabled()) {
            view.background = AuroraDrawable(theme)
            return
        }
        val aurora = AuroraDrawable(theme)
        view.background = aurora
        ambientAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = animationDuration(14_000L)
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener { animation -> aurora.setPhase(animation.animatedValue as Float) }
            start()
        }
    }

    private fun toggleDepartureEditor() {
        val row = departureEditorRow ?: return
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        if (row.visibility == View.VISIBLE) {
            animateExpand(row, false)
        } else {
            departureInput?.setText(ScheduleData.formatMinutes(ScheduleData.getDepartureMinutes(prefs)))
            animateExpand(row, true)
        }
    }

    private fun saveDepartureTime() {
        val raw = departureInput?.text?.toString()?.trim()?.replace(".", ":").orEmpty()
        val parts = raw.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()
        val m = parts.getOrNull(1)?.toIntOrNull()
        if (parts.size == 2 && h != null && m != null && h in 0..23 && m in 0..59) {
            val total = h * 60 + m
            val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putInt(ScheduleData.KEY_DEPARTURE_MIN, total).apply()
            departureBtn?.text = "↗ Выход ${ScheduleData.formatMinutes(total)}"
            departureEditorRow?.visibility = View.GONE
            refreshStreakAndWidget()
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Формат ЧЧ:ММ", Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatRemaining(minutes: Int): String {
        val clamped = maxOf(0, minutes)
        val h = clamped / 60
        val m = clamped % 60
        return if (h > 0) "${h} ч ${m} мин" else "$m мин"
    }

    private fun updateTimelineBar() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val departureMin = ScheduleData.getDepartureMinutes(prefs)
        val cal = Calendar.getInstance()
        val realDow = cal.get(Calendar.DAY_OF_WEEK)
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        var statusText = "🌴 Выходной"
        var remainingText = "Отдых"
        var progressPercent = 100

        if (lessons.isEmpty()) {
            statusText = "🌴 Выходной · ${ScheduleData.dayFullName(selectedDay)}"
            remainingText = "Отдых"
            progressPercent = 100
        } else if (realDow != selectedDay) {
            val first = lessons.first()
            val last = lessons.last()
            statusText = "🗓️ ${ScheduleData.dayShortName(selectedDay)}: ${first.timeLabel.substringBefore("–")} – ${last.timeLabel.substringAfter("–")}"
            remainingText = "${lessons.size} ур."
            progressPercent = 30
        } else {
            val activeLesson = lessons.find { nowMin in it.startMin until it.endMin }
            val firstLesson = lessons.first()
            val lastLesson = lessons.last()

            if (activeLesson != null) {
                val left = activeLesson.endMin - nowMin
                val total = maxOf(1, activeLesson.endMin - activeLesson.startMin)
                progressPercent = (((nowMin - activeLesson.startMin).toFloat() / total.toFloat()) * 100f)
                    .toInt().coerceIn(8, 100)
                statusText = "📘 Идёт ${activeLesson.number} урок: ${activeLesson.subject}"
                remainingText = "Осталось ${formatRemaining(left)}"
            } else if (nowMin < departureMin) {
                val left = departureMin - nowMin
                val startWindow = maxOf(0, departureMin - 60)
                val total = maxOf(1, departureMin - startWindow)
                progressPercent = if (nowMin >= startWindow) {
                    (((nowMin - startWindow).toFloat() / total.toFloat()) * 100f)
                        .toInt().coerceIn(8, 100)
                } else {
                    12
                }
                statusText = "↗ До выхода из дома (${ScheduleData.formatMinutes(departureMin)})"
                remainingText = "Осталось ${formatRemaining(left)}"
            } else if (nowMin < firstLesson.startMin) {
                val left = firstLesson.startMin - nowMin
                val total = maxOf(1, firstLesson.startMin - departureMin)
                progressPercent = (((nowMin - departureMin).toFloat() / total.toFloat()) * 100f)
                    .toInt().coerceIn(8, 100)
                statusText = "🚶 До 1 урока: ${firstLesson.subject}"
                remainingText = "Осталось ${formatRemaining(left)}"
            } else if (nowMin >= lastLesson.endMin) {
                statusText = "✅ Уроки на сегодня закончились"
                remainingText = "0 мин"
                progressPercent = 100
            } else {
                var breakStart = firstLesson.endMin
                var nextLesson = lessons.drop(1).first()
                for (i in 0 until lessons.size - 1) {
                    val cur = lessons[i]
                    val nxt = lessons[i + 1]
                    if (nowMin in cur.endMin until nxt.startMin) {
                        breakStart = cur.endMin
                        nextLesson = nxt
                        break
                    }
                }
                val left = nextLesson.startMin - nowMin
                val total = maxOf(1, nextLesson.startMin - breakStart)
                progressPercent = (((nowMin - breakStart).toFloat() / total.toFloat()) * 100f)
                    .toInt().coerceIn(8, 100)
                statusText = "☕ Перемена → ${nextLesson.number} урок: ${nextLesson.subject}"
                remainingText = "Осталось ${formatRemaining(left)}"
            }
        }

        timelineStatusTv?.text = statusText
        timelineRemainingTv?.text = remainingText
        val dayFinished = realDow == selectedDay && lessons.isNotEmpty() && nowMin >= lessons.last().endMin
        timelineProgressBar?.visibility = if (dayFinished || lessons.isEmpty()) View.GONE else View.VISIBLE
        if (!dayFinished && lessons.isNotEmpty()) animateProgress(timelineProgressBar, progressPercent)
        updateBreakBar()
        updateNextLessonCard()
    }

    private fun updateNextLessonCard() {
        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        if (lessons.isEmpty()) {
            nextLessonTitleTv?.text = "⏭ Следующий урок"
            nextLessonInfoTv?.text = "В этот день уроков нет"
            return
        }
        val cal = Calendar.getInstance()
        val isToday = cal.get(Calendar.DAY_OF_WEEK) == selectedDay
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val next = if (isToday) lessons.firstOrNull { it.startMin > now } else lessons.first()
        if (next == null) {
            nextLessonTitleTv?.text = "✅ Уроки на сегодня закончились"
            nextLessonInfoTv?.text = "На сегодня больше нет занятий"
        } else {
            nextLessonTitleTv?.text = "⏭ Следующий урок · №${next.number}"
            val countdown = if (isToday) " · через ${formatRemaining(next.startMin - now)}" else ""
            nextLessonInfoTv?.text = "${ScheduleData.subjectEmoji(next.subject)} ${next.subject}\n🕒 ${next.timeLabel}$countdown"
        }
    }

    private fun updateBreakBar() {
        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        val cal = Calendar.getInstance()
        val isToday = cal.get(Calendar.DAY_OF_WEEK) == selectedDay
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (lessons.size < 2 || !isToday) {
            breakStatusTv?.text = if (lessons.size < 2) "☕ Перемены" else "☕ Перемены сегодня"
            breakRemainingTv?.text = if (lessons.size < 2) "Нет уроков" else "По расписанию"
            breakProgressBar?.visibility = View.GONE
            return
        }
        val currentBreak = lessons.zipWithNext().firstOrNull { (a, b) -> now in a.endMin until b.startMin }
        if (currentBreak != null) {
            breakProgressBar?.visibility = View.VISIBLE
            val (previous, next) = currentBreak
            val duration = maxOf(1, next.startMin - previous.endMin)
            val elapsed = (now - previous.endMin).coerceIn(0, duration)
            val left = duration - elapsed
            breakStatusTv?.text = "☕ Перемена · ${previous.number} → ${next.number} урок"
            breakRemainingTv?.text = "Ещё ${formatRemaining(left)}"
            animateProgress(breakProgressBar, (elapsed * 100f / duration).toInt().coerceIn(0, 100))
            breakProgressBar?.progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#A78BFA"))
            return
        }
        val nextPair = lessons.zipWithNext().firstOrNull { (_, next) -> now < next.startMin }
        if (nextPair != null) {
            breakProgressBar?.visibility = View.VISIBLE
            val (previous, _) = nextPair
            breakStatusTv?.text = "☕ Следующая перемена после ${previous.number} урока"
            breakRemainingTv?.text = "Впереди"
            breakProgressBar?.progress = 0
        } else {
            breakStatusTv?.text = "✨ Перемены закончились"
            breakRemainingTv?.text = "До завтра"
            breakProgressBar?.visibility = View.GONE
        }
    }

    private fun animateProgress(view: ProgressBar?, target: Int) {
        view ?: return
        val safeTarget = target.coerceIn(0, 100)
        android.animation.ObjectAnimator.ofInt(view, "progress", view.progress, safeTarget).apply {
            duration = 420L
            interpolator = android.view.animation.DecelerateInterpolator()
            start()
        }
    }

    private fun updateHomeworkSummary() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val pending = days.filter { day -> day in Calendar.MONDAY..Calendar.FRIDAY }
            .flatMap { day ->
                ScheduleData.getLessonsForDay(day).map { lesson ->
                    ScheduleData.homeworkKey(day, lesson.number)
                }
            }
            .count { key ->
                prefs.getString(key, "").orEmpty().isNotBlank() && !prefs.getBoolean("${key}_done", false)
            }
        homeworkSummaryTv?.text = if (pending == 0) {
            "✨ Все записанные задания выполнены"
        } else {
            "📚 $pending ${if (pending == 1) "задание" else if (pending in 2..4) "задания" else "заданий"} ждут выполнения"
        }
        updateWeeklyDashboard(prefs, pending)
    }

    private fun updateWeeklyDashboard(
        prefs: android.content.SharedPreferences,
        pending: Int
    ) {
        val schoolLessons = days.filter { it in Calendar.MONDAY..Calendar.FRIDAY }
            .flatMap { day -> ScheduleData.getLessonsForDay(day).map { lesson ->
                ScheduleData.homeworkKey(day, lesson.number)
            } }
        val totalLessons = days.filter { it in Calendar.MONDAY..Calendar.FRIDAY }
            .sumOf { ScheduleData.getLessonsForDay(it).size }
        val written = schoolLessons.count { prefs.getString(it, "").orEmpty().isNotBlank() }
        val completed = schoolLessons.count {
            prefs.getString(it, "").orEmpty().isNotBlank() && prefs.getBoolean("${it}_done", false)
        }
        val percent = if (written == 0) 100 else (completed * 100 / written)
        dashboardLessonsTv?.text = totalLessons.toString()
        dashboardHomeworkTv?.text = pending.toString()
        dashboardProgressTv?.text = "$percent%"
        dashboardProgressBar?.let { bar ->
            android.animation.ObjectAnimator.ofInt(bar, "progress", bar.progress, percent).apply {
                duration = 650L
                interpolator = android.view.animation.DecelerateInterpolator()
                start()
            }
        }
    }

    private fun refreshStreakAndWidget() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val streak = ScheduleData.recordActivity(prefs)
        streakTv?.text = "🔥 $streak дн."
        ScheduleWidgetProvider.refreshAll(this)
        updateTimelineBar()
    }

    private fun renderTabs() {
        val tabsRow = dayTabsRow ?: return
        tabsRow.removeAllViews()
        for (dow in days) {
            val active = dow == selectedDay
            val tab = TextView(this).apply {
                text = ScheduleData.dayShortName(dow)
                gravity = Gravity.CENTER
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (active) Color.WHITE else Color.parseColor("#958EA9"))
                background = if (active) {
                    glassBox("#D36BDE", "#6546A4", "#AABBAAFF", 18)
                } else {
                    glassBox("#991C1830", "#991C1830", "#554E4678", 18)
                }
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(34)).apply {
                    marginStart = if (dow == Calendar.SATURDAY) dp(10) else dp(3)
                    marginEnd = dp(3)
                }
                setOnClickListener {
                    if (selectedDay == dow) return@setOnClickListener
                    if (getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                            .getBoolean(KEY_HAPTICS, true)) {
                        performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    val movingForward = days.indexOf(dow) > days.indexOf(selectedDay)
                    selectedDay = dow
                    renderTabs()
                    renderLessons()
                    val content = lessonsContainer
                    if (animationsEnabled()) {
                        content?.animate()?.cancel()
                        content?.alpha = 0f
                        content?.translationX = (if (movingForward) dp(18) else -dp(18)).toFloat()
                        content?.scaleX = 0.985f
                        content?.animate()?.alpha(1f)?.translationX(0f)?.scaleX(1f)?.setDuration(320L)
                            ?.setInterpolator(android.view.animation.DecelerateInterpolator())?.start()
                    } else {
                        content?.alpha = 1f
                        content?.translationX = 0f
                        content?.scaleX = 1f
                    }
                    updateTimelineBar()
                    updateHomeworkSummary()
                }
                alpha = 0f
                scaleX = if (active) 0.72f else 0.88f
                scaleY = if (active) 0.72f else 0.88f
                translationY = dp(8).toFloat()
                animate().alpha(1f).scaleX(if (active) 1.08f else 1f)
                    .scaleY(if (active) 1.08f else 1f).translationY(0f)
                    .setStartDelay((dow - Calendar.MONDAY).coerceAtLeast(0) * 35L)
                    .setDuration(420L)
                    .setInterpolator(android.view.animation.OvershootInterpolator(1.1f))
                    .withEndAction {
                        if (active) animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
                    }.start()
            }
            addPressAnimation(tab)
            tabsRow.addView(tab)
        }
    }

    private fun renderLessons() {
        val container = lessonsContainer ?: return
        stopCardMotionAnimations()
        motionTargets.clear()
        container.removeAllViews()
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        dayTitleTv?.text = "${ScheduleData.dayFullName(selectedDay).uppercase()}  ·  ${ScheduleData.dateLabelForDay(selectedDay)}  ·  ТВОЁ РАСПИСАНИЕ"
        updateHomeworkSummary()

        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        if (lessons.isEmpty()) {
            val weekendCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassBox("#D92A2850", "#F20C1022", "#667C72D6", 26)
                elevation = dp(3).toFloat()
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }
            weekendCard.addView(TextView(this).apply {
                text = "☀ Выходной · ${ScheduleData.dayFullName(selectedDay)}"
                setTextColor(Color.parseColor("#F7F4FF"))
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            })
            weekendCard.addView(TextView(this).apply {
                text = "Уроков нет. Можно спокойно отдохнуть или записать заметку на понедельник."
                setTextColor(Color.parseColor("#D8CCFF"))
                textSize = 13f
                setPadding(0, dp(8), 0, dp(12))
            })

            val key = "${ScheduleData.KEY_HW_PREFIX}${selectedDay}_note"
            val savedNote = prefs.getString(key, "").orEmpty()
            val noteInput = EditText(this).apply {
                hint = "Заметка на выходной или ДЗ на понедельник..."
                setText(savedNote)
                setTextColor(Color.parseColor("#E8E3F8"))
                setHintTextColor(Color.parseColor("#8B849F"))
                textSize = 13f
                background = glassBox("#BD17152A", "#D60D0B1B", "#667F78B8", 18)
                setPadding(dp(12), dp(9), dp(12), dp(9))
            }
            weekendCard.addView(noteInput)

            val saveBtn = Button(this).apply {
                text = "💾 Сохранить заметку"
                setTextColor(Color.parseColor("#F2EDFF"))
                textSize = 12f
                background = glassBox("#CC443A75", "#CC1B1735", "#667E70B8", 18)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
                setOnClickListener {
                    prefs.edit().putString(key, noteInput.text.toString().trim()).apply()
                    refreshStreakAndWidget()
                    Toast.makeText(this@MainActivity, "💾 Заметка сохранена", Toast.LENGTH_SHORT).show()
                }
            }
            weekendCard.addView(saveBtn)
            container.addView(weekendCard)
            motionTargets.add(weekendCard to false)
            animateEntrance(weekendCard, 40L, 18)
            addPressAnimation(weekendCard)
            lessonCountTv?.text = "0 уроков"
            startCardMotionAnimations()
            return
        }

        for (lesson in lessons) {
            val key = ScheduleData.homeworkKey(selectedDay, lesson.number)
            val savedHw = prefs.getString(key, "").orEmpty()

            val card = LinearLayout(this).apply {
                tag = lesson.subject
                orientation = LinearLayout.VERTICAL
                background = glassBox("#D92A2850", "#F20C1022", "#667C72D6", 26)
                elevation = dp(4).toFloat()
                val compact = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_COMPACT, false)
                setPadding(dp(if (compact) 12 else 17), dp(if (compact) 12 else 17),
                    dp(if (compact) 12 else 17), dp(if (compact) 12 else 17))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(13) }
            }

            val lessonHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }
            val lessonNumber = TextView(this).apply {
                text = lesson.number.toString().padStart(2, '0')
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#D8CCFF"))
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#CC2A2448"))
                    setStroke(dp(1), Color.parseColor("#667E70B8"))
                }
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                    marginEnd = dp(10)
                }
            }
            val lessonTitleColumn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            lessonTitleColumn.addView(TextView(this).apply {
                text = "${ScheduleData.subjectEmoji(lesson.subject)} ${lesson.subject}"
                setTextColor(Color.parseColor("#F7F4FF"))
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
            })
            lessonTitleColumn.addView(TextView(this).apply {
                text = lesson.timeLabel
                setTextColor(Color.parseColor("#A6A0BC"))
                textSize = 11f
                setPadding(0, dp(3), 0, 0)
                visibility = if (prefs.getBoolean(KEY_SHOW_LESSON_TIME, true)) View.VISIBLE else View.GONE
            })
            lessonNumber.visibility = if (prefs.getBoolean(KEY_SHOW_LESSON_NUMBER, true)) View.VISIBLE else View.GONE
            lessonHeader.addView(lessonNumber)
            lessonHeader.addView(lessonTitleColumn)
            if (lesson.roomOrNote.isNotBlank() && getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_APP_ROOMS, true)) {
                lessonHeader.addView(TextView(this).apply {
                    text = lesson.roomOrNote
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#C4B5FD"))
                    textSize = 10f
                    setTypeface(typeface, Typeface.BOLD)
                    background = glassBox("#A52C2348", "#A51A1730", "#557E70B8", 9)
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                })
            }
            card.addView(lessonHeader)

            // Live progress for each lesson: updates whenever the screen refreshes.
            val clock = Calendar.getInstance()
            val today = clock.get(Calendar.DAY_OF_WEEK)
            val now = clock.get(Calendar.HOUR_OF_DAY) * 60 + clock.get(Calendar.MINUTE)
            val isToday = selectedDay == today
            val lessonProgress = when {
                !isToday -> 0
                now < lesson.startMin -> 0
                now >= lesson.endMin -> 100
                else -> (((now - lesson.startMin).toFloat() /
                    (lesson.endMin - lesson.startMin).coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
            }
            val isActiveLesson = isToday && now in lesson.startMin until lesson.endMin
            val isFinishedLesson = isToday && now >= lesson.endMin
            val lessonState = when {
                isActiveLesson -> "●  СЕЙЧАС  ·  осталось ${formatRemaining(lesson.endMin - now)}"
                isFinishedLesson -> "✓  ЗАВЕРШЁН"
                isToday -> "◷  НАЧНЁТСЯ ЧЕРЕЗ ${formatRemaining(lesson.startMin - now)}"
                else -> "✦  В РАСПИСАНИИ"
            }
            val highlightCurrentLesson = prefs.getBoolean(KEY_HIGHLIGHT_ACTIVE_LESSON, true)
            val accentTop = when {
                isActiveLesson && highlightCurrentLesson -> "#F04D3F86"
                isFinishedLesson -> "#B52B6657"
                else -> "#C5323159"
            }
            val accentBottom = when {
                isActiveLesson && highlightCurrentLesson -> "#F0161734"
                isFinishedLesson -> "#D10D201F"
                else -> "#ED101426"
            }
            val accentStroke = when {
                isActiveLesson && highlightCurrentLesson -> "#D6B6A0FF"
                isFinishedLesson -> "#887DE5B6"
                else -> "#777F72B8"
            }
            card.background = glassBox(accentTop, accentBottom, accentStroke, 26)
            card.elevation = dp(if (isActiveLesson && highlightCurrentLesson) 9 else 4).toFloat()
            lessonNumber.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(if (isActiveLesson) "#805C4BC0" else if (isFinishedLesson) "#503D8B68" else "#CC2A2448"))
                setStroke(dp(1), Color.parseColor(if (isActiveLesson) "#D6B6A0FF" else if (isFinishedLesson) "#887DE5B6" else "#667E70B8"))
            }
            val lessonStateView = TextView(this).apply {
                text = lessonState
                setTextColor(Color.parseColor(if (isActiveLesson) "#E5D9FF" else if (isFinishedLesson) "#9AE6C2" else "#B9B0D5"))
                textSize = 10f
                letterSpacing = 0.035f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox(
                    if (isActiveLesson) "#8D684EC8" else if (isFinishedLesson) "#653A8968" else "#662A2948",
                    if (isActiveLesson) "#753B2D76" else if (isFinishedLesson) "#4B244B3D" else "#55191A30",
                    if (isActiveLesson) "#B9B0A0FF" else if (isFinishedLesson) "#777DE5B6" else "#555E5687",
                    12
                )
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(9) }
            }
            lessonStateView.visibility = if (prefs.getBoolean(KEY_SHOW_LESSON_STATUS, true)) View.VISIBLE else View.GONE
            card.addView(lessonStateView)
            val lessonProgressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 0
                progressTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor(if (lessonProgress == 100) "#34D399" else "#9B8CFF")
                )
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#3D3858")
                )
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(6)
                ).apply { bottomMargin = dp(10) }
            }
            // Progress is meaningful only while a lesson is running.
            // Finished lessons keep their compact completion badge without a full green bar.
            lessonProgressBar.visibility = if (
                prefs.getBoolean(KEY_SHOW_LESSON_PROGRESS, true) && isActiveLesson
            ) View.VISIBLE else View.GONE
            card.addView(lessonProgressBar)
            if (isActiveLesson && lessonProgressBar.visibility == View.VISIBLE) {
                lessonProgressBar.post {
                    android.animation.ObjectAnimator.ofInt(lessonProgressBar, "progress", 0, lessonProgress).apply {
                        duration = 720L
                        interpolator = android.view.animation.DecelerateInterpolator()
                        start()
                    }
                }
            }

            val expandedInitially = prefs.getBoolean("${key}_expanded",
                !prefs.getBoolean(KEY_COLLAPSE_HOMEWORK_DETAILS, false))
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = if (expandedInitially) View.VISIBLE else View.GONE
                alpha = if (expandedInitially) 1f else 0f
                setPadding(0, dp(10), 0, 0)
            }
            val homeworkHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = glassBox("#A51B2A49", "#8A10182D", "#667F78B8", 16)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val homeworkHint = TextView(this).apply {
                text = if (prefs.getBoolean("${key}_done", false)) "✓ Домашка выполнена"
                    else if (savedHw.isNotBlank()) "📝 Домашнее задание записано" else "＋ Добавить домашнее задание"
                setTextColor(Color.parseColor(if (prefs.getBoolean("${key}_done", false)) "#86EFAC" else "#D8CCFF"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val expandIcon = TextView(this).apply {
                text = "⌄"
                rotation = if (expandedInitially) 180f else 0f
                textSize = 19f
                setTextColor(Color.parseColor("#B9A7FF"))
            }
            homeworkHeader.addView(homeworkHint)
            homeworkHeader.addView(expandIcon)
            card.addView(homeworkHeader)

            val input = EditText(this).apply {
                hint = "Домашнее задание..."
                setText(savedHw)
                setTextColor(Color.parseColor("#E8E3F8"))
                setHintTextColor(Color.parseColor("#8B849F"))
                textSize = 13f
                background = glassBox("#BD17152A", "#D60D0B1B", "#667F78B8", 18)
                setPadding(dp(12), dp(9), dp(12), dp(9))
            }
            details.addView(input)

            val doneKey = "${key}_done"
            val homeworkDone = CheckBox(this).apply {
                text = "ДЗ выполнено"
                isChecked = prefs.getBoolean(doneKey, false)
                setTextColor(Color.parseColor("#A7F3D0"))
                textSize = 12f
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#34D399"))
                setPadding(0, dp(4), 0, 0)
                setOnCheckedChangeListener { buttonView, checked ->
                    buttonView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    prefs.edit().putBoolean(doneKey, checked).apply()
                    homeworkHint.text = if (checked) "✓ Домашка выполнена"
                        else if (input.text.isNotBlank()) "📝 Домашнее задание записано" else "＋ Добавить домашнее задание"
                    homeworkHint.setTextColor(Color.parseColor(if (checked) "#86EFAC" else "#D8CCFF"))
                    if (checked) {
                        card.animate().scaleX(1.012f).scaleY(1.012f).setDuration(130L)
                            .withEndAction { card.animate().scaleX(1f).scaleY(1f).setDuration(220L).start() }.start()
                        homeworkHint.animate().alpha(0.35f).setDuration(100L).withEndAction {
                            homeworkHint.animate().alpha(1f).setDuration(220L).start()
                        }.start()
                    }
                    refreshStreakAndWidget()
                    Toast.makeText(this@MainActivity, if (checked) "✅ ДЗ отмечено выполненным" else "ДЗ снова отмечено как невыполненное", Toast.LENGTH_SHORT).show()
                }
            }
            details.addView(homeworkDone)

            val btnRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }

            val saveBtn = Button(this).apply {
                text = "💾 Сохранить"
                setTextColor(Color.parseColor("#F2EDFF"))
                textSize = 12f
                background = glassBox("#CC443A75", "#CC1B1735", "#667E70B8", 18)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    prefs.edit().putString(key, input.text.toString().trim()).apply()
                    updateHomeworkSummary()
                    homeworkHint.text = if (homeworkDone.isChecked) "✓ Домашка выполнена" else if (input.text.isNotBlank()) "📝 Домашнее задание записано" else "＋ Добавить домашнее задание"
                    refreshStreakAndWidget()
                    Toast.makeText(this@MainActivity, "💾 ДЗ сохранено", Toast.LENGTH_SHORT).show()
                }
            }

            btnRow.addView(saveBtn)
            details.addView(btnRow)
            card.addView(details)

            input.addTextChangedListener(object : android.text.TextWatcher {
                private val autosave = Runnable {
                    prefs.edit().putString(key, input.text.toString()).apply()
                    updateHomeworkSummary()
                    refreshStreakAndWidget()
                    if (!homeworkDone.isChecked) homeworkHint.text =
                        if (input.text.isNotBlank()) "📝 Домашнее задание записано" else "＋ Добавить домашнее задание"
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    handler.removeCallbacks(autosave)
                    handler.postDelayed(autosave, 450L)
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })

            addPressAnimation(homeworkHeader)
            homeworkHeader.setOnClickListener {
                val opening = details.visibility != View.VISIBLE
                prefs.edit().putBoolean("${key}_expanded", opening).apply()
                expandIcon.animate().rotation(if (opening) 180f else 0f).setDuration(260L).start()
                animateExpand(details, opening)
            }

            val revealDelay = (lesson.number - 1) * 115L
            card.alpha = 0f
            card.scaleX = 0.90f
            card.scaleY = 0.90f
            card.translationY = dp(34).toFloat()
            card.rotationX = 5f
            card.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .translationY(0f).rotationX(0f)
                .setStartDelay(revealDelay)
                .setDuration(880L)
                .setInterpolator(android.view.animation.OvershootInterpolator(0.92f))
                .start()

            motionTargets.add(card to false)
            motionTargets.add(lessonNumber to true)
            lessonNumber.alpha = 0f
            lessonNumber.scaleX = 0.45f
            lessonNumber.scaleY = 0.45f
            lessonNumber.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setStartDelay(revealDelay + 110L)
                .setDuration(520L)
                .setInterpolator(android.view.animation.OvershootInterpolator(1.45f))
                .start()
            lessonHeader.alpha = 0f
            lessonHeader.translationX = dp(18).toFloat()
            lessonHeader.animate().alpha(1f).translationX(0f)
                .setStartDelay(revealDelay + 70L).setDuration(480L)
                .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
            homeworkHeader.alpha = 0f
            homeworkHeader.translationY = dp(10).toFloat()
            homeworkHeader.animate().alpha(1f).translationY(0f)
                .setStartDelay(revealDelay + 190L).setDuration(500L)
                .setInterpolator(android.view.animation.OvershootInterpolator(0.55f)).start()

            addPressAnimation(card)
            container.addView(card)
        }
        applyLessonSearch()
        appRoot?.let { applyThemeToViewTree(it) }
        startCardMotionAnimations()
    }

    private fun applyLessonSearch() {
        val container = lessonsContainer ?: return
        val query = lessonSearchQuery.lowercase()
        var visibleCount = 0
        var emptyState: TextView? = null
        container.childrenForSearch().forEach { child ->
            if (child.tag == "search-empty") {
                emptyState = child as? TextView
            } else {
                val subject = child.tag as? String
                if (subject != null) {
                    val visible = query.isBlank() || subject.lowercase().contains(query)
                    child.visibility = if (visible) View.VISIBLE else View.GONE
                    if (visible) visibleCount++
                }
            }
        }
        val total = ScheduleData.getLessonsForDay(selectedDay).size
        val countLabel = if (query.isBlank()) "$total уроков" else "$visibleCount / $total"
        if (lessonCountTv?.text?.toString() != countLabel) {
            lessonCountTv?.text = countLabel
            lessonCountTv?.animate()?.cancel()
            lessonCountTv?.apply {
                scaleX = 0.88f
                scaleY = 0.88f
                alpha = 0.65f
                animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260L)
                    .setInterpolator(android.view.animation.OvershootInterpolator(1.25f)).start()
            }
        }
        if (query.isNotBlank() && visibleCount == 0) {
            val empty = emptyState ?: TextView(this).apply {
                tag = "search-empty"
                text = "⌕  Ничего не найдено. Попробуй другое название."
                setTextColor(Color.parseColor("#B9B2D8"))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(28), dp(18), dp(28))
                background = glassBox("#661C1830", "#661C1830", "#554E4678", 20)
            }.also { container.addView(it) }
            if (empty.visibility != View.VISIBLE) {
                empty.visibility = View.VISIBLE
                animateEntrance(empty, 0L, 8)
            }
        } else {
            emptyState?.visibility = View.GONE
        }
    }

    private fun LinearLayout.childrenForSearch(): List<View> =
        (0 until childCount).map { getChildAt(it) }

    private fun animateExpand(view: View, expand: Boolean) {
        view.animate().cancel()
        if (expand) {
            view.visibility = View.VISIBLE
            view.alpha = 0f
            view.translationY = -dp(5).toFloat()
            view.measure(
                View.MeasureSpec.makeMeasureSpec((view.parent as View).width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val target = view.measuredHeight
            view.layoutParams.height = 1
            android.animation.ValueAnimator.ofInt(1, target).apply {
                duration = 300L
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener {
                    view.layoutParams.height = it.animatedValue as Int
                    view.requestLayout()
                }
                start()
            }
            view.animate().alpha(1f).translationY(0f).setDuration(280L).start()
        } else {
            val initial = view.height
            android.animation.ValueAnimator.ofInt(initial, 0).apply {
                duration = 220L
                interpolator = android.view.animation.AccelerateInterpolator()
                addUpdateListener {
                    view.layoutParams.height = it.animatedValue as Int
                    view.requestLayout()
                }
                start()
            }
            view.animate().alpha(0f).translationY(-dp(4).toFloat()).setDuration(220L)
                .withEndAction {
                    view.visibility = View.GONE
                    view.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    view.translationY = 0f
                }.start()
        }
    }


    private fun showQuickHomeworkDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        if (lessons.isEmpty()) {
            Toast.makeText(this, "На этот день уроков нет", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = lessons.map { it.number.toString() + ". " + it.subject }
        val lessonPicker = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, labels)
        }
        val firstEmpty = lessons.indexOfFirst { lesson ->
            val key = ScheduleData.homeworkKey(selectedDay, lesson.number)
            prefs.getString(key, "").orEmpty().isBlank()
        }
        lessonPicker.setSelection(if (firstEmpty >= 0) firstEmpty else 0)
        val input = EditText(this).apply {
            hint = "Напиши или вставь задание…"
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START
            setTextColor(Color.parseColor("#F0EAFE"))
            setHintTextColor(Color.parseColor("#9189A8"))
            textSize = 14f
            background = glassBox("#9917152A", "#99100F20", "#667F78B8", 16)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        pendingHomeworkInput = input
        val voiceButton = Button(this).apply {
            text = "🎙 Продиктовать"
            setOnClickListener {
                val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Продиктуй домашнее задание")
                }
                try { startActivityForResult(speechIntent, 702) }
                catch (_: Exception) { Toast.makeText(this@MainActivity, "Голосовой ввод недоступен на устройстве", Toast.LENGTH_SHORT).show() }
            }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#B5222042", "#C8101020", "#667F78B8", 22)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            addView(TextView(this@MainActivity).apply {
                text = "День: " + ScheduleData.dayFullName(selectedDay)
                setTextColor(Color.parseColor("#C4B5FD"))
                textSize = 12f
                setPadding(0, 0, 0, dp(7))
            })
            addView(lessonPicker)
            addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            addView(voiceButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("＋ Быстро добавить ДЗ")
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create()
        dialog.setOnDismissListener { if (pendingHomeworkInput === input) pendingHomeworkInput = null }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val task = input.text.toString().trim()
                if (task.isBlank()) {
                    input.error = "Впиши задание или продиктуй его"
                    input.requestFocus()
                    return@setOnClickListener
                }
                val lesson = lessons[lessonPicker.selectedItemPosition.coerceIn(lessons.indices)]
                val key = ScheduleData.homeworkKey(selectedDay, lesson.number)
                prefs.edit().putString(key, task).putBoolean(key + "_done", false).apply()
                updateHomeworkSummary()
                refreshStreakAndWidget()
                renderLessons()
                Toast.makeText(this@MainActivity, "✓ ДЗ по предмету «" + lesson.subject + "» сохранено", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }
    private fun showHomeworkSprintDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val pending = ScheduleData.getLessonsForDay(selectedDay).mapNotNull { lesson ->
            val key = ScheduleData.homeworkKey(selectedDay, lesson.number)
            val taskText = prefs.getString(key, "").orEmpty().trim()
            if (taskText.isNotBlank() && !prefs.getBoolean("${key}_done", false)) Triple(lesson, key, taskText) else null
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#B5222042", "#C8101020", "#667F78B8", 22)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        content.addView(TextView(this).apply {
            text = if (pending.isEmpty()) {
                "На этот день пока нет записанных невыполненных заданий. Добавь ДЗ в карточке нужного урока — оно появится здесь."
            } else {
                "Все задания на ${ScheduleData.dayFullName(selectedDay).lowercase()} в одном месте. Отмечай готовое — прогресс сохранится автоматически."
            }
            setTextColor(Color.parseColor("#D8D1F0"))
            textSize = 13f
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, 0, 0, dp(8))
        })
        pending.forEach { (lesson, key, taskText) ->
            content.addView(CheckBox(this).apply {
                text = "${ScheduleData.subjectEmoji(lesson.subject)} ${lesson.subject} · $taskText"
                maxLines = 3
                ellipsize = android.text.TextUtils.TruncateAt.END
                textSize = 12f
                setTextColor(Color.parseColor("#F0EAFE"))
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#9B8CFF"))
                setPadding(0, dp(7), 0, dp(7))
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean("${key}_done", checked).apply()
                    updateHomeworkSummary()
                    refreshStreakAndWidget()
                    renderLessons()
                    if (checked) Toast.makeText(this@MainActivity, "✓ ${lesson.subject}: готово", Toast.LENGTH_SHORT).show()
                }
            })
            content.addView(View(this).apply {
                setBackgroundColor(Color.parseColor("#337F78B8"))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
            })
        }
        AlertDialog.Builder(this)
            .setTitle("⚡ Быстрое домашнее задание")
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Закрыть", null)
            .setNeutralButton("25 мин фокуса") { _, _ -> showFocusTimerDialog(25) }
            .setPositiveButton("15 мин фокуса") { _, _ -> showFocusTimerDialog(15) }
            .show()
    }

    private fun showGdzDialog() {
        val subjects = (Calendar.MONDAY..Calendar.FRIDAY)
            .flatMap { day -> ScheduleData.getLessonsForDay(day).map { it.subject } }
            .distinct()
            .ifEmpty { listOf("Математика", "Русский язык", "Английский язык") }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#B5222042", "#C8101020", "#667F78B8", 22)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        fun field(hintText: String, numeric: Boolean = false): EditText =
            EditText(this).apply {
                hint = hintText
                setSingleLine(true)
                inputType = if (numeric) android.text.InputType.TYPE_CLASS_NUMBER
                    else android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setTextColor(Color.parseColor("#F0EAFE"))
                setHintTextColor(Color.parseColor("#9189A8"))
                textSize = 13f
                background = glassBox("#9917152A", "#99100F20", "#667F78B8", 14)
                setPadding(dp(11), dp(8), dp(11), dp(8))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { bottomMargin = dp(8) }
            }
        val subjectSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, subjects)
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        val grade = field("Класс (например, 5)", true).apply { setText("5") }
        val author = field("Автор или название учебника (необязательно)")
        val page = field("Страница", true)
        val exercise = field("Номер задания", true)
        content.addView(TextView(this).apply {
            text = "Предмет"
            setTextColor(Color.parseColor("#D8D1F0"))
            textSize = 12f
            setPadding(0, 0, 0, dp(4))
        })
        content.addView(subjectSpinner)
        content.addView(grade)
        content.addView(author)
        content.addView(page)
        content.addView(exercise)
        content.addView(TextView(this).apply {
            text = "Откроется поиск по выбранному учебнику. Сверяй автора и издание: ответы из другого учебника могут не подойти."
            setTextColor(Color.parseColor("#B8B0CF"))
            textSize = 11f
            setPadding(0, dp(2), 0, dp(8))
        })
        fun searchWith(engine: String) {
            val query = buildString {
                append("ГДЗ ${grade.text.toString().trim().ifBlank { "5" }} класс ")
                append(subjectSpinner.selectedItem?.toString().orEmpty())
                if (author.text.isNotBlank()) append(" ${author.text.toString().trim()}")
                if (page.text.isNotBlank()) append(" страница ${page.text.toString().trim()}")
                if (exercise.text.isNotBlank()) append(" номер задания ${exercise.text.toString().trim()}")
                append(" решение с объяснением")
            }
            val url = if (engine == "yandex") "https://yandex.ru/search/?text=${Uri.encode(query)}"
                else "https://www.google.com/search?q=${Uri.encode(query)}"
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                Toast.makeText(this, "Не удалось открыть браузер", Toast.LENGTH_SHORT).show()
            }
        }
        val searchButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        searchButtons.addView(Button(this).apply {
            text = "Google"
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) }
            setOnClickListener { searchWith("google") }
        })
        searchButtons.addView(Button(this).apply {
            text = "Яндекс"
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(5) }
            setOnClickListener { searchWith("yandex") }
        })
        content.addView(searchButtons)
        AlertDialog.Builder(this)
            .setTitle("📚 Поиск ГДЗ")
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showWeeklyStatsDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val schoolDays = days.filter { it in Calendar.MONDAY..Calendar.FRIDAY }
        val lessons = schoolDays.flatMap { day -> ScheduleData.getLessonsForDay(day).map { day to it } }
        val assigned = lessons.count { (day, lesson) ->
            prefs.getString(ScheduleData.homeworkKey(day, lesson.number), "").orEmpty().isNotBlank()
        }
        val completed = lessons.count { (day, lesson) ->
            val key = ScheduleData.homeworkKey(day, lesson.number)
            prefs.getString(key, "").orEmpty().isNotBlank() && prefs.getBoolean("${key}_done", false)
        }
        val pending = (assigned - completed).coerceAtLeast(0)
        val percent = if (assigned == 0) 0 else completed * 100 / assigned
        val bagItems = listOf("Учебники и тетради", "Пенал", "Дневник", "Спортивная форма", "Домашнее задание")
        val bagDone = bagItems.indices.count { prefs.getBoolean("bag_${selectedDay}_$it", false) }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(8))
            background = glassBox("#B5222042", "#C8101020", "#667F78B8", 22)
        }
        val headline = TextView(this).apply {
            text = "ТВОЙ УЧЕБНЫЙ ПРОГРЕСС"
            setTextColor(Color.parseColor("#B9A7FF"))
            textSize = 10f
            letterSpacing = 0.12f
            setTypeface(typeface, Typeface.BOLD)
        }
        val score = TextView(this).apply {
            text = "$completed / $assigned выполнено"
            setTextColor(Color.parseColor("#F7F4FF"))
            textSize = 23f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(7), 0, dp(3))
        }
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            this.progress = percent
            progressDrawable = progressDrawable("#9B8CFF", "#35304F", 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply {
                topMargin = dp(7)
            }
        }
        val details = TextView(this).apply {
            text = "✨ Выполнено: $percent%\n📝 Осталось заданий: $pending\n📚 Всего уроков за неделю: ${lessons.size}\n🎒 Рюкзак на ${ScheduleData.dayFullName(selectedDay).lowercase()}: $bagDone / ${bagItems.size}\n🔥 Серия активности: ${ScheduleData.getStreak(prefs)} дн."
            setTextColor(Color.parseColor("#D8D1F0"))
            textSize = 13f
            setLineSpacing(dp(5).toFloat(), 1f)
            setPadding(0, dp(12), 0, 0)
        }
        content.addView(headline)
        content.addView(score)
        content.addView(progress)
        content.addView(details)
        AlertDialog.Builder(this)
            .setTitle("📊 Статистика")
            .setView(content)
            .setPositiveButton("К расписанию", null)
            .show()
            .also { dialog ->
                content.alpha = 0f
                content.translationY = dp(12).toFloat()
                content.animate().alpha(1f).translationY(0f).setDuration(380L)
                    .setInterpolator(android.view.animation.OvershootInterpolator(0.7f)).start()
            }
    }

    private fun showFocusTimerDialog(minutes: Int = 25) {
        val focusMinutes = minutes.coerceIn(5, 60)
        val totalMillis = focusMinutes.toLong() * 60L * 1000L
        var remaining = totalMillis
        var timer: CountDownTimer? = null
        var running = false
        val timeLabel = TextView(this).apply {
            text = String.format("%02d:00", focusMinutes)
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#F7F4FF"))
            textSize = 42f
            setTypeface(typeface, Typeface.BOLD)
            letterSpacing = 0.04f
            setPadding(0, dp(18), 0, dp(8))
        }
        val hint = TextView(this).apply {
            text = "Один предмет. $focusMinutes минут без отвлечений."
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#C4B5FD"))
            textSize = 12f
            setPadding(dp(8), 0, dp(8), dp(16))
        }
        fun renderTime() {
            val seconds = (remaining / 1000L).coerceAtLeast(0L)
            timeLabel.text = String.format("%02d:%02d", seconds / 60L, seconds % 60L)
        }
        fun startTimer() {
            if (running || remaining <= 0L) return
            running = true
            hint.text = "✦ Фокус включён — ты справишься!"
            timer = object : CountDownTimer(remaining, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    remaining = millisUntilFinished
                    renderTime()
                }
                override fun onFinish() {
                    remaining = 0L
                    running = false
                    renderTime()
                    hint.text = "🎉 Отличная работа! Время для короткого отдыха."
                    Toast.makeText(this@MainActivity, "🎉 $focusMinutes минут фокуса завершены!", Toast.LENGTH_LONG).show()
                    timeLabel.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                }
            }.start()
        }
        fun pauseTimer() {
            timer?.cancel()
            timer = null
            running = false
            hint.text = "Пауза. Продолжай, когда будешь готов."
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(10))
        }
        fun control(label: String, action: () -> Unit): TextView =
            TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#F2EDFF"))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox("#C13D3470", "#D5161730", "#887F78B8", 16)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
                setOnClickListener { action() }
                addPressAnimation(this)
            }
        controls.addView(control("▶ Старт", ::startTimer))
        controls.addView(control("Ⅱ Пауза", ::pauseTimer))
        controls.addView(control("↻ Сброс") {
            pauseTimer()
            remaining = totalMillis
            renderTime()
            hint.text = "Таймер готов. Начни $focusMinutes минут продуктивности."
        })
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#C82A264E", "#D90D1022", "#887F78B8", 24)
            setPadding(dp(10), dp(4), dp(10), dp(8))
            addView(timeLabel)
            addView(hint)
            addView(controls)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("⏱ Режим фокуса")
            .setView(panel)
            .setNegativeButton("Закрыть", null)
            .create()
        dialog.setOnDismissListener {
            timer?.cancel()
            timer = null
            running = false
        }
        dialog.show()
        panel.alpha = 0f
        panel.scaleX = 0.96f
        panel.scaleY = 0.96f
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420L)
            .setInterpolator(android.view.animation.OvershootInterpolator(0.65f)).start()
    }

    private fun showDayNoteDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val key = "day_note_${selectedDay}"
        val editor = EditText(this).apply {
            hint = "Например: принести атлас, подготовить проект..."
            setText(prefs.getString(key, "").orEmpty())
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#9189A8"))
            textSize = 14f
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP
            background = glassBox("#9917152A", "#99100F1F", "#667F78B8", 16)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        AlertDialog.Builder(this)
            .setTitle("Заметка · ${ScheduleData.dayFullName(selectedDay)}")
            .setView(editor)
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Очистить") { _, _ ->
                prefs.edit().remove(key).apply()
                Toast.makeText(this, "Заметка удалена", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("Сохранить") { _, _ ->
                prefs.edit().putString(key, editor.text.toString().trim()).apply()
                Toast.makeText(this, "Заметка сохранена", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showBagChecklistDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val items = listOf("Учебники и тетради", "Пенал", "Дневник", "Спортивная форма", "Домашнее задание")
        val checks = items.mapIndexed { index, label ->
            CheckBox(this).apply {
                text = label
                textSize = 14f
                setTextColor(Color.parseColor("#F0EAFE"))
                isChecked = prefs.getBoolean("bag_${selectedDay}_$index", false)
                setPadding(dp(8), dp(7), dp(8), dp(7))
            }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(4))
            checks.forEach { addView(it) }
        }
        AlertDialog.Builder(this)
            .setTitle("🎒 Собрать рюкзак")
            .setMessage(ScheduleData.dayFullName(selectedDay))
            .setView(content)
            .setNegativeButton("Закрыть", null)
            .setPositiveButton("Сохранить") { _, _ ->
                prefs.edit().apply {
                    checks.forEachIndexed { index, check ->
                        putBoolean("bag_${selectedDay}_$index", check.isChecked)
                    }
                }.apply()
                Toast.makeText(this, "Чек-лист сохранён", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun shareSelectedDaySchedule() {
        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val note = prefs.getString("day_note_${selectedDay}", "").orEmpty()
        val body = buildString {
            append("📚 Расписание 5В · ${ScheduleData.dayFullName(selectedDay)}\n\n")
            if (lessons.isEmpty()) append("Уроков нет — день свободный.\n")
            lessons.forEach { lesson ->
                append("${lesson.number}. ${lesson.subject} · ${lesson.timeLabel}")
                if (lesson.roomOrNote.isNotBlank()) append(" · ${lesson.roomOrNote}")
                append('\n')
            }
            if (note.isNotBlank()) append("\n📝 Заметка: $note")
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(send, "Поделиться расписанием"))
    }

    private fun progressDrawable(fill: String, track: String, radiusDp: Int): LayerDrawable {
        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.parseColor(track))
            cornerRadius = dp(radiusDp).toFloat()
        }
        val foreground = ClipDrawable(
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(themedTextColor(Color.parseColor(fill)))
                cornerRadius = dp(radiusDp).toFloat()
            },
            Gravity.START,
            ClipDrawable.HORIZONTAL
        )
        return LayerDrawable(arrayOf(background, foreground)).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }
    }

    private fun themedColor(hex: String): Int {
        val color = Color.parseColor(hex)
        val theme = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_APP_THEME, 0)
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)

        // OLED keeps the canvas truly black, but maps source surface shades to
        // separate graphite levels instead of collapsing every card into black.
        if (theme == 6) {
            val sourceSaturation = hsv[1]
            val sourceValue = hsv[2]
            if (sourceSaturation >= 0.48f && sourceValue >= 0.48f) {
                hsv[1] = sourceSaturation.coerceIn(0.58f, 0.88f)
                hsv[2] = maxOf(sourceValue, 0.72f)
            } else {
                hsv[0] = 0f
                hsv[1] = 0f
                hsv[2] = when {
                    sourceValue < 0.18f -> 0.012f
                    sourceValue < 0.36f -> 0.055f
                    sourceValue < 0.58f -> 0.105f
                    sourceValue < 0.78f -> 0.16f
                    else -> 0.22f
                }
            }
            return Color.HSVToColor(Color.alpha(color), hsv)
        }

        if (theme == 4 || theme == 5) {
            val sourceValue = hsv[2]
            hsv[0] = 0f
            hsv[1] = if (theme == 4) 0.08f else 0.10f
            hsv[2] = if (theme == 4) {
                (0.10f + sourceValue * 0.20f).coerceIn(0.10f, 0.28f)
            } else {
                (0.08f + sourceValue * 0.24f).coerceIn(0.08f, 0.30f)
            }
            return Color.HSVToColor(Color.alpha(color), hsv)
        }

        val targetHue = when (theme) {
            1 -> 195f
            2 -> 332f
            3 -> 151f
            7 -> 28f
            8 -> 265f
            9 -> 210f
            10 -> 350f
            11 -> 285f
            12 -> 42f
            13 -> 165f
            14 -> 4f
            15 -> 32f
            16 -> 210f
            else -> return color
        }
        if (hsv[1] < 0.10f) return color
        hsv[0] = targetHue
        hsv[1] = (hsv[1] * 0.82f).coerceIn(0.12f, 0.78f)
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    private fun themedTextColor(color: Int): Int {
        val theme = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_APP_THEME, 0)
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        when (theme) {
            4 -> hsv[1] = 0.05f
            5, 6 -> {
                val sourceValue = hsv[2]
                hsv[0] = 0f
                hsv[1] = 0f
                hsv[2] = if (sourceValue < 0.38f) 0.62f else 0.96f
            }
            1 -> hsv[0] = 195f
            2 -> hsv[0] = 332f
            3 -> hsv[0] = 151f
            7 -> hsv[0] = 28f
            8 -> hsv[0] = 265f
            9 -> hsv[0] = 210f
            10 -> hsv[0] = 350f
            11 -> hsv[0] = 285f
            12 -> hsv[0] = 42f
            13 -> hsv[0] = 165f
            14 -> hsv[0] = 4f
            15 -> hsv[0] = 32f
            16 -> { hsv[0] = 210f; hsv[1] = 0.12f }
        }
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    private fun applyThemeToViewTree(view: View) {
        if (view is TextView && view !is EditText) {
            view.setTextColor(themedTextColor(view.currentTextColor))
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) applyThemeToViewTree(view.getChildAt(index))
        }
    }

    private fun glassBox(top: String, bottom: String, stroke: String, radiusDp: Int): GradientDrawable {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val glassStrength = when (prefs.getInt(KEY_GLASS_STRENGTH, 1).coerceIn(0, 2)) {
            0 -> 0.68f
            2 -> 1.28f
            else -> 1f
        }
        fun adjustedAlpha(color: Int): Int = Color.argb(
            (Color.alpha(color) * glassStrength).toInt().coerceIn(0, 255),
            Color.red(color), Color.green(color), Color.blue(color)
        )
        val cornerScale = when (prefs.getInt(KEY_CORNER_STYLE, 1).coerceIn(0, 2)) {
            0 -> 0.72f
            2 -> 1.22f
            else -> 1f
        }
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(adjustedAlpha(themedColor(top)), adjustedAlpha(themedColor(bottom)))
        ).apply {
            shape = GradientDrawable.RECTANGLE
            setStroke(dp(1), adjustedAlpha(themedColor(stroke)))
            cornerRadius = dp((radiusDp * cornerScale).toInt()).toFloat()
        }
    }

    private fun animationsEnabled(): Boolean =
        getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ANIMATIONS, true)

    private fun animationDuration(base: Long): Long {
        val speed = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ANIMATION_SPEED, 1).coerceIn(0, 2)
        val multiplier = when (speed) { 0 -> 1.35f; 2 -> 0.72f; else -> 1f }
        return (base * multiplier).toLong().coerceAtLeast(120L)
    }

    private fun updateHapticsInTree(view: View, enabled: Boolean) {
        view.isHapticFeedbackEnabled = enabled
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) updateHapticsInTree(view.getChildAt(index), enabled)
        }
    }

    private fun showSettingsDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val appThemes = listOf(
            "Aurora · фиолетовая", "Ocean · синяя", "Rose · розовая", "Emerald · зелёная",
            "AMOLED · графит", "Midnight · чёрная", "Pure Black · OLED",
            "Sunset · закат", "Cyber · неон", "Arctic · ледяная", "Cherry · вишнёвая",
            "Lavender · лаванда", "Solar · солнечная", "Mint · мята", "Crimson · рубин",
            "Sand · песок", "Cloud · облачная"
        )
        val widgetThemes = listOf(
            "Violet glass", "Ocean glass", "Rose glass", "Emerald glass", "AMOLED", "Midnight Black", "Pure OLED Black",
            "Sunset glass", "Cyber neon", "Arctic glass", "Cherry glass",
            "Lavender glass", "Solar glow", "Mint glass", "Crimson glass", "Sand glass", "Cloud glass"
        )
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#663C3475", "#990C1023", "#887F78B8", 24)
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        fun section(title: String) {
            content.addView(TextView(this).apply {
                text = title
                textSize = 10f
                letterSpacing = 0.13f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(themedTextColor(Color.parseColor("#D4C7FF")))
                background = glassBox("#603B3475", "#50100F20", "#667F78B8", 10)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12); bottomMargin = dp(5) }
            })
        }
        section("ОБНОВЛЕНИЯ")
        content.addView(Button(this).apply {
            text = "↻  Проверить обновления"
            setOnClickListener { GithubUpdater.checkForUpdates(this@MainActivity) }
        })
        content.addView(TextView(this).apply {
            text = "Новые версии будут находиться в GitHub Releases. Установка подтверждается Android."
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(3), 0, dp(8))
        })

        section("ВНЕШНИЙ ВИД")
        content.addView(TextView(this).apply {
            text = "17 тем приложения и 17 отдельных палитр виджета · стекло, неон, градиенты и OLED"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(7))
        })
        val appThemeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, appThemes)
            setSelection(prefs.getInt(KEY_APP_THEME, 0).coerceIn(0, appThemes.lastIndex))
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        content.addView(TextView(this).apply {
            text = "Тема приложения"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(4), 0, dp(5))
        })
        content.addView(appThemeSpinner)
        val glassStrengthLabels = listOf("Лёгкое и прозрачное", "Сбалансированное", "Яркое стекло")
        val glassStrengthSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, glassStrengthLabels)
            setSelection(prefs.getInt(KEY_GLASS_STRENGTH, 1).coerceIn(0, 2))
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        content.addView(TextView(this).apply {
            text = "Интенсивность стеклянных эффектов"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(12), 0, dp(5))
        })
        content.addView(glassStrengthSpinner)
        val cornerStyleLabels = listOf("Аккуратные углы", "Мягкие скругления", "Максимально округлые")
        val cornerStyleSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, cornerStyleLabels)
            setSelection(prefs.getInt(KEY_CORNER_STYLE, 1).coerceIn(0, 2))
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        content.addView(TextView(this).apply {
            text = "Форма карточек и панелей"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(12), 0, dp(5))
        })
        content.addView(cornerStyleSpinner)

        val themePreview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#883B3475", "#99100F20", "#887F78B8", 16)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        val themePreviewTitle = TextView(this).apply {
            text = "ПРЕДПРОСМОТР ТЕМЫ"
            textSize = 9f
            letterSpacing = 0.12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#D4C7FF"))
        }
        themePreview.addView(themePreviewTitle)
        val themeSwatches = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        themePreview.addView(themeSwatches)
        val themePreviewCaption = TextView(this).apply {
            text = "После сохранения тема обновит главный экран, карточки и ДЗ."
            textSize = 10f
            setTextColor(Color.parseColor("#C8C0DE"))
            setPadding(0, dp(6), 0, 0)
        }
        themePreview.addView(themePreviewCaption)
        val themeSwatchPalettes = listOf(
            intArrayOf(0xFF805BEA.toInt(), 0xFFC4B5FD.toInt(), 0xFF17132B.toInt(), 0xFFB05BCE.toInt()),
            intArrayOf(0xFF1E789E.toInt(), 0xFF8BDCF5.toInt(), 0xFF0D2C40.toInt(), 0xFF3B9CCB.toInt()),
            intArrayOf(0xFFB64E8C.toInt(), 0xFFFFB5D9.toInt(), 0xFF32152D.toInt(), 0xFFD65B9D.toInt()),
            intArrayOf(0xFF25845F.toInt(), 0xFF9CEBC7.toInt(), 0xFF0D3025.toInt(), 0xFF35A879.toInt()),
            intArrayOf(0xFF555B66.toInt(), 0xFFD8D8E5.toInt(), 0xFF1B1D22.toInt(), 0xFF8D929D.toInt()),
            intArrayOf(0xFF334155.toInt(), 0xFFE2E8F0.toInt(), 0xFF111722.toInt(), 0xFF8796A8.toInt()),
            intArrayOf(0xFF303030.toInt(), 0xFFFFFFFF.toInt(), 0xFF050505.toInt(), 0xFFB8B8B8.toInt()),
            intArrayOf(0xFFE47A42.toInt(), 0xFFFFC49A.toInt(), 0xFF3B1C10.toInt(), 0xFFE47A42.toInt()),
            intArrayOf(0xFF7A4BE0.toInt(), 0xFFDCB8FF.toInt(), 0xFF21103B.toInt(), 0xFF00D5FF.toInt()),
            intArrayOf(0xFF4AABC9.toInt(), 0xFFBDEEFF.toInt(), 0xFF102B3B.toInt(), 0xFF4AABC9.toInt()),
            intArrayOf(0xFFD64C7D.toInt(), 0xFFFFC0D6.toInt(), 0xFF3B1024.toInt(), 0xFFD64C7D.toInt()),
            intArrayOf(0xFF8A65C7.toInt(), 0xFFE0C8FF.toInt(), 0xFF211735.toInt(), 0xFFB18AE8.toInt()),
            intArrayOf(0xFFC28A35.toInt(), 0xFFFFE0A3.toInt(), 0xFF34240D.toInt(), 0xFFE5AD4E.toInt()),
            intArrayOf(0xFF278D79.toInt(), 0xFF9DEBD8.toInt(), 0xFF0D302A.toInt(), 0xFF42B99D.toInt()),
            intArrayOf(0xFFB83B4C.toInt(), 0xFFFFB5BC.toInt(), 0xFF35131A.toInt(), 0xFFE45B6B.toInt()),
            intArrayOf(0xFFAA8154.toInt(), 0xFFE9D0AE.toInt(), 0xFF302317.toInt(), 0xFFC39A6B.toInt()),
            intArrayOf(0xFF607D9B.toInt(), 0xFFDCE8F5.toInt(), 0xFF1A2633.toInt(), 0xFF8FAAC8.toInt())
        )
        fun renderThemePreview(index: Int) {
            themeSwatches.removeAllViews()
            themeSwatchPalettes[index.coerceIn(0, themeSwatchPalettes.lastIndex)].forEach { color ->
                themeSwatches.addView(View(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(color)
                        setStroke(dp(1), 0x66FFFFFF)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(27), dp(27)).apply { marginEnd = dp(9) }
                })
            }
        }
        renderThemePreview(appThemeSpinner.selectedItemPosition)
        appThemeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                renderThemePreview(position)
            }
        }
        content.addView(themePreview)

        val widgetThemeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, widgetThemes)
            setSelection(prefs.getInt(KEY_WIDGET_THEME, 0).coerceIn(0, widgetThemes.lastIndex))
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        content.addView(TextView(this).apply {
            text = "Тема виджета"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(12), 0, dp(5))
        })
        content.addView(widgetThemeSpinner)

        fun settingSwitch(label: String, key: String, default: Boolean): Switch {
            return Switch(this).apply {
                text = label
                textSize = 13f
                setTextColor(Color.WHITE)
                isChecked = prefs.getBoolean(key, default)
                setPadding(0, dp(7), 0, dp(7))
                content.addView(this)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(key, checked).apply()
                    when (key) {
                        ReminderScheduler.KEY_ENABLED,
                        ReminderScheduler.KEY_SOUND,
                        ReminderScheduler.KEY_VIBRATION,
                        ReminderScheduler.KEY_BYPASS_DND -> ReminderScheduler.scheduleUpcoming(this@MainActivity)
                        KEY_WIDGET_ROOMS,
                        KEY_WIDGET_HOMEWORK -> ScheduleWidgetProvider.refreshAll(this@MainActivity)
                        KEY_COMPACT,
                        KEY_APP_ROOMS -> renderLessons()
                        KEY_ANIMATIONS -> {
                            if (checked) {
                                appRoot?.let { startAmbientAnimation(it) }
                                heroStatusCardView?.let { startHeroPulse(it) }
                                startCardMotionAnimations()
                            } else {
                                ambientAnimator?.cancel()
                                heroPulseAnimator?.cancel()
                                stopCardMotionAnimations()
                            }
                        }
                        KEY_HAPTICS -> appRoot?.let { updateHapticsInTree(it, checked) }
                    }
                }
            }
        }

        section("НАПОМИНАНИЯ ОБ УРОКАХ")
        val reminderEnabled = settingSwitch("Уведомлять перед каждым уроком", ReminderScheduler.KEY_ENABLED, true)
        val reminderOptions = listOf("За 1 минуту", "За 2 минуты", "За 3 минуты", "За 4 минуты", "За 5 минут", "За 10 минут", "За 15 минут", "За 20 минут", "За 30 минут")
        val reminderValues = listOf(1, 2, 3, 4, 5, 10, 15, 20, 30)
        val reminderSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, reminderOptions)
            setSelection(reminderValues.indexOf(prefs.getInt(ReminderScheduler.KEY_MINUTES, 4)).coerceAtLeast(0))
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        content.addView(TextView(this).apply {
            text = "Когда присылать уведомление"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(5), 0, dp(5))
        })
        content.addView(reminderSpinner)
        val reminderSound = settingSwitch("Звук напоминания", ReminderScheduler.KEY_SOUND, true)
        val reminderVibration = settingSwitch("Вибрация напоминания", ReminderScheduler.KEY_VIBRATION, true)
        val reminderDnd = settingSwitch("Разрешить звук в режиме «Не беспокоить»", ReminderScheduler.KEY_BYPASS_DND, true)

        val notificationPermissionButton = Button(this).apply {
            text = "Разрешить уведомления"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
                } else {
                    Toast.makeText(this@MainActivity, "Уведомления уже разрешены", Toast.LENGTH_SHORT).show()
                }
            }
        }
        content.addView(notificationPermissionButton)
        val exactAlarmButton = Button(this).apply {
            text = "Разрешить точное время напоминаний"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ReminderScheduler.canUseExactAlarms(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                } else {
                    Toast.makeText(this@MainActivity, "Точные напоминания разрешены", Toast.LENGTH_SHORT).show()
                }
            }
        }
        content.addView(exactAlarmButton)
        val dndButton = Button(this).apply {
            text = "Разрешить обход режима «Не беспокоить»"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !ReminderScheduler.hasDndAccess(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                } else {
                    Toast.makeText(this@MainActivity, "Доступ уже разрешён", Toast.LENGTH_SHORT).show()
                }
            }
        }
        content.addView(dndButton)
        content.addView(TextView(this).apply {
            text = "Android отдельно спрашивает разрешения. Обход «Не беспокоить» работает только после системного допуска; громкость будильника телефона всё равно управляется самим телефоном."
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(8))
        })

        section("ДОМАШНИЕ ЗАДАНИЯ")
        val hideCompletedHomework = settingSwitch("Скрывать выполненные задания", KEY_HOMEWORK_HIDE_DONE, false)
        val confirmHomeworkDelete = settingSwitch("Подтверждать удаление задания", KEY_HOMEWORK_CONFIRM_DELETE, true)
        val showHomeworkLessonTime = settingSwitch("Показывать время урока в разделе ДЗ", KEY_HOMEWORK_SHOW_TIME, true)

        section("ПОВЕДЕНИЕ")
        val animations = settingSwitch("Анимации и живой фон", KEY_ANIMATIONS, true)
        val floatingCards = settingSwitch("Плавное движение карточек", KEY_CARD_FLOAT, true)
        val pressAnimations = settingSwitch("Анимация нажатий", KEY_PRESS_ANIMATIONS, true)
        val animationSpeedLabels = listOf("Медленно и плавно", "Обычно", "Быстро")
        val animationSpeedValues = listOf(0, 1, 2)
        val animationSpeedSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, animationSpeedLabels)
            setSelection(prefs.getInt(KEY_ANIMATION_SPEED, 1).coerceIn(0, 2))
            background = glassBox("#8A252244", "#99100F20", "#667F78B8", 12)
        }
        content.addView(TextView(this).apply {
            text = "Скорость всех фоновых анимаций"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(5), 0, dp(5))
        })
        content.addView(animationSpeedSpinner)
        val showStreak = settingSwitch("Показывать серию учебных дней", KEY_SHOW_STREAK, true)
        val showHomeworkSummary = settingSwitch("Показывать сводку ДЗ на главном экране", KEY_SHOW_HOMEWORK_SUMMARY, true)
        val showNextLesson = settingSwitch("Показывать карточку следующего урока", KEY_SHOW_NEXT_LESSON, true)
        val showBreakProgress = settingSwitch("Показывать прогресс перемены", KEY_SHOW_BREAK_PROGRESS, true)
        val showAvatar = settingSwitch("Показывать аватар в шапке", KEY_SHOW_AVATAR, true)
        val showLessonStatus = settingSwitch("Показывать статус урока", KEY_SHOW_LESSON_STATUS, true)
        val showLessonProgress = settingSwitch("Показывать полоску прогресса урока", KEY_SHOW_LESSON_PROGRESS, true)
        val collapseHomeworkDetails = settingSwitch("Сворачивать блок ДЗ при открытии дня", KEY_COLLAPSE_HOMEWORK_DETAILS, false)
        val rooms = settingSwitch("Показывать кабинеты в виджете", KEY_WIDGET_ROOMS, true)
        val homework = settingSwitch("Показывать счётчик ДЗ в виджете", KEY_WIDGET_HOMEWORK, true)
        val haptics = settingSwitch("Виброотклик при нажатиях", KEY_HAPTICS, true)
        val startToday = settingSwitch("При запуске сразу показывать сегодняшний день", KEY_START_TODAY, false)
        val keepScreenOn = settingSwitch("Не выключать экран при открытом расписании", KEY_KEEP_SCREEN_ON, false).apply {
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, checked).apply()
                if (checked) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        section("ВИД И УДОБСТВО")
        val compact = settingSwitch("Компактные карточки уроков", KEY_COMPACT, false)
        val appRooms = settingSwitch("Показывать кабинеты в карточках приложения", KEY_APP_ROOMS, true)
        val showWeeklyDashboard = settingSwitch("Показывать статистику недели", KEY_SHOW_WEEKLY_DASHBOARD, true)
        val showLessonNumber = settingSwitch("Показывать номера уроков", KEY_SHOW_LESSON_NUMBER, true)
        val showLessonTime = settingSwitch("Показывать время каждого урока", KEY_SHOW_LESSON_TIME, true)
        val highlightCurrentLesson = settingSwitch("Ярко выделять текущий урок", KEY_HIGHLIGHT_ACTIVE_LESSON, true)

        // Единая отделка системных контролов: настройки выглядят частью приложения,
        // а не набором стандартных Android-кнопок.
        fun polishSettingsTree(view: View) {
            if (view is Button) {
                view.isAllCaps = false
                view.textSize = 12f
                view.setTypeface(view.typeface, Typeface.BOLD)
                view.setTextColor(Color.parseColor("#F5F0FF"))
                view.background = glassBox("#A83B397A", "#C0161C36", "#887F78B8", 14)
                view.minHeight = dp(44)
                view.setPadding(dp(12), dp(9), dp(12), dp(9))
                view.elevation = dp(2).toFloat()
            } else if (view is Switch) {
                view.textSize = 12f
                view.setTextColor(Color.parseColor("#EEE9FF"))
                view.minHeight = dp(44)
                view.setPadding(dp(2), dp(8), dp(2), dp(8))
            } else if (view is TextView && view !is EditText) {
                if (view.textSize <= 12f && view.currentTextColor == Color.LTGRAY) {
                    view.setTextColor(Color.parseColor("#BEB8D4"))
                }
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) polishSettingsTree(view.getChildAt(index))
            }
        }
        polishSettingsTree(content)

        val settingsScroll = ScrollView(this).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(dp(4), dp(2), dp(4), dp(8))
            addView(content)
        }
        val settingsDialog = AlertDialog.Builder(this)
            .setTitle("⚙  Настройки Schedule 5В")
            .setView(settingsScroll)
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Сбросить") { _, _ ->
                prefs.edit().remove(KEY_APP_THEME).remove(KEY_WIDGET_THEME)
                    .remove(KEY_ANIMATIONS).remove(KEY_WIDGET_ROOMS).remove(KEY_WIDGET_HOMEWORK)
                    .remove(KEY_HAPTICS).remove(KEY_COMPACT).remove(KEY_APP_ROOMS).remove(KEY_KEEP_SCREEN_ON).remove(KEY_START_TODAY)
                    .remove(KEY_HOMEWORK_HIDE_DONE).remove(KEY_HOMEWORK_CONFIRM_DELETE).remove(KEY_HOMEWORK_SHOW_TIME)
                    .remove(KEY_SHOW_STREAK).remove(KEY_SHOW_HOMEWORK_SUMMARY).remove(KEY_SHOW_NEXT_LESSON)
                    .remove(KEY_SHOW_BREAK_PROGRESS).remove(KEY_SHOW_AVATAR)
                    .remove(KEY_CARD_FLOAT).remove(KEY_PRESS_ANIMATIONS).remove(KEY_ANIMATION_SPEED)
                    .remove(KEY_SHOW_LESSON_STATUS).remove(KEY_SHOW_LESSON_PROGRESS).remove(KEY_COLLAPSE_HOMEWORK_DETAILS)
                    .remove(KEY_SHOW_WEEKLY_DASHBOARD).remove(KEY_SHOW_LESSON_NUMBER).remove(KEY_SHOW_LESSON_TIME)
                    .remove(KEY_GLASS_STRENGTH).remove(KEY_CORNER_STYLE).remove(KEY_HIGHLIGHT_ACTIVE_LESSON)
                    .remove(ReminderScheduler.KEY_ENABLED).remove(ReminderScheduler.KEY_MINUTES)
                    .remove(ReminderScheduler.KEY_SOUND).remove(ReminderScheduler.KEY_VIBRATION)
                    .remove(ReminderScheduler.KEY_BYPASS_DND).apply()
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                ScheduleWidgetProvider.refreshAll(this)
                recreate()
            }
            .setPositiveButton("Сохранить") { _, _ ->
                prefs.edit()
                    .putInt(KEY_APP_THEME, appThemeSpinner.selectedItemPosition)
                    .putInt(KEY_GLASS_STRENGTH, glassStrengthSpinner.selectedItemPosition)
                    .putInt(KEY_CORNER_STYLE, cornerStyleSpinner.selectedItemPosition)
                    .putBoolean(KEY_HIGHLIGHT_ACTIVE_LESSON, highlightCurrentLesson.isChecked)
                    .putInt(KEY_WIDGET_THEME, widgetThemeSpinner.selectedItemPosition)
                    .putBoolean(KEY_ANIMATIONS, animations.isChecked)
                    .putBoolean(KEY_WIDGET_ROOMS, rooms.isChecked)
                    .putBoolean(KEY_WIDGET_HOMEWORK, homework.isChecked)
                    .putBoolean(KEY_HAPTICS, haptics.isChecked)
                    .putBoolean(KEY_KEEP_SCREEN_ON, keepScreenOn.isChecked)
                    .putBoolean(KEY_START_TODAY, startToday.isChecked)
                    .putBoolean(KEY_COMPACT, compact.isChecked)
                    .putBoolean(KEY_APP_ROOMS, appRooms.isChecked)
                    .putBoolean(KEY_HOMEWORK_HIDE_DONE, hideCompletedHomework.isChecked)
                    .putBoolean(KEY_HOMEWORK_CONFIRM_DELETE, confirmHomeworkDelete.isChecked)
                    .putBoolean(KEY_HOMEWORK_SHOW_TIME, showHomeworkLessonTime.isChecked)
                    .putBoolean(KEY_SHOW_STREAK, showStreak.isChecked)
                    .putBoolean(KEY_SHOW_HOMEWORK_SUMMARY, showHomeworkSummary.isChecked)
                    .putBoolean(KEY_SHOW_NEXT_LESSON, showNextLesson.isChecked)
                    .putBoolean(KEY_SHOW_BREAK_PROGRESS, showBreakProgress.isChecked)
                    .putBoolean(KEY_SHOW_AVATAR, showAvatar.isChecked)
                    .putBoolean(KEY_CARD_FLOAT, floatingCards.isChecked)
                    .putBoolean(KEY_PRESS_ANIMATIONS, pressAnimations.isChecked)
                    .putInt(KEY_ANIMATION_SPEED, animationSpeedValues[animationSpeedSpinner.selectedItemPosition])
                    .putBoolean(KEY_SHOW_LESSON_STATUS, showLessonStatus.isChecked)
                    .putBoolean(KEY_SHOW_LESSON_PROGRESS, showLessonProgress.isChecked)
                    .putBoolean(KEY_COLLAPSE_HOMEWORK_DETAILS, collapseHomeworkDetails.isChecked)
                    .putBoolean(KEY_SHOW_WEEKLY_DASHBOARD, showWeeklyDashboard.isChecked)
                    .putBoolean(KEY_SHOW_LESSON_NUMBER, showLessonNumber.isChecked)
                    .putBoolean(KEY_SHOW_LESSON_TIME, showLessonTime.isChecked)
                    .putBoolean(ReminderScheduler.KEY_ENABLED, reminderEnabled.isChecked)
                    .putInt(ReminderScheduler.KEY_MINUTES, reminderValues[reminderSpinner.selectedItemPosition])
                    .putBoolean(ReminderScheduler.KEY_SOUND, reminderSound.isChecked)
                    .putBoolean(ReminderScheduler.KEY_VIBRATION, reminderVibration.isChecked)
                    .putBoolean(ReminderScheduler.KEY_BYPASS_DND, reminderDnd.isChecked)
                    .apply()
                if (reminderEnabled.isChecked && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
                }
                ReminderScheduler.scheduleUpcoming(this)
                ScheduleWidgetProvider.refreshAll(this)
                recreate()
                Toast.makeText(this, "Настройки сохранены", Toast.LENGTH_SHORT).show()
            }
            .show()
        settingsDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        settingsDialog.window?.setDimAmount(0.62f)
        settingsDialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.86f).toInt()
        )
        settingsScroll.alpha = 0f
        settingsScroll.translationY = dp(14).toFloat()
        settingsScroll.animate().alpha(1f).translationY(0f).setDuration(260L)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    }

    companion object {
        const val EXTRA_START_FOCUS = "com.example.schedule5v.EXTRA_START_FOCUS"
        const val KEY_APP_THEME = "settings_app_theme"
        const val KEY_WIDGET_THEME = "settings_widget_theme"
        const val KEY_ANIMATIONS = "settings_animations"
        const val KEY_WIDGET_ROOMS = "settings_widget_rooms"
        const val KEY_WIDGET_HOMEWORK = "settings_widget_homework"
        const val KEY_HAPTICS = "settings_haptics"
        const val KEY_KEEP_SCREEN_ON = "settings_keep_screen_on"
        const val KEY_START_TODAY = "settings_start_today"
        const val KEY_COMPACT = "settings_compact"
        const val KEY_APP_ROOMS = "settings_app_rooms"
        const val KEY_HOMEWORK_HIDE_DONE = "settings_homework_hide_done"
        const val KEY_HOMEWORK_CONFIRM_DELETE = "settings_homework_confirm_delete"
        const val KEY_HOMEWORK_SHOW_TIME = "settings_homework_show_time"
        const val KEY_SHOW_STREAK = "settings_show_streak"
        const val KEY_SHOW_HOMEWORK_SUMMARY = "settings_show_homework_summary"
        const val KEY_SHOW_NEXT_LESSON = "settings_show_next_lesson"
        const val KEY_SHOW_BREAK_PROGRESS = "settings_show_break_progress"
        const val KEY_SHOW_AVATAR = "settings_show_avatar"
        const val KEY_CARD_FLOAT = "settings_card_float"
        const val KEY_PRESS_ANIMATIONS = "settings_press_animations"
        const val KEY_ANIMATION_SPEED = "settings_animation_speed"
        const val KEY_SHOW_LESSON_STATUS = "settings_show_lesson_status"
        const val KEY_SHOW_LESSON_PROGRESS = "settings_show_lesson_progress"
        const val KEY_COLLAPSE_HOMEWORK_DETAILS = "settings_collapse_homework_details"
        const val KEY_SHOW_WEEKLY_DASHBOARD = "settings_show_weekly_dashboard"
        const val KEY_SHOW_LESSON_NUMBER = "settings_show_lesson_number"
        const val KEY_SHOW_LESSON_TIME = "settings_show_lesson_time"
        const val KEY_GLASS_STRENGTH = "settings_glass_strength"
        const val KEY_CORNER_STYLE = "settings_corner_style"
        const val KEY_HIGHLIGHT_ACTIVE_LESSON = "settings_highlight_active_lesson"
    }

    private fun applyPersonalizationSettings() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        streakTv?.visibility = if (prefs.getBoolean(KEY_SHOW_STREAK, true)) View.VISIBLE else View.GONE
        homeworkSummaryTv?.visibility = if (prefs.getBoolean(KEY_SHOW_HOMEWORK_SUMMARY, true)) View.VISIBLE else View.GONE
        nextLessonTitleTv?.visibility = if (prefs.getBoolean(KEY_SHOW_NEXT_LESSON, true)) View.VISIBLE else View.GONE
        nextLessonInfoTv?.visibility = if (prefs.getBoolean(KEY_SHOW_NEXT_LESSON, true)) View.VISIBLE else View.GONE
        breakProgressBar?.visibility = if (prefs.getBoolean(KEY_SHOW_BREAK_PROGRESS, true)) View.VISIBLE else View.GONE
        avatarView?.visibility = if (prefs.getBoolean(KEY_SHOW_AVATAR, true)) View.VISIBLE else View.GONE
        weeklyDashboardView?.visibility = if (prefs.getBoolean(KEY_SHOW_WEEKLY_DASHBOARD, true)) View.VISIBLE else View.GONE
    }

    private fun dp(value: Int): Int {
        val density = resources?.displayMetrics?.density ?: 1f
        return (value * density).toInt()
    }
}
