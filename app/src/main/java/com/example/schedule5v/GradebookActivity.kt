package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class GradebookActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE) }
    private val grades = mutableListOf<Grade>()
    private lateinit var list: LinearLayout
    private lateinit var average: TextView
    private lateinit var count: TextView
    private val light get() = prefs.getInt(MainActivity.KEY_APP_THEME, 0) == 7
    private val ink get() = if (light) Color.rgb(38,42,62) else Color.rgb(247,244,255)
    private val muted get() = if (light) Color.rgb(105,113,137) else Color.rgb(177,166,207)
    private val accent get() = if (light) Color.rgb(94,77,180) else Color.rgb(196,181,253)
    data class Grade(val subject:String, val value:Int, val date:String, val note:String)

    private fun dp(v:Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(r:Int=20) = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        if (light) intArrayOf(Color.WHITE,0xFFF1F3FB.toInt()) else intArrayOf(0xDD302B55.toInt(),0xEE11162D.toInt())
    ).apply { cornerRadius=dp(r).toFloat(); setStroke(dp(1),if(light) 0xFFD9DDED.toInt() else 0x668F82D8) }
    private fun label(s:String,z:Float,c:Int=ink,b:Boolean=false) = TextView(this).apply {
        text=s; textSize=z; setTextColor(c); if(b) setTypeface(typeface,Typeface.BOLD)
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        loadGrades()
        window.statusBarColor=if(light) 0xFFF6F7FC.toInt() else 0xFF090A14.toInt()
        window.navigationBarColor=window.statusBarColor
        if(light) window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if(light) intArrayOf(0xFFF6F7FC.toInt(),0xFFEDF0F8.toInt()) else intArrayOf(0xFF090A14.toInt(),0xFF17132B.toInt(),0xFF0B1020.toInt()))
            setPadding(dp(15),dp(24),dp(15),dp(12))
        }
        val header=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; background=panel(25); setPadding(dp(16),dp(14),dp(16),dp(14)) }
        val head=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
        head.addView(label("★  Электронный дневник",20f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
        head.addView(Button(this).apply { text="‹ Назад"; textSize=11f; setTextColor(ink); background=panel(13); setOnClickListener{finish()} })
        header.addView(head)
        header.addView(label("Оценки · средний балл · успеваемость",11f,muted).apply{setPadding(0,dp(7),0,0)})
        root.addView(header)
        val summary=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; background=panel(22); setPadding(dp(16),dp(13),dp(16),dp(13)); layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(10)} }
        val left=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
        average=label("—",29f,accent,true); left.addView(average); left.addView(label("СРЕДНИЙ БАЛЛ",9f,muted,true))
        summary.addView(left)
        val right=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.END}
        count=label("0",22f,ink,true); right.addView(count); right.addView(label("ОЦЕНОК",9f,muted,true)); summary.addView(right)
        root.addView(summary)
        root.addView(Button(this).apply {
            text="＋  Добавить оценку"; textSize=13f; setTextColor(Color.WHITE)
            background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(0xFF7956E8.toInt(),0xFFB05BCE.toInt())).apply{cornerRadius=dp(15).toFloat()}
            layoutParams=LinearLayout.LayoutParams(-1,dp(48)).apply{topMargin=dp(9)}
            setOnClickListener{addGradeDialog()}
        })
        root.addView(label("ПО ПРЕДМЕТАМ",10f,muted,true).apply{letterSpacing=.12f;setPadding(dp(3),dp(15),0,dp(7))})
        val scroll=ScrollView(this)
        list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}; scroll.addView(list)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        root.background = AppBackdrop.create(this, light, root.background)
        setContentView(root); render()
        UiMotion.installPressFeedback(root)
        root.alpha=0f; root.translationY=dp(14).toFloat()
        root.animate().alpha(1f).translationY(0f).setDuration(420).setInterpolator(DecelerateInterpolator()).start()
    }

    private fun subjects():List<String> = (Calendar.MONDAY..Calendar.FRIDAY).flatMap{ScheduleData.getLessonsForDay(it).map{l->l.subject}}.distinct()
    private fun loadGrades() {
        grades.clear()
        val seen = mutableSetOf<String>()
        fun addIfNew(item: Grade) {
            val key = listOf(item.subject.trim(), item.value.toString(), item.date, item.note).joinToString("\u001F")
            if (seen.add(key)) grades.add(item)
        }

        // Read the original line-based store first so older records remain visible.
        prefs.getString("diary_local_grades_v1", "").orEmpty()
            .split("\n").filter { it.isNotBlank() }.forEach { line ->
                val p = line.split("\t", limit = 4)
                if (p.size >= 3) {
                    val value = p[1].toIntOrNull()
                    if (value != null && value in 2..5 && p[0].isNotBlank()) {
                        addIfNew(Grade(p[0].trim(), value, p[2], p.getOrNull(3).orEmpty()))
                    }
                }
            }

        // Also read the structured diary store, which is used by ElectronicDiaryActivity.
        val json = runCatching { JSONArray(prefs.getString("diary_grades_v1", "[]") ?: "[]") }
            .getOrElse { JSONArray() }
        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale("ru"))
        for (i in 0 until json.length()) {
            val item = json.optJSONObject(i) ?: continue
            val subject = item.optString("subject").trim()
            val value = item.optInt("value")
            val timestamp = item.optLong("date")
            if (subject.isNotBlank() && value in 2..5 && timestamp > 0L) {
                addIfNew(Grade(subject, value, dateFormat.format(Date(timestamp)), item.optString("note")))
            }
        }
    }
    private fun saveGrades() {
        val legacy = grades.joinToString("\n") {
            listOf(it.subject, it.value.toString(), it.date, it.note).joinToString("\t")
        }
        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale("ru")).apply { isLenient = false }
        val structured = JSONArray()
        grades.forEachIndexed { index, grade ->
            val timestamp = runCatching { dateFormat.parse(grade.date)?.time }.getOrNull() ?: return@forEachIndexed
            structured.put(JSONObject()
                .put("id", System.currentTimeMillis() + index)
                .put("subject", grade.subject)
                .put("value", grade.value)
                .put("date", timestamp)
                .put("note", grade.note))
        }
        prefs.edit()
            .putString("diary_local_grades_v1", legacy)
            .putString("diary_grades_v1", structured.toString())
            .apply()
    }
    private fun render() {
        list.removeAllViews()
        average.text=if(grades.isEmpty()) "—" else String.format(Locale.US,"%.2f",grades.map{it.value}.average())
        count.text=grades.size.toString()
        val groups=grades.groupBy{it.subject}.toSortedMap()
        if(groups.isEmpty()) {
            val empty=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;background=panel(22);setPadding(dp(20),dp(28),dp(20),dp(28))}
            empty.addView(label("✦  Пока нет оценок",18f,ink,true))
            empty.addView(label("Добавь первую оценку — появится журнал по предметам и средний балл.",12f,muted).apply{gravity=Gravity.CENTER;setPadding(0,dp(8),0,0)})
            list.addView(empty); return
        }
        groups.forEach{(subject,items)->
            val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=panel(19);setPadding(dp(14),dp(12),dp(14),dp(12));layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)}}
            val top=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            top.addView(label(subject,15f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
            top.addView(label(String.format(Locale.US,"%.2f",items.map{it.value}.average()),17f,accent,true)); card.addView(top)
            val marks=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setPadding(0,dp(9),0,dp(7))}
            items.takeLast(12).forEach{g->
                marks.addView(TextView(this).apply{
                    text=g.value.toString();gravity=Gravity.CENTER;textSize=14f;setTypeface(typeface,Typeface.BOLD);setTextColor(Color.WHITE)
                    background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(when(g.value){5->0xFF269B70.toInt();4->0xFF527BCB.toInt();3->0xFFD18A35.toInt();else->0xFFC65367.toInt()})}
                    layoutParams=LinearLayout.LayoutParams(dp(34),dp(34)).apply{marginEnd=dp(7)}
                    setOnClickListener{showGrade(g)};setOnLongClickListener{confirmDelete(g);true}
                })
            }
            card.addView(marks); card.addView(label(items.size.toString()+" оценок · нажми на кружок для подробностей",10f,muted))
            card.alpha=0f;card.translationY=dp(10).toFloat();list.addView(card)
            card.animate().alpha(1f).translationY(0f).setStartDelay(list.childCount*45L).setDuration(320).start()
        }
    }
    private fun addGradeDialog(existing: Grade? = null) {
        val opts=subjects().ifEmpty{listOf("Математика","Русский язык","История","Английский язык")}
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),0)}
        val subject=Spinner(this).apply{adapter=ArrayAdapter(this@GradebookActivity,android.R.layout.simple_spinner_dropdown_item,opts)}
        val value=Spinner(this).apply{adapter=ArrayAdapter(this@GradebookActivity,android.R.layout.simple_spinner_dropdown_item,listOf("5","4","3","2"))}
        val note=EditText(this).apply{hint="Комментарий (необязательно)";setText(existing?.note.orEmpty())}
        existing?.let { subject.setSelection(opts.indexOf(it.subject).coerceAtLeast(0)); value.setSelection(listOf("5","4","3","2").indexOf(it.value.toString()).coerceAtLeast(0)) }
        var selectedDate=Calendar.getInstance().apply {
            existing?.date?.let { saved -> runCatching { SimpleDateFormat("dd.MM.yyyy",Locale("ru")).parse(saved)?.let { time=it } } }
        }
        val dateButton=Button(this).apply {
            text="📅 "+SimpleDateFormat("dd.MM.yyyy",Locale("ru")).format(selectedDate.time)
            setOnClickListener {
                DatePickerDialog(this@GradebookActivity,{ _,year,month,day ->
                    selectedDate.set(year,month,day)
                    text="📅 "+SimpleDateFormat("dd.MM.yyyy",Locale("ru")).format(selectedDate.time)
                },selectedDate.get(Calendar.YEAR),selectedDate.get(Calendar.MONTH),selectedDate.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
        box.addView(label("Предмет",12f,muted,true));box.addView(subject)
        box.addView(label("Оценка",12f,muted,true).apply{setPadding(0,dp(9),0,0)});box.addView(value)
        box.addView(label("Дата",12f,muted,true).apply{setPadding(0,dp(9),0,0)});box.addView(dateButton);box.addView(note)
        AlertDialog.Builder(this).setTitle(if(existing==null) "Новая оценка" else "Изменить оценку").setView(box)
            .setNegativeButton("Отмена",null).setPositiveButton("Сохранить"){_,_->
                val date=SimpleDateFormat("dd.MM.yyyy",Locale("ru")).format(selectedDate.time)
                existing?.let { grades.remove(it) }
                grades.add(0,Grade(subject.selectedItem.toString(),value.selectedItem.toString().toInt(),date,note.text.toString().trim()))
                saveGrades();render()
            }.show()
    }
    private fun showGrade(g:Grade) {
        AlertDialog.Builder(this).setTitle(g.subject+" · "+g.value)
            .setMessage(g.date+"\n"+g.note.ifBlank{"Без комментария"}+"\n\nОценка хранится только на этом устройстве.")
            .setNegativeButton("Закрыть",null).setPositiveButton("Изменить"){_,_->addGradeDialog(g)}.show()
    }
    private fun confirmDelete(g:Grade) {
        AlertDialog.Builder(this).setTitle("Удалить оценку?").setMessage(g.subject+": "+g.value+" от "+g.date)
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить"){_,_->grades.remove(g);saveGrades();render()}.show()
    }
}
