package com.example.data.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.anki.AnkiDeckCatalog
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import java.util.Calendar

private const val CHANNEL_ID = "kitsunego_streak_reminder"
private const val NOTIFICATION_ID = 4201
private const val REMINDER_REQUEST_CODE = 4202

/**
 * Returns a deterministic daily Kanji/Kotoba flashcard based on the calendar day of year.
 */
fun getDailyFlashcardSpotlight(): FlashcardItem? {
    val cards = AnkiDeckCatalog.builtInCards.filter {
        it.category == DeckCategory.KANJI || it.category == DeckCategory.KOTOBA
    }.ifEmpty { AnkiDeckCatalog.builtInCards }
    if (cards.isEmpty()) return null
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return cards[dayOfYear % cards.size]
}

/**
 * Manages daily SRS review reminder notifications using battery-friendly inexact alarms
 * (Google Play policy compliant — requires no exact-alarm special permissions).
 */
object StreakReminderScheduler {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat Ulasan KitsuneGo",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat harian untuk mengulas kartu flashcard Kanji & Kotoba agar hafalan tidak lupa."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context))
    }

    fun showReminderNow(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val card = getDailyFlashcardSpotlight()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (card != null) {
            val readingHint = card.reading.ifBlank { card.romaji }
            "Kartu hari ini: ${card.front} ($readingHint) = ${card.meaningId}"
        } else {
            "Yuk buka KitsuneGo dan jaga streak belajar harianmu hari ini!"
        }
        val bigText = if (card != null) {
            val readingHint = card.reading.ifBlank { card.romaji }
            "Yuk jaga streak hafalanmu hari ini! Kartu sorotan: ${card.front} ($readingHint) — ${card.meaningId}."
        } else {
            "Yuk buka KitsuneGo untuk mengulas kartu hafalan dan mempertahankan streak harianmu!"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Waktunya belajar di KitsuneGo!")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, StreakReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class StreakReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        StreakReminderScheduler.showReminderNow(context.applicationContext)
    }
}
