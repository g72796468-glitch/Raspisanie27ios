package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Общий класс 5В: аккаунт, вступление по коду и синхронизированная домашняя работа.
 * Все сетевые операции выполняются вне главного потока.
 */
class ClassHubActivity : Activity() {
    private val baseUrl = "https://5v-class.floot.app"
    private val prefs by lazy { getSharedPreferences("schedule_5v_prefs", MODE_PRIVATE) }
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var status: TextView? = null
    private var list: LinearLayout? = null
    private var token: String? = null
    private var classId: String? = null
    private var className: String = ""

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel() = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.rgb(48, 40, 82), Color.rgb(17, 21, 43))).apply {
        cornerRadius = dp(18).toFloat()
        setStroke(dp(1), Color.argb(120, 166, 145, 255))
    }
    private fun label(value: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    private fun input(hintText: String) = EditText(this).apply {
        hint = hintText; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
        textSize = 14f; setSingleLine(true); setPadding(dp(12), dp(10), dp(12), dp(10))
        background = panel()
    }
    private fun button(caption: String, action: () -> Unit) = Button(this).apply {
        text = caption; textSize = 13f; setTextColor(Color.WHITE)
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.rgb(112, 82, 220), Color.rgb(175, 91, 205))).apply { cornerRadius = dp(14).toFloat() }
        setOnClickListener { action() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        token = prefs.getString(KEY_TOKEN, null)
        buildShell()
        if (token.isNullOrBlank()) showAuth() else loadClass()
    }

    private fun buildShell() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(22), dp(16), dp(14))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(9, 10, 22), Color.rgb(28, 19, 53), Color.rgb(10, 15, 32)))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = panel(); setPadding(dp(14), dp(12), dp(10), dp(12)) }
        header.addView(label("✦  КЛАСС 5В", 19f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(Button(this).apply {
            text = "‹ Назад"; textSize = 11f; setTextColor(Color.WHITE); background = panel()
            setOnClickListener { finish() }
        })
        page.addView(header)
        status = label("Подключаемся к серверу класса…", 12f, Color.rgb(190, 177, 235))
        status?.setPadding(dp(5), dp(12), dp(5), dp(8))
        page.addView(status)
        val scroll = ScrollView(this).apply { isFillViewport = true; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        page.addView(scroll)
        page.addView(label("Синхронизация через защищённое соединение · 5В", 10f, Color.GRAY).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0)
        })
        root = page
        setContentView(page)
        UiMotion.cascade(page, 25L, 50L)
        UiMotion.installPressFeedback(page)
        window.statusBarColor = Color.rgb(9, 10, 22)
        window.navigationBarColor = Color.rgb(9, 10, 22)
    }

    private fun showAuth() {
        val target = list ?: return
        target.removeAllViews()
        target.addView(label("Твой школьный аккаунт", 22f, Color.WHITE, true).apply { setPadding(0, dp(12), 0, dp(5)) })
        target.addView(label("Войди или создай аккаунт. Он будет работать и на другом телефоне.", 13f, Color.LTGRAY))
        val email = input("Электронная почта")
        val password = input("Пароль (минимум 8 символов)")
        val name = input("Твоё имя (для регистрации)")
        target.addView(email, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(18) })
        target.addView(password, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(9) })
        target.addView(name, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(9) })
        target.addView(button("Войти",) {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            if (e.isBlank() || p.isBlank()) { toast("Введи почту и пароль"); return@button }
            runRequest("Входим…", {
                val data = JSONObject().put("email", e).put("password", p)
                val response = call("/_api/auth/login_with_password", "POST", superJson(data))
                saveAuth(response)
                response
            }) { loadClass() }
        }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(14) })
        target.addView(button("Создать аккаунт",) {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            val n = name.text.toString().trim()
            if (e.isBlank() || !e.contains("@") || p.length < 8 || n.isBlank()) {
                toast("Укажи почту, имя и пароль от 8 символов"); return@button
            }
            runRequest("Создаём аккаунт…", {
                val data = JSONObject().put("email", e).put("password", p).put("displayName", n)
                val response = call("/_api/auth/register_with_password", "POST", superJson(data))
                saveAuth(response)
                response
            }) { loadClass() }
        }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(9) })
        target.addView(label("Пароль хранится на сервере в защищённом виде. Не используй пароль от других важных аккаунтов.", 11f, Color.LTGRAY).apply {
            setPadding(dp(4), dp(14), dp(4), 0)
        })
    }

    private fun loadClass() {
        runRequest("Проверяем аккаунт…", {
            call("/_api/classes/current", "GET", auth = true)
        }) { response ->
            val cls = response.optJSONObject("class")
            if (cls == null || cls == JSONObject.NULL) showClassSetup()
            else {
                classId = cls.optString("id")
                className = cls.optString("name", "5В")
                showHomework()
            }
        }
    }

    private fun showClassSetup() {
        val target = list ?: return
        target.removeAllViews()
        target.addView(label("Добро пожаловать в 5В!", 22f, Color.WHITE, true).apply { setPadding(0, dp(12), 0, dp(6)) })
        target.addView(label("Создай класс и отправь код одноклассникам или введи код, который дал тебе староста.", 13f, Color.LTGRAY))
        val classTitle = input("Название класса (например, 5В)")
        val invite = input("Код приглашения")
        target.addView(classTitle, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(18) })
        target.addView(button("Создать класс",) {
            val title = classTitle.text.toString().trim().ifBlank { "5В" }
            runRequest("Создаём класс…", {
                call("/_api/classes/create", "POST", JSONObject().put("name", title).toString(), true)
            }) { result ->
                val code = result.optString("inviteCode")
                AlertDialog.Builder(this).setTitle("Класс создан!")
                    .setMessage("Отправь этот код одноклассникам, чтобы они вступили в класс:\n\n$code\n\nСохрани его — повторно посмотреть код нельзя.")
                    .setPositiveButton("Понятно") { _, _ -> loadClass() }.show()
            }
        }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) })
        target.addView(label("ИЛИ", 11f, Color.LTGRAY, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(18), 0, dp(10)) })
        target.addView(invite, LinearLayout.LayoutParams(-1, dp(50)))
        target.addView(button("Вступить по коду",) {
            val code = invite.text.toString().trim().uppercase(Locale.US)
            if (code.length < 6) { toast("Проверь код приглашения"); return@button }
            runRequest("Вступаем в класс…", {
                call("/_api/classes/join", "POST", JSONObject().put("inviteCode", code).toString(), true)
            }) { loadClass() }
        }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) })
        target.addView(button("Выйти из аккаунта",) { logout() }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(24) })
    }

    private fun showHomework() {
        val target = list ?: return
        target.removeAllViews()
        target.addView(label(className, 23f, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(4)) })
        target.addView(label("Общая домашка · её видят все участники класса", 12f, Color.LTGRAY))
        target.addView(button("＋  Записать домашку для всех",) { addHomework() },
            LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(16); bottomMargin = dp(10) })
        target.addView(button("↻  Обновить список",) { refreshHomework() },
            LinearLayout.LayoutParams(-1, dp(44)).apply { bottomMargin = dp(12) })
        target.addView(label("Домашние задания", 16f, Color.rgb(207, 190, 255), true).apply { setPadding(dp(2), dp(8), 0, dp(8)) })
        refreshHomework()
    }

    private fun refreshHomework() {
        runRequest("Обновляем общую домашку…", {
            val day = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val from = day.format(Date(System.currentTimeMillis() - 7L * 86400000L))
            val to = day.format(Date(System.currentTimeMillis() + 60L * 86400000L))
            call("/_api/classes/homework?from=$from&to=$to", "GET", auth = true)
        }) { response ->
            val target = list ?: return@runRequest
            // Keep the action header; replace only rendered homework cards.
            while (target.childCount > 4) target.removeViewAt(4)
            val rows = response.optJSONArray("homework")
            if (rows == null || rows.length() == 0) {
                target.addView(label("Пока никто не добавил домашнее задание. Будь первым!", 13f, Color.LTGRAY).apply {
                    background = panel(); setPadding(dp(14), dp(18), dp(14), dp(18))
                })
                return@runRequest
            }
            for (i in 0 until rows.length()) {
                val item = rows.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val subject = item.optString("subject", "Предмет")
                val description = item.optString("description", "")
                val date = item.optString("lessonDate").take(10)
                val lesson = item.optInt("lessonNumber")
                val done = item.optBoolean("completed")
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; background = panel()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
                }
                card.addView(label("$date  ·  Урок $lesson", 10f, Color.rgb(185, 169, 235), true))
                card.addView(label(subject, 16f, Color.WHITE, true).apply { setPadding(0, dp(5), 0, dp(4)) })
                card.addView(label(description, 13f, Color.LTGRAY))
                card.addView(CheckBox(this).apply {
                    text = if (done) "✓  Выполнено мной" else "Отметить как выполненное"
                    isChecked = done; setTextColor(Color.WHITE)
                    buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(180, 151, 255))
                    setOnCheckedChangeListener { _, checked ->
                        runRequest("Сохраняем отметку…", {
                            call("/_api/classes/homework_complete", "POST",
                                JSONObject().put("homeworkId", id).put("completed", checked).toString(), true)
                        }) { refreshHomework() }
                    }
                })
                target.addView(card)
            }
        }
    }

    private fun addHomework() {
        val subject = input("Предмет")
        val description = EditText(this).apply {
            hint = "Что задали всему классу?"; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            textSize = 14f; minLines = 3; gravity = Gravity.TOP
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = panel()
        }
        val date = input("Дата урока: ГГГГ-ММ-ДД")
        date.setText(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
        val lesson = input("Номер урока (1–12)")
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), 0)
            addView(subject); addView(description, LinearLayout.LayoutParams(-1, dp(110)).apply { topMargin = dp(8) })
            addView(date, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8) })
            addView(lesson, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8) })
        }
        AlertDialog.Builder(this).setTitle("Домашка для всего класса").setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Опубликовать") { _, _ ->
                val s = subject.text.toString().trim()
                val d = description.text.toString().trim()
                val dt = date.text.toString().trim()
                val n = lesson.text.toString().trim().toIntOrNull()
                if (s.isBlank() || d.isBlank() || n == null || !Regex("\\d{4}-\\d{2}-\\d{2}").matches(dt)) {
                    toast("Проверь предмет, описание, дату и номер урока"); return@setPositiveButton
                }
                runRequest("Публикуем для класса…", {
                    call("/_api/classes/homework", "POST",
                        JSONObject().put("date", dt).put("lessonNumber", n).put("subject", s).put("description", d).toString(), true)
                }) { refreshHomework() }
            }.show()
    }

    private fun saveAuth(response: JSONObject) {
        val accessToken = response.optString("accessToken")
        if (accessToken.length != 64) throw IllegalStateException("Сервер не вернул токен входа")
        prefs.edit().putString(KEY_TOKEN, accessToken).apply()
        token = accessToken
    }

    private fun superJson(data: JSONObject) = JSONObject().put("json", data).toString()

    private fun call(path: String, method: String, body: String? = null, auth: Boolean = false): JSONObject {
        val connection = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000; readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true; setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (auth) setRequestProperty("Authorization", "Bearer ${token.orEmpty()}")
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val parsed = if (raw.isBlank()) JSONObject() else JSONObject(raw)
            if (connection.responseCode !in 200..299) {
                val message = parsed.optString("error").ifBlank { parsed.optString("message") }.ifBlank { "Ошибка сервера (${connection.responseCode})" }
                throw IllegalStateException(message)
            }
            // Auth endpoints use SuperJSON; its plain-object envelope is {json:{...}}.
            return parsed.optJSONObject("json") ?: parsed
        } finally { connection.disconnect() }
    }

    private fun runRequest(message: String, task: () -> JSONObject, success: (JSONObject) -> Unit) {
        status?.text = message
        worker.execute {
            try {
                val result = task()
                main.post { status?.text = "✓ Подключено"; success(result) }
            } catch (error: Exception) {
                main.post {
                    status?.text = "Не удалось выполнить запрос"
                    toast(error.message ?: "Проверь подключение к интернету")
                    if (token.isNullOrBlank()) showAuth()
                }
            }
        }
    }

    private fun logout() {
        runRequest("Выходим…", {
            call("/_api/auth/logout", "POST", superJson(JSONObject()), true)
        }) {
            prefs.edit().remove(KEY_TOKEN).apply()
            token = null; classId = null; showAuth()
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object { private const val KEY_TOKEN = "class_account_access_token" }
}
