package com.piroshki.school

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.*

class SchoolWidget : GlanceAppWidget() {

    private fun parseTimeToMinutes(timeStr: String): Int {
        val cleaned = timeStr.replace(" ", "").replace("—", "-").replace("–", "-")
        val parts = cleaned.split(":")
        return if (parts.size == 2) {
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            h * 60 + m
        } else 0
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
        
        val widgetColorInt = prefs.getInt("widget_color", android.graphics.Color.parseColor("#2CF287"))
        val widgetOpacity = prefs.getInt("widget_opacity", 80) / 100f
        val widgetRounding = prefs.getInt("widget_rounding", 24)
        val finalColor = Color(widgetColorInt).copy(alpha = widgetOpacity)
        
        val showDate = prefs.getBoolean("widget_show_date", true)
        val showNowNext = prefs.getBoolean("widget_show_now_next", true)
        val widgetTextSize = prefs.getString("widget_text_size", "Обычный") ?: "Обычный"
        val widgetType = prefs.getString("widget_type", "Классический") ?: "Классический"

        val titleSize = if (widgetTextSize == "Крупный") 20.sp else if (widgetTextSize == "Маленький") 14.sp else 18.sp
        val timeSize = if (widgetTextSize == "Крупный") 22.sp else if (widgetTextSize == "Маленький") 14.sp else 16.sp
        val subSize = if (widgetTextSize == "Крупный") 14.sp else if (widgetTextSize == "Маленький") 10.sp else 12.sp

        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        
        // Мапим день недели Android (1=Вс, 2=Пн...) в формат JSON (1=Пн... 7=Вс)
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

        val dateFormat = SimpleDateFormat("EE · d MMM", Locale("ru"))
        val timeFormat = SimpleDateFormat("HH:mm", Locale("ru"))
        val topDate = dateFormat.format(now.time).uppercase() + " · " + timeFormat.format(now.time)

        val savedJson = prefs.getString("schedule_json", null)
        var currentLessonName = ""
        var currentLessonTime = ""
        var nextLessonName = ""
        var nextLessonTime = ""
        var statusText = "ОТДЫХ"
        var maxEndMin = 0
        var hasLessons = false

        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        try {
            if (savedJson != null) {
                val root = JsonParser.parseString(savedJson).asJsonObject
                if (root.has("lessons")) {
                    val lessonsObj = root.getAsJsonObject("lessons")
                    if (lessonsObj.has(dayNumStr)) {
                        val dayArray = lessonsObj.getAsJsonArray(dayNumStr)
                        if (dayArray.size() > 0) hasLessons = true

                        for (element in dayArray) {
                            if (element.isJsonArray) {
                                val arr = element.asJsonArray
                                if (arr.size() >= 2) {
                                    val timeRange = arr[0].asString
                                    val subjectName = arr[1].asString

                                    val parts = timeRange.replace(" ", "").replace("—", "-").replace("–", "-").split("-")
                                    if (parts.size == 2) {
                                        val startMin = parseTimeToMinutes(parts[0])
                                        val endMin = parseTimeToMinutes(parts[1])

                                        if (endMin > maxEndMin) maxEndMin = endMin

                                        if (currentMinutes >= startMin && currentMinutes <= endMin) {
                                            currentLessonName = subjectName
                                            currentLessonTime = timeRange
                                            statusText = "ИДЕТ УРОК"
                                        } else if (currentMinutes < startMin && nextLessonName.isEmpty()) {
                                            nextLessonName = subjectName
                                            nextLessonTime = timeRange
                                            val diff = startMin - currentMinutes
                                            statusText = "ЧЕРЕЗ $diff МИН"
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {}

        val isFinished = !hasLessons || (currentMinutes > maxEndMin && currentLessonName.isEmpty())

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(finalColor)
                    .cornerRadius(widgetRounding.dp)
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
                    .padding(16.dp)
            ) {
                if (showDate) {
                    Text(topDate, style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Medium))
                    Spacer(modifier = GlanceModifier.height(12.dp))
                }
                
                if (isFinished) {
                    Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Text("🎉", style = TextStyle(color = ColorProvider(Color.White), fontSize = 32.sp))
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text("На сегодня всё!", style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold))
                        Text("Можно отдыхать", style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                    }
                } else {
                    if (widgetType == "Следующий") {
                        Column(modifier = GlanceModifier.fillMaxSize()) {
                            Text(if (statusText == "ИДЕТ УРОК") "СЕЙЧАС ИДЕТ" else "СЛЕДУЮЩИЙ УРОК", style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold))
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(if (statusText == "ИДЕТ УРОК") currentLessonName else nextLessonName, style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold))
                            Text(if (statusText == "ИДЕТ УРОК") currentLessonTime else nextLessonTime, style = TextStyle(color = ColorProvider(Color.White), fontSize = timeSize, fontWeight = FontWeight.Bold))
                            Spacer(modifier = GlanceModifier.height(8.dp))
                            Text(statusText, style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold))
                        }
                    } else {
                        Row(modifier = GlanceModifier.fillMaxSize()) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(if (statusText == "ИДЕТ УРОК") "СЕЙЧАС ИДЕТ" else "СЛЕДУЮЩИЙ УРОК", style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold))
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                Text(if (statusText == "ИДЕТ УРОК") currentLessonName else nextLessonName, style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold), maxLines = 2)
                                Text(if (statusText == "ИДЕТ УРОК") currentLessonTime else nextLessonTime, style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                                Spacer(modifier = GlanceModifier.height(8.dp))
                                Text(statusText, style = TextStyle(color = ColorProvider(Color.White), fontSize = timeSize, fontWeight = FontWeight.Bold))
                            }

                            if (showNowNext) {
                                Spacer(modifier = GlanceModifier.width(16.dp))
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text("● СЕЙЧАС", style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold))
                                    Text(if (currentLessonName.isEmpty()) "Свободное время" else currentLessonName, style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold), maxLines = 1)
                                    Text(if (currentLessonTime.isEmpty()) "Занятий сейчас нет" else currentLessonTime, style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                                    
                                    Spacer(modifier = GlanceModifier.height(12.dp))
                                    
                                    Text("ДАЛЬШЕ", style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold))
                                    Text(if (nextLessonName.isEmpty()) "Нет уроков" else nextLessonName, style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold), maxLines = 1)
                                    Text(nextLessonTime, style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
