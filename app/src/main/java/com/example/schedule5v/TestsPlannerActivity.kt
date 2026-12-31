package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class TestsPlannerActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("schedule5v_tests_planner", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private lateinit var summary: TextView
    private val violet = Color.rgb(174, 145, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        render()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(13, 12, 29), Color.rgb(27, 18, 54), Color.rgb(8, 10, 22))
            )
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 34f
            setTextColor(Color.WHITE)
            setPadding(0, 0, dp(14), 0)
            setOnClickListener { finish() }
        }
        header.addView(back)
        header.addView(TextView(this).apply {
            text = "Контрольные"
            textSize = 25f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        root.addView(header)
        root.addView(TextView(this).apply {
            text = "Планируй контрольные, самостоятельные и важные школьные даты."
            textSize = 13f
            setTextColor(Color.rgb(190, 183, 218))
            setPadding(0, dp(4), 0, dp(14))
        })
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = glass("#493D2874", "#B21B1735", "#8B9A83D8", 22)
        }
        summary = TextView(this).apply {
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        hero.addView(summary)
        hero.addView(TextView(this).apply {
            text = "Добавляй предмет, тему и дату. Отмечай подготовку — всё хранится на телефоне."
            textSize = 12f
            setTextColor(Color.rgb(211, 204, 235))
            setPadding(0, dp(5), 0, 0)
        })
        root.addView(hero)
        val add = Button(this).apply {
            text = "＋  Добавить контрольную"
            textSize = 14f
            setOnClickListener { showAddDialog() }
        }
        val addParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(14); bottomMargin = dp(12) }
        root.addView(add, addParams)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val appLight = getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE).getInt(MainActivity.KEY_APP_THEME, 0) == 7
        root.background = AppBackdrop.create(this, appLight, root.background)
        setContentView(root)
        UiMotion.cascade(root, 25L, 48L)
        UiMotion.installPressFeedback(root)
    }

    private fun showAddDialog(existing: JSONObject? = null) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), 0)
        }
        fun field(hint: String): EditText {
            val input = EditText(this).apply {
                this.hint = hint
                setTextColor(Color.WHITE)
                setHintTextColor(Color.LTGRAY)
                textSize = 14f
                setSingleLine(true)
            }
            form.addView(input)
            return input
        }
        val subject = field("Предмет (например, математика)").apply { setText(existing?.optString("subject").orEmpty()) }
        val topic = field("Тема или что повторить").apply { setText(existing?.optString("topic").orEmpty()) }
        val note = field("Дополнительная заметка (необязательно)").apply { setText(existing?.optString("note").orEmpty()) }
        val dateButton = Button(this).apply { text = "📅 Выбрать дату" }
        var selected = Calendar.getInstance().apply {
            timeInMillis = existing?.optLong("date")?.takeIf { it > 0L } ?: run { add(Calendar.DAY_OF_YEAR, 1); timeInMillis }
        }
        fun updateDate() {
            dateButton.text = "📅 " + SimpleDateFormat("dd MMMM yyyy", Locale("ru")).format(selected.time)
        }
        dateButton.setOnClickListener {
            DatePickerDialog(this, { _, year, month, day ->
                selected.set(year, month, day, 12, 0, 0)
                updateDate()
            }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)).show()
        }
        updateDate()
        form.addView(dateButton)
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Новая контрольная" else "Изменить контрольную")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .show()
            .also { dialog ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val subjectText = subject.text.toString().trim()
                    val topicText = topic.text.toString().trim()
                    if (subjectText.isBlank()) {
                        subject.error = "Укажи предмет"
                        subject.requestFocus()
                        return@setOnClickListener
                    }
                    if (topicText.isBlank()) {
                        topic.error = "Укажи тему контрольной"
                        topic.requestFocus()
                        return@setOnClickListener
                    }
                    val item = JSONObject().apply {
                        put("id", existing?.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString())
                        put("subject", subjectText)
                        put("topic", topicText)
                        put("note", note.text.toString().trim())
                        put("date", selected.timeInMillis)
                        put("prepared", existing?.optBoolean("prepared") ?: false)
                    }
                    val data = loadItems()
                    if (existing == null) data.put(item) else saveItems(data.replaceById(item))
                    if (existing == null) saveItems(data)
                    render()
                    dialog.dismiss()
                    Toast.makeText(this, if (existing == null) "Контрольная добавлена" else "Изменения сохранены", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun render() {
        val items = loadItems()
        val sorted = (0 until items.length()).mapNotNull { items.optJSONObject(it) }
            .sortedBy { it.optLong("date") }
        val pending = sorted.count { !it.optBoolean("prepared") }
        summary.text = "📚 ${sorted.size} событий  ·  ✦ ${pending} требуют подготовки"
        list.removeAllViews()
        if (sorted.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Пока нет контрольных. Добавь первую — и ничего не забудешь ✨"
                textSize = 14f
                setTextColor(Color.rgb(204, 196, 230))
                gravity = Gravity.CENTER
                setPadding(dp(22), dp(40), dp(22), dp(40))
            })
            return
        }
        sorted.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), dp(13), dp(13), dp(12))
                background = glass(
                    if (item.optBoolean("prepared")) "#30234C" else "#493B2874",
                    "#D0181630", if (item.optBoolean("prepared")) "#6658A47B" else "#887F78B8", 20
                )
            }
            val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val subject = TextView(this).apply {
                text = item.optString("subject")
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            }
            top.addView(subject, LinearLayout.LayoutParams(0, -2, 1f))
            val date = TextView(this).apply {
                text = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(item.optLong("date")))
                textSize = 12f
                setTextColor(violet)
            }
            top.addView(date)
            card.addView(top)
            card.addView(TextView(this).apply {
                text = item.optString("topic")
                textSize = 14f
                setTextColor(Color.rgb(229, 224, 245))
                setPadding(0, dp(7), 0, dp(3))
            })
            if (item.optString("note").isNotBlank()) card.addView(TextView(this).apply {
                text = "Заметка: ${item.optString("note")}"
                textSize = 12f
                setTextColor(Color.LTGRAY)
            })
            val actions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val prepared = CheckBox(this).apply {
                text = "Я подготовился(ась)"
                textSize = 12f
                setTextColor(Color.rgb(205, 198, 229))
                isChecked = item.optBoolean("prepared")
                setOnCheckedChangeListener { _, checked ->
                    item.put("prepared", checked)
                    saveItems(loadItems().replaceById(item))
                    render()
                }
            }
            actions.addView(prepared, LinearLayout.LayoutParams(0, -2, 1f))
            val delete = TextView(this).apply {
                text = "Удалить"
                textSize = 12f
                setTextColor(Color.rgb(255, 143, 166))
                setPadding(dp(8), dp(8), dp(4), dp(8))
                setOnClickListener {
                    AlertDialog.Builder(this@TestsPlannerActivity)
                        .setMessage("Удалить эту контрольную?")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Удалить") { _, _ ->
                            val current = loadItems()
                            val filtered = JSONArray()
                            for (i in 0 until current.length()) {
                                val candidate = current.optJSONObject(i) ?: continue
                                if (candidate.optString("id") != item.optString("id")) filtered.put(candidate)
                            }
                            saveItems(filtered)
                            render()
                        }.show()
                }
            }
            val edit = TextView(this).apply {
                text = "Изменить"
                textSize = 12f
                setTextColor(violet)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener { showAddDialog(item) }
            }
            actions.addView(edit)
            actions.addView(delete)
            card.addView(actions)
            val params = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
            list.addView(card, params)
        }
    }

    private fun JSONArray.replaceById(updated: JSONObject): JSONArray {
        val result = JSONArray()
        for (i in 0 until length()) {
            val item = optJSONObject(i) ?: continue
            result.put(if (item.optString("id") == updated.optString("id")) updated else item)
        }
        return result
    }

    private fun loadItems(): JSONArray = try {
        JSONArray(prefs.getString("items", "[]"))
    } catch (_: Exception) { JSONArray() }

    private fun saveItems(items: JSONArray) {
        prefs.edit().putString("items", items.toString()).apply()
    }

    private fun glass(top: String, bottom: String, stroke: String, radius: Int) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor(top), Color.parseColor(bottom))).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.parseColor(stroke))
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
