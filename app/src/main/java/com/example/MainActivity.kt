package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.notifications.DailyReminderScheduler
import com.example.ui.AsmaUlHusnaApp

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer
    private val deepLinkNameIdState = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer = AppContainer(applicationContext)
        DailyReminderScheduler.scheduleNext24HourReminder(applicationContext)
        extractReminderDeepLink(intent)

        setContent {
            AsmaUlHusnaApp(
                container = appContainer,
                deepLinkAllahNameId = deepLinkNameIdState.value,
                onConsumeDeepLinkAllahNameId = { deepLinkNameIdState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractReminderDeepLink(intent)
    }

    private fun extractReminderDeepLink(intent: Intent?) {
        val rawId = intent?.getIntExtra(DailyReminderScheduler.EXTRA_REMINDER_NAME_ID, -1) ?: -1
        if (rawId in 1..99) {
            deepLinkNameIdState.value = rawId
            intent?.removeExtra(DailyReminderScheduler.EXTRA_REMINDER_NAME_ID)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::appContainer.isInitialized) {
            appContainer.release()
        }
    }
}
