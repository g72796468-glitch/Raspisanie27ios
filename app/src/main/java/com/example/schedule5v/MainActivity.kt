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
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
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
import android.widget.FrameLayout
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
import android.widget.SeekBar
import java.util.Calendar

class MainActivity : Activity() {

    private var selectedDay = Calendar.MONDAY
    private var selectedDate: Calendar = Calendar.getInstance()
    private var pendingWidgetLessonNumber: Int? = null
    private var hasResumedOnce = false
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
    private var ambientAnimator: ValueAnimator? = null
    private var heroPulseAnimator: ValueAnimator? = null
    private var heroPulseActive = false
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
    private var dayProgressSegmentsContainer: LinearLayout? = null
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

        try {
            if (savedInstanceState != null) {
                selectedDay = savedInstanceState.getInt("selected_day", ScheduleData.getDefaultDisplayDay())
                selectedDate = Calendar.getInstance().apply {
                    timeInMillis = savedInstanceState.getLong("selected_date", System.currentTimeMillis())
                }
                // A stale activity snapshot must not reopen a timetable a week ahead.
                // Keep deliberate dates selected through the widget, but repair restored UI state.
                val latestAllowedDate = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_MONTH, 6)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                if (selectedDate.after(latestAllowedDate)) {
                    selectedDay = ScheduleData.getDefaultDisplayDay()
                    selectedDate = ScheduleData.dateForNextOccurrence(selectedDay)
                } else {
                    selectedDay = selectedDate.get(Calendar.DAY_OF_WEEK)
                }
            } else {
                selectedDay = intent.getIntExtra(ScheduleWidgetProvider.EXTRA_OPEN_DAY, ScheduleData.getDefaultDisplayDay())
                selectedDate = if (intent.hasExtra(ScheduleWidgetProvider.EXTRA_OPEN_DATE)) {
                    Calendar.getInstance().apply {
                        timeInMillis = intent.getLongExtra(ScheduleWidgetProvider.EXTRA_OPEN_DATE, System.currentTimeMillis())
                    }
                } else {
                    ScheduleData.dateForNextOccurrence(selectedDay)
                }
            }
            pendingWidgetLessonNumber = intent.getIntExtra(ScheduleWidgetProvider.EXTRA_OPEN_LESSON_NUMBER, -1)
                .takeIf { it > 0 }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = null // Let the fixed cinematic backdrop show through the scrolling content.
                // Extra scroll tail keeps the last lesson controls above the fixed glass dock.
                setPadding(dp(14), dp(22), dp(14), dp(104))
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
                textSize = 18f
                maxLines = 1
                isSingleLine = true
                ellipsize = android.text.TextUtils.TruncateAt.END
                includeFontPadding = false
                letterSpacing = -0.025f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            ScheduleData.migrateLegacyHomework(prefs)
            val depText = ScheduleData.formatMinutes(ScheduleData.getDepartureMinutes(prefs))

            departureBtn = Button(this).apply {
                text = "↗ Выход $depText"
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
            val avatarFrame = FrameLayout(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.parseColor("#E4C8FF"), Color.parseColor("#8066E8"), Color.parseColor("#4C3C9C"))
                ).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(1), Color.parseColor("#E6D8FF"))
                }
                elevation = dp(8).toFloat()
                layoutParams = LinearLayout.LayoutParams(dp(54), dp(54)).apply {
                    marginEnd = dp(11)
                }
                setPadding(dp(3), dp(3), dp(3), dp(3))
                clipToOutline = true
            }
            avatarView = ImageView(this).apply {
                setImageResource(R.drawable.schedule_avatar)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#342A5D"))
                    setStroke(dp(1), Color.parseColor("#E6D8FF"))
                }
                clipToOutline = true
                contentDescription = "Открыть профиль 5В"
                elevation = dp(5).toFloat()
                layoutParams = FrameLayout.LayoutParams(dp(46), dp(46), Gravity.CENTER)
                setOnClickListener { showProfileDialog() }
                addPressAnimation(this)
            }
            avatarFrame.addView(avatarView)
            val titleColumn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            titleColumn.addView(titleTv)
            titleColumn.addView(TextView(this).apply {
                text = "ЭЛЕКТРОННЫЙ ДНЕВНИК  ·  5В"
                setTextColor(Color.parseColor("#B9A8EA"))
                textSize = 8f
                letterSpacing = 0.095f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(3), 0, 0)
                maxLines = 1
            })
            if (prefs.getBoolean(KEY_SHOW_HEADER_AVATAR, true)) topRow.addView(avatarFrame)
            topRow.addView(titleColumn)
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
                textSize = 14f
                letterSpacing = 0.015f
                setTypeface(typeface, Typeface.BOLD)
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            timelineRemainingTv = TextView(this).apply {
                text = ""
                setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(9), dp(5), dp(9), dp(5))
                background = glassBox("#553C3470", "#44201B3C", "#667F72B8", 12)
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
                progressDrawable = progressDrawable(FiveVDesign.ACCENT, "#35304F", 8)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(9)
                ).apply { topMargin = dp(13) }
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            breakRemainingTv = TextView(this).apply {
                text = "По расписанию"
                setTextColor(Color.parseColor(FiveVDesign.ACCENT_SOFT))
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
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(6)
                ).apply { topMargin = dp(8) }
            }
            heroStatusCard.addView(breakProgressBar)

            nextLessonTitleTv = TextView(this).apply {
                text = "СЛЕДУЮЩЕЕ СОБЫТИЕ  ·  ДАЛЬШЕ"
                setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                textSize = 10f
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.10f
                setPadding(0, dp(14), 0, dp(7))
            }
            nextLessonInfoTv = TextView(this).apply {
                text = "Загружаем расписание..."
                setTextColor(Color.parseColor("#F4F0FF"))
                textSize = 14f
                setLineSpacing(dp(3).toFloat(), 1.02f)
                background = glassBox("#663E356F", "#55201C3B", "#667F72B8", 15)
                setPadding(dp(12), dp(10), dp(12), dp(10))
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
            fun actionSectionLabel(title: String): TextView = TextView(this).apply {
                text = title
                setTextColor(Color.parseColor("#AFA0D9"))
                textSize = 9f
                letterSpacing = 0.13f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(3), dp(3), 0, dp(6))
            }

            fun quickAction(label: String, onClick: () -> Unit): TextView =
                TextView(this).apply {
                    text = label
                    gravity = Gravity.CENTER
                    textSize = 11f
                    maxLines = 2
                    includeFontPadding = false
                    letterSpacing = 0.005f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.parseColor("#F2EDFF"))
                    background = glassBox("#B83C3567", "#D0161830", "#997F72C8", 18)
                    setPadding(dp(8), dp(11), dp(8), dp(11))
                    layoutParams = LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                        marginEnd = dp(7)
                    }
                    elevation = dp(3).toFloat()
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { onClick() }
                    addPressAnimation(this)
                }

            fun actionRow(first: TextView, second: TextView): LinearLayout =
                LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(first)
                    addView(second)
                }

            // Study shortcuts live beside the homework summary instead of being buried in one button cluster.
            val studyActions = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8); bottomMargin = dp(4) }
            }
            studyActions.addView(actionSectionLabel("УЧЁБА И ДОМАШНИЕ ЗАДАНИЯ"))
            studyActions.addView(actionRow(
                quickAction("＋ Добавить ДЗ", ::showQuickHomeworkDialog),
                quickAction("⚡ Список ДЗ", ::showHomeworkSprintDialog)
            ))
            val studySecondRow = actionRow(
                quickAction("📚 ГДЗ", ::showGdzDialog),
                quickAction("🗓 Контрольные") { startActivity(Intent(this, TestsPlannerActivity::class.java)) }
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(7) }
            }
            studyActions.addView(studySecondRow)

            root.addView(studyActions)
            animateEntrance(studyActions, 285L, 12)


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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            }
            dashboardHeader.addView(dashboardProgressTv)
            dashboard.addView(dashboardHeader)
            dashboard.addView(TextView(this).apply {
                text = "Выполнено среди всех записанных домашних заданий"
                setTextColor(Color.parseColor("#AFA7C9"))
                textSize = 9f
                setPadding(0, dp(3), 0, 0)
                maxLines = 1
            })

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
            dashboardHomeworkTv = metricTile("АКТИВНЫХ ДЗ", FiveVDesign.TEXT_SECONDARY) {}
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
            root.addView(dashboard)
            animateEntrance(dashboard, 300L, 16)
            addPressAnimation(dashboard)

            val dayProgressCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassBox("#A5222D49", "#B9101429", "#7776A68E", 17)
                setPadding(dp(12), dp(9), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            dayProgressCard.addView(TextView(this).apply {
                text = "ПРОГРЕСС УРОКОВ · ЗЕЛЁНЫЙ = ПРОЙДЕН"
                setTextColor(Color.parseColor("#BFC8D8"))
                textSize = 9f
                letterSpacing = 0.07f
                setTypeface(typeface, Typeface.BOLD)
            })
            dayProgressSegmentsContainer = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                contentDescription = "Прогресс уроков: зелёный — пройденный урок, голубой — прогресс перемены"
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(9)
                ).apply { topMargin = dp(8) }
            }
            dayProgressCard.addView(dayProgressSegmentsContainer)
            root.addView(dayProgressCard)
            animateEntrance(dayProgressCard, 330L, 10)
            
            // One calm action surface replaces two competing section headers/cards.
            // Every existing shortcut stays available; only the visual grouping changes.
            val actionPanel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassBox("#A82C2948", "#B512152B", "#667F78B8", 19)
                setPadding(dp(10), dp(9), dp(10), dp(9))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8); bottomMargin = dp(4) }
            }
            actionPanel.addView(TextView(this).apply {
                text = "БЫСТРЫЕ ДЕЙСТВИЯ"
                setTextColor(Color.parseColor("#BFC8D8"))
                textSize = 9f
                letterSpacing = 0.09f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(3), 0, 0, dp(5))
            })
            val smartRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(quickAction("📊 Статистика", ::showWeeklyStatsDialog))
                addView(quickAction("⏱ Фокус", ::showFocusTimerDialog))
                addView(quickAction("📋 Копировать", ::copySelectedDaySchedule))
            }
            actionPanel.addView(smartRow)
            val quickRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(quickAction("📝 Заметка", ::showDayNoteDialog))
                addView(quickAction("🎒 Рюкзак", ::showBagChecklistDialog))
                addView(quickAction("↗ Поделиться", ::shareSelectedDaySchedule))
            }
            actionPanel.addView(quickRow)
            root.addView(actionPanel)
            animateEntrance(actionPanel, 360L, 10)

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
            
            val quickActions = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(5); bottomMargin = dp(7) }
            }
            quickActions.addView(actionSectionLabel("ДЛЯ ВЫБРАННОГО ДНЯ"))
            val quickRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(quickAction("📝 Заметка", ::showDayNoteDialog))
                addView(quickAction("🎒 Рюкзак", ::showBagChecklistDialog))
                addView(quickAction("↗ Поделиться", ::shareSelectedDaySchedule))
            }
            quickActions.addView(quickRow)
            root.addView(quickActions)
            animateEntrance(quickActions, 455L, 10)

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

            // Keep the lesson cards in the same outer page scroller.
            // A nested ScrollView with WRAP_CONTENT can intercept vertical gestures
            // and make the tab/header area appear frozen on some launchers/devices.
            lessonsContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            root.addView(lessonsContainer)

            appRoot = root
            val lightAppTheme = prefs.getInt(KEY_APP_THEME, 0) == 7
            val screenRoot = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = createAppBackdrop(lightAppTheme)
            }
            val pageScroll = ScrollView(this).apply {
                isFillViewport = true
                isVerticalScrollBarEnabled = false
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
                addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            screenRoot.addView(pageScroll)

            val bottomNav = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = if (lightAppTheme) {
                    glassBox("#E8FFFFFF", "#DDE9ECF7", "#BBD0D5E8", 22)
                } else {
                    glassBox("#B52D294B", "#D0161830", "#887F78B8", 22)
                }
                elevation = dp(7).toFloat()
                setPadding(dp(6), dp(5), dp(6), dp(5))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(70)).apply {
                    topMargin = dp(4)
                    // Keep the dock clear of Android's gesture/navigation area.
                    bottomMargin = dp(12)
                }
            }
            fun bottomItem(title: String, selected: Boolean = false, action: () -> Unit): TextView =
                TextView(this).apply {
                    text = title
                    gravity = Gravity.CENTER
                    textSize = 9f
                    includeFontPadding = false
                    setLineSpacing(0f, 0.92f)
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(if (selected) Color.WHITE else if (lightAppTheme) Color.parseColor("#626A84") else Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                    background = if (selected) {
                        if (lightAppTheme) glassBox("#C85F55B8", "#D04B4697", "#BDA59EFF", 15)
                        else glassBox("#B83B397A", "#C0161C36", "#88C4B5FF", 15)
                    } else null
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                    setOnClickListener { action() }
                    addPressAnimation(this)
                }
            bottomNav.addView(bottomItem("▦\nРасписание", true) { pageScroll.smoothScrollTo(0, 0) })
            bottomNav.addView(bottomItem("▦\nКалендарь") {
                UiMotion.open(this@MainActivity, Intent(this@MainActivity, CalendarActivity::class.java))
            })
            bottomNav.addView(bottomItem("✦\nДЗ") {
                UiMotion.open(this@MainActivity, Intent(this@MainActivity, HomeworkActivity::class.java))
            })
            bottomNav.addView(TextView(this).apply {
                text = "＋"
                gravity = Gravity.CENTER
                textSize = 27f
                setTextColor(Color.WHITE)
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.parseColor("#9B72F5"), Color.parseColor("#C15BD2"))).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(1), Color.parseColor("#BBD8CCFF"))
                }
                elevation = dp(5).toFloat()
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                    marginStart = dp(3); marginEnd = dp(3)
                }
                contentDescription = "Быстро добавить"
                setOnClickListener { showQuickAddMenu() }
                addPressAnimation(this)
            })
            bottomNav.addView(bottomItem("✦\nДневник") {
                UiMotion.open(this@MainActivity, Intent(this@MainActivity, ElectronicDiaryActivity::class.java))
            })
            screenRoot.addView(bottomNav)
            setContentView(screenRoot)
            // Give the floating glass dock the same spring motion language as the cards.
            UiMotion.enter(bottomNav, 180L, 10, 460L)
            applySystemBarTheme()
            applyThemeToViewTree(root)
            startAmbientAnimation(screenRoot)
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



    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_day", selectedDay)
        outState.putLong("selected_date", selectedDate.timeInMillis)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (hasResumedOnce) {
            // Re-read homework, completion flags and notes after returning from child screens.
            renderLessons()
            updateHomeworkSummary()
        } else {
            hasResumedOnce = true
        }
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
        if (requestCode == REQUEST_WALLPAPER && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                // Copy the chosen image into app-private storage. Some gallery providers
                // return temporary/non-persistable URIs, which otherwise break after restart.
                val wallpaperFile = java.io.File(filesDir, "custom_wallpaper_image")
                val tempFile = java.io.File(filesDir, "custom_wallpaper_image.tmp")
                contentResolver.openInputStream(uri)?.use { input ->
                    java.io.FileOutputStream(tempFile).use { output -> input.copyTo(output); output.fd.sync() }
                } ?: throw IllegalStateException("Не удалось открыть выбранное фото")
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    tempFile.delete()
                    throw IllegalStateException("Выбранный файл не является изображением")
                }
                if (wallpaperFile.exists()) wallpaperFile.delete()
                if (!tempFile.renameTo(wallpaperFile)) {
                    tempFile.delete()
                    throw IllegalStateException("Не удалось сохранить изображение")
                }
                val savedUri = Uri.fromFile(wallpaperFile)
                getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putString(KEY_CUSTOM_WALLPAPER, savedUri.toString()).apply()
                recreate()
            } catch (_: Exception) {
                Toast.makeText(this, "Не удалось сохранить фото. Попробуй выбрать другое изображение.", Toast.LENGTH_LONG).show()
            }
            return
        }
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
        heroPulseActive = false
        heroStatusCardView?.apply { scaleX = 1f; scaleY = 1f }
        avatarPulseAnimator?.cancel()
        avatarPulseAnimator = null
        stopCardMotionAnimations()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_START_FOCUS, false)) {
            intent.removeExtra(EXTRA_START_FOCUS)
            handler.postDelayed({ if (!isFinishing) showFocusTimerDialog() }, 350L)
        }
        if (intent.hasExtra(ScheduleWidgetProvider.EXTRA_OPEN_DAY)) {
            pendingWidgetLessonNumber = intent.getIntExtra(ScheduleWidgetProvider.EXTRA_OPEN_LESSON_NUMBER, -1).takeIf { it > 0 }
            val requestedDay = intent.getIntExtra(ScheduleWidgetProvider.EXTRA_OPEN_DAY, selectedDay)
            if (requestedDay in days) {
                selectedDay = requestedDay
                selectedDate = if (intent.hasExtra(ScheduleWidgetProvider.EXTRA_OPEN_DATE)) {
                    Calendar.getInstance().apply {
                        timeInMillis = intent.getLongExtra(ScheduleWidgetProvider.EXTRA_OPEN_DATE, System.currentTimeMillis())
                    }
                } else {
                    ScheduleData.dateForNextOccurrence(requestedDay)
                }
                renderTabs()
                renderLessons()
                updateTimelineBar()
                updateHomeworkSummary()
            }
        }
    }

    private fun animateEntrance(view: View, delay: Long = 0L, distanceDp: Int = 14) {
        view.animate().cancel()
        if (!animationsEnabled()) {
            view.alpha = 1f
            view.translationY = 0f
            view.scaleX = 1f
            view.scaleY = 1f
            return
        }
        view.alpha = 0f
        view.translationY = dp(distanceDp.coerceIn(6, 22)).toFloat()
        view.scaleX = 0.965f
        view.scaleY = 0.965f
        view.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setStartDelay(delay)
            .setDuration(FiveVDesign.CARD_ENTER_MS)
            .setInterpolator(android.view.animation.OvershootInterpolator(0.38f))
            .start()
    }

    private fun addPressAnimation(view: View) {
        view.isHapticFeedbackEnabled = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTICS, true)
        view.setOnTouchListener { target, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    if (target.isHapticFeedbackEnabled) {
                        target.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    if (animationsEnabled()) {
                        target.animate().scaleX(0.985f).scaleY(0.985f).setDuration(100L)
                            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
                    }
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    if (animationsEnabled()) {
                        target.animate().scaleX(1f).scaleY(1f).setDuration(260L)
                            .setInterpolator(android.view.animation.OvershootInterpolator(0.55f)).start()
                    } else {
                        target.scaleX = 1f
                        target.scaleY = 1f
                    }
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
        if (!animationsEnabled()) return
        motionTargets.forEachIndexed { index, target ->
            val view = target.first
            val isBadge = target.second
            val animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = if (isBadge) 2100L + (index % 4) * 170L else 3200L + (index % 5) * 190L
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
            duration = 2600L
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

    private fun showProfileDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = glassBox("#D63B326D", "#F00D1022", "#99B9A7FF", 26)
            setPadding(dp(20), dp(22), dp(20), dp(18))
        }
        val portrait = ImageView(this).apply {
            setImageResource(R.drawable.schedule_avatar)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#342A5D"))
                setStroke(dp(2), Color.parseColor("#DCCBFF"))
            }
            clipToOutline = true
            elevation = dp(8).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(92), dp(92)).apply {
                bottomMargin = dp(12)
            }
        }
        panel.addView(portrait)
        panel.addView(TextView(this).apply {
            text = "ТВОЙ ПРОФИЛЬ"
            setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
            textSize = 17f
            letterSpacing = 0.06f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        })
        panel.addView(TextView(this).apply {
            text = "5В  ·  ТВОЙ ШКОЛЬНЫЙ ЦЕНТР"
            setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
            textSize = 10f
            letterSpacing = 0.08f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, dp(16))
        })
        val streak = ScheduleData.getStreak(prefs)
        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = glassBox("#773C3470", "#6617132D", "#667F72B8", 18)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        stats.addView(TextView(this).apply {
            text = "🔥  $streak\nДНЕЙ ПОДРЯД"
            setTextColor(Color.parseColor("#FDE68A"))
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(TextView(this).apply {
            text = "📚\nРАСПИСАНИЕ"
            setTextColor(Color.parseColor("#DDD6FE"))
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(TextView(this).apply {
            text = "✦\nENGLISH"
            setTextColor(Color.parseColor("#DDD6FE"))
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        panel.addView(stats)
        panel.addView(TextView(this).apply {
            text = "Расписание, домашние задания, дневник и английский — всё в одном месте."
            setTextColor(Color.parseColor("#D8D1EA"))
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(14), dp(4), 0)
        })
        AlertDialog.Builder(this)
            .setView(panel)
            .setPositiveButton("Готово", null)
            .show()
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
            duration = 3400L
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

        // The screen background is created in onCreate() and may be the user's photo.
        // Never replace that drawable with the animated default evening backdrop.
        val customWallpaper = prefs.getString(KEY_CUSTOM_WALLPAPER, null)
        if (!customWallpaper.isNullOrBlank()) return

        val theme = prefs.getInt(KEY_APP_THEME, 0)
        val backdrop = CinematicBackdropDrawable(theme == 7)
        view.background = backdrop
        if (!animationsEnabled()) return
        ambientAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 16_000L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener { animation -> backdrop.setPhase(animation.animatedValue as Float) }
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
        val isSelectedDateToday = cal.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        var statusText = "🌴 Выходной"
        var remainingText = "Отдых"
        var progressPercent = 100

        if (lessons.isEmpty()) {
            statusText = "🌴 Выходной · ${ScheduleData.dayFullName(selectedDay)}"
            remainingText = "Отдых"
            progressPercent = 100
        } else if (!isSelectedDateToday) {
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
        updateHeroVisualState(statusText)
        animateProgress(timelineProgressBar, progressPercent)
        updateDayProgressSegments(lessons, nowMin, isSelectedDateToday)
        updateBreakBar()
        updateNextLessonCard()
    }

    private fun updateDayProgressSegments(
        lessons: List<LessonItem>,
        nowMinutes: Int,
        isToday: Boolean
    ) {
        val container = dayProgressSegmentsContainer ?: return
        container.removeAllViews()
        if (lessons.isEmpty()) return
        lessons.take(7).forEachIndexed { index, lesson ->
            val fill = when {
                !isToday -> 0
                nowMinutes >= lesson.endMin -> 100
                nowMinutes in lesson.startMin until lesson.endMin ->
                    (((nowMinutes - lesson.startMin) * 100f) /
                        (lesson.endMin - lesson.startMin).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                else -> 0
            }
            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = fill
                progressDrawable = progressDrawable(
                    if (fill == 100) "#55D98A" else if (fill > 0) "#72E6A2" else "#48435F",
                    "#302B45",
                    8
                )
                progressTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor(if (fill > 0) "#55D98A" else "#716B88")
                )
                layoutParams = LinearLayout.LayoutParams(0, dp(8), 1f)
            }
            container.addView(bar)
            if (index < lessons.take(7).lastIndex) {
                val next = lessons[index + 1]
                val isCurrentBreak = isToday && nowMinutes in lesson.endMin until next.startMin
                val breakProgress = if (isCurrentBreak) {
                    (((nowMinutes - lesson.endMin) * 100f) /
                        (next.startMin - lesson.endMin).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                } else 0
                val gap = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100
                    progress = breakProgress
                    progressDrawable = progressDrawable("#58BDEB", "#39344F", 8)
                    layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply {
                        marginStart = dp(2)
                        marginEnd = dp(2)
                    }
                }
                container.addView(gap)
            }
        }
    }

    private fun updateHeroVisualState(status: String) {
        val active = status.startsWith("📘 Идёт")
        val onBreak = status.startsWith("☕ Перемена")
        val finished = status.startsWith("✅")
        val leaving = status.startsWith("↗")
        val card = heroStatusCardView ?: return

        val colors = when {
            active -> Triple("#C94D3E86", "#E0141734", "#D6B6A0FF")
            onBreak -> Triple("#B83C5675", "#D0101B30", "#9988D9EE")
            finished -> Triple("#A52B6657", "#D10D201F", "#887DE5B6")
            leaving -> Triple("#A84A477A", "#C0161B34", "#99B9A7FF")
            else -> Triple("#A83A326D", "#C00C1023", "#99A99BFF")
        }
        card.background = glassBox(colors.first, colors.second, colors.third, 28)
        card.elevation = dp(if (active) 11 else if (onBreak) 9 else 7).toFloat()

        val progressColor = when {
            active -> "#C4A7FF"
            onBreak -> "#7DD3FC"
            finished -> FiveVDesign.SUCCESS
            else -> FiveVDesign.ACCENT
        }
        timelineProgressBar?.progressTintList =
            android.content.res.ColorStateList.valueOf(Color.parseColor(progressColor))

        if (active && !heroPulseActive) {
            heroPulseActive = true
            startHeroPulse(card)
        } else if (!active && heroPulseActive) {
            heroPulseActive = false
            heroPulseAnimator?.cancel()
            heroPulseAnimator = null
            card.animate().scaleX(1f).scaleY(1f).setDuration(220L).start()
        }
    }

    private fun updateNextLessonCard() {
        val lessons = ScheduleData.getLessonsForDay(selectedDay)
        if (lessons.isEmpty()) {
            nextLessonTitleTv?.text = "⏭ Следующий урок"
            nextLessonInfoTv?.text = "В этот день уроков нет"
            return
        }
        val cal = Calendar.getInstance()
        val isToday = cal.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)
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
        val isToday = cal.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (lessons.size < 2 || !isToday) {
            breakStatusTv?.text = if (lessons.size < 2) "☕ Перемены" else "☕ Перемены сегодня"
            breakRemainingTv?.text = if (lessons.size < 2) "Нет уроков" else "По расписанию"
            animateProgress(breakProgressBar, 0)
            return
        }
        val currentBreak = lessons.zipWithNext().firstOrNull { (a, b) -> now in a.endMin until b.startMin }
        if (currentBreak != null) {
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
            val (previous, _) = nextPair
            breakStatusTv?.text = "☕ Следующая перемена после ${previous.number} урока"
            breakRemainingTv?.text = "Впереди"
            breakProgressBar?.progress = 0
        } else {
            breakStatusTv?.text = "✨ Перемены закончились"
            breakRemainingTv?.text = "До завтра"
            animateProgress(breakProgressBar, 100)
            breakProgressBar?.progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor(FiveVDesign.SUCCESS))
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
        val homeworkKeys = days.filter { day -> day in Calendar.MONDAY..Calendar.FRIDAY }
            .flatMap { day ->
                ScheduleData.getLessonsForDay(day).map { lesson ->
                    ScheduleData.homeworkKeyForDate(ScheduleData.dateForDay(day, selectedDate), lesson.number)
                }
            }
        val written = homeworkKeys.count { prefs.getString(it, "").orEmpty().isNotBlank() }
        val pending = homeworkKeys.count { key ->
            prefs.getString(key, "").orEmpty().isNotBlank() && !prefs.getBoolean("${key}_done", false)
        }
        homeworkSummaryTv?.text = when {
            written == 0 -> "📝 Пока нет записанных заданий"
            pending == 0 -> "✨ Все записанные задания выполнены"
            else -> "📚 $pending ${if (pending == 1) "задание" else if (pending in 2..4) "задания" else "заданий"} ждут выполнения"
        }
        updateWeeklyDashboard(prefs, pending)
    }

    private fun updateWeeklyDashboard(
        prefs: android.content.SharedPreferences,
        pending: Int
    ) {
        val schoolLessons = days.filter { it in Calendar.MONDAY..Calendar.FRIDAY }
            .flatMap { day -> ScheduleData.getLessonsForDay(day).map { lesson ->
                ScheduleData.homeworkKeyForDate(ScheduleData.dateForDay(day, selectedDate), lesson.number)
            } }
        val totalLessons = days.filter { it in Calendar.MONDAY..Calendar.FRIDAY }
            .sumOf { ScheduleData.getLessonsForDay(it).size }
        val written = schoolLessons.count { prefs.getString(it, "").orEmpty().isNotBlank() }
        val completed = schoolLessons.count {
            prefs.getString(it, "").orEmpty().isNotBlank() && prefs.getBoolean("${it}_done", false)
        }
        val percent = if (written == 0) 0 else (completed * 100 / written)
        dashboardLessonsTv?.text = totalLessons.toString()
        dashboardHomeworkTv?.text = pending.toString()
        dashboardProgressTv?.text = if (written == 0) "—" else "$percent%"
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
                    selectedDay = dow
                    selectedDate = ScheduleData.dateForDay(dow)
                    renderTabs()
                    renderLessons()
                    val content = lessonsContainer
                    content?.alpha = 0f
                    content?.translationY = dp(8).toFloat()
                    content?.animate()?.alpha(1f)?.translationY(0f)?.setDuration(260L)
                        ?.setInterpolator(android.view.animation.DecelerateInterpolator())?.start()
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
        val widgetLessonToExpand = pendingWidgetLessonNumber
        pendingWidgetLessonNumber = null
        dayTitleTv?.text = "${ScheduleData.dayFullName(selectedDay).uppercase()}  ·  ${ScheduleData.dateLabelForDate(selectedDate)}  ·  ТВОЁ РАСПИСАНИЕ"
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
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
                textSize = 14f
                background = glassBox("#BD17152A", "#D60D0B1B", "#667F78B8", 18)
                minHeight = dp(48)
                setPadding(dp(12), dp(10), dp(12), dp(10))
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

        val compactCards = prefs.getBoolean(KEY_COMPACT, false)
        for (lesson in lessons) {
            val key = ScheduleData.homeworkKeyForDate(selectedDate, lesson.number)
            // Read the date-specific assignment first; fall back to the original
            // weekday key so older saved homework remains visible after migration.
            val legacyHomeworkKey = "${ScheduleData.KEY_HW_PREFIX}${selectedDay}_${lesson.number}"
            val savedHw = prefs.getString(key, "").orEmpty()
                .ifBlank { prefs.getString(legacyHomeworkKey, "").orEmpty() }

            val card = LinearLayout(this).apply {
                tag = lesson.subject
                orientation = LinearLayout.VERTICAL
                background = glassBox("#E63A345F", "#F20C1022", "#997F72B8", 24)
                clipToOutline = true
                clipChildren = true
                elevation = dp(7).toFloat()
                setPadding(dp(if (compactCards) 12 else 16), dp(if (compactCards) 12 else 16),
                    dp(if (compactCards) 12 else 16), dp(if (compactCards) 12 else 16))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(if (compactCards) 10 else 13) }
            }
            val lightCardTheme = prefs.getInt(KEY_APP_THEME, 0) == 7
            val subjectAccent = LessonCardVisuals.subjectAccent(lesson.subject, lightCardTheme)
            val topAccent = View(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(subjectAccent, Color.TRANSPARENT, Color.TRANSPARENT)
                )
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(if (compactCards) 2 else 3)
                ).apply { bottomMargin = dp(if (compactCards) 8 else 13) }
                contentDescription = "Цветовой акцент предмета"
            }
            card.addView(topAccent)

            val lessonHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(if (compactCards) 7 else 10) }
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
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                    marginEnd = dp(10)
                }
            }
            val lessonTitleColumn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            lessonTitleColumn.addView(TextView(this).apply {
                text = "${ScheduleData.subjectEmoji(lesson.subject)} ${lesson.subject}"
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            })
            lessonTitleColumn.addView(TextView(this).apply {
                text = "◷  ${lesson.timeLabel}"
                setTextColor(Color.parseColor("#D4C9F5"))
                textSize = 10f
                letterSpacing = 0.025f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox("#553C3475", "#5517132D", "#557F78B8", 9)
                setPadding(dp(8), dp(5), dp(8), dp(5))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(5) }
            })
            if (getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_LESSON_NUMBERS, true)) {
                lessonHeader.addView(lessonNumber)
            }
            lessonHeader.addView(lessonTitleColumn)
            if (lesson.roomOrNote.isNotBlank() && getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_APP_ROOMS, true)) {
                lessonHeader.addView(TextView(this).apply {
                    text = lesson.roomOrNote
                    maxLines = 1
                    maxWidth = dp(88)
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                    textSize = 10f
                    setTypeface(typeface, Typeface.BOLD)
                    background = glassBox("#A52C2348", "#A51A1730", "#557E70B8", 9)
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                })
            }
            // Tap the lesson header to reveal every saved assignment for this lesson.
            val homeworkHistoryEntries = prefs.all.keys.mapNotNull { storedKey ->
                val match = Regex("^hw_(\\d{8})_" + lesson.number + "$").matchEntire(storedKey) ?: return@mapNotNull null
                // The selected date is already shown in the lesson-card preview below.
                // Keep this expandable panel focused on the remaining saved dates to avoid duplicates.
                if (storedKey == key) return@mapNotNull null
                val body = prefs.getString(storedKey, "").orEmpty().trim()
                if (body.isBlank()) return@mapNotNull null
                val parsed = runCatching { SimpleDateFormat("yyyyMMdd", Locale.US).parse(match.groupValues[1]) }.getOrNull()
                    ?: return@mapNotNull null
                val date = Calendar.getInstance().apply { time = parsed }
                Triple(date, storedKey, body)
            }.sortedByDescending { it.first.timeInMillis }

            val homeworkHistory = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                alpha = 0f
                background = glassBox("#77302B50", "#77100F20", "#667F72B8", 16)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }
            if (homeworkHistoryEntries.isEmpty()) {
                homeworkHistory.addView(TextView(this).apply {
                    text = "Пока нет сохранённых заданий по этому уроку."
                    setTextColor(Color.parseColor("#D4C9F5"))
                    textSize = 12f
                    setPadding(dp(4), dp(5), dp(4), dp(5))
                })
            } else {
                homeworkHistoryEntries.forEachIndexed { index, entry ->
                    val (assignmentDate, assignmentKey, assignmentBody) = entry
                    val isDone = prefs.getBoolean("${assignmentKey}_done", false)
                    homeworkHistory.addView(LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(7), dp(7), dp(7), dp(7))
                        background = glassBox(
                            if (isDone) "#443C8066" else "#443C3475",
                            "#4417132D", "#557F78B8", 12
                        )
                        addView(TextView(this@MainActivity).apply {
                            text = "${ScheduleData.dateLabelForDate(assignmentDate)}  ·  ${if (isDone) "✓ Выполнено" else "○ Не выполнено"}"
                            setTextColor(if (isDone) Color.parseColor("#A8E6C1") else Color.parseColor("#D8CCFF"))
                            textSize = 11f
                            setTypeface(typeface, Typeface.BOLD)
                        })
                        addView(TextView(this@MainActivity).apply {
                            text = assignmentBody
                            setTextColor(Color.parseColor("#F0EAFE"))
                            textSize = 13f
                            setPadding(0, dp(4), 0, 0)
                        })
                    }.apply {
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { if (index > 0) topMargin = dp(6) }
                    })
                }
            }
            val homeworkExpandHint = TextView(this).apply {
                text = "⌄  Все ДЗ по этому уроку · ${homeworkHistoryEntries.size}"
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CDBFFF"))
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(8), dp(7), dp(8), dp(7))
                background = glassBox("#553C3475", "#5517132D", "#557F78B8", 11)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            fun toggleHomeworkHistory() {
                val opening = homeworkHistory.visibility != View.VISIBLE
                animateExpand(homeworkHistory, opening)
                homeworkExpandHint.text = if (opening) "⌃  Свернуть историю ДЗ" else "⌄  История ДЗ · ${homeworkHistoryEntries.size}"
                if (getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_HAPTICS, true)) {
                    lessonHeader.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
            lessonHeader.setOnClickListener { toggleHomeworkHistory() }
            homeworkExpandHint.setOnClickListener { toggleHomeworkHistory() }
            homeworkExpandHint.isClickable = true
            homeworkExpandHint.isFocusable = true
            homeworkExpandHint.contentDescription = "Показать историю домашних заданий по предмету ${lesson.subject}"
            card.addView(lessonHeader)
            card.addView(homeworkExpandHint)
            card.addView(homeworkHistory)

            // Put the actual assignment immediately under the subject/time header,
            // not inside the expandable editor area, so it is always visible on the lesson card.
            val homeworkPreview = TextView(this).apply {
                text = savedHw
                visibility = if (savedHw.isNotBlank()) View.VISIBLE else View.GONE
                setTextColor(Color.parseColor("#F0EAFE"))
                textSize = 13f
                maxLines = 5
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = glassBox("#66332D59", "#66100F20", "#557F72B8", 14)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }
            if (savedHw.isNotBlank()) card.addView(homeworkPreview)


            // Live progress for each lesson: updates whenever the screen refreshes.
            val clock = Calendar.getInstance()
            val now = clock.get(Calendar.HOUR_OF_DAY) * 60 + clock.get(Calendar.MINUTE)
            val isToday = clock.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                clock.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)
            val lessonProgress = when {
                !isToday -> 0
                now < lesson.startMin -> 0
                now >= lesson.endMin -> 100
                else -> (((now - lesson.startMin).toFloat() /
                    (lesson.endMin - lesson.startMin).coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
            }
            val cardState = LessonCardVisuals.state(isToday, now, lesson)
            val isActiveLesson = cardState == LessonCardVisuals.State.ACTIVE
            val isFinishedLesson = cardState == LessonCardVisuals.State.COMPLETED
            val nextLessonNumber = if (isToday) {
                ScheduleData.getLessonsForDay(selectedDay)
                    .filter { it.startMin > now }
                    .minByOrNull { it.startMin }?.number
            } else null
            val isNextLesson = !isActiveLesson && !isFinishedLesson && nextLessonNumber == lesson.number
            val lessonState = when {
                isActiveLesson -> "●  СЕЙЧАС  ·  осталось ${formatRemaining(lesson.endMin - now)}"
                isFinishedLesson -> "✓  ГОТОВО"
                isNextLesson -> "↗  СЛЕДУЮЩИЙ  ·  через ${formatRemaining((lesson.startMin - now).coerceAtLeast(0))}"
                isToday -> "◷  ПОЗЖЕ СЕГОДНЯ"
                else -> "✦  В РАСПИСАНИИ"
            }
            val accentTop = when {
                isActiveLesson -> "#F04D3F86"
                isNextLesson -> "#C8325E78"
                isFinishedLesson -> "#B52B6657"
                else -> "#C5323159"
            }
            val accentBottom = when {
                isActiveLesson -> "#F0161734"
                isNextLesson -> "#D0102630"
                isFinishedLesson -> "#D10D201F"
                else -> "#ED101426"
            }
            val accentStroke = when {
                isActiveLesson -> "#D6B6A0FF"
                isNextLesson -> "#9988D9EE"
                isFinishedLesson -> "#887DE5B6"
                else -> "#777F72B8"
            }
            val cardSurface = glassBox(accentTop, accentBottom, accentStroke, 26)
            // Keep the glass surface intact; render the subject accent as a narrow bar
            // inside the lesson header instead of a full-width LayerDrawable overlay.
            card.background = cardSurface
            val subjectAccentBar = View(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(subjectAccent, Color.TRANSPARENT)
                ).apply {
                    cornerRadius = dp(3).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(dp(3), dp(38)).apply {
                    marginEnd = dp(9)
                }
                contentDescription = "Цветовой акцент предмета"
            }
            lessonHeader.addView(subjectAccentBar, 0)
            card.elevation = dp(if (isActiveLesson) 9 else if (isNextLesson) 7 else 4).toFloat()
            lessonNumber.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (isActiveLesson) Color.parseColor("#765B48B8")
                    else if (isNextLesson) Color.parseColor("#354D7180")
                    else if (isFinishedLesson) Color.parseColor("#453D8B68")
                    else (subjectAccent and 0x33FFFFFF))
                setStroke(dp(1), if (isActiveLesson) Color.parseColor("#D6B6A0FF")
                    else if (isNextLesson) Color.parseColor("#9988D9EE")
                    else if (isFinishedLesson) Color.parseColor("#887DE5B6")
                    else (subjectAccent and 0x99FFFFFF.toInt()))
            }
            card.addView(TextView(this).apply {
                text = lessonState
                setTextColor(Color.parseColor(
                    if (isActiveLesson) "#E5D9FF" else if (isNextLesson) "#A9E9F7"
                    else if (isFinishedLesson) "#9AE6C2" else "#B9B0D5"
                ))
                textSize = 10f
                letterSpacing = 0.035f
                setTypeface(typeface, Typeface.BOLD)
                background = glassBox(
                    if (isActiveLesson) "#8D684EC8" else if (isNextLesson) "#5A416F82" else if (isFinishedLesson) "#653A8968" else "#662A2948",
                    if (isActiveLesson) "#753B2D76" else if (isNextLesson) "#4B263D4A" else if (isFinishedLesson) "#4B244B3D" else "#55191A30",
                    if (isActiveLesson) "#B9B0A0FF" else if (isNextLesson) "#9988D9EE" else if (isFinishedLesson) "#777DE5B6" else "#555E5687",
                    12
                )
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(if (compactCards) 6 else 9) }
            })
            if (getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_LESSON_PROGRESS, true)) {
            val progressCaption = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(if (compactCards) 4 else 6) }
            }
            progressCaption.addView(TextView(this).apply {
                text = if (isActiveLesson) "ПРОГРЕСС УРОКА" else if (isFinishedLesson) "УРОК ЗАВЕРШЁН" else "ДО НАЧАЛА УРОКА"
                setTextColor(Color.parseColor("#AFA6CB"))
                textSize = 9f
                letterSpacing = 0.08f
                setTypeface(typeface, Typeface.BOLD)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            progressCaption.addView(TextView(this).apply {
                text = "$lessonProgress%"
                setTextColor(Color.parseColor(if (lessonProgress == 100) "#86EFAC" else "#D8CCFF"))
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                contentDescription = "Прогресс урока: $lessonProgress процентов"
            })
            card.addView(progressCaption)

            val lessonProgressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 0
                progressTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor(if (lessonProgress == 100) FiveVDesign.SUCCESS else FiveVDesign.ACCENT)
                )
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#3D3858")
                )
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(if (compactCards) 5 else 7)
                ).apply { bottomMargin = dp(if (compactCards) 8 else 12) }
                contentDescription = "Шкала прогресса урока: $lessonProgress процентов"
            }
            card.addView(lessonProgressBar)
            lessonProgressBar.post {
                android.animation.ObjectAnimator.ofInt(lessonProgressBar, "progress", 0, lessonProgress).apply {
                    duration = 720L
                    interpolator = android.view.animation.DecelerateInterpolator()
                    start()
                }
            }
            }

            val expandedInitially = prefs.getBoolean("${key}_expanded", true)
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = if (expandedInitially) View.VISIBLE else View.GONE
                alpha = if (expandedInitially) 1f else 0f
                setPadding(0, dp(if (compactCards) 7 else 10), 0, 0)
            }
            val homeworkHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = glassBox("#A51B2A49", "#8A10182D", "#667F78B8", 16)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                minimumHeight = dp(48)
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
                setTextColor(Color.parseColor(FiveVDesign.ACCENT_SOFT))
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
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.parseColor(FiveVDesign.SUCCESS))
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
                setPadding(dp(12), dp(10), dp(12), dp(10))
                minHeight = dp(44)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    val body = input.text.toString().trim()
                    prefs.edit().putString(key, body).apply()
                    homeworkPreview.text = body
                    homeworkPreview.visibility = if (body.isBlank()) View.GONE else View.VISIBLE
                    updateHomeworkSummary()
                    homeworkHint.text = if (homeworkDone.isChecked) "✓ Домашка выполнена" else if (body.isNotBlank()) "📝 Домашнее задание записано" else "＋ Добавить домашнее задание"
                    refreshStreakAndWidget()
                    Toast.makeText(this@MainActivity, "💾 ДЗ сохранено", Toast.LENGTH_SHORT).show()
                }
            }

            btnRow.addView(saveBtn)
            details.addView(btnRow)
            card.addView(details)

            input.addTextChangedListener(object : android.text.TextWatcher {
                private val autosave = Runnable {
                    val body = input.text.toString()
                    prefs.edit().putString(key, body).apply()
                    homeworkPreview.text = body
                    homeworkPreview.visibility = if (body.isBlank()) View.GONE else View.VISIBLE
                    updateHomeworkSummary()
                    refreshStreakAndWidget()
                    if (!homeworkDone.isChecked) homeworkHint.text =
                        if (body.isNotBlank()) "📝 Домашнее задание записано" else "＋ Добавить домашнее задание"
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
            card.scaleX = 0.965f
            card.scaleY = 0.965f
            card.translationY = dp(18).toFloat()
            card.rotationX = 0f
            card.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .translationY(0f).rotationX(0f)
                .setStartDelay(revealDelay)
                .setDuration(FiveVDesign.CARD_ENTER_MS)
                .setInterpolator(android.view.animation.OvershootInterpolator(0.38f))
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
            if (widgetLessonToExpand == lesson.number) {
                // Open the matching lesson's saved-homework history after the card is attached.
                lessonHeader.post { lessonHeader.performClick() }
            }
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


    private fun showQuickAddMenu() {
        AlertDialog.Builder(this)
            .setTitle("＋  Быстро добавить")
            .setItems(arrayOf("Домашнее задание", "Заметку на день", "Оценку", "Найти ГДЗ")) { _, which ->
                when (which) {
                    0 -> showQuickHomeworkDialog()
                    1 -> showDayNoteDialog()
                    2 -> startActivity(Intent(this, ElectronicDiaryActivity::class.java)
                        .putExtra(ElectronicDiaryActivity.EXTRA_ADD_GRADE, true))
                    3 -> showGdzDialog()
                }
            }
            .show()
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
            val key = ScheduleData.homeworkKeyForDate(selectedDate, lesson.number)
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
                setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
                textSize = 12f
                setPadding(0, 0, 0, dp(7))
            })
            addView(lessonPicker)
            addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            addView(voiceButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        }
        applyThemeToViewTree(content)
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
                val key = ScheduleData.homeworkKeyForDate(selectedDate, lesson.number)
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
            val key = ScheduleData.homeworkKeyForDate(selectedDate, lesson.number)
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
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.parseColor(FiveVDesign.ACCENT))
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
        applyThemeToViewTree(content)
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
            showGdzResultsDialog(url, if (engine == "yandex") "Яндекс" else "Google")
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
        applyThemeToViewTree(content)
        AlertDialog.Builder(this)
            .setTitle("📚 Поиск ГДЗ")
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showGdzResultsDialog(searchUrl: String, engineName: String) {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(4))
            background = glassBox("#B5222042", "#C8101020", "#667F78B8", 18)
        }
        val pageProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            isIndeterminate = false
            progressDrawable = progressDrawable(FiveVDesign.ACCENT, "#35304F", 3)
        }
        val webView = android.webkit.WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.allowFileAccess = false
            settings.allowContentAccess = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            webViewClient = object : android.webkit.WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: android.webkit.WebView?,
                    request: android.webkit.WebResourceRequest?
                ): Boolean {
                    val scheme = request?.url?.scheme?.lowercase()
                    return scheme != "https" && scheme != "http"
                }
            }
            webChromeClient = object : android.webkit.WebChromeClient() {
                override fun onProgressChanged(view: android.webkit.WebView?, newProgress: Int) {
                    pageProgress.progress = newProgress
                    pageProgress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
                }
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun browserControl(label: String, action: () -> Unit): TextView =
            TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
                background = glassBox("#A83B397A", "#B9161C36", "#88C4B5FF", 14)
                setPadding(dp(11), dp(9), dp(11), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginEnd = dp(5) }
                setOnClickListener { action() }
                addPressAnimation(this)
            }
        controls.addView(browserControl("← Назад") { if (webView.canGoBack()) webView.goBack() })
        controls.addView(browserControl("Вперёд") { if (webView.canGoForward()) webView.goForward() })
        controls.addView(browserControl("↻") { webView.reload() })
        page.addView(pageProgress, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
        page.addView(controls)
        page.addView(webView)
        val dialog = AlertDialog.Builder(this)
            .setTitle("ГДЗ · $engineName")
            .setView(page)
            .setNegativeButton("Закрыть", null)
            .create()
        dialog.setOnKeyListener { _, keyCode, event ->
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK &&
                event.action == android.view.KeyEvent.ACTION_UP && webView.canGoBack()
            ) {
                webView.goBack()
                true
            } else false
        }
        dialog.setOnShowListener {
            val width = (resources.displayMetrics.widthPixels - dp(20)).coerceAtLeast(dp(280))
            val height = (resources.displayMetrics.heightPixels * 0.78f).toInt()
            dialog.window?.setLayout(width, height)
        }
        dialog.setOnDismissListener {
            webView.stopLoading()
            webView.destroy()
        }
        dialog.show()
        webView.loadUrl(searchUrl)
    }

    private fun showWeeklyStatsDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val schoolDays = days.filter { it in Calendar.MONDAY..Calendar.FRIDAY }
        val lessons = schoolDays.flatMap { day -> ScheduleData.getLessonsForDay(day).map { day to it } }
        val assigned = lessons.count { (day, lesson) ->
            prefs.getString(ScheduleData.homeworkKeyForDate(ScheduleData.dateForDay(day, selectedDate), lesson.number), "").orEmpty().isNotBlank()
        }
        val completed = lessons.count { (day, lesson) ->
            val key = ScheduleData.homeworkKeyForDate(ScheduleData.dateForDay(day, selectedDate), lesson.number)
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
            setTextColor(Color.parseColor(FiveVDesign.ACCENT_SOFT))
            textSize = 10f
            letterSpacing = 0.12f
            setTypeface(typeface, Typeface.BOLD)
        }
        val score = TextView(this).apply {
            text = "$completed / $assigned выполнено"
            setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
            textSize = 23f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(7), 0, dp(3))
        }
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            this.progress = percent
            progressDrawable = progressDrawable(FiveVDesign.ACCENT, "#35304F", 8)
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
        applyThemeToViewTree(content)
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
            setTextColor(Color.parseColor(FiveVDesign.TEXT_PRIMARY))
            textSize = 42f
            setTypeface(typeface, Typeface.BOLD)
            letterSpacing = 0.04f
            setPadding(0, dp(18), 0, dp(8))
        }
        val hint = TextView(this).apply {
            text = "Один предмет. $focusMinutes минут без отвлечений."
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(FiveVDesign.TEXT_SECONDARY))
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
        applyThemeToViewTree(panel)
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
        applyThemeToViewTree(editor)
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
        applyThemeToViewTree(content)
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

    private fun copySelectedDaySchedule() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleData.getLessonsForDay(selectedDay)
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
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Расписание 5В", body))
        Toast.makeText(this, "Расписание скопировано", Toast.LENGTH_SHORT).show()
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
        val theme = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_APP_THEME, 0)
        if (theme == 7) {
            val hsv = FloatArray(3)
            Color.colorToHSV(color, hsv)
            val tinted = hsv[1] > 0.22f
            return Color.HSVToColor(maxOf(Color.alpha(color), 220), floatArrayOf(
                if (tinted) hsv[0] else 250f,
                if (tinted) 0.12f else 0.025f,
                if (tinted) 0.995f else 0.985f
            ))
        }
        if (theme == 4) {
            val gray = FloatArray(3); Color.colorToHSV(color, gray); gray[1] = 0.08f
            return Color.HSVToColor(Color.alpha(color), gray)
        }
        if (theme == 5 || theme == 6) {
            val hsv = FloatArray(3); Color.colorToHSV(color, hsv)
            hsv[0] = 0f; hsv[1] = if (theme == 6) 0f else 0.12f
            hsv[2] = if (theme == 6) 0.09f else 0.14f
            return Color.HSVToColor(Color.alpha(color), hsv)
        }
        val targetHue = when (theme) { 1 -> 195f; 2 -> 332f; 3 -> 151f; else -> return color }
        val hsv = FloatArray(3); Color.colorToHSV(color, hsv)
        if (hsv[1] < 0.10f) return color
        hsv[0] = targetHue; hsv[1] = (hsv[1] * 0.82f).coerceIn(0.12f, 0.78f)
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    private fun themedTextColor(color: Int): Int {
        val theme = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_APP_THEME, 0)
        if (theme == 7) {
            val ink = Color.rgb(38, 42, 62); val muted = Color.rgb(101, 107, 128)
            val accent = Color.rgb(91, 75, 177); val green = Color.rgb(25, 122, 84)
            val red = Color.rgb(177, 57, 79); val amber = Color.rgb(143, 96, 17)
            if (color == ink || color == muted || color == accent || color == green || color == red || color == amber) return color
            val hsv = FloatArray(3); Color.colorToHSV(color, hsv)
            val luminance = (0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color)) / 255.0
            return when {
                hsv[1] > 0.22f && hsv[0] in 85f..175f -> green
                hsv[1] > 0.22f && (hsv[0] < 22f || hsv[0] > 340f) -> red
                hsv[1] > 0.55f && hsv[0] in 22f..75f -> amber
                hsv[1] > 0.18f && hsv[0] in 205f..310f -> accent
                luminance > 0.70 -> ink
                luminance > 0.34 -> muted
                else -> ink
            }
        }
        val hsv = FloatArray(3); Color.colorToHSV(color, hsv)
        when (theme) {
            4 -> hsv[1] = 0.05f
            5, 6 -> { hsv[0] = 0f; hsv[1] = if (theme == 6) 0f else 0.08f; hsv[2] = if (hsv[2] < 0.45f) 0.52f else 0.96f }
            1 -> hsv[0] = 195f
            2 -> hsv[0] = 332f
            3 -> hsv[0] = 151f
        }
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    private fun applyThemeToViewTree(view: View) {
        val theme = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_APP_THEME, 0)
        if (theme == 7 && view is EditText) {
            view.setTextColor(Color.rgb(38, 42, 62)); view.setHintTextColor(Color.rgb(133, 138, 157))
        } else if (view is TextView) view.setTextColor(themedTextColor(view.currentTextColor))
        if (view is ViewGroup) for (index in 0 until view.childCount) applyThemeToViewTree(view.getChildAt(index))
    }

    private fun glassBox(top: String, bottom: String, stroke: String, radiusDp: Int): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(themedColor(top), themedColor(bottom))).apply {
            shape = GradientDrawable.RECTANGLE
            setStroke(dp(FiveVDesign.BORDER_WIDTH_DP), themedColor(stroke))
            cornerRadius = dp(FiveVDesign.cardRadius(radiusDp)).toFloat()
        }
    }

    private fun animationsEnabled(): Boolean =
        getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ANIMATIONS, true)

    private fun updateHapticsInTree(view: View, enabled: Boolean) {
        view.isHapticFeedbackEnabled = enabled
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) updateHapticsInTree(view.getChildAt(index), enabled)
        }
    }

    private fun showSettingsDialog() {
        val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val appThemes = listOf("Aurora · фиолетовая", "Ocean · синяя", "Rose · розовая", "Emerald · зелёная", "AMOLED · графит", "Midnight · чёрная", "Graphite OLED · тёмная", "Light Glass · белая")
        val widgetThemes = listOf("Violet glass", "Ocean glass", "Rose glass", "Emerald glass", "AMOLED", "Midnight Black", "Graphite OLED", "Light Glass · белая")
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBox("#663C3475", "#990C1023", "#887F78B8", 24)
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        fun section(title: String) {
            content.addView(TextView(this).apply {
                text = title
                textSize = 10.5f
                letterSpacing = 0.11f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(themedTextColor(Color.parseColor("#D4C7FF")))
                setPadding(dp(11), dp(8), dp(11), dp(8))
                background = glassBox("#553F347B", "#44231E45", "#557F78B8", 12)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(13)
                    bottomMargin = dp(7)
                }
            })
        }
        content.addView(TextView(this).apply {
            text = "Изменения тем и переключателей применяются после нажатия «Сохранить» внизу. «Отмена» оставляет прежние настройки."
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = glassBox("#55342D63", "#66302A50", "#557F78B8", 13)
        })
        section("ОБУЧЕНИЕ")
        content.addView(Button(this).apply {
            text = "✦  English Learning · Учить английский"
            textSize = 14f
            setOnClickListener {
                startActivity(Intent(this@MainActivity, EnglishLearningActivity::class.java))
            }
        })

        section("АНАЛИТИКА")
        content.addView(Button(this).apply {
            text = "▥  Статистика учёбы"
            textSize = 14f
            setOnClickListener {
                UiMotion.open(this@MainActivity, Intent(this@MainActivity, StudyStatisticsActivity::class.java))
            }
        })

        section("ПЛАНИРОВАНИЕ")
        content.addView(Button(this).apply {
            text = "📚  Контрольные и важные даты"
            textSize = 14f
            setOnClickListener {
                startActivity(Intent(this@MainActivity, TestsPlannerActivity::class.java))
            }
        })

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
        content.addView(Button(this).apply {
            text = "▧  Выбрать фото для фона"
            setOnClickListener {
                val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(pick, REQUEST_WALLPAPER)
            }
        })
        val wallpaperDim = SeekBar(this).apply {
            max = 70
            progress = (prefs.getInt(KEY_WALLPAPER_DIM, 60) - 30).coerceIn(0, 70)
        }
        val wallpaperDimLabel = TextView(this).apply {
            text = "Затемнение фото: ${wallpaperDim.progress + 30}%"
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding(0, dp(5), 0, dp(2))
        }
        var wallpaperPreviewOverlay: View? = null
        wallpaperDim.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                wallpaperDimLabel.text = "Затемнение фото: ${progress + 30}%"
                val overlay = wallpaperPreviewOverlay
                overlay?.background = ColorDrawable((progress + 30) * 255 / 100 shl 24 or 0x00070A18)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        content.addView(wallpaperDimLabel)
        content.addView(wallpaperDim)
        val wallpaperPreview = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(116)).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
            background = glassBox("#663C3475", "#990C1023", "#887F78B8", 18)
            clipToOutline = true
        }
        val wallpaperPreviewImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            val savedWallpaper = prefs.getString(KEY_CUSTOM_WALLPAPER, null)
            if (!savedWallpaper.isNullOrBlank()) {
                try { setImageURI(Uri.parse(savedWallpaper)) } catch (_: Exception) {}
            } else {
                setImageDrawable(GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(85, 66, 145), Color.rgb(19, 25, 52), Color.rgb(14, 17, 32))
                ))
            }
        }
        wallpaperPreview.addView(wallpaperPreviewImage, FrameLayout.LayoutParams(-1, -1))
        val previewOverlay = View(this).apply {
            background = ColorDrawable((wallpaperDim.progress + 30) * 255 / 100 shl 24 or 0x00070A18)
        }
        wallpaperPreviewOverlay = previewOverlay
        wallpaperPreview.addView(previewOverlay, FrameLayout.LayoutParams(-1, -1))
        wallpaperPreview.addView(TextView(this).apply {
            text = "5В  ·  ПРЕДПРОСМОТР\nСледующий урок  ·  08:00"
            textSize = 14f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
        }, FrameLayout.LayoutParams(-1, -1))
        content.addView(wallpaperPreview)
        content.addView(Button(this).apply {
            text = "↺  Вернуть стандартный фон"
            setOnClickListener {
                prefs.edit().remove(KEY_CUSTOM_WALLPAPER).apply()
                recreate()
            }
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
                gravity = Gravity.CENTER_VERTICAL
                minHeight = dp(54)
                setPadding(dp(12), dp(9), dp(10), dp(9))
                background = glassBox("#55342D63", "#66302A50", "#557F78B8", 15)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(7)
                }
                content.addView(this)
                // Changes are staged in the dialog and written only after the user taps "Сохранить".
                // This keeps "Отмена" truly non-destructive.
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
        val rooms = settingSwitch("Показывать кабинеты в виджете", KEY_WIDGET_ROOMS, true)
        val homework = settingSwitch("Показывать счётчик ДЗ в виджете", KEY_WIDGET_HOMEWORK, true)
        val haptics = settingSwitch("Виброотклик при нажатиях", KEY_HAPTICS, true)

        section("ВИД И УДОБСТВО")
        val compact = settingSwitch("Компактные карточки уроков", KEY_COMPACT, false)
        val showHeaderAvatar = settingSwitch("Показывать аватарку в шапке приложения", KEY_SHOW_HEADER_AVATAR, true)
        val appRooms = settingSwitch("Показывать кабинеты в карточках приложения", KEY_APP_ROOMS, true)
        val showLessonNumbers = settingSwitch("Показывать номера уроков", KEY_SHOW_LESSON_NUMBERS, true)
        val showLessonProgress = settingSwitch("Показывать шкалу прогресса урока", KEY_SHOW_LESSON_PROGRESS, true)
        applyThemeToViewTree(content)
        val settingsDialog = AlertDialog.Builder(this)
            .setTitle("⚙  Настройки Schedule 5В")
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Сбросить") { _, _ ->
                prefs.edit().remove(KEY_APP_THEME).remove(KEY_WIDGET_THEME).remove(KEY_WALLPAPER_DIM)
                    .remove(KEY_ANIMATIONS).remove(KEY_WIDGET_ROOMS).remove(KEY_WIDGET_HOMEWORK)
                    .remove(KEY_HAPTICS).remove(KEY_COMPACT).remove(KEY_APP_ROOMS)
                    .remove(KEY_SHOW_LESSON_NUMBERS).remove(KEY_SHOW_LESSON_PROGRESS)
                    .remove(KEY_HOMEWORK_HIDE_DONE).remove(KEY_HOMEWORK_CONFIRM_DELETE).remove(KEY_HOMEWORK_SHOW_TIME)
                    .remove(ReminderScheduler.KEY_ENABLED).remove(ReminderScheduler.KEY_MINUTES)
                    .remove(ReminderScheduler.KEY_SOUND).remove(ReminderScheduler.KEY_VIBRATION)
                    .remove(ReminderScheduler.KEY_BYPASS_DND)
                    .remove(KEY_CUSTOM_WALLPAPER).remove(KEY_SHOW_HEADER_AVATAR).apply()
                ScheduleWidgetProvider.refreshAll(this)
                recreate()
            }
            .setPositiveButton("Сохранить") { _, _ ->
                prefs.edit()
                    .putInt(KEY_APP_THEME, appThemeSpinner.selectedItemPosition)
                    .putInt(KEY_WIDGET_THEME, widgetThemeSpinner.selectedItemPosition)
                    .putInt(KEY_WALLPAPER_DIM, wallpaperDim.progress + 30)
                    .putBoolean(KEY_ANIMATIONS, animations.isChecked)
                    .putBoolean(KEY_WIDGET_ROOMS, rooms.isChecked)
                    .putBoolean(KEY_WIDGET_HOMEWORK, homework.isChecked)
                    .putBoolean(KEY_HAPTICS, haptics.isChecked)
                    .putBoolean(KEY_COMPACT, compact.isChecked)
                    .putBoolean(KEY_SHOW_HEADER_AVATAR, showHeaderAvatar.isChecked)
                    .putBoolean(KEY_APP_ROOMS, appRooms.isChecked)
                    .putBoolean(KEY_SHOW_LESSON_NUMBERS, showLessonNumbers.isChecked)
                    .putBoolean(KEY_SHOW_LESSON_PROGRESS, showLessonProgress.isChecked)
                    .putBoolean(KEY_HOMEWORK_HIDE_DONE, hideCompletedHomework.isChecked)
                    .putBoolean(KEY_HOMEWORK_CONFIRM_DELETE, confirmHomeworkDelete.isChecked)
                    .putBoolean(KEY_HOMEWORK_SHOW_TIME, showHomeworkLessonTime.isChecked)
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
        settingsDialog.window?.setDimAmount(0.58f)
    }

    companion object {
        const val EXTRA_START_FOCUS = "com.example.schedule5v.EXTRA_START_FOCUS"
        const val REQUEST_WALLPAPER = 6402
        const val KEY_CUSTOM_WALLPAPER = "settings_custom_wallpaper_uri"
        const val KEY_SHOW_HEADER_AVATAR = "settings_show_header_avatar"
        const val KEY_WALLPAPER_DIM = "settings_wallpaper_dim"
        const val KEY_APP_THEME = "settings_app_theme"
        const val KEY_WIDGET_THEME = "settings_widget_theme"
        const val KEY_ANIMATIONS = "settings_animations"
        const val KEY_WIDGET_ROOMS = "settings_widget_rooms"
        const val KEY_WIDGET_HOMEWORK = "settings_widget_homework"
        const val KEY_HAPTICS = "settings_haptics"
        const val KEY_COMPACT = "settings_compact"
        const val KEY_APP_ROOMS = "settings_app_rooms"
        const val KEY_SHOW_LESSON_NUMBERS = "settings_show_lesson_numbers"
        const val KEY_SHOW_LESSON_PROGRESS = "settings_show_lesson_progress"
        const val KEY_HOMEWORK_HIDE_DONE = "settings_homework_hide_done"
        const val KEY_HOMEWORK_CONFIRM_DELETE = "settings_homework_confirm_delete"
        const val KEY_HOMEWORK_SHOW_TIME = "settings_homework_show_time"
    }

    private fun createAppBackdrop(light: Boolean): Drawable {
        val rawUri = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_WALLPAPER, null)
        if (!rawUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(rawUri)
                // Decode large camera photos at a screen-friendly size to avoid OOM
                // and handle both app-private file:// images and document-provider URIs.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                if (uri.scheme == "file") {
                    BitmapFactory.decodeFile(uri.path, bounds)
                } else {
                    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                }
                val sample = run {
                    var value = 1
                    while (bounds.outWidth / value > 2048 || bounds.outHeight / value > 2048) value *= 2
                    value.coerceAtLeast(1)
                }
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = if (uri.scheme == "file") {
                    BitmapFactory.decodeFile(uri.path, options)
                } else {
                    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                }
                if (bitmap != null) {
                    val photo = BitmapDrawable(resources, bitmap).apply {
                        gravity = android.view.Gravity.FILL
                    }
                    val dim = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_WALLPAPER_DIM, 60).coerceIn(30, 100)
                    val alpha = (dim * 255 / 100) shl 24
                    val scrim = ColorDrawable(if (light) alpha or 0x00FFFFFF else alpha or 0x00070A18)
                    return LayerDrawable(arrayOf(photo, scrim))
                }
            } catch (_: Exception) {
                getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .remove(KEY_CUSTOM_WALLPAPER).apply()
            }
        }
        return CinematicBackdropDrawable(light)
    }

    private fun applySystemBarTheme() {
        val light = getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_APP_THEME, 0) == 7
        val barColor = if (light) Color.rgb(246, 247, 252) else Color.rgb(9, 10, 20)
        window.statusBarColor = barColor
        window.navigationBarColor = barColor
        var flags = window.decorView.systemUiVisibility
        val lightStatus = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        flags = if (light) flags or lightStatus else flags and lightStatus.inv()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lightNavigation = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            flags = if (light) flags or lightNavigation else flags and lightNavigation.inv()
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun dp(value: Int): Int {
        val density = resources?.displayMetrics?.density ?: 1f
        return (value * density).toInt()
    }
}
