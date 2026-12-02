package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.db.AppDatabase
import com.example.data.db.MasteryLevel
import com.example.data.db.MemorizationTrack
import com.example.data.model.AsmaName
import com.example.data.repository.AsmaAssetLoader

data class ReminderMessage(
    val title: String,
    val body: String,
    val targetNameId: Int? = null
)

/**
 * 100% local, offline 24-hour reminder scheduler featuring a real Name of Allah from
 * `assets/asma_ul_husna.json` (prioritizing unmastered Names or cycling cleanly through all 99 Names).
 * Reschedules automatically on app launch, assessment completion, or Settings toggle.
 */
object DailyReminderScheduler {

    const val CHANNEL_ID = "asma_daily_reminder_channel"
    const val EXTRA_REMINDER_NAME_ID = "extra_reminder_name_id"
    private const val CHANNEL_NAME = "Daily Recall Reminders"
    private const val PREFS_NAME = "asma_reminder_prefs"
    private const val KEY_ROTATION_INDEX = "rotation_index"
    private const val KEY_TEMPLATE_INDEX = "template_index"
    private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
    private const val ALARM_REQUEST_CODE = 9901
    private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle 24-hour local reminders featuring a Name of Allah from Asma-ul-Husna."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun setEnabledFlag(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMINDERS_ENABLED, enabled)
            .apply()
    }

    fun isEnabledFlag(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMINDERS_ENABLED, true)
    }

    fun scheduleNext24HourReminder(context: Context) {
        if (!isEnabledFlag(context)) {
            cancelReminder(context)
            return
        }
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = System.currentTimeMillis() + TWENTY_FOUR_HOURS_MS
        val pendingIntent = buildPendingIntent(context)

        alarmManager.cancel(pendingIntent)
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    /**
     * Dynamically picks a real Name of Allah from `assets/asma_ul_husna.json`
     * (prioritizing unmastered Names from local Room SQLite, or cycling through all 99 Names)
     * and formats one of the 4 rotating reminder templates.
     */
    suspend fun buildNextNameOfAllahReminderMessage(context: Context): ReminderMessage {
        val appContext = context.applicationContext
        val allNames: List<AsmaName> = runCatching {
            AsmaAssetLoader(appContext).names
        }.getOrDefault(emptyList())

        val masteredIds: Set<Int> = runCatching {
            AppDatabase.getInstance(appContext)
                .learningProgressDao()
                .getAllProgress()
                .filter { it.trackType == MemorizationTrack.ALLAH_NAMES && it.masteryLevel == MasteryLevel.MASTERED }
                .map { it.nameId }
                .toSet()
        }.getOrDefault(emptySet())

        val candidatePool = allNames.filter { it.nameId !in masteredIds }.ifEmpty { allNames }
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rotationIdx = prefs.getInt(KEY_ROTATION_INDEX, 0).coerceAtLeast(0)
        val templateIdx = prefs.getInt(KEY_TEMPLATE_INDEX, 0).coerceIn(0, 3)

        val chosenName = if (candidatePool.isNotEmpty()) {
            candidatePool[rotationIdx % candidatePool.size]
        } else {
            AsmaName(
                nameId = 1,
                gridPosition = 1,
                arabic = "الرَّحْمَٰنُ",
                transliteration = "Ar-Rahman",
                aliases = listOf("ar-rahman"),
                meaning = "The Entirely Merciful",
                quranRef = "Surah Al-Fatihah 1:3",
                hadithRef = "Sahih al-Bukhari 2736"
            )
        }

        prefs.edit()
            .putInt(KEY_ROTATION_INDEX, (rotationIdx + 1) % 99)
            .putInt(KEY_TEMPLATE_INDEX, (templateIdx + 1) % 4)
            .apply()

        val bodyText = when (templateIdx) {
            0 -> "Please come and learn about ${chosenName.transliteration} (${chosenName.arabic}) — ${chosenName.meaning}."
            1 -> "Take a peaceful moment today — please come and learn about ${chosenName.transliteration} (${chosenName.meaning})."
            2 -> "Keep your streak alive! Please come and learn about ${chosenName.transliteration} (${chosenName.arabic}) today."
            else -> "Ready for a quick recall? Please come and learn about ${chosenName.transliteration} — ${chosenName.meaning}."
        }

        return ReminderMessage(
            title = "Learn-It · Asma-ul-Husna",
            body = bodyText,
            targetNameId = chosenName.nameId
        )
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent, flags)
    }
}
