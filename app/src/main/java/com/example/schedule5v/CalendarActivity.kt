package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE) }
    private var month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
    private var selected = Calendar.getInstance()
    private lateinit var monthTitle: TextView
    private lateinit var grid: GridLayout
    private lateinit var details: LinearLayout
    private val light get() = prefs.getInt(MainActivity.KEY_APP_THEME, 0) == 7
    private val ink get() = if (light) Color.rgb(38,42,62) else Color.rgb(247,244,255)
    private val muted get() = if (light) Color.rgb(105,113,137) else Color.rgb(177,166,207)
    private val accent get() = if (light) Color.rgb(94,77,180) else Color.rgb(196,181,253)
    private fun dp(v:Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(r:Int=18) = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        if(light) intArrayOf(Color.WHITE,0xFFF0F2FA.toInt()) else intArrayOf(0xDD302B55.toInt(),0xEE11162D.toInt())
    ).apply { cornerRadius=dp(r).toFloat(); setStroke(dp(1),if(light) 0xFFD9DDED.toInt() else 0x668F82D8) }
    private fun label(s:String,z:Float,c:Int=ink,b:Boolean=false) = TextView(this).apply {
        text=s; textSize=z; setTextColor(c); if(b) setTypeface(typeface,Typeface.BOLD)
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=if(light) 0xFFF6F7FC.toInt() else 0xFF090A14.toInt()
        window.navigationBarColor=window.statusBarColor
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(dp(15),dp(22),dp(15),dp(12))
            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if(light) intArrayOf(0xFFF6F7FC.toInt(),0xFFEDF0F8.toInt()) else intArrayOf(0xFF090A14.toInt(),0xFF17132B.toInt(),0xFF0B1020.toInt()))
        }
        val header=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; background=panel(22); setPadding(dp(14),dp(12),dp(14),dp(12)) }
        header.addView(label("▦  Календарь",19f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
        header.addView(Button(this).apply { text="‹ Назад"; setTextColor(ink); background=panel(12); setOnClickListener{UiMotion.close(this@CalendarActivity)} })
        root.addView(header)
        val monthCard=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; background=panel(22); setPadding(dp(12),dp(12),dp(12),dp(12))
            layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(10)}
        }
        val monthRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
        monthRow.addView(Button(this).apply{text="‹";setTextColor(ink);background=panel(12);setOnClickListener{moveMonth(-1)}},LinearLayout.LayoutParams(dp(46),dp(42)))
        monthTitle=label("",16f,ink,true).apply{gravity=Gravity.CENTER}
        monthRow.addView(monthTitle,LinearLayout.LayoutParams(0,-2,1f))
        monthRow.addView(Button(this).apply{text="›";setTextColor(ink);background=panel(12);setOnClickListener{moveMonth(1)}},LinearLayout.LayoutParams(dp(46),dp(42)))
        monthCard.addView(monthRow)
        val weekdays=GridLayout(this).apply{columnCount=7}
        listOf("ПН","ВТ","СР","ЧТ","ПТ","СБ","ВС").forEach { day ->
            weekdays.addView(label(day,9f,muted,true).apply{gravity=Gravity.CENTER;layoutParams=GridLayout.LayoutParams().apply{width=0;height=dp(30);columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)}})
        }
        monthCard.addView(weekdays)
        grid=GridLayout(this).apply{columnCount=7}
        monthCard.addView(grid); root.addView(monthCard)
        val summary=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL;background=panel(20);setPadding(dp(14),dp(12),dp(14),dp(12))
            layoutParams=LinearLayout.LayoutParams(-1,0,1f).apply{topMargin=dp(9)}
        }
        summary.addView(label("ВЫБРАННЫЙ ДЕНЬ",9f,muted,true))
        details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        summary.addView(details,LinearLayout.LayoutParams(-1,0,1f));root.addView(summary)
        root.addView(Button(this).apply {
            text="＋  Добавить домашнее задание";setTextColor(Color.WHITE)
            background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(0xFF7956E8.toInt(),0xFFB05BCE.toInt())).apply{cornerRadius=dp(15).toFloat()}
            layoutParams=LinearLayout.LayoutParams(-1,dp(48)).apply{topMargin=dp(9)}
            setOnClickListener{addHomework()}
        })
        root.background=AppBackdrop.create(this,light,root.background)
        setContentView(root)
        UiMotion.cascade(root, 25L, 55L)
        UiMotion.installPressFeedback(root, prefs.getBoolean(MainActivity.KEY_HAPTICS, true))
        renderCalendar()
    }

    override fun onResume(){super.onResume();if(::grid.isInitialized)renderCalendar()}
    private fun moveMonth(delta:Int){
        month.add(Calendar.MONTH,delta)
        val day=selected.get(Calendar.DAY_OF_MONTH).coerceAtMost(month.getActualMaximum(Calendar.DAY_OF_MONTH))
        selected.set(month.get(Calendar.YEAR),month.get(Calendar.MONTH),day)
        renderCalendar()
    }

    private fun sameDay(a:Calendar,b:Calendar)=a.get(Calendar.YEAR)==b.get(Calendar.YEAR)&&a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR)
    private fun homeworkCount(date:Calendar):Int=ScheduleData.getLessonsForDay(date.get(Calendar.DAY_OF_WEEK)).count{
        prefs.getString(ScheduleData.homeworkKeyForDate(date,it.number),"").orEmpty().isNotBlank()
    }

    private fun testsForDate(date:Calendar):List<JSONObject>{
        val store=getSharedPreferences("schedule5v_tests_planner",Context.MODE_PRIVATE)
        val items=runCatching{JSONArray(store.getString("items","[]")?: "[]")}.getOrElse{JSONArray()}
        return (0 until items.length()).mapNotNull{index->
            val item=items.optJSONObject(index)?:return@mapNotNull null
            val timestamp=item.optLong("date")
            if(timestamp<=0L)return@mapNotNull null
            val eventDate=Calendar.getInstance().apply{timeInMillis=timestamp}
            item.takeIf{sameDay(eventDate,date)}
        }.sortedBy{it.optLong("date")}
    }

    private fun renderCalendar(){
        monthTitle.text=SimpleDateFormat("LLLL yyyy",Locale("ru")).format(month.time).replaceFirstChar{it.uppercase(Locale("ru"))}
        grid.removeAllViews()
        val offset=(month.get(Calendar.DAY_OF_WEEK)+5)%7
        repeat(offset){grid.addView(View(this),GridLayout.LayoutParams().apply{width=0;height=dp(55);columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)})}
        for(day in 1..month.getActualMaximum(Calendar.DAY_OF_MONTH)){
            val date=(month.clone() as Calendar).apply{set(Calendar.DAY_OF_MONTH,day)}
            val chosen=sameDay(date,selected);val today=sameDay(date,Calendar.getInstance())
            val lessons=ScheduleData.getLessonsForDay(date.get(Calendar.DAY_OF_WEEK)).size;val hw=homeworkCount(date);val tests=testsForDate(date).size
            val sub=when{
                hw>0&&tests>0->"•${hw}ДЗ ★"
                tests>0->"★$tests"
                hw>0->"• $hw ДЗ"
                lessons>0->"· $lessons ур."
                else->""
            }
            val cell=TextView(this).apply{
                text=day.toString()+"\n"+sub;gravity=Gravity.CENTER;textSize=11f;setLineSpacing(0f,.9f)
                setTextColor(if(chosen)Color.WHITE else ink)
                background=when{
                    chosen->GradientDrawable().apply{cornerRadius=dp(12).toFloat();setColor(if(light)0xFF7662C9.toInt() else 0xFF6652B8.toInt())}
                    today->GradientDrawable().apply{cornerRadius=dp(12).toFloat();setColor(if(light)0xFFE7E2FA.toInt() else 0x553F3675);setStroke(dp(1),accent)}
                    else->null
                }
                contentDescription=day.toString()+", домашних заданий: "+hw+", контрольных: "+tests+", уроков: "+lessons
                setOnClickListener{selected=date.clone() as Calendar;renderCalendar()}
            }
            grid.addView(cell,GridLayout.LayoutParams().apply{width=0;height=dp(55);columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(dp(2),dp(2),dp(2),dp(2))})
            UiMotion.press(cell, prefs.getBoolean(MainActivity.KEY_HAPTICS, true))
            UiMotion.enter(cell, 12L + (day - 1) * 7L, 5, 280L)
        }
        renderSelectedDay()
    }

    private fun renderSelectedDay(){
        details.removeAllViews()
        val title=SimpleDateFormat("EEEE, d MMMM",Locale("ru")).format(selected.time).replaceFirstChar{it.uppercase(Locale("ru"))}
        details.addView(label(title,16f,ink,true).apply{setPadding(0,dp(5),0,dp(8))})
        val tests=testsForDate(selected)
        if(tests.isNotEmpty()){
            details.addView(label("КОНТРОЛЬНЫЕ И ВАЖНЫЕ ДАТЫ",9f,accent,true).apply{setPadding(0,dp(2),0,dp(6))})
            tests.forEach{test->
                val event=LinearLayout(this).apply{
                    orientation=LinearLayout.VERTICAL;background=panel(13);setPadding(dp(10),dp(8),dp(10),dp(8))
                    layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)}
                }
                event.addView(label("★ "+test.optString("subject","Контрольная"),12f,ink,true))
                event.addView(label(test.optString("topic").ifBlank{"Тема не указана"},11f,muted).apply{setPadding(0,dp(3),0,0)})
                event.addView(label(if(test.optBoolean("prepared"))"✓ Подготовка отмечена" else "○ Нужно подготовиться",10f,if(test.optBoolean("prepared"))accent else muted).apply{setPadding(0,dp(3),0,0)})
                details.addView(event)
            }
        }
        val lessons=ScheduleData.getLessonsForDay(selected.get(Calendar.DAY_OF_WEEK))
        if(lessons.isEmpty()){
            if(tests.isEmpty())details.addView(label("На этот день нет уроков или контрольных.",12f,muted))
            return
        }
        details.addView(label("УРОКИ",9f,accent,true).apply{setPadding(0,dp(5),0,dp(6))})
        val scroll=ScrollView(this).apply{isVerticalScrollBarEnabled=false}
        val rows=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        lessons.forEachIndexed{index, lesson->
            val key=ScheduleData.homeworkKeyForDate(selected,lesson.number);val homework=prefs.getString(key,"").orEmpty()
            val row=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=panel(13);setPadding(dp(10),dp(8),dp(10),dp(8));layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)}}
            row.addView(label(lesson.number.toString()+". "+lesson.subject+" · "+lesson.timeLabel,12f,ink,true))
            if(homework.isNotBlank()){
                val done=prefs.getBoolean(key+"_done",false)
                row.addView(CheckBox(this).apply{
                    text=homework;textSize=11f;setTextColor(if(done)muted else ink);isChecked=done
                    setOnCheckedChangeListener{_,checked->prefs.edit().putBoolean(key+"_done",checked).apply();ScheduleWidgetProvider.refreshAll(this@CalendarActivity);renderSelectedDay()}
                })
            }else row.addView(label("Домашнее задание не записано",10f,muted))
            rows.addView(row)
            UiMotion.enter(row, index * 42L, 7, 320L)
        }
        scroll.addView(rows);details.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
    }

    private fun addHomework(){
        val lessons=ScheduleData.getLessonsForDay(selected.get(Calendar.DAY_OF_WEEK))
        if(lessons.isEmpty()){Toast.makeText(this,"На выбранную дату нет уроков по расписанию",Toast.LENGTH_SHORT).show();return}
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(8),dp(18),0)}
        val subject=Spinner(this).apply{adapter=ArrayAdapter(this@CalendarActivity,android.R.layout.simple_spinner_dropdown_item,lessons.map{it.number.toString()+". "+it.subject})}
        val input=EditText(this).apply{hint="Что задали?";minLines=3;gravity=Gravity.TOP}
        fun loadSelectedHomework(){
            val lesson=lessons[subject.selectedItemPosition.coerceIn(lessons.indices)]
            input.setText(prefs.getString(ScheduleData.homeworkKeyForDate(selected,lesson.number),"").orEmpty())
        }
        content.addView(label("Урок",12f,muted,true));content.addView(subject);content.addView(input)
        subject.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent:android.widget.AdapterView<*>?)=Unit
            override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:View?,position:Int,id:Long){loadSelectedHomework()}
        }
        loadSelectedHomework()
        val dialog=AlertDialog.Builder(this).setTitle("Домашнее задание · добавить или изменить").setView(content)
            .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val body=input.text.toString().trim()
                if(body.isBlank()){input.error="Введи задание";return@setOnClickListener}
                val lesson=lessons[subject.selectedItemPosition.coerceIn(lessons.indices)]
                val key=ScheduleData.homeworkKeyForDate(selected,lesson.number)
                prefs.edit().putString(key,body).apply()
                ScheduleWidgetProvider.refreshAll(this);renderCalendar()
                Toast.makeText(this,"ДЗ сохранено в календаре и расписании",Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}
