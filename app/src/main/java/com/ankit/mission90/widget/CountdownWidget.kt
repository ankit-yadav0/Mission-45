package com.ankit.mission90.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ankit.mission90.MainActivity
import com.ankit.mission90.R
import com.ankit.mission90.data.LocalStorage
import com.ankit.mission90.data.MissionRepository
import java.util.Calendar

class CountdownWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        draw(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            draw(c, m, m.getAppWidgetIds(ComponentName(c, CountdownWidget::class.java)))
        }

        private fun draw(c: Context, m: AppWidgetManager, ids: IntArray) {
            val st = LocalStorage(c).load()
            val today = MissionRepository.todayDayNumber()
            val done = listOf("nc", "c", "phy", "chem", "oth").count { "d${today}_$it" in st.completedTasks }
            fun clean(d: Int) = "d${d}_h4" in st.completedHabits
            var d = if (clean(today)) today else today - 1
            var streak = 0
            while (d >= 1 && clean(d)) { streak++; d-- }
            val left = MissionRepository.daysUntil(2027, Calendar.FEBRUARY, 16).coerceAtLeast(0)
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val views = RemoteViews(c.packageName, R.layout.widget_countdown)
            views.setTextViewText(R.id.widget_days, "$left Days Left for 16 Feb")
            views.setTextViewText(R.id.widget_info, "Today: $done/5 • Clean Streak: ${streak}d")
            views.setOnClickPendingIntent(R.id.widget_root, open)
            ids.forEach { m.updateAppWidget(it, views) }
        }
    }
}
