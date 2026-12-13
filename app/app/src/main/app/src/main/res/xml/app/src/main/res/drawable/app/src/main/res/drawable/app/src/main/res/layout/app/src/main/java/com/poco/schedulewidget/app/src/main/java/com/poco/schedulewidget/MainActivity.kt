package com.poco.schedulewidget

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = getSharedPreferences("sched", Context.MODE_PRIVATE)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); setPadding(dp(20), dp(24), dp(20), dp(24)) }
        setContentView(ScrollView(this).apply { addView(root) })
        fun tv(t: String, sp: Float, c: Int, bold: Boolean = false) = TextView(this).apply { text = t; textSize = sp; setTextColor(c); if (bold) setTypeface(typeface, Typeface.BOLD) }
        fun pad(v: android.view.View) { v.setPadding(dp(12), dp(10), dp(12), dp(10)); v.setBackgroundColor(0xFF141414.toInt()) }
        root.addView(tv("Расписание уроков", 26f, Color.WHITE, true))
        root.addView(tv("Уроки — каждый с новой строки; звонки — 08:30-09:15.", 13f, 0xFF9E9E9E.toInt()))
        val edits = arrayOfNulls<EditText>(6)
        for (i in 0..5) {
            root.addView(tv(ScheduleWidgetProvider.DAYS[i], 14f, 0xFF4D8DFF.toInt(), true))
            edits[i] = EditText(this).apply {
                setText(p.getString("d$i", ScheduleWidgetProvider.DEF[i]))
                setTextColor(Color.WHITE); setHintTextColor(0xFF616161.toInt()); textSize = 15f
                minLines = 3; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                pad(this)
            }
            root.addView(edits[i])
        }
        root.addView(tv("Звонки", 14f, 0xFF4D8DFF.toInt(), true))
        val bells = EditText(this).apply {
            setText(p.getString("bells", ScheduleWidgetProvider.DEF_BELLS))
            setTextColor(Color.WHITE); textSize = 15f; minLines = 4
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE; pad(this)
        }
        root.addView(bells)
        root.addView(Button(this).apply {
            text = "Сохранить"
            setOnClickListener {
                val e = p.edit()
                for (i in 0..5) e.putString("d$i", edits[i]!!.text.toString())
                e.putString("bells", bells.text.toString()).apply()
                ScheduleWidgetProvider.updateAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "Сохранено ✓", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
