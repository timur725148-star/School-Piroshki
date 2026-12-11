package com.piroshki.school

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.google.gson.JsonParser
import java.util.*

class SchoolWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidgetSafe(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val thisAppWidget = ComponentName(context.packageName, SchoolWidgetProvider::class.java.name)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(thisAppWidget)
        for (appWidgetId in appWidgetIds) {
            updateWidgetSafe(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidgetSafe(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        try {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            
            // Сначала ставим базовый текст, чтобы виджет точно отрисовался
            views.setTextViewText(R.id.tv_header_title, "ЗАГРУЗКА...")
            views.setTextViewText(R.id.tv_subject, "Ожидание")
            views.setTextViewText(R.id.tv_time, "00:00")
            
            // Настраиваем фон (чтобы не было прозрачности)
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_bg)
            
            // Клик
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            
            // Отправляем базовый виджет на экран (он точно появится)
            appWidgetManager.updateAppWidget(appWidgetId, views)
            
            // А теперь пробуем загрузить данные
            val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
            val savedJson = prefs.getString("schedule_json", null)
            
            if (savedJson == null) {
                // Если расписания нет, показываем заглушку
                views.setTextViewText(R.id.tv_header_title, "НЕТ ДАННЫХ")
                views.setTextViewText(R.id.tv_subject, "Открой приложение")
                views.setTextViewText(R.id.tv_time, "")
                appWidgetManager.updateAppWidget(appWidgetId, views)
                return
            }

            // Если данные есть - парсим
            val widgetColorInt = prefs.getInt("widget_color", Color.parseColor("#2CF287"))
            val bgColor = Color.argb(204, Color.red(widgetColorInt), Color.green(widgetColorInt), Color.blue(widgetColorInt))
            views.setInt(R.id.widget_root, "setBackgroundColor", bgColor)

            val root = JsonParser.parseString(savedJson).asJsonObject
            if (root.has("lessons")) {
                val lessonsObj = root.getAsJsonObject("lessons")
                val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                val dayNumStr = when(dayOfWeek) {
                    Calendar.MONDAY -> "1"; Calendar.TUESDAY -> "2"; Calendar.WEDNESDAY -> "3"
                    Calendar.THURSDAY -> "4"; Calendar.FRIDAY -> "5"; Calendar.SATURDAY -> "6"
                    Calendar.SUNDAY -> "7"; else -> "1"
                }

                if (lessonsObj.has(dayNumStr)) {
                    val dayArray = lessonsObj.getAsJsonArray(dayNumStr)
                    if (dayArray.size() > 0) {
                        views.setTextViewText(R.id.tv_header_title, "РАСПИСАНИЕ НА ДЕНЬ")
                        views.setTextViewText(R.id.tv_subject, "Уроков: ${dayArray.size()}")
                        views.setTextViewText(R.id.tv_time, "Все ок")
                    }
                }
            }
            
            appWidgetManager.updateAppWidget(appWidgetId, views)
            
        } catch (e: Exception) {
            // Если что-то пошло не так, виджет покажет текст ошибки вместо падения
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            views.setTextViewText(R.id.tv_header_title, "ОШИБКА")
            views.setTextViewText(R.id.tv_subject, "Нажми, чтобы открыть")
            views.setTextViewText(R.id.tv_time, e.message)
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_bg)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
