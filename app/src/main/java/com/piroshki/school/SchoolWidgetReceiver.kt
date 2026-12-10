package com.piroshki.school

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SchoolWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SchoolWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        // Обновляем при установке/добавлении
        val scope = CoroutineScope(Dispatchers.Default)
        scope.launch {
            glanceAppWidget.updateAll(context)
        }

        // ЗАПУСКАЕМ СЕКРЕТНЫЙ БУДИЛЬНИК ВРЕМЕНИ
        ClockUpdateReceiver.scheduleNextMinute(context)
    }
}
