package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.curriculum.CbseStream
import com.example.data.model.IndianLanguage
import com.example.data.model.IndianLanguages
import com.example.data.model.TutorDepth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Context.studyDataStore: DataStore<Preferences> by preferencesDataStore(name = "bulldog_prefs")

data class StudyUserPrefs(
    val cbseClass: Int = 10,
    val stream: CbseStream = CbseStream.CLASS_10_CORE,
    val darkModeOverride: Boolean? = null,
    val streakDays: Int = 1,
    val lastActiveDate: String = "",
    val boardExamDateMillis: Long = defaultBoardExamDate(),
    val dailyGoalCount: Int = 5,
    val todayCompletedCount: Int = 0,
    val focusSessionsCompleted: Int = 0,
    val tutorDepth: TutorDepth = TutorDepth.BOARD_READY,
    val language: IndianLanguage = IndianLanguages.ENGLISH
) {
    val daysUntilBoards: Long
        get() {
            val diff = boardExamDateMillis - System.currentTimeMillis()
            return if (diff <= 0L) 0L else TimeUnit.MILLISECONDS.toDays(diff) + 1L
        }
}

private fun defaultBoardExamDate(): Long {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
        set(Calendar.MONTH, Calendar.FEBRUARY)
        set(Calendar.DAY_OF_MONTH, 17)
        set(Calendar.HOUR_OF_DAY, 10)
        set(Calendar.MINUTE, 30)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (before(now)) {
            add(Calendar.YEAR, 1)
        }
    }
    return target.timeInMillis
}

class StudyPreferences(private val context: Context) {
    private val keyClass = intPreferencesKey("cbse_class")
    private val keyStream = stringPreferencesKey("cbse_stream")
    private val keyDarkModeSet = booleanPreferencesKey("dark_mode_set")
    private val keyDarkMode = booleanPreferencesKey("dark_mode_enabled")
    private val keyStreak = intPreferencesKey("study_streak_days")
    private val keyLastDate = stringPreferencesKey("last_active_date")
    private val keyExamDate = longPreferencesKey("board_exam_date_millis")
    private val keyDailyGoal = intPreferencesKey("daily_goal_count")
    private val keyTodayCount = intPreferencesKey("today_completed_count")
    private val keyTodayDate = stringPreferencesKey("today_date_str")
    private val keyFocusSessions = intPreferencesKey("focus_sessions_completed")
    private val keyTutorDepth = stringPreferencesKey("tutor_depth")
    private val keyLanguageId = stringPreferencesKey("study_language_id")

    private fun todayString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    val prefsFlow: Flow<StudyUserPrefs> = context.studyDataStore.data.map { prefs ->
        val cbseClass = 10
        val stream = CbseStream.CLASS_10_CORE
        val darkOverride = if (prefs[keyDarkModeSet] == true) prefs[keyDarkMode] else null
        val today = todayString()
        val storedTodayDate = prefs[keyTodayDate].orEmpty()
        val todayCount = if (storedTodayDate == today) prefs[keyTodayCount] ?: 0 else 0
        val depth = TutorDepth.fromId(prefs[keyTutorDepth].orEmpty())
        val lang = IndianLanguages.fromId(prefs[keyLanguageId])
        StudyUserPrefs(
            cbseClass = cbseClass,
            stream = stream,
            darkModeOverride = darkOverride,
            streakDays = prefs[keyStreak] ?: 1,
            lastActiveDate = prefs[keyLastDate].orEmpty(),
            boardExamDateMillis = prefs[keyExamDate] ?: defaultBoardExamDate(),
            dailyGoalCount = (prefs[keyDailyGoal] ?: 5).coerceIn(1, 25),
            todayCompletedCount = todayCount,
            focusSessionsCompleted = prefs[keyFocusSessions] ?: 0,
            tutorDepth = depth,
            language = lang
        )
    }

    suspend fun setClassAndStream(cbseClass: Int, stream: CbseStream) {
        context.studyDataStore.edit { prefs ->
            prefs[keyClass] = 10
            prefs[keyStream] = CbseStream.CLASS_10_CORE.id
        }
    }

    suspend fun toggleDarkMode(currentlyDark: Boolean) {
        context.studyDataStore.edit { prefs ->
            prefs[keyDarkModeSet] = true
            prefs[keyDarkMode] = !currentlyDark
        }
    }

    suspend fun setBoardExamDate(epochMillis: Long) {
        context.studyDataStore.edit { prefs ->
            prefs[keyExamDate] = epochMillis
        }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.studyDataStore.edit { prefs ->
            prefs[keyDailyGoal] = goal.coerceIn(1, 25)
        }
    }

    suspend fun setTutorDepth(depth: TutorDepth) {
        context.studyDataStore.edit { prefs ->
            prefs[keyTutorDepth] = depth.id
        }
    }

    suspend fun setLanguage(language: IndianLanguage) {
        context.studyDataStore.edit { prefs ->
            prefs[keyLanguageId] = language.id
        }
    }

    suspend fun recordStudyActivity(incrementFocus: Boolean = false) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = fmt.format(Calendar.getInstance().time)
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = fmt.format(yesterdayCal.time)

        context.studyDataStore.edit { prefs ->
            val last = prefs[keyLastDate].orEmpty()
            val currentStreak = prefs[keyStreak] ?: 0
            if (last != today) {
                prefs[keyStreak] = if (last == yesterday) currentStreak + 1 else 1
                prefs[keyLastDate] = today
            } else if (currentStreak == 0) {
                prefs[keyStreak] = 1
            }

            val storedToday = prefs[keyTodayDate].orEmpty()
            val prevCount = if (storedToday == today) prefs[keyTodayCount] ?: 0 else 0
            prefs[keyTodayDate] = today
            prefs[keyTodayCount] = prevCount + 1

            if (incrementFocus) {
                prefs[keyFocusSessions] = (prefs[keyFocusSessions] ?: 0) + 1
            }
        }
    }
}
