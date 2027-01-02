package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.CountDownTimer
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import androidx.exifinterface.media.ExifInterface
import com.googlecode.tesseract.android.TessBaseAPI

class LocalAiActivity : Activity() {
    private var purple = Color.rgb(195, 174, 255)
    private var white = Color.rgb(246, 243, 255)
    private var muted = Color.rgb(177, 169, 199)
    private var backdropTop = Color.rgb(9, 10, 23)
    private var backdropMid = Color.rgb(34, 22, 61)
    private var backdropBottom = Color.rgb(12, 15, 32)
    private var heroTop = Color.rgb(70, 52, 112)
    private var heroBottom = Color.rgb(28, 27, 57)
    private var cardTop = Color.rgb(54, 43, 82)
    private var cardBottom = Color.rgb(22, 23, 45)
    private var border = Color.argb(145, 195, 174, 255)
    private var sectionColor = Color.rgb(157, 143, 193)
    private var positiveAccent = Color.rgb(126, 236, 187)
    private var isLightTheme = false

    private fun loadTheme() {
        val theme = getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE)
            .getInt(MainActivity.KEY_APP_THEME, 0).coerceIn(0, 7)
        isLightTheme = theme == 7
        val palette = when (theme) {
            1 -> intArrayOf(0xFF071B2A.toInt(), 0xFF103D58.toInt(), 0xFF091827.toInt(),
                0xFF18506A.toInt(), 0xFF102B43.toInt(), 0xFF14364B.toInt(), 0xFF0B2233.toInt(),
                0xFF8BDCF5.toInt(), 0xFFF0FAFF.toInt(), 0xFFB5D8E8.toInt(), 0xFF6CC8EA.toInt())
            2 -> intArrayOf(0xFF29101F.toInt(), 0xFF57233F.toInt(), 0xFF1C101E.toInt(),
                0xFF713451.toInt(), 0xFF3B1C32.toInt(), 0xFF4A203B.toInt(), 0xFF261526.toInt(),
                0xFFFFB5D9.toInt(), 0xFFFFF3F8.toInt(), 0xFFE2B8CC.toInt(), 0xFFE58AB8.toInt())
            3 -> intArrayOf(0xFF071E1A.toInt(), 0xFF12483B.toInt(), 0xFF081B19.toInt(),
                0xFF1A5948.toInt(), 0xFF102F29.toInt(), 0xFF143A30.toInt(), 0xFF0B241E.toInt(),
                0xFF9CEBC7.toInt(), 0xFFF0FFF7.toInt(), 0xFFB8D7C8.toInt(), 0xFF72D7A7.toInt())
            4 -> intArrayOf(0xFF090A0D.toInt(), 0xFF191B22.toInt(), 0xFF050609.toInt(),
                0xFF30333D.toInt(), 0xFF191B22.toInt(), 0xFF22252D.toInt(), 0xFF101217.toInt(),
                0xFFD8D8E5.toInt(), 0xFFF5F5F7.toInt(), 0xFFB5B7C2.toInt(), 0xFFB9BAC7.toInt())
            5 -> intArrayOf(0xFF080B14.toInt(), 0xFF111827.toInt(), 0xFF060914.toInt(),
                0xFF202C43.toInt(), 0xFF101827.toInt(), 0xFF172235.toInt(), 0xFF0A1220.toInt(),
                0xFFE2E8F0.toInt(), 0xFFF8FAFC.toInt(), 0xFFB9C4D5.toInt(), 0xFF9DB8E8.toInt())
            6 -> intArrayOf(0xFF000000.toInt(), 0xFF090909.toInt(), 0xFF000000.toInt(),
                0xFF171717.toInt(), 0xFF050505.toInt(), 0xFF101010.toInt(), 0xFF000000.toInt(),
                0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFBDBDBD.toInt(), 0xFFFFFFFF.toInt())
            7 -> intArrayOf(0xFFF2F4FA.toInt(), 0xFFE6EAF4.toInt(), 0xFFF8F9FC.toInt(),
                0xFFFFFFFF.toInt(), 0xFFE8ECF5.toInt(), 0xFFFFFFFF.toInt(), 0xFFF0F2F8.toInt(),
                0xFF5B4BB1.toInt(), 0xFF202438.toInt(), 0xFF626A7C.toInt(), 0xFF6B5CC4.toInt())
            else -> intArrayOf(0xFF090A17.toInt(), 0xFF22163D.toInt(), 0xFF0C0F20.toInt(),
                0xFF463470.toInt(), 0xFF1C1B39.toInt(), 0xFF362B52.toInt(), 0xFF16172D.toInt(),
                0xFFC3AEFF.toInt(), 0xFFF6F3FF.toInt(), 0xFFB1A9C7.toInt(), 0xFF9D8FC1.toInt())
        }
        backdropTop = palette[0]; backdropMid = palette[1]; backdropBottom = palette[2]
        heroTop = palette[3]; heroBottom = palette[4]
        cardTop = palette[5]; cardBottom = palette[6]
        purple = palette[7]; white = palette[8]; muted = palette[9]
        sectionColor = palette[10]
        border = Color.argb(145, Color.red(purple), Color.green(purple), Color.blue(purple))
        positiveAccent = accentVariant(22f)
    }
    private var subject = "Все предметы"
    private lateinit var content: LinearLayout
    private val photoRequestCode = 5107
    private val animatedViews = mutableListOf<View>()
    private var pendingOcrLanguage = "rus"
    private val ocrExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadTheme()
        window.statusBarColor = backdropTop
        window.navigationBarColor = backdropBottom
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            val lightBars = getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE)
                .getInt(MainActivity.KEY_APP_THEME, 0) == 7
            window.decorView.systemUiVisibility = if (lightBars)
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(16))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(backdropTop, backdropMid, backdropBottom))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@LocalAiActivity).apply {
                text = "‹"; textSize = 34f; setTextColor(white); gravity = Gravity.CENTER
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dp(42), dp(44)))
            addView(LinearLayout(this@LocalAiActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(this@LocalAiActivity).apply {
                    text = "5В · УЧЁБА"; textSize = 10f; letterSpacing = .16f
                    setTextColor(purple); setTypeface(typeface, Typeface.BOLD)
                })
                addView(TextView(this@LocalAiActivity).apply {
                    text = "Твой учебный центр"; textSize = 16f; setTextColor(white)
                    setTypeface(typeface, Typeface.BOLD)
                })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(pill("НА УСТРОЙСТВЕ", positiveAccent))
        }
        content.addView(top)
        content.addView(TextView(this).apply {
            text = "УЧИСЬ УМНЕЕ"; textSize = 10f; letterSpacing = .2f
            setTextColor(sectionColor); setPadding(dp(3), dp(18), 0, dp(5))
        })
        content.addView(TextView(this).apply {
            text = "Твой прогресс.\nТвои правила."; textSize = 30f
            setTextColor(white); setTypeface(typeface, Typeface.BOLD)
            setLineSpacing(dp(1).toFloat(), 1f)
        })
        content.addView(TextView(this).apply {
            text = "Инструменты для домашних заданий, повторения и английского."
            textSize = 12f; setTextColor(muted); setPadding(dp(2), dp(6), dp(2), dp(14))
        })
        val hero = glassPanel(22, true)
        hero.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@LocalAiActivity).apply {
                text = "✦  ЛОКАЛЬНЫЙ РЕЖИМ"; textSize = 11f; letterSpacing = .07f
                setTextColor(positiveAccent); setTypeface(typeface, Typeface.BOLD)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(pill("OFFLINE", positiveAccent))
        })
        hero.addView(TextView(this).apply {
            text = "Личные учебные записи остаются на телефоне. Объяснения, тренировки и планирование работают без отправки данных в облако."
            textSize = 12f; setTextColor(white); setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, dp(10), 0, dp(2))
        })
        hero.addView(TextView(this).apply {
            text = "Локальная языковая модель ещё не установлена — сложные ответы пока ограничены учебной базой."
            textSize = 10f; setTextColor(muted); setPadding(0, dp(8), 0, 0)
        })
        content.addView(hero)
        content.addView(sectionTitle("ВЫБЕРИ ПРЕДМЕТ"))
        val subjectSpinner = Spinner(this).apply {
            adapter = themedSubjectAdapter(LocalStudyEngine.subjects())
            setSelection(0); setPadding(dp(10), dp(5), dp(10), dp(5))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    subject = LocalStudyEngine.subjects()[position]
                }
            }
        }
        subjectSpinner.background = rounded(Color.argb(105, Color.red(purple), Color.green(purple), Color.blue(purple)), 14, border)
        content.addView(subjectSpinner, LinearLayout.LayoutParams(-1, dp(48)))
        content.addView(sectionTitle("УЧЕБНЫЕ ИНСТРУМЕНТЫ"))
        val grid = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        grid.addView(actionCard("✧", "Объяснить", "Разобрать тему", purple) { askExplanation() },
            LinearLayout.LayoutParams(0, dp(126), 1f).apply { rightMargin = dp(6) })
        grid.addView(actionCard("◈", "Мини-тест", "Проверить себя", accentVariant(32f)) { createQuiz() },
            LinearLayout.LayoutParams(0, dp(126), 1f).apply { leftMargin = dp(6) })
        content.addView(grid)
        val grid2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        grid2.addView(actionCard("Aa", "Английский", "Проверить фразу", accentVariant(-32f)) { checkEnglish() },
            LinearLayout.LayoutParams(0, dp(126), 1f).apply { rightMargin = dp(6) })
        grid2.addView(actionCard("✦", "Карточка дня", "Запомнить главное", accentVariant(58f)) { showFlashcard() },
            LinearLayout.LayoutParams(0, dp(126), 1f).apply { leftMargin = dp(6) })
        content.addView(grid2)
        content.addView(sectionTitle("ПОРЯДОК В ДЕЛАХ"))
        actionRow("☷", "План домашних заданий", "Ближайшие записи из твоего расписания") { showHomeworkPlan() }
        actionRow("◉", "План на 15 минут", "Разбей подготовку на короткие шаги") { showStudySprint() }
        actionRow("∑", "Решить пример", "Скобки, дробные числа и порядок действий — офлайн") { solveExample() }
        actionRow("▧", "Сканировать фото", "Русский или английский текст · полностью офлайн") { pickPhoto() }
        content.addView(TextView(this).apply {
            text = "Сделано для 5В  ·  данные не отправляются в облако"
            setTextColor(muted); textSize = 10f
            gravity = Gravity.CENTER; setPadding(0, dp(22), 0, dp(12))
        })
        setContentView(root)
        content.post { animateEntrance() }
    }

    private fun themedSubjectAdapter(items: List<String>) = object : ArrayAdapter<String>(
        this, android.R.layout.simple_spinner_item, items
    ) {
        private fun label(position: Int, recycled: View?, dropdown: Boolean): TextView {
            return (recycled as? TextView ?: TextView(this@LocalAiActivity)).apply {
                text = getItem(position).orEmpty()
                textSize = 13f
                setTextColor(if (isLightTheme) Color.rgb(38, 42, 58) else white)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(if (dropdown) 10 else 4), dp(12), dp(if (dropdown) 10 else 4))
                if (dropdown) background = GradientDrawable().apply { setColor(cardBottom) }
            }
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            label(position, convertView, false)

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
            label(position, convertView, true)
    }

    private fun inputForeground(): Int = if (isLightTheme) Color.rgb(38, 42, 58) else white
    private fun inputPlaceholder(): Int = if (isLightTheme) Color.rgb(104, 110, 128) else muted

    private fun askExplanation() {
        val input = EditText(this).apply { hint = "Например: дроби или is / are"; setTextColor(inputForeground()); setHintTextColor(inputPlaceholder()) }
        AlertDialog.Builder(this).setTitle("Что разберём?").setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Объяснить") { _, _ -> showResult(LocalStudyEngine.explain(subject, input.text.toString())) }.show()
    }

    private fun createQuiz() {
        val questions = LocalStudyEngine.quizSet(subject, 5)
        if (questions.isEmpty()) {
            showResult("Для этого предмета пока нет вопросов. Попробуй выбрать другой предмет.")
            return
        }
        var index = 0
        var score = 0
        var answered = false
        val question = TextView(this).apply {
            textSize = 17f; setTextColor(white); setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(12))
        }
        val counter = TextView(this).apply {
            textSize = 10f; letterSpacing = .12f; setTextColor(purple)
        }
        val answer = EditText(this).apply {
            hint = "Твой ответ"; setTextColor(inputForeground()); setHintTextColor(inputPlaceholder())
            setSingleLine(true)
        }
        val feedback = TextView(this).apply {
            textSize = 12f; setTextColor(muted); setPadding(0, dp(10), 0, 0)
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            addView(counter); addView(question); addView(answer)
            addView(feedback)
        }
        fun renderQuestion() {
            counter.text = "ВОПРОС ${index + 1} ИЗ ${questions.size}  ·  ${questions[index].subject.uppercase(Locale.ROOT)}"
            question.text = questions[index].question
            answer.setText("")
            answer.isEnabled = true
            feedback.text = ""
            answered = false
        }
        val dialog = AlertDialog.Builder(this).setTitle("Мини-тест · 5В")
            .setView(panel).setNegativeButton("Выйти", null)
            .setPositiveButton("Ответить", null).create()
        dialog.setOnShowListener {
            val button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            button.setOnClickListener {
                if (!answered) {
                    val typed = answer.text.toString().trim()
                    if (typed.isBlank()) {
                        feedback.text = "Сначала напиши ответ."
                        return@setOnClickListener
                    }
                    val current = questions[index]
                    val correct = typed.equals(current.answer, ignoreCase = true)
                    if (correct) score++
                    answered = true
                    answer.isEnabled = false
                    feedback.text = if (correct) {
                        "✓ Верно! ${current.explanation}"
                    } else {
                        "Правильный ответ: ${current.answer}. ${current.explanation}"
                    }
                    feedback.setTextColor(if (correct) positiveAccent else Color.rgb(255, 190, 160))
                    button.text = if (index == questions.lastIndex) "Результат" else "Далее"
                } else if (index == questions.lastIndex) {
                    question.text = "Тест завершён!"
                    counter.text = "ТВОЙ РЕЗУЛЬТАТ"
                    feedback.text = "$score из ${questions.size} правильных ответов"
                    feedback.setTextColor(purple)
                    answer.visibility = View.GONE
                    button.text = "Готово"
                    button.setOnClickListener { dialog.dismiss() }
                } else {
                    index++
                    renderQuestion()
                    button.text = "Ответить"
                }
            }
        }
        renderQuestion()
        dialog.show()
    }

    private fun checkEnglish() {
        val input = EditText(this).apply { hint = "Напиши предложение на английском"; setTextColor(inputForeground()); setHintTextColor(inputPlaceholder()) }
        AlertDialog.Builder(this).setTitle("Проверка английского").setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Проверить") { _, _ -> showResult(LocalStudyEngine.checkEnglish(input.text.toString())) }.show()
    }

    private fun showFlashcard() {
        val topic = LocalStudyEngine.dailyFlashcard(subject)
        if (topic == null) { showResult("Пока нет карточек для этого предмета."); return }
        val body = TextView(this).apply {
            text = topic.question; textSize = 19f; gravity = Gravity.CENTER
            setTextColor(white); setPadding(dp(12), dp(28), dp(12), dp(28))
        }
        val dialog = AlertDialog.Builder(this).setTitle("КАРТОЧКА · " + topic.title)
            .setView(body).setNegativeButton("Пропустить", null).setPositiveButton("Показать ответ", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                body.text = topic.answer + "\n\n" + topic.explanation
                body.animate().alpha(.2f).setDuration(100).withEndAction {
                    body.animate().alpha(1f).setDuration(180).start()
                }.start()
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).text = "Запомнил"
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { dialog.dismiss() }
            }
        }
        dialog.show()
    }

    private fun showHomeworkPlan() {
        val tasks = LocalStudyEngine.homeworkPlan(getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE))
        showResult(if (tasks.isEmpty()) "Сохранённых домашних заданий пока нет."
        else "БЛИЖАЙШИЕ ЗАДАНИЯ\n\n" + tasks.joinToString("\n\n") + "\n\nСовет: начни с самого раннего срока и делай короткие перерывы.")
    }

    private fun showStudySprint() {
        val tasks = LocalStudyEngine.homeworkPlan(getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE))
        val first = tasks.firstOrNull()
        var remaining = 15 * 60 * 1000L
        var timer: CountDownTimer? = null
        var running = false

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(heroTop, heroBottom)).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), border)
            }
        }
        val eyebrow = TextView(this).apply {
            text = "ФОКУС · БЕЗ ОТВЛЕЧЕНИЙ"; textSize = 10f; letterSpacing = .13f
            setTextColor(purple); setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
        }
        val clock = TextView(this).apply {
            text = "15:00"; textSize = 43f; letterSpacing = .04f
            setTextColor(white); setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(8))
        }
        val status = TextView(this).apply {
            text = "Готов начать?"; textSize = 12f; setTextColor(muted); gravity = Gravity.CENTER
        }
        val progress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 900; progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(70,
                Color.red(purple), Color.green(purple), Color.blue(purple)))
        }
        val task = TextView(this).apply {
            text = if (first == null) "1 · Подготовь учебник и тетрадь\n2 · Выбери одну задачу\n3 · Проверь результат в конце"
                else "ТВОЯ БЛИЖАЙШАЯ ЗАПИСЬ\n\n$first\n\nРаботай только над этой задачей."
            textSize = 12f; setTextColor(white); setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, dp(16), 0, dp(8))
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0)
        }
        fun control(label: String, accent: Int, action: () -> Unit) = TextView(this).apply {
            text = label; textSize = 12f; gravity = Gravity.CENTER
            setTextColor(accent); setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(17), dp(12), dp(17), dp(12))
            background = rounded(Color.argb(34, Color.red(accent), Color.green(accent), Color.blue(accent)),
                30, Color.argb(115, Color.red(accent), Color.green(accent), Color.blue(accent)))
            isClickable = true; isFocusable = true; setOnClickListener { action() }
        }
        val startButton = control("Начать", purple) { }
        val resetButton = control("Сначала", purple) { }
        controls.addView(startButton, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        controls.addView(resetButton, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
        panel.addView(eyebrow); panel.addView(clock)
        panel.addView(progress, LinearLayout.LayoutParams(-1, dp(5)))
        panel.addView(status); panel.addView(task); panel.addView(controls)

        fun renderTime() {
            val totalSeconds = (remaining / 1000L).coerceAtLeast(0)
            clock.text = String.format(java.util.Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
            progress.progress = ((900_000L - remaining).coerceIn(0L, 900_000L) / 1000L).toInt()
        }
        val dialog = AlertDialog.Builder(this).setTitle("Учебный спринт").setView(panel)
            .setNegativeButton("Закрыть", null).create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            startButton.setOnClickListener {
                if (running) {
                    timer?.cancel(); running = false
                    startButton.text = "Продолжить"; status.text = "Пауза · можно перевести дыхание"
                } else {
                    if (remaining <= 0L) remaining = 900_000L
                    running = true; startButton.text = "Пауза"; status.text = "Сосредоточься на одной задаче"
                    timer = object : CountDownTimer(remaining, 1000L) {
                        override fun onTick(millisUntilFinished: Long) {
                            remaining = millisUntilFinished; renderTime()
                        }
                        override fun onFinish() {
                            remaining = 0L; running = false; renderTime()
                            startButton.text = "Ещё 15 минут"
                            status.text = "Отличная работа! Спринт завершён."
                        }
                    }.start()
                }
            }
            resetButton.setOnClickListener {
                timer?.cancel(); running = false; remaining = 900_000L
                renderTime(); startButton.text = "Начать"; status.text = "Готов начать?"
            }
        }
        dialog.setOnDismissListener { timer?.cancel() }
        renderTime()
        dialog.show()
    }

    private fun solveExample() {
        val input = EditText(this).apply {
            hint = "Например: (24 + 6) / 5"
            setTextColor(inputForeground())
            setHintTextColor(inputPlaceholder())
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        AlertDialog.Builder(this).setTitle("Решить пример")
            .setView(input).setNegativeButton("Отмена", null)
            .setPositiveButton("Вычислить") { _, _ ->
                showResult(LocalStudyEngine.solveMath(input.text.toString()))
            }.show()
    }

    private fun pickPhoto() {
        AlertDialog.Builder(this)
            .setTitle("Язык на фотографии")
            .setItems(arrayOf("Русский", "Английский / латиница")) { _, which ->
                pendingOcrLanguage = if (which == 0) "rus" else "eng"
                val picker = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                @Suppress("DEPRECATION")
                startActivityForResult(Intent.createChooser(picker, "Выбрать фото задания"), photoRequestCode)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    @Deprecated("Uses the platform image picker for compatibility with the current minSdk.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != photoRequestCode || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        recognizePhoto(uri)
    }

    private fun recognizePhoto(uri: Uri) {
        if (pendingOcrLanguage == "rus") {
            recognizeRussianPhoto(uri)
            return
        }
        val progress = AlertDialog.Builder(this).setTitle("Распознаю текст")
            .setMessage("Английский текст обрабатывается на устройстве…").setCancelable(false).create()
        progress.show()
        try {
            val image = InputImage.fromFilePath(this, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image).addOnSuccessListener { result ->
                recognizer.close(); progress.dismiss()
                if (result.text.isBlank()) showResult("Текст не найден. Попробуй снимок без бликов и с хорошим освещением.")
                else showRecognizedText(result.text.trim())
            }.addOnFailureListener { error ->
                recognizer.close(); progress.dismiss()
                showResult("Не удалось распознать изображение: " + (error.localizedMessage ?: "ошибка обработки"))
            }
        } catch (error: Exception) {
            progress.dismiss()
            showResult("Не удалось открыть изображение: " + (error.localizedMessage ?: "ошибка файла"))
        }
    }

    private fun recognizeRussianPhoto(uri: Uri) {
        val progress = AlertDialog.Builder(this).setTitle("Распознаю русский текст")
            .setMessage("Фото обрабатывается локальной русской моделью. Интернет не используется…")
            .setCancelable(false).create()
        progress.show()
        ocrExecutor.execute {
            var bitmap: Bitmap? = null
            var tess: TessBaseAPI? = null
            try {
                bitmap = decodeOcrBitmap(uri)
                val dataRoot = File(filesDir, "tesseract")
                val tessData = File(dataRoot, "tessdata")
                if (!tessData.exists() && !tessData.mkdirs()) {
                    throw IllegalStateException("Не удалось создать папку модели")
                }
                val model = File(tessData, "rus.traineddata")
                if (!model.exists() || model.length() < 3_000_000L) {
                    assets.open("tessdata/rus.traineddata").use { input ->
                        FileOutputStream(model).use { output -> input.copyTo(output) }
                    }
                }
                tess = TessBaseAPI()
                if (!tess.init(dataRoot.absolutePath + File.separator, "rus", TessBaseAPI.OEM_LSTM_ONLY)) {
                    throw IllegalStateException("Не удалось загрузить русскую OCR-модель")
                }
                tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                tess.setImage(bitmap)
                val recognized = tess.getUTF8Text()?.trim().orEmpty()
                mainHandler.post {
                    if (!isFinishing && !isDestroyed) {
                        progress.dismiss()
                        if (recognized.isBlank()) {
                            showResult("Русский текст не найден. Сними страницу ровно, без бликов и с хорошим освещением.")
                        } else {
                            showRecognizedText(recognized)
                        }
                    }
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (!isFinishing && !isDestroyed) {
                        progress.dismiss()
                        showResult("Не удалось распознать фото: " + (error.localizedMessage ?: "ошибка обработки"))
                    }
                }
            } finally {
                tess?.recycle()
                bitmap?.recycle()
            }
        }
    }

    private fun decodeOcrBitmap(uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Не удалось открыть фотографию")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Не удалось определить размер фотографии")
        }
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 2400) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalArgumentException("Не удалось прочитать изображение")
        val orientation = contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return decoded
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
            if (it !== decoded) decoded.recycle()
        }
    }

    override fun onDestroy() {
        ocrExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun showRecognizedText(text: String) {
        val editor = EditText(this).apply {
            setText(text)
            setTextColor(inputForeground())
            setHintTextColor(inputPlaceholder())
            textSize = 14f
            gravity = Gravity.TOP or Gravity.START
            minLines = 7
            maxLines = 14
            setPadding(dp(13), dp(12), dp(13), dp(12))
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(cardTop, cardBottom)
            ).apply {
                cornerRadius = dp(15).toFloat()
                setStroke(dp(1), border)
            }
        }
        val content = ScrollView(this).apply {
            isFillViewport = true
            addView(editor, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        AlertDialog.Builder(this).setTitle("Проверь распознанный текст")
            .setMessage("Можно исправить ошибки распознавания прямо здесь.")
            .setView(content)
            .setNegativeButton("Закрыть", null)
            .setPositiveButton("Копировать") { _, _ ->
                val correctedText = editor.text.toString().trim()
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Текст задания", correctedText))
                android.widget.Toast.makeText(this, "Текст скопирован", android.widget.Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun actionCard(icon: String, title: String, subtitle: String, accent: Int, click: () -> Unit): View {
        return glassPanel(19, false).apply {
            setPadding(dp(13), dp(12), dp(12), dp(12)); isClickable = true; isFocusable = true
            setOnClickListener {
                animate().scaleX(.97f).scaleY(.97f).setDuration(75).withEndAction {
                    animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                }.start()
                click()
            }
            addView(TextView(this@LocalAiActivity).apply {
                text = icon; textSize = 23f; setTextColor(accent); setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@LocalAiActivity).apply {
                text = title; textSize = 14f; setTextColor(white); setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(2))
            })
            addView(TextView(this@LocalAiActivity).apply { text = subtitle; textSize = 10f; setTextColor(muted) })
        }
    }

    private fun actionRow(icon: String, title: String, subtitle: String, click: () -> Unit) {
        val row = glassPanel(17, false).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            isClickable = true; isFocusable = true
            contentDescription = "$title. $subtitle"
            minimumHeight = dp(62)
            setOnClickListener {
                if (getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE)
                        .getBoolean(MainActivity.KEY_HAPTICS, true)) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                }
                animate().scaleX(.985f).scaleY(.985f).setDuration(75L).withEndAction {
                    animate().scaleX(1f).scaleY(1f).setDuration(155L)
                        .setInterpolator(DecelerateInterpolator()).withEndAction { click() }.start()
                }.start()
            }
        }
        row.addView(TextView(this).apply {
            text = icon; textSize = 23f; setTextColor(purple); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        row.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@LocalAiActivity).apply {
                text = title; textSize = 13f; setTextColor(white); setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@LocalAiActivity).apply {
                text = subtitle; textSize = 10f; setTextColor(muted); setPadding(0, dp(3), 0, 0)
            })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply { text = "›"; textSize = 25f; setTextColor(purple) })
        content.addView(row)
    }

    private fun sectionTitle(label: String) = TextView(this).apply {
        text = label; textSize = 10f; letterSpacing = .15f
        setTextColor(sectionColor); setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(3), dp(19), 0, dp(8))
    }

    private fun pill(label: String, color: Int) = TextView(this).apply {
        text = label; textSize = 9f; letterSpacing = .06f; setTextColor(color)
        setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
        setPadding(dp(9), dp(6), dp(9), dp(6))
        background = rounded(Color.argb(28, Color.red(color), Color.green(color), Color.blue(color)), 30,
            Color.argb(100, Color.red(color), Color.green(color), Color.blue(color)))
    }

    private fun glassPanel(radius: Int, hero: Boolean) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            if (hero) intArrayOf(heroTop, heroBottom)
            else intArrayOf(cardTop, cardBottom)).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), if (hero) border else Color.argb(105,
                Color.red(purple), Color.green(purple), Color.blue(purple)))
        }
        setPadding(dp(14), dp(13), dp(14), dp(13))
        layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        animatedViews.add(this)
    }

    private fun accentVariant(hueShift: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(purple, hsv)
        hsv[0] = (hsv[0] + hueShift + 360f) % 360f
        hsv[1] = (hsv[1] * 0.72f).coerceIn(0.28f, 0.78f)
        hsv[2] = maxOf(hsv[2], 0.78f)
        return Color.HSVToColor(hsv)
    }

    private fun rounded(fill: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }

    private fun animateEntrance() {
        animatedViews.forEachIndexed { index, view ->
            view.alpha = 0f; view.translationY = dp(16).toFloat()
            view.animate().alpha(1f).translationY(0f)
                .setStartDelay((index * 55L).coerceAtMost(440L))
                .setDuration(360).setInterpolator(DecelerateInterpolator()).start()
        }
    }

    private fun showResult(message: String) {
        AlertDialog.Builder(this).setTitle("5В · учебный центр")
            .setMessage(message).setPositiveButton("Понятно", null).show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
