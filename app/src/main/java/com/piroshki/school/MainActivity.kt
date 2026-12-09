package com.piroshki.school

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.glance.appwidget.updateAll
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.*

var GlobalBgColor = Color(0xFF12121A)
var GlobalSurfaceColor = Color(0xFF1E1E28)
var DefaultPrimaryColor = Color(0xFF8B78E6)
val TextColor = Color.White
val SubTextColor = Color(0xFF9E9EA7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        window.navigationBarColor = android.graphics.Color.parseColor("#12121A")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightNavigationBars = false
        insetsController.isAppearanceLightStatusBars = false

        setContent {
            val prefs = getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
            val savedColorInt = prefs.getInt("theme_color", DefaultPrimaryColor.toArgb())
            var themeColor by remember { mutableStateOf(Color(savedColorInt)) }
            
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = themeColor,
                    background = GlobalBgColor,
                    surface = GlobalSurfaceColor
                )
            ) {
                MainScreen(themeColor, onColorChange = { newColor ->
                    themeColor = newColor
                    prefs.edit().putInt("theme_color", newColor.toArgb()).apply()
                })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(currentPrimary: Color, onColorChange: (Color) -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Расписание", "Обзор", "Виджет", "Настройки")
    val icons = listOf(Icons.Filled.DateRange, Icons.Filled.Star, Icons.Filled.Build, Icons.Filled.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = GlobalSurfaceColor,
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
                            indicatorColor = currentPrimary
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GlobalBgColor)
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> ScheduleScreen(currentPrimary)
                1 -> OverviewScreen(currentPrimary)
                2 -> WidgetScreen(currentPrimary)
                3 -> SettingsScreen(currentPrimary, onColorChange)
            }
        }
    }
}

// --- ЭКРАН РАСПИСАНИЯ ---
@Composable
fun ScheduleScreen(primaryColor: Color) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
    
    val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val fullDays = mapOf(
        "Пн" to "Понедельник", "Вт" to "Вторник", "Ср" to "Среда",
        "Чт" to "Четверг", "Пт" to "Пятница", "Сб" to "Суббота", "Вс" to "Воскресенье"
    )
    var selectedDay by remember { mutableStateOf("Ср") }

    val weekSchedule = remember {
        val map = mutableStateMapOf<String, SnapshotStateList<Pair<String, String>>>()
        val savedJson = prefs.getString("schedule_json", null)
        
        if (savedJson != null) {
            val type = object : TypeToken<Map<String, List<List<String>>>>() {}.type
            val loadedMap: Map<String, List<List<String>>> = Gson().fromJson(savedJson, type)
            loadedMap.forEach { (day, lessons) ->
                map[day] = mutableStateListOf<Pair<String, String>>().apply {
                    lessons.forEach { add(it[0] to it[1]) }
                }
            }
        } else {
            val initialSchedule = mapOf(
                "Пн" to listOf("13:00–13:40" to "Биология", "13:45–14:25" to "Разговор о важном", "14:35–15:15" to "Русский язык", "15:30–16:10" to "Физическая культура", "16:25–17:05" to "История", "17:15–17:55" to "Алгебра", "18:00–18:40" to "Физика"),
                "Вт" to listOf("13:00–13:40" to "Английский язык", "14:35–15:15" to "Русский язык", "15:30–16:10" to "Информатика", "16:25–17:05" to "География", "17:15–17:55" to "Алгебра", "18:00–18:40" to "ИЗО"),
                "Ср" to listOf("13:00–13:40" to "Физическая культура", "13:45–14:25" to "Русский язык", "14:35–15:15" to "Английский язык", "15:30–16:10" to "Литература", "16:25–17:05" to "География", "17:15–17:55" to "Алгебра", "18:00–18:40" to "Геометрия"),
                "Чт" to listOf("13:00–13:40" to "Физическая культура", "13:45–14:25" to "Горизонты", "14:35–15:15" to "Английский язык", "15:30–16:10" to "История", "16:25–17:05" to "Физика", "17:15–17:55" to "Геометрия"),
                "Пт" to listOf("12:20–13:00" to "Музыка", "13:00–13:40" to "Труд", "13:45–14:25" to "Труд", "14:35–15:15" to "История", "15:30–16:10" to "Литература", "16:25–17:05" to "Русский язык", "17:15–17:55" to "Вероятность и статистика"),
                "Сб" to emptyList(),
                "Вс" to emptyList()
            )
            initialSchedule.forEach { (day, lessons) ->
                map[day] = mutableStateListOf<Pair<String, String>>().apply { addAll(lessons) }
            }
        }
        map
    }

    fun saveSchedule() {
        val mapToSave = weekSchedule.mapValues { (_, lessons) ->
            lessons.map { listOf(it.first, it.second) }
        }
        prefs.edit().putString("schedule_json", Gson().toJson(mapToSave)).apply()
        scope.launch { SchoolWidget().updateAll(context) }
    }

    val currentLessons = weekSchedule[selectedDay] ?: emptyList<Pair<String, String>>()

    var showDialog by remember { mutableStateOf(false) }
    var newTime by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Моё расписание", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Все занятия на одной странице", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(colors = CardDefaults.cardColors(containerColor = GlobalSurfaceColor), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ТВОЙ ШКОЛЬНЫЙ ДЕНЬ", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(fullDays[selectedDay] ?: selectedDay, color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${currentLessons.size} занятий", color = SubTextColor, fontSize = 14.sp)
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
                        .background(if (isSelected) primaryColor else GlobalSurfaceColor)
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
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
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
                border = BorderStroke(1.dp, SubTextColor)
            ) {
                Text("Копировать", color = TextColor)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (currentLessons.isEmpty()) {
            Text("В этот день уроков нет", color = SubTextColor, modifier = Modifier.padding(16.dp))
        } else {
            currentLessons.forEachIndexed { index, lesson ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GlobalSurfaceColor),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.width(4.dp).height(40.dp).background(primaryColor, RoundedCornerShape(2.dp)))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(lesson.first, color = TextColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(lesson.second, color = TextColor, fontSize = 16.sp)
                            }
                        }
                        IconButton(onClick = { 
                            weekSchedule[selectedDay]?.removeAt(index) 
                            saveSchedule()
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                        }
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
            containerColor = GlobalSurfaceColor,
            title = { Text("Новый урок на ${fullDays[selectedDay]}", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTime,
                        onValueChange = { newTime = it },
                        label = { Text("Время (напр. 08:30-09:15)", color = SubTextColor) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextColor, unfocusedTextColor = TextColor, focusedBorderColor = primaryColor, unfocusedBorderColor = SubTextColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newSubject,
                        onValueChange = { newSubject = it },
                        label = { Text("Название урока", color = SubTextColor) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextColor, unfocusedTextColor = TextColor, focusedBorderColor = primaryColor, unfocusedBorderColor = SubTextColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTime.isNotBlank() && newSubject.isNotBlank()) {
                        weekSchedule[selectedDay]?.add(newTime to newSubject)
                        saveSchedule()
                        newTime = ""
                        newSubject = ""
                        showDialog = false
                    }
                }) {
                    Text("Сохранить", color = primaryColor, fontWeight = FontWeight.Bold)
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
fun OverviewScreen(primaryColor: Color) {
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

        Card(colors = CardDefaults.cardColors(containerColor = GlobalSurfaceColor), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ЗАНЯТИЯ ПО ДНЯМ", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                val daysData = listOf("Пн" to 7, "Вт" to 6, "Ср" to 7, "Чт" to 6, "Пт" to 7, "Сб" to 0, "Вс" to 0)
                daysData.forEach { (day, count) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(day, color = TextColor, modifier = Modifier.width(30.dp), fontWeight = FontWeight.Bold)
                        Box(modifier = Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2A35))) {
                            if (count > 0) {
                                Box(modifier = Modifier.fillMaxWidth(count / 7f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Brush.horizontalGradient(listOf(primaryColor, Color(0xFF6BE6FF)))))
                            }
                        }
                        Text(count.toString(), color = TextColor, modifier = Modifier.width(20.dp), textAlign = TextAlign.End)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = GlobalSurfaceColor), shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, color = SubTextColor, fontSize = 12.sp)
        }
    }
}

// --- ЭКРАН ВИДЖЕТ ---
@Composable
fun WidgetScreen(primaryColor: Color) {
    val context = LocalContext.current
    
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
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // РАБОЧАЯ КНОПКА ДОБАВЛЕНИЯ ВИДЖЕТА
        Button(
            onClick = { 
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val myProvider = ComponentName(context, SchoolWidgetReceiver::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (appWidgetManager.isRequestPinAppWidgetSupported) {
                        appWidgetManager.requestPinAppWidget(myProvider, null, null)
                    }
                }
            }, 
            modifier = Modifier.fillMaxWidth().height(50.dp), 
            colors = ButtonDefaults.buttonColors(containerColor = primaryColor), 
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Добавить на рабочий экран", fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

// --- ЭКРАН НАСТРОЕК ---
@Composable
fun SettingsScreen(primaryColor: Color, onColorChange: (Color) -> Unit) {
    var showModeDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showWidgetSettingsDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("Школа") }
    
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Настройки", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Всё управление приложением в одном месте", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        SettingItem("Режим обучения", "$selectedMode · обычное расписание", primaryColor) { showModeDialog = true }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("ВНЕШНИЙ ВИД", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Оформление приложения", "Цвета, прозрачность, фон и анимации", primaryColor) { showThemeDialog = true }
        Spacer(modifier = Modifier.height(8.dp))
        SettingItem("Настройка виджета", "Цвет, стекло и размер текста", primaryColor) { showWidgetSettingsDialog = true }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("ДАННЫЕ И ОБНОВЛЕНИЯ", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Экспорт уроков и настроек", "Сохранить расписание и оформление в JSON-файл", primaryColor) { showInfoDialog = true }
        Spacer(modifier = Modifier.height(8.dp))
        SettingItem("Импорт уроков и настроек", "Загрузить резервную копию из JSON-файла", primaryColor) { showInfoDialog = true }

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

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = GlobalSurfaceColor,
            title = { Text("Режим обучения", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selectedMode == "Школа") Color(0xFF2A2A35) else Color.Transparent).clickable { selectedMode = "Школа" }.padding(8.dp)) {
                        RadioButton(selected = selectedMode == "Школа", onClick = { selectedMode = "Школа" }, colors = RadioButtonDefaults.colors(selectedColor = primaryColor, unselectedColor = SubTextColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Школа", color = TextColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selectedMode == "Колледж") Color(0xFF2A2A35) else Color.Transparent).clickable { selectedMode = "Колледж" }.padding(8.dp)) {
                        RadioButton(selected = selectedMode == "Колледж", onClick = { selectedMode = "Колледж" }, colors = RadioButtonDefaults.colors(selectedColor = primaryColor, unselectedColor = SubTextColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Колледж", color = TextColor, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showModeDialog = false }) { Text("Готово", color = primaryColor, fontWeight = FontWeight.Bold) } }
        )
    }

    if (showThemeDialog) {
        var knobPos by remember { mutableStateOf(Offset.Zero) }
        var pickedColor by remember { mutableStateOf(primaryColor) }
        var winterMode by remember { mutableStateOf(false) }
        var liquidGlass by remember { mutableStateOf(true) }
        var glassTransparency by remember { mutableStateOf(0.42f) }
        var appBg by remember { mutableStateOf("Ночной космос") }
        var textSize by remember { mutableStateOf(1.0f) }
        var animations by remember { mutableStateOf(true) }
        var cardRounding by remember { mutableStateOf("Обычное") }
        var compactCards by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = GlobalSurfaceColor,
            title = { Text("Оформление приложения", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("ПРЕДПРОСМОТР", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF3A3A45))) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("SCHOOL WIDGET", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Предпросмотр стекла", color = TextColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Полупрозрачные карточки", color = SubTextColor, fontSize = 12.sp)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("АКЦЕНТНЫЙ ЦВЕТ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        val colors = listOf(Color(0xFF8B78E6), Color(0xFF6BE6FF), Color(0xFF4CAF50), Color(0xFFFF9800), Color(0xFFE91E63), Color.White)
                        colors.forEach { c ->
                            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(c).clickable { pickedColor = c })
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("СВОЙ ЦВЕТ · ЦВЕТОВОЙ КРУГ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        Canvas(
                            modifier = Modifier.size(180.dp).pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val pos = change.position
                                    val dx = pos.x - center.x
                                    val dy = pos.y - center.y
                                    val dist = sqrt(dx * dx + dy * dy)
                                    val radius = size.width / 2f
                                    if (dist <= radius && dist >= radius * 0.5f) {
                                        val angle = atan2(dy, dx)
                                        var degrees = Math.toDegrees(angle.toDouble()).toFloat()
                                        if (degrees < 0) degrees += 360f
                                        pickedColor = Color.hsv(degrees, 1f, 1f)
                                        val clampedDist = dist.coerceIn(radius * 0.5f, radius)
                                        knobPos = Offset(center.x + clampedDist * cos(angle), center.y + clampedDist * sin(angle))
                                    }
                                }
                            }
                        ) {
                            val radius = size.width / 2f
                            val innerRadius = radius * 0.5f
                            drawCircle(brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                            drawCircle(color = GlobalSurfaceColor, radius = innerRadius)
                            drawCircle(color = pickedColor, radius = radius * 0.35f)
                            if (knobPos != Offset.Zero) {
                                drawCircle(color = Color.White, radius = 12.dp.toPx(), center = knobPos)
                                drawCircle(color = pickedColor, radius = 8.dp.toPx(), center = knobPos)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("СЕЗОННОЕ ОФОРМЛЕНИЕ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("❄️ Зимний дизайн", color = TextColor)
                        Switch(checked = winterMode, onCheckedChange = { winterMode = it })
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ЭФФЕКТЫ ПРИЛОЖЕНИЯ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Жидкое стекло", color = TextColor)
                        Switch(checked = liquidGlass, onCheckedChange = { liquidGlass = it })
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ПРОЗРАЧНОСТЬ СТЕКЛА", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${(glassTransparency * 100).toInt()}%", color = TextColor, fontWeight = FontWeight.Bold)
                    Slider(value = glassTransparency, onValueChange = { glassTransparency = it })

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ФОН ПРИЛОЖЕНИЯ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    val bgs = listOf("Ночной космос", "Холодный океан", "Фиолетовый сумрак")
                    bgs.forEach { bg ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { appBg = bg }.padding(vertical = 4.dp)) {
                            RadioButton(selected = appBg == bg, onClick = { appBg = bg }, colors = RadioButtonDefaults.colors(selectedColor = primaryColor, unselectedColor = SubTextColor))
                            Text(bg, color = TextColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("РАЗМЕР ТЕКСТА ПРИЛОЖЕНИЯ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${(textSize * 100).toInt()}%", color = TextColor, fontWeight = FontWeight.Bold)
                    Slider(value = textSize, onValueChange = { textSize = it }, valueRange = 0.8f..1.5f)

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("АНИМАЦИИ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Плавные переходы", color = TextColor)
                        Switch(checked = animations, onCheckedChange = { animations = it })
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("СКРУГЛЕНИЕ КАРТОЧЕК", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        listOf("Мягкое", "Обычное", "Сильное").forEach { r ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = cardRounding == r, onClick = { cardRounding = r }, colors = RadioButtonDefaults.colors(selectedColor = primaryColor, unselectedColor = SubTextColor))
                                Text(r, color = TextColor, fontSize = 12.sp)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Компактные карточки", color = TextColor)
                        Switch(checked = compactCards, onCheckedChange = { compactCards = it })
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    onColorChange(pickedColor)
                    showThemeDialog = false 
                }) { Text("ПРИМЕНИТЬ", color = primaryColor, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("ОТМЕНА", color = SubTextColor) }
            }
        )
    }

    if (showWidgetSettingsDialog) {
        val context = LocalContext.current
        val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
        
        var widgetType by remember { mutableStateOf("Классический") }
        var widgetColor by remember { mutableStateOf(Color(0xFF2CF287)) }
        var liquidGlass by remember { mutableStateOf(true) }
        var showNowNext by remember { mutableStateOf(true) }
        var showDate by remember { mutableStateOf(true) }
        var showDots by remember { mutableStateOf(true) }
        var textSize by remember { mutableStateOf("Обычный") }

        AlertDialog(
            onDismissRequest = { showWidgetSettingsDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = GlobalSurfaceColor,
            title = { Text("Настройка виджета", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("ПРЕДПРОСМОТР", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(16.dp)).background(widgetColor)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("• SCHOOL WIDGET", color = Color.White.copy(alpha=0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Математика", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("08:30 — 09:15", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Начнётся через 12 минут", color = Color.White.copy(alpha=0.8f), fontSize = 10.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ВИД ВИДЖЕТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = widgetType == "Классический", onClick = { widgetType = "Классический" }, colors = RadioButtonDefaults.colors(selectedColor = widgetColor, unselectedColor = SubTextColor))
                        Text("Классический — текущий дизайн", color = TextColor)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = widgetType == "Следующий", onClick = { widgetType = "Следующий" }, colors = RadioButtonDefaults.colors(selectedColor = widgetColor, unselectedColor = SubTextColor))
                        Text("Следующий урок — как на примере", color = TextColor)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("СВОЙ ЦВЕТ · ПОВЕРНИ КРУГ", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.size(150.dp)) {
                            drawCircle(brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                            drawCircle(color = GlobalSurfaceColor, radius = size.width / 4f)
                            drawCircle(color = widgetColor, radius = size.width / 6f)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Цвет: ${String.format("#%06X", 0xFFFFFF and widgetColor.toArgb())}", color = SubTextColor, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ЭФФЕКТ ФОНА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Жидкое стекло (Полупрозрачный фон)", color = TextColor)
                        Switch(checked = liquidGlass, onCheckedChange = { liquidGlass = it })
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ЭЛЕМЕНТЫ ВИДЖЕТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Показывать блок «Сейчас / Дальше»", color = TextColor)
                        Switch(checked = showNowNext, onCheckedChange = { showNowNext = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Показывать дату и день недели", color = TextColor)
                        Switch(checked = showDate, onCheckedChange = { showDate = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Показывать точки недели", color = TextColor)
                        Switch(checked = showDots, onCheckedChange = { showDots = it })
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("РАЗМЕР ТЕКСТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Маленький", "Обычный", "Крупный").forEach { s ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = textSize == s, onClick = { textSize = s }, colors = RadioButtonDefaults.colors(selectedColor = widgetColor, unselectedColor = SubTextColor))
                                Text(s, color = TextColor, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    prefs.edit()
                        .putInt("widget_color", widgetColor.toArgb())
                        .putBoolean("widget_show_now_next", showNowNext)
                        .putBoolean("widget_show_date", showDate)
                        .apply()
                    
                    val scope = CoroutineScope(Dispatchers.Main)
                    scope.launch { SchoolWidget().updateAll(context) }
                    
                    showWidgetSettingsDialog = false 
                }) { Text("СОХРАНИТЬ", color = widgetColor, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = GlobalSurfaceColor,
            title = { Text("В разработке", color = TextColor, fontWeight = FontWeight.Bold) },
            text = { Text("Функции экспорта и импорта файлов находятся в разработке. Пока что приложение сохраняет все данные автоматически.", color = SubTextColor) },
            confirmButton = { TextButton(onClick = { showInfoDialog = false }) { Text("Понятно", color = primaryColor) } }
        )
    }
}

@Composable
fun SettingItem(title: String, subtitle: String, primaryColor: Color, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GlobalSurfaceColor),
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
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Go", tint = primaryColor)
        }
    }
}
