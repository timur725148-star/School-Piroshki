package com.piroshki.school

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BgColor = Color(0xFF12121A)
val SurfaceColor = Color(0xFF1E1E28)
val PrimaryColor = Color(0xFF8B78E6)
val TextColor = Color.White
val SubTextColor = Color(0xFF9E9EA7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = PrimaryColor,
                    background = BgColor,
                    surface = SurfaceColor
                )
            ) {
                MainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Расписание", "Обзор", "Виджет", "Настройки")
    val icons = listOf(Icons.Filled.DateRange, Icons.Filled.Star, Icons.Filled.Build, Icons.Filled.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceColor,
                modifier = Modifier.padding(16.dp).clip(RoundedCornerShape(24.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icons[index], contentDescription = title) },
                        label = { Text(title, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color.White,
                            indicatorColor = PrimaryColor
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgColor)
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> ScheduleScreen()
                1 -> OverviewScreen()
                2 -> WidgetScreen()
                3 -> SettingsScreen()
            }
        }
    }
}

// --- ЭКРАН РАСПИСАНИЯ ---
@Composable
fun ScheduleScreen() {
    val lessons = remember { mutableStateListOf(
        "13:00–13:40" to "Физическая культура",
        "13:45–14:25" to "Русский язык",
        "14:35–15:15" to "Английский язык",
        "15:30–16:10" to "Литература"
    ) }
    val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    var selectedDay by remember { mutableStateOf("Ср") }

    var showDialog by remember { mutableStateOf(false) }
    var newTime by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Моё расписание", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Все занятия на одной странице", color = SubTextColor, fontSize = 14.sp)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ТВОЙ ШКОЛЬНЫЙ ДЕНЬ", color = PrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Среда, 9 декабря", color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("7 занятий · На сегодня все уроки завершены", color = SubTextColor, fontSize = 14.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                val isSelected = day == selectedDay
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) PrimaryColor else SurfaceColor)
                        .clickable { selectedDay = day },
                    contentAlignment = Alignment.Center
                ) {
                    Text(day, color = if (isSelected) TextColor else SubTextColor, fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { showDialog = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Добавить")
            }
            OutlinedButton(
                onClick = { },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SubTextColor)
            ) {
                Text("Копировать", color = TextColor)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        lessons.forEachIndexed { index, lesson ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceColor),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.width(4.dp).height(40.dp).background(PrimaryColor, RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(lesson.first, color = TextColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(lesson.second, color = TextColor, fontSize = 16.sp)
                        }
                    }
                    IconButton(onClick = { lessons.removeAt(index) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceColor,
            title = { Text("Новый урок", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTime,
                        onValueChange = { newTime = it },
                        label = { Text("Время (напр. 08:30-09:15)", color = SubTextColor) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextColor,
                            unfocusedTextColor = TextColor,
                            focusedBorderColor = PrimaryColor,
                            unfocusedBorderColor = SubTextColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newSubject,
                        onValueChange = { newSubject = it },
                        label = { Text("Название урока", color = SubTextColor) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextColor,
                            unfocusedTextColor = TextColor,
                            focusedBorderColor = PrimaryColor,
                            unfocusedBorderColor = SubTextColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTime.isNotBlank() && newSubject.isNotBlank()) {
                        lessons.add(newTime to newSubject)
                        newTime = ""
                        newSubject = ""
                        showDialog = false
                    }
                }) {
                    Text("Сохранить", color = PrimaryColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Отмена", color = SubTextColor)
                }
            }
        )
    }
}

// --- ЭКРАН ОБЗОР ---
@Composable
fun OverviewScreen() {
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Обзор", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Коротко о нагрузке и свободном времени", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard("33", "занятий", Modifier.weight(1f))
            StatCard("22ч 0м", "учёбы", Modifier.weight(1f))
            StatCard("7", "макс. за день", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ЗАНЯТИЯ ПО ДНЯМ", color = PrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                val daysData = listOf("Пн" to 7, "Вт" to 6, "Ср" to 7, "Чт" to 6, "Пт" to 7, "Сб" to 0, "Вс" to 0)
                daysData.forEach { (day, count) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(day, color = TextColor, modifier = Modifier.width(30.dp), fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2A2A35))
                        ) {
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(count / 7f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(PrimaryColor, Color(0xFF6BE6FF))))
                                )
                            }
                        }
                        Text(count.toString(), color = TextColor, modifier = Modifier.width(20.dp), textAlign = TextAlign.End)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Свободные дни: Сб, Вс", color = TextColor, fontWeight = FontWeight.Bold)
                Text("Самые загруженные дни: Пн, Ср, Пт", color = SubTextColor, fontSize = 14.sp)
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor), shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, color = SubTextColor, fontSize = 12.sp)
        }
    }
}

// --- ЭКРАН ВИДЖЕТ ---
@Composable
fun WidgetScreen() {
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Твой виджет", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Настрой внешний вид расписания на главном экране", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        Box(modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF5C4E9C))) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("• SCHOOL PIROSHKI", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Твоё расписание", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Пока нет добавленных занятий", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                Text("Добавь уроки — они появятся здесь", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = { }, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Добавить на рабочий экран", fontSize = 16.sp)
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SubTextColor)) {
            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Настроить виджет", color = TextColor, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

// --- ЭКРАН НАСТРОЕК ---
@Composable
fun SettingsScreen() {
    var showModeDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Настройки", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Всё управление приложением в одном месте", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        SettingItem("Режим обучения", "Школа · обычное расписание") { showModeDialog = true }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("ВНЕШНИЙ ВИД", color = PrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Оформление приложения", "Цвета, прозрачность, фон и анимации") { showThemeDialog = true }
        Spacer(modifier = Modifier.height(8.dp))
        SettingItem("Настройка виджета", "Цвет, стекло и размер текста") { }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("ДАННЫЕ И ОБНОВЛЕНИЯ", color = PrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Экспорт уроков и настроек", "Сохранить расписание и оформление в JSON-файл") { }
        Spacer(modifier = Modifier.height(8.dp))
        SettingItem("Импорт уроков и настроек", "Загрузить резервную копию из JSON-файла") { }

        Spacer(modifier = Modifier.height(32.dp))
        
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Создатель: Левин Тимур", color = SubTextColor, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Спонсор: Владимир Горелов", color = SubTextColor, fontSize = 14.sp)
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }

    // Окно выбора режима обучения
    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceColor,
            title = { Text("Режим обучения", color = TextColor, fontWeight = FontWeight.Bold) },
            text = { Text("Выбери, как будет отображаться расписание.", color = SubTextColor) },
            confirmButton = {
                TextButton(onClick = { showModeDialog = false }) {
                    Text("Школа", color = PrimaryColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showModeDialog = false }) {
                    Text("Колледж", color = PrimaryColor)
                }
            }
        )
    }

    // Окно оформления
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceColor,
            title = { Text("Оформление", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Выбери акцентный цвет:", color = SubTextColor)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        val colors = listOf(Color(0xFF8B78E6), Color(0xFF6BE6FF), Color(0xFF4CAF50), Color(0xFFFF9800), Color(0xFFE91E63))
                        colors.forEach { color ->
                            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(color).clickable { showThemeDialog = false })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Закрыть", color = PrimaryColor)
                }
            }
        )
    }
}

@Composable
fun SettingItem(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = SubTextColor, fontSize = 12.sp)
            }
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Go", tint = PrimaryColor)
        }
    }
}
