package com.poco.schedulewidget

import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.widget.RemoteViews
import java.time.*

class ScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = updateAll(c)
    override fun onEnabled(c: Context) = schedule(c)
    override fun onDisabled(c: Context) = c.getSystemService(AlarmManager::class.java).cancel(tickPI(c))
    override fun onReceive(c: Context, i: Intent) { when (i.action) {
        DAY -> { val p = prefs(c); val t = LocalDate.now().dayOfWeek.value - 1; val cur = p.getInt("day", if (t < 6) t else 0)
            p.edit().putInt("day", (cur + 1) % 6).apply(); updateAll(c) }
        TICK, Intent.ACTION_BOOT_COMPLETED, AppWidgetManager.ACTION_APPWIDGET_UPDATE -> updateAll(c)
        else -> super.onReceive(c, i) } }
    companion object {
        const val TICK = "com.poco.schedulewidget.TICK"; const val DAY = "com.poco.schedulewidget.DAY"
        val DAYS = arrayOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ")
        val DEF = arrayOf("Алгебра\nРусский язык\nЛитература\nАнглийский язык\nФизкультура",
            "Геометрия\nФизика\nХимия\nИстория\nИнформатика", "Алгебра\nБиология\nГеография\nЛитература\nОбществознание",
            "Физика\nАлгебра\nАнглийский язык\nХимия\nОБЖ", "История\nГеометрия\nРусский язык\nМузыка\nЛитература",
            "Обществознание\nФизкультура\nБиология\nАлгебра\nАнглийский язык")
        const val DEF_BELLS = "08:30-09:15\n09:25-10:10\n10:25-11:10\n11:25-12:10\n12:20-13:05\n13:15-14:00"
        fun prefs(c: Context) = c.getSharedPreferences("sched", Context.MODE_PRIVATE)
        fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
        fun bells(c: Context) = prefs(c).getString("bells", DEF_BELLS)!!.lines().mapNotNull { l ->
            val m = Regex("(\\d{1,2}):(\\d{2})\\D+(\\d{1,2}):(\\d{2})").find(l) ?: return@mapNotNull null
            val (a, b, d, e) = m.destructured; intArrayOf(a.toInt() * 60 + b.toInt(), d.toInt() * 60 + e.toInt())
        }.sortedBy { it[0] }
        fun tickPI(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, ScheduleWidgetProvider::class.java).setAction(TICK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun schedule(c: Context) { val a = c.getSystemService(AlarmManager::class.java); val at = (System.currentTimeMillis() / 60000 + 1) * 60000 + 500
            try { a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, tickPI(c)) } catch (e: SecurityException) { a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, tickPI(c)) } }
        fun ring(c: Context, prog: Float, done: Boolean, min: Int): Bitmap {
            val d = c.resources.displayMetrics.density; val s = (44 * d).toInt(); val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); val cv = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG); p.style = Paint.Style.STROKE; p.strokeWidth = 4f * d; p.strokeCap = Paint.Cap.ROUND
            val r = RectF(3f * d, 3f * d, s - 3f * d, s - 3f * d); p.color = 0xFF1B2B4B.toInt(); cv.drawArc(r, 0f, 360f, false, p)
            p.color = 0xFF4D8DFF.toInt(); cv.drawArc(r, -90f, 360f * prog.coerceIn(0f, 1f), false, p)
            if (done) { p.color = Color.WHITE; p.strokeWidth = 3.5f * d; val pa = Path(); pa.moveTo(s * .30f, s * .52f); pa.lineTo(s * .44f, s * .66f); pa.lineTo(s * .72f, s * .36f); cv.drawPath(pa, p) }
            else { p.style = Paint.Style.FILL; p.color = Color.WHITE; p.textSize = 12f * d; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD; cv.drawText("$min", s / 2f, s / 2f + 4f * d, p) }
            return b }
        fun updateAll(c: Context) {
            val m = AppWidgetManager.getInstance(c); val ids = m.getAppWidgetIds(ComponentName(c, ScheduleWidgetProvider::class.java)); val p = prefs(c)
            val today = LocalDate.now().dayOfWeek.value - 1; val ov = p.getInt("day", -1); val day = if (ov in 0..5) ov else today.coerceAtMost(5)
            val live = ov !in 0..5 && today < 6; val les = p.getString("d$day", DEF[day])!!.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val bel = bells(c); val t = LocalTime.now().let { it.hour * 60 + it.minute }
            var st = "УРОКИ ЗАКОНЧИЛИСЬ"; var cur = "Уроков нет"; var prog = 1f; var done = true; var min = 0; var next = "Завтра отдыхаем"
            if (!live) { st = "РАСПИСАНИЕ"; cur = les.firstOrNull() ?: "Уроков нет"; done = false; prog = 0f; next = "Выбран ${DAYS[day]}" }
            else if (les.isNotEmpty() && bel.isNotEmpty()) {
                if (t < bel[0][0]) { st = "УРОКИ СКОРО"; cur = les[0]; done = false; prog = 0f; min = bel[0][0] - t; next = "Первый урок в ${fmt(bel[0][0])}" }
                for (i in les.indices) { val b = bel.getOrElse(i) { bel.last() }
                    if (t in b[0] until b[1]) { st = "ИДЁТ ${i + 1}-Й УРОК"; cur = les[i]; done = false; prog = (t - b[0]).toFloat() / (b[1] - b[0]); min = b[1] - t
                        next = if (i + 1 < les.size) "Далее: ${les[i + 1]} в ${fmt(bel.getOrElse(i + 1) { b }[0])}" else "Последний урок" }
                    else if (i + 1 < les.size && t in b[1] until bel[i + 1][0]) { st = "ПЕРЕМЕНА"; cur = les[i + 1]; done = false; prog = (t - b[1]).toFloat() / (bel[i + 1][0] - b[1]); min = bel[i + 1][0] - t; next = "Урок в ${fmt(bel[i + 1][0])}" } }
                if (t >= bel.getOrElse(les.size - 1) { bel.last() }[1]) { st = "УРОКИ ЗАКОНЧИЛИСЬ"; cur = "Уроков нет"; done = true; prog = 1f; next = "Завтра отдыхаем" } }
            val rv = RemoteViews(c.packageName, R.layout.widget_schedule)
            rv.setTextViewText(R.id.status, st); rv.setTextViewText(R.id.current, cur); rv.setTextViewText(R.id.next, next)
            rv.setImageViewBitmap(R.id.ring, ring(c, prog, done, min)); rv.setTextViewText(R.id.day, DAYS[day])
            rv.setTextViewText(R.id.lessons, les.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n").ifEmpty { "Уроков нет" })
            val fl = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            rv.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), fl))
            rv.setOnClickPendingIntent(R.id.btn, PendingIntent.getBroadcast(c, 3, Intent(c, ScheduleWidgetProvider::class.java).setAction(DAY), fl))
            if (ids.isNotEmpty()) { m.updateAppWidget(ids, rv); schedule(c) } }
    }
}
