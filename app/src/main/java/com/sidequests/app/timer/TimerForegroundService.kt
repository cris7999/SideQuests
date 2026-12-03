package com.sidequests.app.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.sidequests.app.MainActivity
import com.sidequests.app.SideQuestsApp

class TimerForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "SideQuest"
                createChannel()
                startForeground(NOTIFICATION_ID, buildNotification(title))
            }
            ACTION_SAVE -> {
                (application as SideQuestsApp).timerManager.stopAndSave()
                stopSelf()
            }
            ACTION_DISCARD -> {
                (application as SideQuestsApp).timerManager.discard()
                stopSelf()
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(questTitle: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val saveIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TimerForegroundService::class.java).apply { action = ACTION_SAVE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val discardIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, TimerForegroundService::class.java).apply { action = ACTION_DISCARD },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(questTitle)
            .setContentText("Sesión en curso · Toca para volver")
            .setUsesChronometer(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Guardar", saveIntent)
            .addAction(0, "Descartar", discardIntent)
            .build()
    }

    private fun createChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Timer de SideQuests",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra la sesión activa de una SideQuest"
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "sidequests_timer_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.sidequests.app.timer.START"
        const val ACTION_STOP = "com.sidequests.app.timer.STOP"
        const val ACTION_SAVE = "com.sidequests.app.timer.SAVE"
        const val ACTION_DISCARD = "com.sidequests.app.timer.DISCARD"
        const val EXTRA_TITLE = "extra_title"
    }
}
