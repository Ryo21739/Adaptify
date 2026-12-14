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
import com.example.domain.model.EnergyLevel
import com.example.domain.model.ThemeMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "adaptify_prefs")

data class LifeRule(
    val id: String,
    val text: String,
    val isActive: Boolean = true
)

val defaultLifeRules: List<LifeRule> = listOf(
    LifeRule(
        id = "rule_no_late_workout",
        text = "Never schedule workouts after 9 PM",
        isActive = true
    ),
    LifeRule(
        id = "rule_travel_buffer",
        text = "Always leave 30 minutes for travel before external commitments",
        isActive = true
    )
)

val suggestedLifeRulePresets: List<String> = listOf(
    "Keep 10m break between heavy tasks",
    "No study blocks after 10:30 PM",
    "Always protect dinner time at 7 PM"
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val currentEnergyLevel: EnergyLevel = EnergyLevel.MODERATE,
    val remindersEnabled: Boolean = false,
    val routineReminderTime: String = "08:30",
    val activityRemindersEnabled: Boolean = true,
    val autoSuggestMinimumMode: Boolean = true,
    val defaultAvailableMinutes: Int = 120,
    val currentFocus: String = "Student",
    val quickGoalFocus: String = "Study consistency",
    val usualStartTime: String = "05:30 PM",
    val usualEndTime: String = "09:30 PM",
    val calmTapBestScore: Int = 0,
    val memoryEchoBestLevel: Int = 0,
    val lifeRules: List<LifeRule> = defaultLifeRules,
    val accountReminderDismissedUntilMs: Long = 0L,
    val appLockEnabled: Boolean = false,
    val appLockTimeoutSeconds: Long = 60L,
    val biometricPreferred: Boolean = true,
    val securityAlertsEnabled: Boolean = true,
    val analyticsSharingEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ENERGY_LEVEL = stringPreferencesKey("current_energy_level")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val ROUTINE_REMINDER_TIME = stringPreferencesKey("routine_reminder_time")
        val ACTIVITY_REMINDERS = booleanPreferencesKey("activity_reminders_enabled")
        val AUTO_MINIMUM_SUGGEST = booleanPreferencesKey("auto_suggest_minimum_mode")
        val DEFAULT_AVAILABLE_MINUTES = intPreferencesKey("default_available_minutes")
        val CURRENT_FOCUS = stringPreferencesKey("current_focus")
        val QUICK_GOAL_FOCUS = stringPreferencesKey("quick_goal_focus")
        val USUAL_START_TIME = stringPreferencesKey("usual_start_time")
        val USUAL_END_TIME = stringPreferencesKey("usual_end_time")
        val CALM_TAP_BEST_SCORE = intPreferencesKey("calm_tap_best_score")
        val MEMORY_ECHO_BEST_LEVEL = intPreferencesKey("memory_echo_best_level")
        val LIFE_RULES_JSON = stringPreferencesKey("life_rules_json")
        val ACCOUNT_REMINDER_DISMISSED_UNTIL_MS = longPreferencesKey("account_reminder_dismissed_until_ms")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT_SECONDS = longPreferencesKey("app_lock_timeout_seconds")
        val BIOMETRIC_PREFERRED = booleanPreferencesKey("biometric_preferred")
        val SECURITY_ALERTS_ENABLED = booleanPreferencesKey("security_alerts_enabled")
        val ANALYTICS_SHARING_ENABLED = booleanPreferencesKey("analytics_sharing_enabled")
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val lifeRuleListType = Types.newParameterizedType(List::class.java, LifeRule::class.java)
    private val lifeRuleAdapter = moshi.adapter<List<LifeRule>>(lifeRuleListType)

    private fun parseLifeRules(rawJson: String?): List<LifeRule> {
        if (rawJson == null) return defaultLifeRules
        return runCatching { lifeRuleAdapter.fromJson(rawJson) }.getOrNull() ?: defaultLifeRules
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name),
            currentEnergyLevel = EnergyLevel.fromString(prefs[Keys.ENERGY_LEVEL]),
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            routineReminderTime = prefs[Keys.ROUTINE_REMINDER_TIME] ?: "08:30",
            activityRemindersEnabled = prefs[Keys.ACTIVITY_REMINDERS] ?: true,
            autoSuggestMinimumMode = prefs[Keys.AUTO_MINIMUM_SUGGEST] ?: true,
            defaultAvailableMinutes = prefs[Keys.DEFAULT_AVAILABLE_MINUTES] ?: 120,
            currentFocus = prefs[Keys.CURRENT_FOCUS] ?: "Student",
            quickGoalFocus = prefs[Keys.QUICK_GOAL_FOCUS] ?: "Study consistency",
            usualStartTime = prefs[Keys.USUAL_START_TIME] ?: "05:30 PM",
            usualEndTime = prefs[Keys.USUAL_END_TIME] ?: "09:30 PM",
            calmTapBestScore = prefs[Keys.CALM_TAP_BEST_SCORE] ?: 0,
            memoryEchoBestLevel = prefs[Keys.MEMORY_ECHO_BEST_LEVEL] ?: 0,
            lifeRules = parseLifeRules(prefs[Keys.LIFE_RULES_JSON]),
            accountReminderDismissedUntilMs = prefs[Keys.ACCOUNT_REMINDER_DISMISSED_UNTIL_MS] ?: 0L,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockTimeoutSeconds = prefs[Keys.APP_LOCK_TIMEOUT_SECONDS] ?: 60L,
            biometricPreferred = prefs[Keys.BIOMETRIC_PREFERRED] ?: true,
            securityAlertsEnabled = prefs[Keys.SECURITY_ALERTS_ENABLED] ?: true,
            analyticsSharingEnabled = prefs[Keys.ANALYTICS_SHARING_ENABLED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setEnergyLevel(energy: EnergyLevel) {
        context.dataStore.edit { it[Keys.ENERGY_LEVEL] = energy.name }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setRoutineReminderTime(time: String) {
        context.dataStore.edit { it[Keys.ROUTINE_REMINDER_TIME] = time }
    }

    suspend fun setActivityRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ACTIVITY_REMINDERS] = enabled }
    }

    suspend fun setAutoSuggestMinimumMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_MINIMUM_SUGGEST] = enabled }
    }

    suspend fun setDefaultAvailableMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_AVAILABLE_MINUTES] = minutes.coerceIn(15, 480) }
    }

    suspend fun setCurrentFocus(focus: String) {
        context.dataStore.edit { it[Keys.CURRENT_FOCUS] = focus }
    }

    suspend fun setQuickGoalFocus(goal: String) {
        context.dataStore.edit { it[Keys.QUICK_GOAL_FOCUS] = goal }
    }

    suspend fun setUsualTimes(startTime: String, endTime: String) {
        context.dataStore.edit {
            it[Keys.USUAL_START_TIME] = startTime
            it[Keys.USUAL_END_TIME] = endTime
        }
    }

    suspend fun updateCalmTapBestScore(score: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CALM_TAP_BEST_SCORE] ?: 0
            if (score > current) {
                prefs[Keys.CALM_TAP_BEST_SCORE] = score
            }
        }
    }

    suspend fun updateMemoryEchoBestLevel(level: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.MEMORY_ECHO_BEST_LEVEL] ?: 0
            if (level > current) {
                prefs[Keys.MEMORY_ECHO_BEST_LEVEL] = level
            }
        }
    }

    suspend fun addLifeRule(rawText: String) {
        val clean = rawText.trim().filter { !it.isISOControl() }.take(120)
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseLifeRules(prefs[Keys.LIFE_RULES_JSON])
            val normalizedNew = clean.lowercase(Locale.ROOT)
            val alreadyExists = current.any { it.text.trim().lowercase(Locale.ROOT) == normalizedNew }
            if (!alreadyExists) {
                val updated = listOf(
                    LifeRule(
                        id = "rule_${UUID.randomUUID()}",
                        text = clean,
                        isActive = true
                    )
                ) + current
                prefs[Keys.LIFE_RULES_JSON] = lifeRuleAdapter.toJson(updated)
            }
        }
    }

    suspend fun toggleLifeRule(ruleId: String) {
        context.dataStore.edit { prefs ->
            val current = parseLifeRules(prefs[Keys.LIFE_RULES_JSON])
            val updated = current.map { rule ->
                if (rule.id == ruleId) rule.copy(isActive = !rule.isActive) else rule
            }
            prefs[Keys.LIFE_RULES_JSON] = lifeRuleAdapter.toJson(updated)
        }
    }

    suspend fun deleteLifeRule(ruleId: String) {
        context.dataStore.edit { prefs ->
            val current = parseLifeRules(prefs[Keys.LIFE_RULES_JSON])
            val updated = current.filterNot { it.id == ruleId }
            prefs[Keys.LIFE_RULES_JSON] = lifeRuleAdapter.toJson(updated)
        }
    }

    suspend fun dismissAccountReminderFor24Hours(nowMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCOUNT_REMINDER_DISMISSED_UNTIL_MS] = nowMs + 24L * 60L * 60L * 1000L
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setAppLockTimeoutSeconds(seconds: Long) {
        context.dataStore.edit { it[Keys.APP_LOCK_TIMEOUT_SECONDS] = seconds.coerceIn(0L, 3600L) }
    }

    suspend fun setBiometricPreferred(preferred: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_PREFERRED] = preferred }
    }

    suspend fun setSecurityAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SECURITY_ALERTS_ENABLED] = enabled }
    }

    suspend fun setAnalyticsSharingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANALYTICS_SHARING_ENABLED] = enabled }
    }

    suspend fun clearAllPreferences() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun restoreFromPreferences(snapshot: UserPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = snapshot.onboardingCompleted
            prefs[Keys.THEME_MODE] = snapshot.themeMode.name
            prefs[Keys.ENERGY_LEVEL] = snapshot.currentEnergyLevel.name
            prefs[Keys.REMINDERS_ENABLED] = snapshot.remindersEnabled
            prefs[Keys.ROUTINE_REMINDER_TIME] = snapshot.routineReminderTime
            prefs[Keys.ACTIVITY_REMINDERS] = snapshot.activityRemindersEnabled
            prefs[Keys.AUTO_MINIMUM_SUGGEST] = snapshot.autoSuggestMinimumMode
            prefs[Keys.DEFAULT_AVAILABLE_MINUTES] = snapshot.defaultAvailableMinutes
            prefs[Keys.CURRENT_FOCUS] = snapshot.currentFocus
            prefs[Keys.QUICK_GOAL_FOCUS] = snapshot.quickGoalFocus
            prefs[Keys.USUAL_START_TIME] = snapshot.usualStartTime
            prefs[Keys.USUAL_END_TIME] = snapshot.usualEndTime
            prefs[Keys.CALM_TAP_BEST_SCORE] = snapshot.calmTapBestScore
            prefs[Keys.MEMORY_ECHO_BEST_LEVEL] = snapshot.memoryEchoBestLevel
            prefs[Keys.LIFE_RULES_JSON] = lifeRuleAdapter.toJson(snapshot.lifeRules)
            prefs[Keys.ACCOUNT_REMINDER_DISMISSED_UNTIL_MS] = snapshot.accountReminderDismissedUntilMs
            prefs[Keys.APP_LOCK_ENABLED] = snapshot.appLockEnabled
            prefs[Keys.APP_LOCK_TIMEOUT_SECONDS] = snapshot.appLockTimeoutSeconds
            prefs[Keys.BIOMETRIC_PREFERRED] = snapshot.biometricPreferred
            prefs[Keys.SECURITY_ALERTS_ENABLED] = snapshot.securityAlertsEnabled
            prefs[Keys.ANALYTICS_SHARING_ENABLED] = snapshot.analyticsSharingEnabled
        }
    }
}
