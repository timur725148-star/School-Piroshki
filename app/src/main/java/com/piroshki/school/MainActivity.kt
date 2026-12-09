package com.piroshki.school

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
    val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    var selectedDay by remember { mutableStateOf("Ср") } // По умолчанию открыта Среда

    // ТВОЕ РАСПИСАНИЕ ПО ДНЯМ (можно менять прямо тут)
    val initialSchedule = mapOf(
        "Пн" to listOf(
            "13:00–13:40" to "Биология",
            "13:45–14:25" to "Разговор о важном",
            "14:35–15:15" to "Русский язык",
            "15:30–16:10" to "Физическая культура",
            "16:25–17:05" to "История",
            "17:15–17:55" to "Алгебра",
            "18:00–18:40" to "Физика"
        ),
        "Вт" to listOf(
            "13:00–13:40" to "Английский язык",
            "14:35–15:15" to "Русский язык",
            "15:30–16:10" to "Информатика",
            "16:25–17:05" to "География",
            "17:15–17:55" to "Алгебра",
            "18:00–18:40" to "ИЗО"
        ),
        "Ср" to listOf(
            "13:00–13:40" to "Физическая культура",
            "13:45–14:25" to "Русский язык",
            "14:35–15:15" to "Английский язык",
            "15:30–16:10" to "Литература",
            "16:25–17:05" to "География",
            "17:15–17:55" to "Алгебра",
            "18:00–18:40" to "Геометрия"
        ),
        "Чт" to listOf(
            "13:00–13:40" to "Физическая культура",
            "13:45–14:25" to "Горизонты",
            "14:35–15:15" to "Английский язык",
            "15:30–16:10" to "История",
            "16:25–17:05" to "Физика",
            "17:15–17:55" to "Геометрия"
        ),
        "Пт" to listOf(
            "12:20–13:00" to "Музыка",
            "13:00–13:40" to "Труд",
            "13:45–14:25" to "Труд",
            "14:35–15:15" to "История",
            "15:30–16:10" to "Литература",
            "16:25–17:05" to "Русский язык",
            "17:15–17:55" to "Вероятность и статистика"
        ),
        "Сб" to emptyList(),
        "Вс" to emptyList()
    )

    // Делаем расписание изменяемым (чтобы можно было удалять и добавлять)
    val weekSchedule = remember {
        val map = mutableStateMapOf<String, SnapshotStateList<Pair<String, String>>>()
        initialSchedule.forEach { (day, lessons) ->
            map[day] = mutableStateListOf(*lessons.toTypedArray())
        }
        map
    }

    val currentLessons = weekSchedule[selectedDay] ?: emptyList()

    var showDialog by remember { mutableStateOf(false) }
    var newTime by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Моё расписание", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Все занятия на одной странице", color = SubTextColor, fontSize = 14.sp)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Карточка текущего дня
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ТВОЙ ШКОЛЬНЫЙ ДЕНЬ", color = PrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Выбран: $selectedDay", color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${currentLessons.size} занятий", color = SubTextColor, fontSize = 14.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        // Дни недели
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

        // Кнопки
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

        // Список уроков на выбранный день
        if (currentLessons.isEmpty()) {
            Text("В этот день уроков нет", color = SubTextColor, modifier = Modifier.padding(16.dp))
        } else {
            currentLessons.forEachIndexed { index, lesson ->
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
                        IconButton(onClick = { weekSchedule[selectedDay]?.removeAt(index) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }

    // Окно добавления
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceColor,
            title = { Text("Новый урок на $selectedDay", color = TextColor, fontWeight = FontWeight.Bold) },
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
                        weekSchedule[selectedDay]?.add(newTime to newSubject)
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
                                        .background(Brush.horizontalGradient(listOf(PrimaryColor, Color(0xFF6BE6FF))))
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
    var selectedMode by remember { mutableStateOf("Школа") }
    
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Настройки", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Всё управление приложением в одном месте", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        SettingItem("Режим обучения", "$selectedMode · обычное расписание") { showModeDialog = true }
        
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

    // Окно выбора режима обучения (Кружочки)
    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceColor,
            title = { Text("Режим обучения", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selectedMode == "Школа") Color(0xFF2A2A35) else Color.Transparent).clickable { selectedMode = "Школа" }.padding(8.dp)
                    ) {
                        RadioButton(
                            selected = selectedMode == "Школа",
                            onClick = { selectedMode = "Школа" },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryColor, unselectedColor = SubTextColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Школа", color = TextColor, fontWeight = FontWeight.Bold)
                            Text("Обычное расписание уроков", color = SubTextColor, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selectedMode == "Колледж") Color(0xFF2A2A35) else Color.Transparent).clickable { selectedMode = "Колледж" }.padding(8.dp)
                    ) {
                        RadioButton(
                            selected = selectedMode == "Колледж",
                            onClick = { selectedMode = "Колледж" },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryColor, unselectedColor = SubTextColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Колледж", color = TextColor, fontWeight = FontWeight.Bold)
                            Text("Расписание пар", color = SubTextColor, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModeDialog = false }) {
                    Text("Готово", color = PrimaryColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Окно оформления с ЦВЕТОВЫМ КРУГОМ
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceColor,
            title = { Text("Оформление", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Выбери акцентный цвет:", color = SubTextColor, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.size(200.dp)) {
                            val colors = listOf(Color.Red, Color.Magenta, Color.Blue, Color.Cyan, Color.Green, Color.Yellow, Color.Red)
                            drawCircle(brush = Brush.sweepGradient(colors))
                            drawCircle(color = SurfaceColor, radius = size.minDimension / 3.5f)
                            drawCircle(color = Color.White, radius = 12.dp.toPx(), center = Offset(size.width / 2, 10.dp.toPx()))
                            drawCircle(color = PrimaryColor, radius = 8.dp.toPx(), center = Offset(size.width / 2, 10.dp.toPx()))
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { showThemeDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Применить", color = Color.White)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Закрыть", color = SubTextColor)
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
