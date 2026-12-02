package com.example.notifications

import android.Manifest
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (!DailyReminderScheduler.isEnabledFlag(context)) return

        DailyReminderScheduler.ensureNotificationChannel(context)

        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (hasPermission) {
                    val message = DailyReminderScheduler.buildNextNameOfAllahReminderMessage(context)
                    val openAppIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        if (message.targetNameId != null) {
                            putExtra(DailyReminderScheduler.EXTRA_REMINDER_NAME_ID, message.targetNameId)
                        }
                    }
                    val contentIntent = PendingIntent.getActivity(
                        context,
                        9902,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val notification = NotificationCompat.Builder(context, DailyReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(message.title)
                        .setContentText(message.body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .setContentIntent(contentIntent)
                        .build()

                    runCatching {
                        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
                    }
                }

                // Automatically schedule the following 24-hour local reminder
                DailyReminderScheduler.scheduleNext24HourReminder(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 9900
    }
}
