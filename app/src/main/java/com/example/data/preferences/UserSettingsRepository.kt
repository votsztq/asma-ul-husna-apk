package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.TimeZone

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "asma_user_settings"
)

enum class VoiceLanguagePreference(val label: String, val localeTag: String) {
    ARABIC("Arabic (العربية — ar-SA)", "ar-SA"),
    ENGLISH("English Transliteration (en-US)", "en-US")
}

enum class ThemePreference(
    val label: String,
    val previewPrimaryHex: Long,
    val previewSurfaceHex: Long,
    val previewAccentHex: Long
) {
    SYSTEM(
        label = "System",
        previewPrimaryHex = 0xFF0D1914,
        previewSurfaceHex = 0xFFF7F5EE,
        previewAccentHex = 0xFFC5A059
    ),
    LIGHT(
        label = "Light",
        previewPrimaryHex = 0xFF14533C,
        previewSurfaceHex = 0xFFF7F5EE,
        previewAccentHex = 0xFFC5A059
    ),
    DARK(
        label = "Dark",
        previewPrimaryHex = 0xFF0D1914,
        previewSurfaceHex = 0xFF5EEAD4,
        previewAccentHex = 0xFFD9B873
    ),
    ROSE_PINK(
        label = "Pink",
        previewPrimaryHex = 0xFFBE185D,
        previewSurfaceHex = 0xFFFDF2F5,
        previewAccentHex = 0xFFD4AF37
    ),
    ROYAL_GOLDEN(
        label = "Gold",
        previewPrimaryHex = 0xFFB45309,
        previewSurfaceHex = 0xFFF59E0B,
        previewAccentHex = 0xFFFDE68A
    )
}

enum class ExploreViewMode {
    LIST,
    GRID,
    QUICK_VIEW
}

data class UserSettings(
    val voiceLanguage: VoiceLanguagePreference = VoiceLanguagePreference.ARABIC,
    val hapticsEnabled: Boolean = true,
    val dailyRemindersEnabled: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val exploreViewMode: ExploreViewMode = ExploreViewMode.LIST,
    val hasSeenGameRules: Boolean = false,
    val currentDailyStreak: Int = 0,
    val longestDailyStreak: Int = 0,
    val lastPracticeEpochDay: Long? = null
)

class UserSettingsRepository(private val context: Context) {

    private object Keys {
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val HAPTICS = booleanPreferencesKey("haptics")
        val DAILY_REMINDERS = booleanPreferencesKey("daily_reminders")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val EXPLORE_VIEW_MODE = stringPreferencesKey("explore_view_mode")
        val HAS_SEEN_GAME_RULES = booleanPreferencesKey("has_seen_game_rules")
        val CURRENT_DAILY_STREAK = intPreferencesKey("current_daily_streak")
        val LONGEST_DAILY_STREAK = intPreferencesKey("longest_daily_streak")
        val LAST_PRACTICE_EPOCH_DAY = longPreferencesKey("last_practice_epoch_day")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val rawCurrentStreak = prefs[Keys.CURRENT_DAILY_STREAK] ?: 0
        val rawLongestStreak = prefs[Keys.LONGEST_DAILY_STREAK] ?: 0
        val lastDay = prefs[Keys.LAST_PRACTICE_EPOCH_DAY]
        val todayDay = currentLocalEpochDay()

        // If the user hasn't practiced since before yesterday, their active current streak is 0 until they complete a session today
        val effectiveCurrentStreak = when {
            lastDay == null -> 0
            todayDay - lastDay <= 1L -> rawCurrentStreak
            else -> 0
        }

        UserSettings(
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE]
                ?.let { runCatching { VoiceLanguagePreference.valueOf(it) }.getOrNull() }
                ?: VoiceLanguagePreference.ARABIC,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            dailyRemindersEnabled = prefs[Keys.DAILY_REMINDERS] ?: true,
            themePreference = prefs[Keys.THEME_PREFERENCE]
                ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.SYSTEM,
            exploreViewMode = prefs[Keys.EXPLORE_VIEW_MODE]
                ?.let { runCatching { ExploreViewMode.valueOf(it) }.getOrNull() }
                ?: ExploreViewMode.LIST,
            hasSeenGameRules = prefs[Keys.HAS_SEEN_GAME_RULES] ?: false,
            currentDailyStreak = effectiveCurrentStreak,
            longestDailyStreak = maxOf(rawLongestStreak, effectiveCurrentStreak),
            lastPracticeEpochDay = lastDay
        )
    }

    suspend fun recordDailyPracticeCompleted(timestampMillis: Long = System.currentTimeMillis()) {
        val today = localEpochDayForTimestamp(timestampMillis)
        context.settingsDataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_PRACTICE_EPOCH_DAY]
            val prevStreak = prefs[Keys.CURRENT_DAILY_STREAK] ?: 0
            val prevLongest = prefs[Keys.LONGEST_DAILY_STREAK] ?: 0

            val newStreak = when {
                lastDay == null -> 1
                today == lastDay -> maxOf(1, prevStreak)
                today - lastDay == 1L -> prevStreak + 1
                today > lastDay -> 1
                else -> maxOf(1, prevStreak)
            }
            val newLongest = maxOf(prevLongest, newStreak)

            prefs[Keys.CURRENT_DAILY_STREAK] = newStreak
            prefs[Keys.LONGEST_DAILY_STREAK] = newLongest
            if (lastDay == null || today >= lastDay) {
                prefs[Keys.LAST_PRACTICE_EPOCH_DAY] = today
            }
        }
    }

    companion object {
        fun currentLocalEpochDay(): Long = localEpochDayForTimestamp(System.currentTimeMillis())

        fun localEpochDayForTimestamp(timestampMillis: Long): Long {
            val cal = Calendar.getInstance(TimeZone.getDefault())
            cal.timeInMillis = timestampMillis
            val year = cal.get(Calendar.YEAR).toLong()
            val dayOfYear = cal.get(Calendar.DAY_OF_YEAR).toLong()
            // Convert local calendar date to monotonically increasing epoch day count
            val midnightCal = Calendar.getInstance(TimeZone.getDefault()).apply {
                clear()
                set(Calendar.YEAR, year.toInt())
                set(Calendar.DAY_OF_YEAR, dayOfYear.toInt())
            }
            val offsetMs = midnightCal.timeZone.getOffset(midnightCal.timeInMillis).toLong()
            return (midnightCal.timeInMillis + offsetMs) / (24L * 60L * 60L * 1000L)
        }
    }

    suspend fun setVoiceLanguage(language: VoiceLanguagePreference) {
        context.settingsDataStore.edit { it[Keys.VOICE_LANGUAGE] = language.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setDailyRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DAILY_REMINDERS] = enabled }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.settingsDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setExploreViewMode(mode: ExploreViewMode) {
        context.settingsDataStore.edit { it[Keys.EXPLORE_VIEW_MODE] = mode.name }
    }

    suspend fun setHasSeenGameRules(seen: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAS_SEEN_GAME_RULES] = seen }
    }
}
