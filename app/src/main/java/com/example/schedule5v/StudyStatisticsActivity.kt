package com.example.schedule5v

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StudyStatisticsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE) }
    private val light get() = prefs.getInt(MainActivity.KEY_APP_THEME, 0) == 7
    private val ink get() = if (light) Color.rgb(38,42,62) else Color.rgb(247,244,255)
    private val muted get() = if (light) Color.rgb(105,113,137) else Color.rgb(177,166,207)
    private val accent get() = if (light) Color.rgb(94,77,180) else Color.rgb(196,181,253)
    private val dateParser = SimpleDateFormat("yyyyMMdd", Locale.US).apply { isLenient = false }
    private data class Grade(val subject:String,val value:Int,val date:Long,val note:String)
    private data class Homework(val date:Calendar,val done:Boolean)
    private data class Test(val subject:String,val topic:String,val date:Long,val prepared:Boolean)
    private var contentRoot: LinearLayout? = null

    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun panel(r:Int=20)=GradientDrawable(GradientDrawable.Orientation.TL_BR,
        if(light) intArrayOf(Color.WHITE,0xFFF0F2FA.toInt()) else intArrayOf(0xDD302B55.toInt(),0xEE11162D.toInt())
    ).apply{cornerRadius=dp(r).toFloat();setStroke(dp(1),if(light)0xFFD9DDED.toInt() else 0x668F82D8)}
    private fun label(s:String,z:Float,c:Int=ink,b:Boolean=false)=TextView(this).apply{
        text=s;textSize=z;setTextColor(c);if(b)setTypeface(typeface,Typeface.BOLD)
    }

    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        // Import legacy homework before reading statistics, even if the Homework screen was never opened.
        ScheduleData.migrateLegacyHomework(prefs)
        window.statusBarColor=if(light)0xFFF6F7FC.toInt() else 0xFF090A14.toInt()
        window.navigationBarColor=window.statusBarColor
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setPadding(dp(15),dp(20),dp(15),dp(12))
            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if(light)intArrayOf(0xFFF6F7FC.toInt(),0xFFEDF0F8.toInt()) else intArrayOf(0xFF090A14.toInt(),0xFF17132B.toInt(),0xFF0B1020.toInt()))
        }
        val header=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;background=panel(20);setPadding(dp(14),dp(12),dp(14),dp(12))}
        header.addView(label("▥  Статистика учёбы",18f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
        header.addView(TextView(this).apply{
            text="‹ Назад";gravity=Gravity.CENTER;textSize=12f;setTextColor(ink);background=panel(12);setPadding(dp(12),dp(9),dp(12),dp(9))
            setOnClickListener{finish()}
        })
        root.addView(header)
        val scroll=ScrollView(this).apply{isFillViewport=true;isVerticalScrollBarEnabled=false}
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,dp(10),0,dp(8))}
        contentRoot=content;scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        root.background=AppBackdrop.create(this,light,root.background)
        setContentView(root)
        UiMotion.cascade(root, 25L, 55L)
        UiMotion.installPressFeedback(root)
        render(content)
    }

    override fun onResume(){super.onResume();contentRoot?.let{render(it)}}

    private fun loadGrades():List<Grade>{
        val result=mutableListOf<Grade>();val seen=mutableSetOf<String>()
        fun add(subject:String,value:Int,date:Long,note:String=""){
            if(subject.isBlank()||value !in 2..5||date<=0L)return
            val calendarDay=SimpleDateFormat("yyyyMMdd",Locale.US).format(Date(date))
            // Match the gradebook's identity: two same-day marks with different notes are distinct records.
            if(seen.add("$subject|$value|$calendarDay|$note"))result.add(Grade(subject,value,date,note))
        }
        val json=runCatching{JSONArray(prefs.getString("diary_grades_v1","[]")?:"[]")}.getOrElse{JSONArray()}
        for(i in 0 until json.length()){
            val item=json.optJSONObject(i)?:continue
            add(item.optString("subject"),item.optInt("value"),item.optLong("date"),item.optString("note"))
        }
        val legacy=prefs.getString("diary_local_grades_v1","").orEmpty()
        val format=SimpleDateFormat("dd.MM.yyyy",Locale("ru")).apply{isLenient=false}
        legacy.lineSequence().filter{it.isNotBlank()}.forEach{line->
            val fields=line.split('\t',limit=4);if(fields.size>=3){
                val value=fields[1].toIntOrNull()?:return@forEach
                val date=runCatching{format.parse(fields[2])?.time?:0L}.getOrDefault(0L)
                add(fields[0],value,date,fields.getOrNull(3).orEmpty())
            }
        }
        return result.sortedByDescending{it.date}
    }

    private fun loadHomework():List<Homework>{
        val pattern=Regex("^hw_(\\d{8})_(\\d+)$")
        return prefs.all.mapNotNull{(key,value)->
            if(value !is String||value.isBlank())return@mapNotNull null
            val match=pattern.matchEntire(key)?:return@mapNotNull null
            val date=runCatching{dateParser.parse(match.groupValues[1])}.getOrNull()?:return@mapNotNull null
            Homework(Calendar.getInstance().apply{time=date},prefs.getBoolean(key+"_done",false))
        }
    }

    private fun loadTests():List<Test>{
        val store=getSharedPreferences("schedule5v_tests_planner",Context.MODE_PRIVATE)
        val array=runCatching{JSONArray(store.getString("items","[]")?:"[]")}.getOrElse{JSONArray()}
        return (0 until array.length()).mapNotNull{i->
            val item=array.optJSONObject(i)?:return@mapNotNull null
            val date=item.optLong("date")
            if(date<=0L)null else Test(item.optString("subject","Контрольная"),item.optString("topic"),date,item.optBoolean("prepared"))
        }.sortedBy{it.date}
    }

    private fun section(parent:LinearLayout,title:String,subtitle:String?=null){
        parent.addView(label(title.uppercase(Locale("ru")),10f,accent,true).apply{letterSpacing=.1f;setPadding(dp(4),dp(15),0,dp(6))})
        if(!subtitle.isNullOrBlank())parent.addView(label(subtitle,11f,muted).apply{setPadding(dp(4),0,0,dp(7))})
    }

    private fun metric(parent:LinearLayout,title:String,value:String,note:String){
        val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=panel(18);setPadding(dp(12),dp(12),dp(12),dp(12))}
        card.addView(label(title,10f,muted,true))
        card.addView(label(value,25f,ink,true).apply{setPadding(0,dp(5),0,dp(2))})
        card.addView(label(note,10f,muted))
        parent.addView(card,LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(7)})
    }

    private fun render(parent:LinearLayout){
        parent.removeAllViews()
        val grades=loadGrades();val homework=loadHomework();val tests=loadTests()
        val average=if(grades.isEmpty())"—" else String.format(Locale.US,"%.2f",grades.map{it.value}.average())
        val done=homework.count{it.done};val pending=homework.size-done
        val today=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
        val overdue=homework.count{!it.done&&it.date.before(today)}
        val completion=if(homework.isEmpty())0 else done*100/homework.size
        val upcoming=tests.count{!it.prepared&&it.date>=today.timeInMillis}
        val nextTest=tests.firstOrNull{!it.prepared&&it.date>=today.timeInMillis}

        section(parent,"Общая картина","Сводка из журнала оценок, домашних заданий и контрольных.")
        val row1=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        metric(row1,"СРЕДНИЙ БАЛЛ",average,grades.size.toString()+" оценок")
        metric(row1,"ОЦЕНОК «5»",grades.count{it.value==5}.toString(),"из "+grades.size)
        parent.addView(row1)
        val row2=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(7)}}
        metric(row2,"АКТИВНОЕ ДЗ",pending.toString(),"всего "+homework.size)
        metric(row2,"ВЫПОЛНЕНО","$completion%","$done из "+homework.size)
        parent.addView(row2)
        val overdueCard=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=panel(18);setPadding(dp(14),dp(12),dp(14),dp(12));layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(7)}}
        overdueCard.addView(label("ПРОСРОЧЕННЫЕ ЗАДАНИЯ",10f,muted,true))
        overdueCard.addView(label(overdue.toString(),22f,if(overdue>0)Color.rgb(255,151,165) else accent,true).apply{setPadding(0,dp(3),0,0)})
        parent.addView(overdueCard)

        section(parent,"По предметам","Средний балл и количество оценок.")
        if(grades.isEmpty()){
            parent.addView(label("Пока нет оценок. Добавь их во вкладке «Дневник».",12f,muted).apply{background=panel(16);setPadding(dp(14),dp(14),dp(14),dp(14))})
        }else grades.groupBy{it.subject}.toSortedMap().forEach{(subject,items)->
            val line=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;background=panel(15);setPadding(dp(13),dp(10),dp(13),dp(10));layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(6)}}
            line.addView(label(subject,12f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
            line.addView(label(String.format(Locale.US,"%.2f",items.map{it.value}.average()),15f,accent,true))
            line.addView(label("  ·  "+items.size,10f,muted))
            parent.addView(line)
        }

        section(parent,"Контрольные",upcoming.toString()+" требуют подготовки.")
        val testCard=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=panel(17);setPadding(dp(13),dp(12),dp(13),dp(12))}
        if(nextTest==null)testCard.addView(label("Нет предстоящих контрольных без подготовки.",12f,muted))
        else{
            testCard.addView(label(nextTest.subject,14f,ink,true))
            testCard.addView(label(nextTest.topic.ifBlank{"Тема не указана"},12f,muted).apply{setPadding(0,dp(4),0,dp(4))})
            testCard.addView(label(SimpleDateFormat("d MMMM yyyy",Locale("ru")).format(Date(nextTest.date)),11f,accent,true))
        }
        parent.addView(testCard)

        val actions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(10)}}
        fun action(title:String,target:Class<*>)=TextView(this).apply{
            text=title;gravity=Gravity.CENTER;textSize=10f;setTextColor(ink);background=panel(13);setPadding(dp(6),dp(12),dp(6),dp(12))
            layoutParams=LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(5)}
            setOnClickListener{startActivity(Intent(this@StudyStatisticsActivity,target))}
        }
        actions.addView(action("Оценки",ElectronicDiaryActivity::class.java))
        actions.addView(action("Домашка",HomeworkActivity::class.java))
        actions.addView(action("Контрольные",TestsPlannerActivity::class.java))
        parent.addView(actions)
    }
}
