package com.piroshki.school

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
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
        
        val widgetColorInt = prefs.getInt("widget_color", android.graphics.Color.parseColor("#2CF287"))
        val isGlass = prefs.getBoolean("widget_glass", true)
        val widgetRounding = prefs.getInt("widget_rounding", 24) // Загружаем скругление
        
        val baseColor = Color(widgetColorInt)
        val finalColor = if (isGlass) baseColor.copy(alpha = 0.85f) else baseColor
        
        val showDate = prefs.getBoolean("widget_show_date", true)
        val showNowNext = prefs.getBoolean("widget_show_now_next", true)
        val widgetTextSize = prefs.getString("widget_text_size", "Обычный") ?: "Обычный"
        val widgetType = prefs.getString("widget_type", "Классический") ?: "Классический"

        val titleSize = if (widgetTextSize == "Крупный") 20.sp else if (widgetTextSize == "Маленький") 14.sp else 18.sp
        val timeSize = if (widgetTextSize == "Крупный") 22.sp else if (widgetTextSize == "Маленький") 14.sp else 16.sp
        val subSize = if (widgetTextSize == "Крупный") 14.sp else if (widgetTextSize == "Маленький") 10.sp else 12.sp

        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val daysMap = mapOf(
            Calendar.MONDAY to "Пн", Calendar.TUESDAY to "Вт", Calendar.WEDNESDAY to "Ср",
            Calendar.THURSDAY to "Чт", Calendar.FRIDAY to "Пт", Calendar.SATURDAY to "Сб", Calendar.SUNDAY to "Вс"
        )
        val currentDayStr = daysMap[dayOfWeek] ?: "Пн"

        val dateFormat = SimpleDateFormat("EE · d MMM", Locale("ru"))
        val timeFormat = SimpleDateFormat("HH:mm", Locale("ru"))
        val topDate = dateFormat.format(now.time).uppercase() + " · " + timeFormat.format(now.time)

        val savedJson = prefs.getString("schedule_json", null)
        val weekSchedule: Map<String, List<List<String>>> = if (savedJson != null) {
            val type = object : TypeToken<Map<String, List<List<String>>>>() {}.type
            Gson().fromJson(savedJson, type)
        } else emptyMap()

        val todayLessons = weekSchedule[currentDayStr] ?: emptyList()
        
        var currentLessonName = "Свободное время"
        var currentLessonTime = "Занятий сейчас нет"
        var nextLessonName = "Нет уроков"
        var nextLessonTime = ""
        var statusText = "ОТДЫХ"
        var hasLessonsToday = todayLessons.isNotEmpty()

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
                        currentLessonName = lesson[1]
                        currentLessonTime = lesson[0]
                        statusText = "ИДЕТ УРОК"
                    } else if (currentMinutes < startMin && nextLessonName == "Нет уроков") {
                        nextLessonName = lesson[1]
                        nextLessonTime = lesson[0]
                        val diff = startMin - currentMinutes
                        statusText = "ЧЕРЕЗ $diff МИН"
                    }
                }
            } catch (e: Exception) {}
        }

        // Если все уроки на сегодня прошли
        if (currentMinutes > (todayLessons.lastOrNull()?.let { 
            try { it[0].split("–", "-")[1].trim().split(":")[0].toInt() * 60 + it[0].split("–", "-")[1].trim().split(":")[1].toInt() } catch(e: Exception) { 0 }
        } ?: 0) && hasLessonsToday) {
            statusText = "УРОКИ ЗАВЕРШЕНЫ"
            nextLessonName = "Отдыхай!"
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(finalColor)
                    .cornerRadius(widgetRounding.dp) // Применяем скругление
                    .clickable(actionStartActivity<MainActivity>()) // Открываем приложение по клику
                    .padding(16.dp)
            ) {
                if (showDate) {
                    Text(
                        text = topDate,
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Medium)
                    )
                    Spacer(modifier = GlanceModifier.height(12.dp))
                }
                
                if (!hasLessonsToday || statusText == "УРОКИ ЗАВЕРШЕНЫ") {
                    // Красивый вид, если уроков нет
                    Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🎉",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 32.sp)
                        )
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text(
                            text = "На сегодня всё!",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Можно отдыхать",
                            style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize)
                        )
                    }
                } else {
                    if (widgetType == "Следующий") {
                        // Вид "Следующий урок" (одна колонка)
                        Column(modifier = GlanceModifier.fillMaxSize()) {
                            Text(
                                text = if (statusText == "ИДЕТ УРОК") "СЕЙЧАС ИДЕТ" else "СЛЕДУЮЩИЙ УРОК",
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(
                                text = if (statusText == "ИДЕТ УРОК") currentLessonName else nextLessonName,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (statusText == "ИДЕТ УРОК") currentLessonTime else nextLessonTime,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = timeSize, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = GlanceModifier.height(8.dp))
                            Text(
                                text = statusText,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        // Вид "Классический" (две колонки)
                        Row(modifier = GlanceModifier.fillMaxSize()) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = if (statusText == "ИДЕТ УРОК") "СЕЙЧАС ИДЕТ" else "СЛЕДУЮЩИЙ УРОК",
                                    style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                Text(
                                    text = if (statusText == "ИДЕТ УРОК") currentLessonName else nextLessonName,
                                    style = TextStyle(color = ColorProvider(Color.White), fontSize = titleSize, fontWeight = FontWeight.Bold),
                                    maxLines = 2
                                )
                                Text(
                                    text = if (statusText == "ИДЕТ УРОК") currentLessonTime else nextLessonTime,
                                    style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize)
                                )
                                Spacer(modifier = GlanceModifier.height(8.dp))
                                Text(
                                    text = statusText,
                                    style = TextStyle(color = ColorProvider(Color.White), fontSize = timeSize, fontWeight = FontWeight.Bold)
                                )
                            }

                            if (showNowNext) {
                                Spacer(modifier = GlanceModifier.width(16.dp))
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = "● СЕЙЧАС",
                                        style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = currentLessonName,
                                        style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = currentLessonTime,
                                        style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize)
                                    )
                                    
                                    Spacer(modifier = GlanceModifier.height(12.dp))
                                    
                                    Text(
                                        text = "ДАЛЬШЕ",
                                        style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = nextLessonName,
                                        style = TextStyle(color = ColorProvider(Color.White), fontSize = subSize, fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = nextLessonTime,
                                        style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = subSize)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
