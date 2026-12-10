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
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val thisAppWidget = ComponentName(context.packageName, SchoolWidgetProvider::class.java.name)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(thisAppWidget)
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
        
        val widgetColorInt = prefs.getInt("widget_color", Color.parseColor("#2CF287"))
        val widgetOpacity = prefs.getInt("widget_opacity", 80) / 100f
        val widgetType = prefs.getString("widget_type", "Классический") ?: "Классический"

        val views = RemoteViews(context.packageName, R.layout.widget_layout)

        // --- 1. Настраиваем фон ---
        val bgColor = Color.argb((widgetOpacity * 255).toInt(), Color.red(widgetColorInt), Color.green(widgetColorInt), Color.blue(widgetColorInt))
        views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_bg)
        views.setInt(R.id.widget_root, "setBackgroundColor", bgColor)

        // --- 2. Логика расписания ---
        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val dayNumStr = when(dayOfWeek) {
            Calendar.MONDAY -> "1"
            Calendar.TUESDAY -> "2"
            Calendar.WEDNESDAY -> "3"
            Calendar.THURSDAY -> "4"
            Calendar.FRIDAY -> "5"
            Calendar.SATURDAY -> "6"
            Calendar.SUNDAY -> "7"
            else -> "1"
        }

        val savedJson = prefs.getString("schedule_json", null)
        var currentLessonName = ""
        var currentLessonTime = ""
        var currentLessonEndMin = 0
        var nextLessonName = ""
        var nextLessonTime = ""
        var nextLessonStartMin = 0
        var totalLessonsToday = 0
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        try {
            if (savedJson != null) {
                val root = JsonParser.parseString(savedJson).asJsonObject
                if (root.has("lessons")) {
                    val lessonsObj = root.getAsJsonObject("lessons")
                    if (lessonsObj.has(dayNumStr)) {
                        val dayArray = lessonsObj.getAsJsonArray(dayNumStr)
                        totalLessonsToday = dayArray.size()
                        for (i in 0 until totalLessonsToday) {
                            val arr = dayArray[i].asJsonArray
                            if (arr.size() >= 2) {
                                val timeRange = arr[0].asString
                                val subjectName = arr[1].asString
                                val parts = timeRange.replace(" ", "").replace("—", "-").replace("–", "-").split("-")
                                if (parts.size == 2) {
                                    val startMin = parseTimeToMinutes(parts[0])
                                    val endMin = parseTimeToMinutes(parts[1])
                                    if (currentMinutes >= startMin && currentMinutes <= endMin) {
                                        currentLessonName = subjectName
                                        currentLessonTime = timeRange
                                        currentLessonEndMin = endMin
                                    }
                                    if (currentMinutes < startMin && nextLessonName.isEmpty()) {
                                        nextLessonName = subjectName
                                        nextLessonTime = timeRange
                                        nextLessonStartMin = startMin
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {}

        val isLessonNow = currentLessonName.isNotEmpty()
        val hasNext = nextLessonName.isNotEmpty()
        val isFinished = totalLessonsToday == 0 || (!isLessonNow && !hasNext)

        // --- 3. Заполняем данные ---
        if (isFinished) {
            views.setTextViewText(R.id.tv_header_title, "ОТДЫХ")
            views.setTextViewText(R.id.tv_subject, "На сегодня всё!")
            views.setTextViewText(R.id.tv_time, "")
            views.setTextViewText(R.id.tv_pill, "")
            views.setViewVisibility(R.id.tv_pill, View.GONE)
            views.setViewVisibility(R.id.ll_right_panel, View.GONE)
            views.setViewVisibility(R.id.tv_emoji, View.GONE)
            views.setTextViewText(R.id.tv_now_subject, "")
            views.setTextViewText(R.id.tv_next_subject, "")
            views.setTextViewText(R.id.tv_next_time, "")
        } else {
            views.setViewVisibility(R.id.ll_main_content, View.VISIBLE)
            views.setViewVisibility(R.id.tv_pill, View.VISIBLE)
            views.setViewVisibility(R.id.tv_emoji, View.VISIBLE)
            
            if (widgetType == "Следующий") {
                views.setViewVisibility(R.id.ll_right_panel, View.GONE)
                views.setTextViewText(R.id.tv_header_title, "СЛЕДУЮЩИЙ УРОК")
            } else {
                views.setViewVisibility(R.id.ll_right_panel, View.VISIBLE)
                views.setTextViewText(R.id.tv_header_title, if (isLessonNow) "ТЕКУЩЕЕ ЗАНЯТИЕ" else "СЛЕДУЮЩИЙ УРОК")
            }

            val displayName = if (isLessonNow) currentLessonName else nextLessonName
            views.setTextViewText(R.id.tv_subject, displayName)
            views.setTextViewText(R.id.tv_emoji, getEmojiForSubject(displayName))
            views.setTextViewText(R.id.tv_time, if (isLessonNow) currentLessonTime else nextLessonTime)
            
            if (isLessonNow) {
                val remaining = currentLessonEndMin - currentMinutes
                views.setTextViewText(R.id.tv_pill, "ОСТАЛОСЬ $remaining МИН")
            } else if (hasNext) {
                val diff = nextLessonStartMin - currentMinutes
                views.setTextViewText(R.id.tv_pill, "ЧЕРЕЗ $diff МИН")
            }

            views.setTextViewText(R.id.tv_now_subject, if (isLessonNow) currentLessonName else "Свободное время")
            views.setTextViewText(R.id.tv_next_subject, if (hasNext) nextLessonName else "Нет уроков")
            views.setTextViewText(R.id.tv_next_time, nextLessonTime)
        }

        // --- 4. Клик для входа ---
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun parseTimeToMinutes(timeStr: String): Int {
        val cleaned = timeStr.replace(" ", "").replace("—", "-").replace("–", "-")
        val parts = cleaned.split(":")
        return if (parts.size == 2) {
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            h * 60 + m
        } else 0
    }

    private fun getEmojiForSubject(subject: String): String {
        val s = subject.lowercase()
        return when {
            s.contains("матем") || s.contains("алгеб") -> "📐"
            s.contains("геомет") -> "📏"
            s.contains("вероят") || s.contains("статист") -> "🎲"
            s.contains("русск") || s.contains("литер") -> "📚"
            s.contains("англ") || s.contains("иностр") -> "🇬🇧"
            s.contains("физик") -> "⚛️"
            s.contains("хими") -> "🧪"
            s.contains("биолог") -> "🌿"
            s.contains("истор") -> "🏛️"
            s.contains("геогр") -> "🌍"
            s.contains("физкультур") || s.contains("физра") -> "🏃"
            s.contains("информ") -> "💻"
            s.contains("музык") -> "🎵"
            else -> "📖"
        }
    }
}
