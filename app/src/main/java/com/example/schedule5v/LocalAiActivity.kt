package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView

class LocalAiActivity : Activity() {
    private val purple = Color.rgb(190, 166, 255)
    private val white = Color.rgb(244, 240, 255)
    private var subject = "Все предметы"
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(10, 10, 25), Color.rgb(36, 24, 66), Color.rgb(13, 16, 34)))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(TextView(this).apply {
            text = "✦  5В AI"
            textSize = 27f
            setTextColor(white)
            setTypeface(typeface, Typeface.BOLD)
        })
        content.addView(TextView(this).apply {
            text = "ЛОКАЛЬНЫЙ УЧЕБНЫЙ ЦЕНТР"
            textSize = 10f
            letterSpacing = .13f
            setTextColor(purple)
            setPadding(0, dp(4), 0, dp(14))
        })
        content.addView(panel().apply {
            addView(TextView(this@LocalAiActivity).apply {
                text = "ЗАЩИТА ДАННЫХ · OFFLINE"
                setTextColor(Color.rgb(113, 226, 174))
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@LocalAiActivity).apply {
                text = "Учебные инструменты работают на телефоне. Данные не отправляются в интернет. Полноценная локальная языковая модель пока не установлена."
                setTextColor(white)
                textSize = 12f
                setPadding(0, dp(7), 0, 0)
            })
        })
        val subjectSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@LocalAiActivity, android.R.layout.simple_spinner_dropdown_item, LocalStudyEngine.subjects())
            setSelection(0)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    subject = LocalStudyEngine.subjects()[position]
                }
            }
        }
        content.addView(TextView(this).apply {
            text = "ПРЕДМЕТ"
            setTextColor(purple)
            textSize = 10f
            setPadding(dp(3), dp(16), 0, dp(5))
        })
        content.addView(subjectSpinner)
        action("Объяснить тему", "Короткий запрос или название темы") {
            val input = EditText(this).apply { hint = "Например: дроби или is / are"; setTextColor(white); setHintTextColor(Color.LTGRAY) }
            AlertDialog.Builder(this).setTitle("Что объяснить?").setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Объяснить") { _, _ ->
                    showResult(LocalStudyEngine.explain(subject, input.text.toString()))
                }.show()
        }
        action("Создать мини-тест", "Вопросы из локальной учебной базы") {
            val topic = LocalStudyEngine.quiz(subject)
            if (topic == null) showResult("Для этого предмета пока нет локальных вопросов.")
            else AlertDialog.Builder(this).setTitle(topic.subject + " · мини-тест")
                .setMessage(topic.question)
                .setNegativeButton("Закрыть", null)
                .setPositiveButton("Показать ответ") { _, _ -> showResult("Ответ: ${topic.answer}\n\n${topic.explanation}") }.show()
        }
        action("Проверить английский", "Базовые правила am / is / are и has / have") {
            val input = EditText(this).apply { hint = "Напиши предложение на английском"; setTextColor(white); setHintTextColor(Color.LTGRAY) }
            AlertDialog.Builder(this).setTitle("Проверка предложения").setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Проверить") { _, _ -> showResult(LocalStudyEngine.checkEnglish(input.text.toString())) }.show()
        }
        action("План домашних заданий", "Читает сохранённые записи только на этом устройстве") {
            val prefs = getSharedPreferences(ScheduleData.PREFS_NAME, MODE_PRIVATE)
            val tasks = LocalStudyEngine.homeworkPlan(prefs)
            showResult(if (tasks.isEmpty()) "Сохранённых домашних заданий пока нет." else
                "ТВОИ ЗАПИСИ (локально)\n\n" + tasks.joinToString("\n\n") + "\n\nСначала выполни ближайшие по дате задания.")
        }
        action("Задание по фотографии", "Подготовка OCR-модуля") {
            showResult("Распознавание фото и решение по изображению ещё не подключены. Для полностью локальной работы потребуется встроенный OCR и локальная языковая модель. Фото никуда не отправляется.")
        }
        content.addView(TextView(this).apply {
            text = "Локальная версия 1 · без облачных запросов"
            setTextColor(Color.rgb(145, 137, 171))
            textSize = 10f
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(8))
        })
        setContentView(root)
    }

    private fun action(title: String, subtitle: String, click: () -> Unit) {
        content.addView(panel().apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { click() }
            addView(TextView(this@LocalAiActivity).apply {
                text = title
                setTextColor(white)
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@LocalAiActivity).apply {
                text = subtitle
                setTextColor(Color.rgb(183, 174, 207))
                textSize = 11f
                setPadding(0, dp(4), 0, 0)
            })
        })
    }

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(205, 56, 44, 91), Color.argb(225, 22, 23, 47))).apply {
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), Color.argb(100, 190, 166, 255))
        }
        setPadding(dp(14), dp(13), dp(14), dp(13))
        layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        }
    }

    private fun showResult(message: String) {
        AlertDialog.Builder(this).setTitle("5В AI · локальный режим")
            .setMessage(message).setPositiveButton("Понятно", null).show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
