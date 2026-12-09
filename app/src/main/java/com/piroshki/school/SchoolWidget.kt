package com.piroshki.school

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

class SchoolWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
        
        // 1. Получаем текущее время и день
        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val daysMap = mapOf(
            Calendar.MONDAY to "Пн", Calendar.TUESDAY to "Вт", Calendar.WEDNESDAY to "Ср",
            Calendar.THURSDAY to "Чт", Calendar.FRIDAY to "Пт", Calendar.SATURDAY to "Сб", Calendar.SUNDAY to "Вс"
        )
        val currentDayStr = daysMap[dayOfWeek] ?: "Пн"

        // Форматируем дату для шапки (например, "СР · 9 дек. · 12:47")
        val dateFormat = SimpleDateFormat("EE · d MMM", Locale("ru"))
        val timeFormat = SimpleDateFormat("HH:mm", Locale("ru"))
        val topDate = dateFormat.format(now.time).uppercase() + " · " + timeFormat.format(now.time)

        // 2. Читаем расписание из памяти
        val savedJson = prefs.getString("schedule_json", null)
        val weekSchedule: Map<String, List<List<String>>> = if (savedJson != null) {
            val type = object : TypeToken<Map<String, List<List<String>>>>() {}.type
            Gson().fromJson(savedJson, type)
        } else {
            emptyMap()
        }

        val todayLessons = weekSchedule[currentDayStr] ?: emptyList()
        
        // 3. Вычисляем, что сейчас и что дальше
        var currentLessonName = "Свободное время"
        var currentLessonTime = "Занятий сейчас нет"
        var nextLessonName = "Нет уроков"
        var nextLessonTime = ""
        var statusText = "ОТДЫХ"

        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        for (lesson in todayLessons) {
            try {
                val timeParts = lesson[0].split("–", "-")
                if (timeParts.size == 2) {
                    val startParts = timeParts[0].trim().split(":")
                    val endParts = timeParts[1].trim().split(":")
                    
                    val startMin = startParts[0].toInt() * 60 + startParts[1].toInt()
                    val endMin = endParts[0].toInt() * 60 + endParts[1].toInt()

                    if (currentMinutes >= startMin && currentMinutes <= endMin) {
                        // Урок идет прямо сейчас
                        currentLessonName = lesson[1]
                        currentLessonTime = lesson[0]
                        statusText = "ИДЕТ УРОК"
                    } else if (currentMinutes < startMin && nextLessonName == "Нет уроков") {
                        // Это следующий урок
                        nextLessonName = lesson[1]
                        nextLessonTime = lesson[0]
                        val diff = startMin - currentMinutes
                        statusText = "ЧЕРЕЗ $diff МИН"
                    }
                }
            } catch (e: Exception) {
                // Пропускаем, если формат времени кривой
            }
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xCC2CF287)) // Зеленый фон с прозрачностью
                    .padding(16.dp)
            ) {
                Text(
                    text = topDate,
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
                
                Spacer(modifier = GlanceModifier.height(12.dp))
                
                Row(modifier = GlanceModifier.fillMaxSize()) {
                    // Левая колонка - Текущий урок
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (statusText == "ИДЕТ УРОК") "СЕЙЧАС ИДЕТ" else "СЛЕДУЮЩИЙ УРОК",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = if (statusText == "ИДЕТ УРОК") currentLessonName else nextLessonName,
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (statusText == "ИДЕТ УРОК") currentLessonTime else nextLessonTime,
                            style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = 12.sp)
                        )
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text(
                            text = statusText,
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(16.dp))

                    // Правая колонка - Дальше
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "● СЕЙЧАС",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = currentLessonName,
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = currentLessonTime,
                            style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = 10.sp)
                        )
                        
                        Spacer(modifier = GlanceModifier.height(12.dp))
                        
                        Text(
                            text = "ДАЛЬШЕ",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = nextLessonName,
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = nextLessonTime,
                            style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = 10.sp)
                        )
                    }
                }
            }
        }
    }
}
