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
        val glassBorder = androidx.glance.unit.ColorProvider(Color.White.copy(alpha = 0.3f))

        val widgetTextSize = prefs.getString("widget_text_size", "Обычный") ?: "Обычный"
        
        val titleSize = if (widgetTextSize == "Крупный") 20.sp else if (widgetTextSize == "Маленький") 14.sp else 18.sp
        val timeSize = if (widgetTextSize == "Крупный") 32.sp else if (widgetTextSize == "Маленький") 24.sp else 28.sp
        val subSize = if (widgetTextSize == "Крупный") 14.sp else if (widgetTextSize == "Маленький") 10.sp else 12.sp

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

        val dateFormat = SimpleDateFormat("EE · d MMM", Locale("ru"))
        val timeFormat = SimpleDateFormat("HH:mm", Locale("ru"))
        val topDate = dateFormat.format(now.time).uppercase() + " · " + timeFormat.format(now.time)

        val savedJson = prefs.getString("schedule_json", null)
        
        var currentLessonName = ""
        var currentLessonTime = ""
        var currentLessonEndMin = 0
        var currentLessonIndex = -1
        
        var nextLessonName = ""
        var nextLessonTime = ""
        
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

                                    // Ищем текущий урок
                                    if (currentMinutes >= startMin && currentMinutes <= endMin) {
                                        currentLessonName = subjectName
                                        currentLessonTime = timeRange
                                        currentLessonEndMin = endMin
                                        currentLessonIndex = i
                                    }
                                    // Ищем следующий урок
                                    if (currentMinutes < startMin && nextLessonName.isEmpty()) {
                                        nextLessonName = subjectName
                                        nextLessonTime = timeRange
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

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(finalColor)
                    .cornerRadius(widgetRounding.dp)
                    .border(1.dp, glassBorder, cornerRadius = widgetRounding.dp)
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
                    .padding(16.dp)
            ) {
                // --- ШАПКА ---
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isLessonNow) "ТЕКУЩЕЕ ЗАНЯТИЕ" else "СЛЕДУЮЩИЙ УРОК",
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = topDate,
                        style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize)
                    )
                }
                
                Spacer(modifier = GlanceModifier.height(12.dp))

                if (isFinished) {
                    // --- ЕСЛИ УРОКОВ НЕТ ИЛИ ВСЁ ЗАКОНЧИЛОСЬ ---
                    Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Text("🎉", style = TextStyle(color = ColorProvider(Color.White), fontSize = 32.sp))
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text("На сегодня всё!", style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold))
                        Text("Можно отдыхать", style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                    }
                } else {
                    // --- ОСНОВНОЙ БЛОК ---
                    Row(modifier = GlanceModifier.fillMaxSize()) {
                        // ЛЕВАЯ КОЛОНКА (Текущий / Следующий)
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = if (isLessonNow) currentLessonName else nextLessonName,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold),
                                maxLines = 2
                            )
                            
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            
                            Text(
                                text = if (isLessonNow) currentLessonTime else nextLessonTime,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = timeSize, fontWeight = FontWeight.Bold)
                            )
                            
                            Spacer(modifier = GlanceModifier.height(8.dp))
                            
                            if (isLessonNow) {
                                val remaining = currentLessonEndMin - currentMinutes
                                Box(modifier = GlanceModifier.background(Color.Black.copy(alpha = 0.2f)).cornerRadius(12.dp).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Text(
                                        text = "ОСТАЛОСЬ $remaining МИН",
                                        style = TextStyle(color = ColorProvider(Color(0xFFFDE047)), fontSize = subSize, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = GlanceModifier.width(16.dp))

                        // ПРАВАЯ КОЛОНКА (Сейчас / Дальше)
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = GlanceModifier.size(8.dp).cornerRadius(4.dp).background(Color(0xFFFDE047)))
                                Spacer(modifier = GlanceModifier.width(6.dp))
                                Text("СЕЙЧАС", style = TextStyle(color = ColorProvider(Color(0xFFFDE047)), fontSize = subSize, fontWeight = FontWeight.Bold))
                            }
                            
                            Text(
                                text = if (isLessonNow) currentLessonName else "Свободное время",
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                            if (isLessonNow) {
                                val endTimeStr = timeFormat.format(Date(currentLessonEndMin.toLong() * 60 * 1000))
                                Text("до $endTimeStr", style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                            }
                            
                            if (hasNext) {
                                Spacer(modifier = GlanceModifier.height(12.dp))
                                Text("ДАЛЬШЕ", style = TextStyle(color = ColorProvider(Color(0xFFFDE047)), fontSize = subSize, fontWeight = FontWeight.Bold))
                                Text(nextLessonName, style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold), maxLines = 1)
                                Text(nextLessonTime, style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize))
                            }
                        }
                    }
                }
                
                // --- ТОЧКИ ВНИЗУ ---
                if (!isFinished && totalLessonsToday > 0) {
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (i in 0 until totalLessonsToday) {
                            val dotColor = if (i == currentLessonIndex) Color.White else Color.White.copy(alpha = 0.3f)
                            Box(
                                modifier = GlanceModifier.size(6.dp).cornerRadius(3.dp).background(dotColor).padding(horizontal = 2.dp)
                            )
                            Spacer(modifier = GlanceModifier.width(4.dp))
                        }
                    }
                }
            }
        }
    }
}
