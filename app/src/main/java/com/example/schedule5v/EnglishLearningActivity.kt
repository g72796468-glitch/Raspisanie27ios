package com.example.schedule5v

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Offline English course for grades 4–5. Progress is stored on this device. */
class EnglishLearningActivity : Activity() {
    private data class Lesson(
        val id: String, val title: String, val level: String, val summary: String,
        val rule: String, val examples: List<String>, val question: String,
        val options: List<String>, val answer: Int, val hint: String
    )

    private val lessons = listOf(
        Lesson("to_be", "Глагол TO BE", "4 класс", "Формы am, is и are",
            "У TO BE три формы: AM, IS и ARE. Выбираем их по местоимению.",
            listOf("I am a student. — Я ученик.", "He is my friend. — Он мой друг.", "We are ready. — Мы готовы."),
            "She ___ happy.", listOf("am", "is", "are"), 1, "I → am · He / She / It → is · You / We / They → are."),
        Lesson("pronouns", "Местоимения", "4 класс", "I, you, he, she, it, we, they",
            "Местоимение заменяет имя или предмет.",
            listOf("I — я · You — ты / вы", "He — он · She — она · It — оно", "We — мы · They — они"),
            "Tom is my brother. ___ is 10.", listOf("He", "She", "They"), 0, "Tom — мальчик, поэтому используем HE."),
        Lesson("articles", "Артикли A / AN", "4–5 класс", "Когда ставить a или an",
            "A и AN ставятся перед одним предметом. A — перед согласным звуком, AN — перед гласным.",
            listOf("a book — книга", "an apple — яблоко", "an orange — апельсин"),
            "I have ___ umbrella.", listOf("a", "an", "the"), 1, "Umbrella начинается с гласного звука: AN."),
        Lesson("present", "Present Simple", "5 класс", "Привычки и регулярные действия",
            "С I / You / We / They — обычная форма глагола. С He / She / It обычно добавляем -s.",
            listOf("I play football.", "She plays tennis.", "We go to school."),
            "He ___ football every day.", listOf("play", "plays", "playing"), 1, "С HE добавляем -s: plays."),
        Lesson("have", "HAVE GOT / HAS GOT", "5 класс", "Как сказать, что что-то есть",
            "С I / You / We / They — HAVE GOT. С He / She / It — HAS GOT.",
            listOf("I have got a dog.", "She has got a cat."),
            "My friend ___ got a bike.", listOf("have", "has", "are"), 1, "My friend = he / she, поэтому HAS GOT."),
        Lesson("negative", "Отрицания DON'T / DOESN'T", "5 класс", "Как сказать «не делаю»",
            "С I / You / We / They используем DON'T. С He / She / It — DOESN'T. После них глагол без -s.",
            listOf("I don't like milk.", "She doesn't play tennis.", "He doesn't go to school on Sunday."),
            "Tom ___ like fish.", listOf("don't", "doesn't", "isn't"), 1, "Tom = he, поэтому DOESN'T."),
        Lesson("questions", "Вопросы DO / DOES", "5 класс", "Как задавать простые вопросы",
            "В начале вопроса ставим DO с I / you / we / they и DOES с he / she / it.",
            listOf("Do you like music?", "Does she play chess?", "После DOES глагол без -s."),
            "___ your sister speak English?", listOf("Do", "Does", "Is"), 1, "Your sister = she, поэтому DOES."),
        Lesson("can", "CAN / CAN'T", "4–5 класс", "Умею и не умею",
            "CAN означает «могу / умею», CAN'T — «не могу». После CAN глагол без to и без -s.",
            listOf("I can swim.", "Birds can fly.", "He can't drive a car."),
            "A fish ___ swim.", listOf("can", "cans", "is"), 0, "После подлежащего A fish ставим CAN."),
        Lesson("prepositions", "Предлоги места", "4–5 класс", "Где находится предмет",
            "IN — внутри, ON — на поверхности, UNDER — под предметом, NEXT TO — рядом.",
            listOf("The book is on the table.", "The cat is under the chair.", "The pen is in the bag."),
            "The shoes are ___ the bed (под кроватью).", listOf("on", "under", "in"), 1, "UNDER означает «под»."),
        Lesson("past", "Past Simple: WAS / WERE", "5 класс", "Где и каким был раньше",
            "WAS используем с I / he / she / it. WERE — с you / we / they.",
            listOf("I was at home yesterday.", "They were happy.", "She was at school."),
            "We ___ in the park yesterday.", listOf("was", "were", "are"), 1, "We сочетается с WERE.")
    )

    private val words = listOf(
        "school" to "школа", "teacher" to "учитель", "homework" to "домашнее задание",
        "lesson" to "урок", "friend" to "друг", "always" to "всегда",
        "usually" to "обычно", "sometimes" to "иногда", "beautiful" to "красивый",
        "because" to "потому что", "together" to "вместе", "different" to "разный",
        "between" to "между", "weather" to "погода", "yesterday" to "вчера",
        "tomorrow" to "завтра", "early" to "рано",
        "interesting" to "интересный", "important" to "важный"
    )
    private val prefs by lazy { getSharedPreferences("english_learning", MODE_PRIVATE) }
    private var tab = "grammar"
    private var lesson = lessons.first()
    private var wordIndex = 0
    private var wordRevealed = false
    private var answered = false
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private lateinit var body: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 10, 25)
        window.navigationBarColor = Color.rgb(12, 10, 25)
        textToSpeech = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) textToSpeech?.language = Locale.US
        }
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(25, 19, 51), Color.rgb(9, 11, 24), Color.rgb(35, 20, 57)))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("‹", 30f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(48)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label("ENGLISH LEARNING", 10f, Color.rgb(190, 166, 255), true))
        titles.addView(label("Английский без скуки", 20f, Color.WHITE, true))
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(label("${completed()}/${lessons.size}", 13f, Color.WHITE, true).apply {
            background = shape("#665D438E", "#887E70B8", 24)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        })
        root.addView(header)
        root.addView(label("Короткие уроки для 4–5 класса · работает офлайн", 12f, Color.LTGRAY, false).apply {
            setPadding(dp(42), 0, 0, dp(12))
        })
        val tabs = LinearLayout(this).apply { gravity = Gravity.CENTER }
        listOf("grammar" to "Grammar", "words" to "Words", "practice" to "Practice", "progress" to "Progress").forEach { (id, name) ->
            tabs.addView(label(name, 11f, if (tab == id) Color.WHITE else Color.LTGRAY, tab == id).apply {
                gravity = Gravity.CENTER
                setPadding(dp(7), dp(10), dp(7), dp(10))
                if (tab == id) background = shape("#665D438E", "#887E70B8", 22)
                setOnClickListener { tab = id; render() }
            }, LinearLayout.LayoutParams(0, dp(42), 1f))
        }
        root.addView(tabs)
        val scroll = ScrollView(this).apply { clipToPadding = false }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(16)) }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val appLight = getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE).getInt(MainActivity.KEY_APP_THEME, 0) == 7
        root.background = AppBackdrop.create(this, appLight, root.background)
        setContentView(root)
        when (tab) {
            "grammar" -> grammar()
            "words" -> vocabulary()
            "practice" -> practice()
            "progress" -> progress()
        }
        root.alpha = 0f
        root.animate().alpha(1f).setDuration(220).start()
    }

    private fun grammar() {
        card {
            addView(label("YOUR NEXT STEP", 10f, Color.rgb(190, 166, 255), true))
            addView(label("Учимся маленькими шагами ✦", 18f, Color.WHITE, true))
            addView(label("Выбери тему, прочитай правило и выполни короткое задание.", 13f, Color.LTGRAY, false))
        }
        lessons.forEach { item ->
            card {
                orientation = LinearLayout.HORIZONTAL
                val info = LinearLayout(this@EnglishLearningActivity).apply { orientation = LinearLayout.VERTICAL }
                info.addView(label(item.level.uppercase(), 10f, Color.rgb(190, 166, 255), true))
                info.addView(label(item.title, 16f, Color.WHITE, true))
                info.addView(label(item.summary, 12f, Color.LTGRAY, false))
                addView(info, LinearLayout.LayoutParams(0, -2, 1f))
                addView(label(if (prefs.getBoolean("done_${item.id}", false)) "✓" else "›", 22f, Color.WHITE, true))
                setOnClickListener { lesson = item; tab = "practice"; answered = false; render() }
            }
        }
    }

    private fun vocabulary() {
        val word = words[wordIndex % words.size]
        card {
            addView(label("WORD ${wordIndex + 1} / ${words.size}", 10f, Color.rgb(190, 166, 255), true))
            addView(label(word.first, 34f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(24), 0, dp(4))
            })
            addView(label(if (wordRevealed) word.second else "•••  Нажми «Показать перевод»", 19f,
                if (wordRevealed) Color.rgb(211, 199, 255) else Color.LTGRAY, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(20))
            })
            addView(label("Сначала попробуй вспомнить перевод самостоятельно.", 12f, Color.LTGRAY, false))
        }
        action("Произнести слово 🔊") {
            if (ttsReady) {
                textToSpeech?.speak(word.first, TextToSpeech.QUEUE_FLUSH, null, "english_word_$wordIndex")
            } else {
                Toast.makeText(this, "Озвучка пока недоступна на устройстве", Toast.LENGTH_SHORT).show()
            }
        }
        action(if (wordRevealed) "Перевод показан ✓" else "Показать перевод") {
            wordRevealed = true
            render()
        }
        action("Следующее слово →") {
            wordIndex = (wordIndex + 1) % words.size
            wordRevealed = false
            render()
        }
        body.addView(label("Мини-словарь", 17f, Color.WHITE, true).apply { setPadding(0, dp(12), 0, dp(8)) })
        words.forEach { pair ->
            card {
                orientation = LinearLayout.HORIZONTAL
                addView(label(pair.first, 14f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
                addView(label(pair.second, 13f, Color.LTGRAY, false))
            }
        }
    }

    private fun practice() {
        card {
            addView(label("${lesson.level.uppercase()} · GRAMMAR", 10f, Color.rgb(190, 166, 255), true))
            addView(label(lesson.title, 20f, Color.WHITE, true))
            addView(label(lesson.rule, 14f, Color.LTGRAY, false))
            lesson.examples.forEach { addView(label("•  $it", 13f, Color.WHITE, false)) }
        }
        body.addView(label("ПРОВЕРЬ СЕБЯ", 11f, Color.rgb(190, 166, 255), true).apply {
            setPadding(dp(4), dp(8), 0, dp(8))
        })
        card {
            addView(label(lesson.question, 19f, Color.WHITE, true))
            lesson.options.forEachIndexed { index, option ->
                addView(Button(this@EnglishLearningActivity).apply {
                    text = option
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = shape("#382B55", "#887E70B8", 14)
                    isEnabled = !answered
                    setOnClickListener { check(index) }
                }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(6) })
            }
            if (answered) {
                val ok = prefs.getBoolean("last_correct", false)
                addView(label(if (ok) "Отлично! Правильный ответ ✨" else "Почти! Повтори правило и попробуй ещё раз.",
                    13f, if (ok) Color.rgb(110, 231, 183) else Color.rgb(255, 190, 150), true))
                addView(label(lesson.hint, 12f, Color.LTGRAY, false))
            }
        }
        if (answered && !prefs.getBoolean("last_correct", false)) {
            action("Повторить попытку ↻") { answered = false; render() }
        }
        action("← Все темы") { tab = "grammar"; answered = false; render() }
        if (answered && prefs.getBoolean("last_correct", false)) action("Следующая тема →") {
            lesson = lessons[(lessons.indexOf(lesson) + 1) % lessons.size]
            answered = false
            render()
        }
    }

    private fun check(index: Int) {
        val ok = index == lesson.answer
        answered = true
        prefs.edit()
            .putBoolean("last_correct", ok)
            .putInt("attempts_${lesson.id}", prefs.getInt("attempts_${lesson.id}", 0) + 1)
            .putInt("correct_${lesson.id}", prefs.getInt("correct_${lesson.id}", 0) + if (ok) 1 else 0)
            .putBoolean("done_${lesson.id}", ok || prefs.getBoolean("done_${lesson.id}", false))
            .apply()
        render()
        if (ok) Toast.makeText(this, "Правильно! Молодец ✨", Toast.LENGTH_SHORT).show()
    }

    private fun progress() {
        val done = completed()
        card {
            addView(label("ТВОЙ ПРОГРЕСС", 10f, Color.rgb(190, 166, 255), true))
            addView(label("$done из ${lessons.size} тем пройдено", 22f, Color.WHITE, true))
            addView(label("Занимайся понемногу каждый день.", 13f, Color.LTGRAY, false))
            addView(android.widget.ProgressBar(this@EnglishLearningActivity, null,
                android.R.attr.progressBarStyleHorizontal).apply {
                max = lessons.size
                progress = done
                progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(174, 143, 255))
            }, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(12) })
        }
        lessons.forEach { item ->
            val attempts = prefs.getInt("attempts_${item.id}", 0)
            val correct = prefs.getInt("correct_${item.id}", 0)
            card {
                addView(label(item.title, 15f, Color.WHITE, true))
                addView(label((if (prefs.getBoolean("done_${item.id}", false)) "✓ Пройдено" else "○ Не пройдено") +
                    " · Попыток: $attempts · Верных: $correct", 12f, Color.LTGRAY, false))
            }
        }
        action("Начать повторение") { lesson = lessons.first(); tab = "practice"; answered = false; render() }
    }

    private fun completed() = lessons.count { prefs.getBoolean("done_${it.id}", false) }

    private fun card(build: LinearLayout.() -> Unit) {
        body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = shape("#B31C1930", "#667D70A8", 19)
            elevation = dp(2).toFloat()
            build()
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    private fun action(title: String, click: () -> Unit) {
        body.addView(Button(this).apply {
            text = title
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = shape("#805D45A8", "#AAAF9CEB", 16)
            setOnClickListener { click() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(3))
        }

    private fun shape(fill: String, stroke: String, radius: Int) =
        GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            setStroke(dp(1), Color.parseColor(stroke))
            cornerRadius = dp(radius).toFloat()
        }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
