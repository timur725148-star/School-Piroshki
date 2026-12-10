package com.piroshki.school

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.glance.appwidget.updateAll
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.*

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

        // 1. Запрашиваем разрешение на уведомления (для Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        // 2. Запрашиваем разрешение на ТОЧНЫЕ БУДИЛЬНИКИ
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }

        // 3. Запрашиваем разрешение на работу БЕЗ ОГРАНИЧЕНИЙ БАТАРЕИ
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }

        // 4. ЗАПУСКАЕМ СЕРВИС ТОЧНОГО ВРЕМЕНИ
        val serviceIntent = Intent(this, WidgetUpdateService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        setContent {
            val prefs = getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
            
            LaunchedEffect(Unit) {
                val intent = Intent(this@MainActivity, SchoolWidgetReceiver::class.java)
                sendBroadcast(intent)
            }

            var themeColor by remember { mutableStateOf(Color(prefs.getInt("theme_color", android.graphics.Color.parseColor("#8B78E6")))) }
            var appBgName by remember { mutableStateOf(prefs.getString("app_bg", "Ночной космос") ?: "Ночной космос") }
            var appTextSize by remember { mutableStateOf(prefs.getInt("app_text_size", 100) / 100f) }
            
            var liquidGlass by remember { mutableStateOf(prefs.getBoolean("app_glass", true)) }
            var appOpacity by remember { mutableStateOf(if (liquidGlass) prefs.getInt("app_opacity", 80) / 100f else 1f) }
            var winterMode by remember { mutableStateOf(prefs.getBoolean("app_winter", false)) }
            var compactCards by remember { mutableStateOf(prefs.getBoolean("app_compact", false)) }
            var cardRounding by remember { mutableStateOf(prefs.getString("app_rounding", "Обычное") ?: "Обычное") }
            var animationsEnabled by remember { mutableStateOf(prefs.getBoolean("app_animations", true)) }

            val targetBgColor = if (winterMode) Color(0xFF0B1320) else when(appBgName) {
                "Холодный океан" -> Color(0xFF0F172A)
                "Фиолетовый сумрак" -> Color(0xFF1A0B2E)
                else -> Color(0xFF12121A)
            }
            val targetBaseSurface = if (winterMode) Color(0xFF1A2B3F) else when(appBgName) {
                "Холодный океан" -> Color(0xFF1E293B)
                "Фиолетовый сумрак" -> Color(0xFF2D1B4E)
                else -> Color(0xFF1E1E28)
            }
            val targetSurfaceColor = targetBaseSurface.copy(alpha = appOpacity)

            val animDuration = if (animationsEnabled) 500 else 0
            val bgColor by animateColorAsState(targetValue = targetBgColor, animationSpec = tween(animDuration), label = "BgColor")
            val surfaceColor by animateColorAsState(targetValue = targetSurfaceColor, animationSpec = tween(animDuration), label = "SurfaceColor")
            val primaryColor by animateColorAsState(targetValue = themeColor, animationSpec = tween(animDuration), label = "PrimaryColor")

            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = appTextSize)) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = primaryColor,
                        background = bgColor,
                        surface = surfaceColor
                    )
                ) {
                    MainScreen(
                        primaryColor = primaryColor, 
                        bgColor = bgColor,
                        surfaceColor = surfaceColor,
                        winterMode = winterMode,
                        compactCards = compactCards,
                        cardRounding = cardRounding,
                        animationsEnabled = animationsEnabled,
                        onSettingsChanged = { newColor, newBg, newSize, newGlass, newOpacity, newWinter, newCompact, newRounding, newAnimations ->
                            themeColor = newColor
                            appBgName = newBg
                            appTextSize = newSize / 100f
                            liquidGlass = newGlass
                            appOpacity = if (newGlass) newOpacity / 100f else 1f
                            winterMode = newWinter
                            compactCards = newCompact
                            cardRounding = newRounding
                            animationsEnabled = newAnimations
                            
                            prefs.edit()
                                .putInt("theme_color", newColor.toArgb())
                                .putString("app_bg", newBg)
                                .putInt("app_text_size", newSize)
                                .putBoolean("app_glass", newGlass)
                                .putInt("app_opacity", newOpacity)
                                .putBoolean("app_winter", newWinter)
                                .putBoolean("app_compact", newCompact)
                                .putString("app_rounding", newRounding)
                                .putBoolean("app_animations", newAnimations)
                                .apply()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    primaryColor: Color, bgColor: Color, surfaceColor: Color, 
    winterMode: Boolean, compactCards: Boolean, cardRounding: String, animationsEnabled: Boolean,
    onSettingsChanged: (Color, String, Int, Boolean, Int, Boolean, Boolean, String, Boolean) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Расписание", "Обзор", "Виджет", "Настройки")
    val icons = listOf(Icons.Filled.DateRange, Icons.Filled.Star, Icons.Filled.Build, Icons.Filled.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = surfaceColor,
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
                            indicatorColor = primaryColor
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().background(bgColor).padding(paddingValues)) {
            if (animationsEnabled) {
                Crossfade(targetState = selectedTab, animationSpec = tween(300), label = "TabTransition") { tab ->
                    when (tab) {
                        0 -> ScheduleScreen(primaryColor, surfaceColor, compactCards, cardRounding)
                        1 -> OverviewScreen(primaryColor, surfaceColor, compactCards, cardRounding)
                        2 -> WidgetScreen(primaryColor, surfaceColor)
                        3 -> SettingsScreen(primaryColor, bgColor, surfaceColor, winterMode, animationsEnabled, onSettingsChanged)
                    }
                }
            } else {
                when (selectedTab) {
                    0 -> ScheduleScreen(primaryColor, surfaceColor, compactCards, cardRounding)
                    1 -> OverviewScreen(primaryColor, surfaceColor, compactCards, cardRounding)
                    2 -> WidgetScreen(primaryColor, surfaceColor)
                    3 -> SettingsScreen(primaryColor, bgColor, surfaceColor, winterMode, animationsEnabled, onSettingsChanged)
                }
            }
        }
    }
}

@Composable
fun ScheduleScreen(primaryColor: Color, surfaceColor: Color, compactCards: Boolean, cardRounding: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
    
    val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val dayNumbers = listOf("1", "2", "3", "4", "5", "6", "7")
    val fullDays = mapOf("1" to "Понедельник", "2" to "Вторник", "3" to "Среда", "4" to "Четверг", "5" to "Пятница", "6" to "Суббота", "7" to "Воскресенье")
    
    var selectedDayIndex by remember { mutableStateOf(0) }

    val weekSchedule = remember {
        val map = mutableStateMapOf<String, SnapshotStateList<Pair<String, String>>>()
        val savedJson = prefs.getString("schedule_json", null)
        if (savedJson != null) {
            try {
                val root = JsonParser.parseString(savedJson).asJsonObject
                if (root.has("lessons")) {
                    val lessonsObj = root.getAsJsonObject("lessons")
                    for (dayNum in dayNumbers) {
                        if (lessonsObj.has(dayNum)) {
                            val dayArray = lessonsObj.getAsJsonArray(dayNum)
                            val list = mutableStateListOf<Pair<String, String>>()
                            for (el in dayArray) {
                                if (el.isJsonArray && el.asJsonArray.size() >= 2) {
                                    list.add(el.asJsonArray[0].asString to el.asJsonArray[1].asString)
                                }
                            }
                            map[dayNum] = list
                        }
                    }
                }
            } catch (e: Exception) {}
        }
        map
    }

    fun saveSchedule() {
        val root = JsonObject()
        root.addProperty("format", "school-widget-backup")
        root.addProperty("version", 1)
        root.addProperty("exportedAt", System.currentTimeMillis())
        
        val lessonsObj = JsonObject()
        for (dayNum in dayNumbers) {
            val arr = JsonArray()
            weekSchedule[dayNum]?.forEach { lesson ->
                val lessonArr = JsonArray()
                lessonArr.add(lesson.first)
                lessonArr.add(lesson.second)
                arr.add(lessonArr)
            }
            lessonsObj.add(dayNum, arr)
        }
        root.add("lessons", lessonsObj)
        root.add("appSettings", JsonObject())
        root.add("widgetSettings", JsonObject())

        prefs.edit().putString("schedule_json", root.toString()).apply()
        
        val intent = Intent(context, SchoolWidgetReceiver::class.java)
        context.sendBroadcast(intent)
    }

    val shape = when(cardRounding) {
        "Мягкое" -> RoundedCornerShape(12.dp)
        "Сильное" -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(16.dp)
    }
    val cardPadding = if (compactCards) 8.dp else 16.dp
    val glassBorder = if (surfaceColor.alpha < 1f) BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)) else null

    val currentDayNum = dayNumbers[selectedDayIndex]
    val currentLessons = weekSchedule[currentDayNum] ?: emptyList<Pair<String, String>>()
    
    var showDialog by remember { mutableStateOf(false) }
    var newTime by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Моё расписание", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Все занятия на одной странице", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = shape, border = glassBorder) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ТВОЙ ШКОЛЬНЫЙ ДЕНЬ", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(fullDays[currentDayNum] ?: "", color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${currentLessons.size} занятий", color = SubTextColor, fontSize = 14.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            days.forEachIndexed { index, day ->
                val isSelected = index == selectedDayIndex
                Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (isSelected) primaryColor else surfaceColor).clickable { selectedDayIndex = index }, contentAlignment = Alignment.Center) {
                    Text(day, color = if (isSelected) TextColor else SubTextColor, fontSize = 14.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { showDialog = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = primaryColor), shape = shape) {
                Icon(Icons.Filled.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Добавить")
            }
            OutlinedButton(onClick = { }, modifier = Modifier.weight(1f), shape = shape, border = BorderStroke(1.dp, SubTextColor)) {
                Text("Копировать", color = TextColor)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (currentLessons.isEmpty()) {
            Text("В этот день уроков нет", color = SubTextColor, modifier = Modifier.padding(16.dp))
        } else {
            currentLessons.forEachIndexed { index, lesson ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = surfaceColor), 
                    shape = shape, 
                    border = glassBorder,
                    modifier = Modifier.fillMaxWidth().padding(bottom = if(compactCards) 6.dp else 12.dp)
                ) {
                    Row(modifier = Modifier.padding(cardPadding), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.width(4.dp).height(if(compactCards) 30.dp else 40.dp).background(primaryColor, RoundedCornerShape(2.dp)))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(lesson.first, color = TextColor, fontSize = if(compactCards) 14.sp else 16.sp, fontWeight = FontWeight.Bold)
                                Text(lesson.second, color = TextColor, fontSize = if(compactCards) 14.sp else 16.sp)
                            }
                        }
                        IconButton(onClick = { weekSchedule[currentDayNum]?.removeAt(index); saveSchedule() }) {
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
            onDismissRequest = { showDialog = false }, shape = RoundedCornerShape(24.dp), containerColor = surfaceColor,
            title = { Text("Новый урок на ${fullDays[currentDayNum]}", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(value = newTime, onValueChange = { newTime = it }, label = { Text("Время (напр. 13:00-13:40)", color = SubTextColor) }, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextColor, unfocusedTextColor = TextColor, focusedBorderColor = primaryColor, unfocusedBorderColor = SubTextColor), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(value = newSubject, onValueChange = { newSubject = it }, label = { Text("Название урока", color = SubTextColor) }, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextColor, unfocusedTextColor = TextColor, focusedBorderColor = primaryColor, unfocusedBorderColor = SubTextColor), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTime.isNotBlank() && newSubject.isNotBlank()) {
                        val list = weekSchedule.getOrPut(currentDayNum) { mutableStateListOf() }
                        list.add(newTime to newSubject)
                        saveSchedule()
                        newTime = ""; newSubject = ""; showDialog = false
                    }
                }) { Text("Сохранить", color = primaryColor, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Отмена", color = SubTextColor) } }
        )
    }
}

@Composable
fun OverviewScreen(primaryColor: Color, surfaceColor: Color, compactCards: Boolean, cardRounding: String) {
    val shape = when(cardRounding) {
        "Мягкое" -> RoundedCornerShape(12.dp)
        "Сильное" -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(16.dp)
    }
    val cardPadding = if (compactCards) 8.dp else 16.dp
    val glassBorder = if (surfaceColor.alpha < 1f) BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)) else null

    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Обзор", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Коротко о нагрузке и свободном времени", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard("33", "занятий", surfaceColor, shape, cardPadding, glassBorder, Modifier.weight(1f))
            StatCard("22ч 0м", "учёбы", surfaceColor, shape, cardPadding, glassBorder, Modifier.weight(1f))
            StatCard("7", "макс. за день", surfaceColor, shape, cardPadding, glassBorder, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(24.dp))

        Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = shape, border = glassBorder) {
            Column(modifier = Modifier.padding(cardPadding)) {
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
fun StatCard(value: String, label: String, surfaceColor: Color, shape: RoundedCornerShape, padding: androidx.compose.ui.unit.Dp, border: BorderStroke?, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = surfaceColor), shape = shape, border = border, modifier = modifier) {
        Column(modifier = Modifier.padding(padding)) {
            Text(value, color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, color = SubTextColor, fontSize = 12.sp)
        }
    }
}

@Composable
fun WidgetScreen(primaryColor: Color, surfaceColor: Color) {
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

        Button(
            onClick = { 
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val myProvider = ComponentName(context, SchoolWidgetReceiver::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
                    appWidgetManager.requestPinAppWidget(myProvider, null, null)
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

@Composable
fun SettingsScreen(
    primaryColor: Color, bgColor: Color, surfaceColor: Color, winterMode: Boolean, animationsEnabled: Boolean,
    onSettingsChanged: (Color, String, Int, Boolean, Int, Boolean, Boolean, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var showModeDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showWidgetSettingsDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("Школа") }
    
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Настройки", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextColor)
        Text("Всё управление приложением в одном месте", color = SubTextColor, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))

        SettingItem("Режим обучения", "$selectedMode · обычное расписание", primaryColor, surfaceColor) { showModeDialog = true }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("ВНЕШНИЙ ВИД", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Оформление приложения", "Цвета, прозрачность, фон и анимации", primaryColor, surfaceColor) { showThemeDialog = true }
        Spacer(modifier = Modifier.height(8.dp))
        SettingItem("Настройка виджета", "Цвет, стекло и размер текста", primaryColor, surfaceColor) { showWidgetSettingsDialog = true }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("ДАННЫЕ И ОБНОВЛЕНИЯ", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Экспорт уроков и настроек", "Сохранить расписание и оформление в JSON-файл", primaryColor, surfaceColor) { showInfoDialog = true }
        Spacer(modifier = Modifier.height(8.dp))
        SettingItem("Импорт уроков и настроек", "Загрузить резервную копию из JSON-файла", primaryColor, surfaceColor) { showInfoDialog = true }
        Spacer(modifier = Modifier.height(8.dp))
        
        SettingItem("Мой Telegram-канал", "Новости и обновления School Piroshki · @piroshkiwidget", primaryColor, surfaceColor) { 
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/piroshkiwidget"))
            context.startActivity(intent)
        }

        Spacer(modifier = Modifier.height(32.dp))
        
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Версия 1.0.1", color = SubTextColor, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.height(80.dp))
    }

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false }, shape = RoundedCornerShape(24.dp), containerColor = surfaceColor,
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
        val prefs = LocalContext.current.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
        
        var knobPos by remember { mutableStateOf(Offset.Zero) }
        var pickedColor by remember { mutableStateOf(primaryColor) }
        var appBg by remember { mutableStateOf(prefs.getString("app_bg", "Ночной космос") ?: "Ночной космос") }
        var textSize by remember { mutableStateOf(prefs.getInt("app_text_size", 100).toFloat()) }
        
        var localGlass by remember { mutableStateOf(prefs.getBoolean("app_glass", true)) }
        var opacity by remember { mutableStateOf(prefs.getInt("app_opacity", 80).toFloat()) }
        var localWinterMode by remember { mutableStateOf(winterMode) }
        var localAnimations by remember { mutableStateOf(animationsEnabled) }
        var localCompactCards by remember { mutableStateOf(prefs.getBoolean("app_compact", false)) }
        var localCardRounding by remember { mutableStateOf(prefs.getString("app_rounding", "Обычное") ?: "Обычное") }

        AlertDialog(
            onDismissRequest = { showThemeDialog = false }, shape = RoundedCornerShape(24.dp), containerColor = surfaceColor,
            title = { Text("Оформление приложения", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("ПРЕДПРОСМОТР", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    val previewShape = when(localCardRounding) {
                        "Мягкое" -> RoundedCornerShape(12.dp)
                        "Сильное" -> RoundedCornerShape(24.dp)
                        else -> RoundedCornerShape(16.dp)
                    }
                    val previewPadding = if (localCompactCards) 8.dp else 16.dp
                    val previewSurface = pickedColor.copy(alpha = if (localGlass) opacity / 100f else 1f)

                    Box(modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp)).background(bgColor).padding(8.dp)) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = previewSurface),
                            shape = previewShape,
                            border = if(localGlass) BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)) else null,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(modifier = Modifier.padding(previewPadding)) {
                                Text("SCHOOL WIDGET", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("Предпросмотр", color = Color.White, fontSize = if(localCompactCards) 14.sp else 16.sp, fontWeight = FontWeight.Bold)
                                Text("Полупрозрачные карточки", color = Color.White.copy(alpha = 0.8f), fontSize = if(localCompactCards) 10.sp else 12.sp)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("АКЦЕНТНЫЙ ЦВЕТ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        listOf(Color(0xFF8B78E6), Color(0xFF6BE6FF), Color(0xFF4CAF50), Color(0xFFFF9800), Color(0xFFE91E63), Color.White).forEach { c ->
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
                            drawCircle(brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                            drawCircle(color = surfaceColor, radius = radius * 0.5f)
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
                        Switch(checked = localWinterMode, onCheckedChange = { localWinterMode = it }, colors = SwitchDefaults.colors(checkedThumbColor = primaryColor))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ЭФФЕКТЫ ПРИЛОЖЕНИЯ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Жидкое стекло", color = TextColor)
                        Switch(checked = localGlass, onCheckedChange = { localGlass = it }, colors = SwitchDefaults.colors(checkedThumbColor = primaryColor))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ПРОЗРАЧНОСТЬ КАРТОЧЕК", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${opacity.toInt()}%", color = TextColor, fontWeight = FontWeight.Bold)
                    Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 20f..100f, colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor), enabled = localGlass)

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ФОН ПРИЛОЖЕНИЯ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    listOf("Ночной космос", "Холодный океан", "Фиолетовый сумрак").forEach { bg ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { appBg = bg }.padding(vertical = 4.dp)) {
                            RadioButton(selected = appBg == bg, onClick = { appBg = bg }, colors = RadioButtonDefaults.colors(selectedColor = primaryColor, unselectedColor = SubTextColor))
                            Text(bg, color = TextColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("РАЗМЕР ТЕКСТА ПРИЛОЖЕНИЯ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${textSize.toInt()}%", color = TextColor, fontWeight = FontWeight.Bold)
                    Slider(value = textSize, onValueChange = { textSize = it }, valueRange = 80f..150f, colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor))

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("АНИМАЦИИ", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Плавные переходы", color = TextColor)
                        Switch(checked = localAnimations, onCheckedChange = { localAnimations = it }, colors = SwitchDefaults.colors(checkedThumbColor = primaryColor))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("СКРУГЛЕНИЕ КАРТОЧЕК", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Мягкое", "Обычное", "Сильное").forEach { r ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                RadioButton(selected = localCardRounding == r, onClick = { localCardRounding = r }, colors = RadioButtonDefaults.colors(selectedColor = primaryColor, unselectedColor = SubTextColor))
                                Text(r, color = TextColor, fontSize = 12.sp)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Компактные карточки", color = TextColor)
                        Switch(checked = localCompactCards, onCheckedChange = { localCompactCards = it }, colors = SwitchDefaults.colors(checkedThumbColor = primaryColor))
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    onSettingsChanged(pickedColor, appBg, textSize.toInt(), localGlass, opacity.toInt(), localWinterMode, localCompactCards, localCardRounding, localAnimations)
                    showThemeDialog = false 
                }) { Text("ПРИМЕНИТЬ", color = primaryColor, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showThemeDialog = false }) { Text("ОТМЕНА", color = SubTextColor) } }
        )
    }

    if (showWidgetSettingsDialog) {
        val prefs = context.getSharedPreferences("piroshki_prefs", Context.MODE_PRIVATE)
        
        var knobPos by remember { mutableStateOf(Offset.Zero) }
        var widgetColor by remember { mutableStateOf(Color(prefs.getInt("widget_color", android.graphics.Color.parseColor("#2CF287")))) }
        var showNowNext by remember { mutableStateOf(prefs.getBoolean("widget_show_now_next", true)) }
        var showDate by remember { mutableStateOf(prefs.getBoolean("widget_show_date", true)) }
        var textSize by remember { mutableStateOf(prefs.getString("widget_text_size", "Обычный") ?: "Обычный") }
        var widgetType by remember { mutableStateOf(prefs.getString("widget_type", "Классический") ?: "Классический") }
        
        var widgetOpacity by remember { mutableStateOf(prefs.getInt("widget_opacity", 80).toFloat()) }
        var widgetRounding by remember { mutableStateOf(prefs.getInt("widget_rounding", 24).toFloat()) }

        AlertDialog(
            onDismissRequest = { showWidgetSettingsDialog = false }, shape = RoundedCornerShape(24.dp), containerColor = surfaceColor,
            title = { Text("Настройка виджета", color = TextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("ПРЕДПРОСМОТР", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(16.dp)).background(surfaceColor)) {
                        Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            val previewColor = widgetColor.copy(alpha = widgetOpacity / 100f)
                            Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(widgetRounding.dp)).background(previewColor)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (showDate) Text("• SCHOOL WIDGET", color = Color.White.copy(alpha=0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    if (widgetType == "Следующий") {
                                        Text("СЛЕДУЮЩИЙ УРОК", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("Математика", color = Color.White, fontSize = if(textSize == "Крупный") 18.sp else if(textSize == "Маленький") 14.sp else 16.sp, fontWeight = FontWeight.Bold)
                                        Text("08:30 — 09:15", color = Color.White, fontSize = if(textSize == "Крупный") 20.sp else if(textSize == "Маленький") 14.sp else 18.sp, fontWeight = FontWeight.Bold)
                                    } else {
                                        Row {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("СЛЕДУЮЩИЙ УРОК", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Text("Математика", color = Color.White, fontSize = if(textSize == "Крупный") 16.sp else if(textSize == "Маленький") 12.sp else 14.sp, fontWeight = FontWeight.Bold)
                                                Text("08:30 — 09:15", color = Color.White, fontSize = if(textSize == "Крупный") 14.sp else if(textSize == "Маленький") 10.sp else 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            if (showNowNext) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("● СЕЙЧАС", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    Text("Свободное время", color = Color.White, fontSize = if(textSize == "Крупный") 12.sp else if(textSize == "Маленький") 8.sp else 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ВИД ВИДЖЕТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = widgetType == "Классический", onClick = { widgetType = "Классический" }, colors = RadioButtonDefaults.colors(selectedColor = widgetColor, unselectedColor = SubTextColor))
                        Text("Классический", color = TextColor)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = widgetType == "Следующий", onClick = { widgetType = "Следующий" }, colors = RadioButtonDefaults.colors(selectedColor = widgetColor, unselectedColor = SubTextColor))
                        Text("Следующий урок", color = TextColor)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("СКРУГЛЕНИЕ УГЛОВ ВИДЖЕТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${widgetRounding.toInt()} dp", color = TextColor, fontWeight = FontWeight.Bold)
                    Slider(value = widgetRounding, onValueChange = { widgetRounding = it }, valueRange = 0f..40f, colors = SliderDefaults.colors(thumbColor = widgetColor, activeTrackColor = widgetColor))

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ПРОЗРАЧНОСТЬ ВИДЖЕТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${widgetOpacity.toInt()}%", color = TextColor, fontWeight = FontWeight.Bold)
                    Slider(value = widgetOpacity, onValueChange = { widgetOpacity = it }, valueRange = 20f..100f, colors = SliderDefaults.colors(thumbColor = widgetColor, activeTrackColor = widgetColor))

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("АКЦЕНТНЫЙ ЦВЕТ", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        listOf(Color(0xFF8B78E6), Color(0xFF6BE6FF), Color(0xFF4CAF50), Color(0xFFFF9800), Color(0xFFE91E63), Color.White).forEach { c ->
                            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(c).clickable { widgetColor = c })
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("СВОЙ ЦВЕТ · ПОВЕРНИ КРУГ", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        Canvas(
                            modifier = Modifier.size(150.dp).pointerInput(Unit) {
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
                                        widgetColor = Color.hsv(degrees, 1f, 1f)
                                        val clampedDist = dist.coerceIn(radius * 0.5f, radius)
                                        knobPos = Offset(center.x + clampedDist * cos(angle), center.y + clampedDist * sin(angle))
                                    }
                                }
                            }
                        ) {
                            val radius = size.width / 2f
                            drawCircle(brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                            drawCircle(color = surfaceColor, radius = radius * 0.5f)
                            drawCircle(color = widgetColor, radius = radius * 0.35f)
                            if (knobPos != Offset.Zero) {
                                drawCircle(color = Color.White, radius = 12.dp.toPx(), center = knobPos)
                                drawCircle(color = widgetColor, radius = 8.dp.toPx(), center = knobPos)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Цвет: ${String.format("#%06X", 0xFFFFFF and widgetColor.toArgb())}", color = SubTextColor, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("ЭЛЕМЕНТЫ ВИДЖЕТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Блок «Сейчас / Дальше»", color = TextColor)
                        Switch(checked = showNowNext, onCheckedChange = { showNowNext = it }, colors = SwitchDefaults.colors(checkedThumbColor = widgetColor))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Дата и день недели", color = TextColor)
                        Switch(checked = showDate, onCheckedChange = { showDate = it }, colors = SwitchDefaults.colors(checkedThumbColor = widgetColor))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("РАЗМЕР ТЕКСТА", color = SubTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Маленький", "Обычный", "Крупный").forEach { s ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                RadioButton(selected = textSize == s, onClick = { textSize = s }, colors = RadioButtonDefaults.colors(selectedColor = widgetColor, unselectedColor = SubTextColor))
                                Text(s, color = TextColor, fontSize = 11.sp)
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
                        .putString("widget_text_size", textSize)
                        .putString("widget_type", widgetType)
                        .putInt("widget_rounding", widgetRounding.toInt())
                        .putInt("widget_opacity", widgetOpacity.toInt())
                        .apply()
                    
                    val intent = Intent(context, SchoolWidgetReceiver::class.java)
                    context.sendBroadcast(intent)
                    
                    showWidgetSettingsDialog = false 
                }) { Text("СОХРАНИТЬ", color = widgetColor, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showWidgetSettingsDialog = false }) {
                    Text("ОТМЕНА", color = SubTextColor)
                }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            shape = RoundedCornerShape(24.dp), containerColor = surfaceColor,
            title = { Text("В разработке", color = TextColor, fontWeight = FontWeight.Bold) },
            text = { Text("Функции экспорта и импорта файлов находятся в разработке. Пока что приложение сохраняет все данные автоматически.", color = SubTextColor) },
            confirmButton = { TextButton(onClick = { showInfoDialog = false }) { Text("Понятно", color = primaryColor) } }
        )
    }
}

@Composable
fun SettingItem(title: String, subtitle: String, primaryColor: Color, surfaceColor: Color, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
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
