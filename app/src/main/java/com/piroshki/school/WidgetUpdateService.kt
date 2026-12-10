package com.piroshki.school

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import java.util.Calendar

class WidgetUpdateService : Service() {
    private val scope = CoroutineScope(Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        
        // Создаем тихое уведомление (Android требует его для фоновых сервисов)
        val channelId = "school_widget_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Обновление виджета", NotificationManager.IMPORTANCE_MIN)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            Notification.Builder(this)
        }
            .setContentTitle("School Piroshki")
            .setContentText("Синхронизация времени...")
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .build()

        startForeground(1, notification)

        // Запускаем бесконечный цикл точной синхронизации
        scope.launch {
            while (true) {
                val now = Calendar.getInstance()
                // Вычисляем, сколько миллисекунд осталось до следующей минуты (00 секунд)
                val secondsUntilNextMinute = 60 - now.get(Calendar.SECOND)
                val millisUntilNextMinute = secondsUntilNextMinute * 1000 - now.get(Calendar.MILLISECOND)
                
                delay(millisUntilNextMinute.toLong())
                
                // Как только наступила новая минута — обновляем виджет
                SchoolWidget().updateAll(this@WidgetUpdateService)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
