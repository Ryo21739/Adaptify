package com.example.firebase

import androidx.annotation.Keep
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineVersionEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.preferences.LifeRule
import com.example.data.preferences.UserPreferences
import com.example.domain.model.EnergyLevel
import com.example.domain.model.RoutineVersionType
import com.example.domain.model.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val primaryGoal: String = "",
    val preferredStartTime: String = "18:00",
    val preferredEndTime: String = "21:30",
    val defaultEnergyLevel: String = EnergyLevel.MODERATE.name,
    val currentFocus: String = "Student",
    val quickGoalFocus: String = "Study consistency",
    val usualStartTime: String = "05:30 PM",
    val usualEndTime: String = "09:30 PM",
    val themeMode: String = ThemeMode.LIGHT.name,
    val remindersEnabled: Boolean = false,
    val routineReminderTime: String = "08:30",
    val activityRemindersEnabled: Boolean = true,
    val autoSuggestMinimumMode: Boolean = true,
    val defaultAvailableMinutes: Int = 120,
    val calmTapBestScore: Int = 0,
    val memoryEchoBestLevel: Int = 0,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRoutineDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val goal: String = "",
    val startTime: String = "18:00",
    val endTime: String = "20:00",
    val preferredDaysCsv: String = "MON,TUE,WED,THU,FRI",
    val activeVersionType: String = RoutineVersionType.NORMAL.name,
    val activeToday: Boolean = false,
    val versions: List<Map<String, Any>> = emptyList(),
    val activities: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLifeRuleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val text: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudWorkspacePull(
    val profile: UserProfileEntity,
    val preferences: UserPreferences,
    val routines: List<RoutineWithDetails>
)

internal object CloudMapper {

    fun toUserCreateMap(
        uid: String,
        displayName: String,
        email: String?,
        profile: UserProfileEntity?,
        prefs: UserPreferences
    ): Map<String, Any> {
        val base = toUserMutableMap(displayName, email, profile, prefs).toMutableMap()
        base["userId"] = uid
        base["createdAt"] = FieldValue.serverTimestamp()
        return base
    }

    fun toUserMutableMap(
        displayName: String,
        email: String?,
        profile: UserProfileEntity?,
        prefs: UserPreferences
    ): Map<String, Any> {
        val cleanName = displayName.trim().ifBlank { "Friend" }.take(60)
        val cleanEmail = email?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
        val energy = safeEnum<EnergyLevel>(profile?.defaultEnergyLevel ?: prefs.currentEnergyLevel.name, EnergyLevel.MODERATE).name
        val theme = safeEnum<ThemeMode>(prefs.themeMode.name, ThemeMode.LIGHT).name

        return buildMap<String, Any?> {
            put("displayName", cleanName)
            put("email", cleanEmail)
            put("primaryGoal", (profile?.primaryGoal ?: "Stay consistent with study, movement, and rest").take(240))
            put("preferredStartTime", (profile?.preferredStartTime ?: "18:00").take(20))
            put("preferredEndTime", (profile?.preferredEndTime ?: "21:30").take(20))
            put("defaultEnergyLevel", energy)
            put("currentFocus", prefs.currentFocus.take(80))
            put("quickGoalFocus", prefs.quickGoalFocus.take(120))
            put("usualStartTime", prefs.usualStartTime.take(20))
            put("usualEndTime", prefs.usualEndTime.take(20))
            put("themeMode", theme)
            put("remindersEnabled", prefs.remindersEnabled)
            put("routineReminderTime", prefs.routineReminderTime.take(16))
            put("activityRemindersEnabled", prefs.activityRemindersEnabled)
            put("autoSuggestMinimumMode", prefs.autoSuggestMinimumMode)
            put("defaultAvailableMinutes", prefs.defaultAvailableMinutes.coerceIn(10, 480))
            put("calmTapBestScore", prefs.calmTapBestScore.coerceIn(0, 1_000_000))
            put("memoryEchoBestLevel", prefs.memoryEchoBestLevel.coerceIn(0, 10_000))
            put("onboardingCompleted", prefs.onboardingCompleted)
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }
    }

    fun toRoutineCreateMap(uid: String, details: RoutineWithDetails): Map<String, Any> {
        val base = toRoutineMutableMap(details).toMutableMap()
        base["userId"] = uid
        base["createdAt"] = FieldValue.serverTimestamp()
        return base
    }

    fun toRoutineMutableMap(details: RoutineWithDetails): Map<String, Any> {
        val r = details.routine
        val activeVer = safeEnum<RoutineVersionType>(r.activeVersionType, RoutineVersionType.NORMAL).name
        val versions = details.versions.take(5).map { v ->
            mapOf<String, Any>(
                "versionType" to safeEnum<RoutineVersionType>(v.versionType, RoutineVersionType.NORMAL).name,
                "label" to v.label.take(60),
                "summary" to v.summary.take(240),
                "totalDurationMinutes" to v.totalDurationMinutes.coerceIn(0, 1440)
            )
        }
        val activities = details.activities.take(60).map { a ->
            mapOf<String, Any>(
                "versionType" to safeEnum<RoutineVersionType>(a.versionType, RoutineVersionType.NORMAL).name,
                "title" to a.title.take(100),
                "description" to a.description.take(240),
                "category" to a.category.take(32),
                "durationMinutes" to a.durationMinutes.coerceIn(1, 600),
                "priority" to a.priority.take(24),
                "startTime" to a.startTime.take(16),
                "endTime" to a.endTime.take(16),
                "instructions" to a.instructions.take(300),
                "status" to a.status.take(32),
                "sortOrder" to a.sortOrder.coerceIn(0, 500),
                "fixedCommitment" to a.isFixedCommitment
            )
        }
        return mapOf(
            "name" to r.name.ifBlank { "Untitled Routine" }.take(120),
            "goal" to r.goal.take(300),
            "startTime" to r.startTime.take(16),
            "endTime" to r.endTime.take(16),
            "preferredDaysCsv" to r.preferredDaysCsv.take(40),
            "activeVersionType" to activeVer,
            "activeToday" to r.isActiveToday,
            "versions" to versions,
            "activities" to activities,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toLifeRuleCreateMap(uid: String, rule: LifeRule): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "text" to rule.text.trim().ifBlank { "Personal rule" }.take(160),
            "active" to rule.isActive,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toLifeRuleUpdateMap(rule: LifeRule): Map<String, Any> {
        return mapOf(
            "text" to rule.text.trim().ifBlank { "Personal rule" }.take(160),
            "active" to rule.isActive,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun fromCloudDocs(
        userDoc: CloudUserDoc,
        routineDocs: List<CloudRoutineDoc>,
        ruleDocs: List<CloudLifeRuleDoc>,
        existingLocalPrefs: UserPreferences
    ): CloudWorkspacePull {
        val profile = UserProfileEntity(
            id = 1,
            displayName = userDoc.displayName.ifBlank { "Friend" },
            primaryGoal = userDoc.primaryGoal.ifBlank { "Stay consistent with study, movement, and rest" },
            preferredStartTime = userDoc.preferredStartTime.ifBlank { "18:00" },
            preferredEndTime = userDoc.preferredEndTime.ifBlank { "21:30" },
            defaultEnergyLevel = safeEnum<EnergyLevel>(userDoc.defaultEnergyLevel, EnergyLevel.MODERATE).name
        )

        val rules = if (ruleDocs.isEmpty()) {
            existingLocalPrefs.lifeRules
        } else {
            ruleDocs.map { doc ->
                LifeRule(
                    id = doc.id.ifBlank { "rule_${doc.text.hashCode()}" },
                    text = doc.text,
                    isActive = doc.active
                )
            }
        }

        val prefs = existingLocalPrefs.copy(
            onboardingCompleted = userDoc.onboardingCompleted,
            themeMode = safeEnum<ThemeMode>(userDoc.themeMode, existingLocalPrefs.themeMode),
            currentEnergyLevel = safeEnum<EnergyLevel>(userDoc.defaultEnergyLevel, EnergyLevel.MODERATE),
            remindersEnabled = userDoc.remindersEnabled,
            routineReminderTime = userDoc.routineReminderTime.ifBlank { "08:30" },
            activityRemindersEnabled = userDoc.activityRemindersEnabled,
            autoSuggestMinimumMode = userDoc.autoSuggestMinimumMode,
            defaultAvailableMinutes = userDoc.defaultAvailableMinutes.coerceIn(15, 480),
            currentFocus = userDoc.currentFocus.ifBlank { "Student" },
            quickGoalFocus = userDoc.quickGoalFocus.ifBlank { "Study consistency" },
            usualStartTime = userDoc.usualStartTime.ifBlank { "05:30 PM" },
            usualEndTime = userDoc.usualEndTime.ifBlank { "09:30 PM" },
            calmTapBestScore = userDoc.calmTapBestScore,
            memoryEchoBestLevel = userDoc.memoryEchoBestLevel,
            lifeRules = rules
        )

        val routines = routineDocs.mapIndexed { rIdx, doc ->
            val routine = RoutineEntity(
                id = 0,
                name = doc.name.ifBlank { "Routine ${rIdx + 1}" },
                goal = doc.goal,
                startTime = doc.startTime.ifBlank { "18:00" },
                endTime = doc.endTime.ifBlank { "20:00" },
                preferredDaysCsv = doc.preferredDaysCsv.ifBlank { "MON,TUE,WED,THU,FRI" },
                activeVersionType = safeEnum<RoutineVersionType>(doc.activeVersionType, RoutineVersionType.NORMAL).name,
                isActiveToday = doc.activeToday
            )
            val versions = doc.versions.map { v ->
                RoutineVersionEntity(
                    id = 0,
                    routineId = 0,
                    versionType = safeEnum<RoutineVersionType>(v["versionType"] as? String, RoutineVersionType.NORMAL).name,
                    label = (v["label"] as? String).orEmpty().ifBlank { "Normal Flow" },
                    summary = (v["summary"] as? String).orEmpty(),
                    totalDurationMinutes = (v["totalDurationMinutes"] as? Number)?.toInt() ?: 0
                )
            }
            val activities = doc.activities.mapIndexed { idx, a ->
                RoutineActivityEntity(
                    id = 0,
                    routineId = 0,
                    versionType = safeEnum<RoutineVersionType>(a["versionType"] as? String, RoutineVersionType.NORMAL).name,
                    title = (a["title"] as? String).orEmpty().ifBlank { "Activity ${idx + 1}" },
                    description = (a["description"] as? String).orEmpty(),
                    category = (a["category"] as? String).orEmpty().ifBlank { "STUDY" },
                    durationMinutes = ((a["durationMinutes"] as? Number)?.toInt() ?: 15).coerceAtLeast(1),
                    priority = (a["priority"] as? String).orEmpty().ifBlank { "MEDIUM" },
                    startTime = (a["startTime"] as? String).orEmpty().ifBlank { "18:00" },
                    endTime = (a["endTime"] as? String).orEmpty().ifBlank { "18:15" },
                    instructions = (a["instructions"] as? String).orEmpty(),
                    status = (a["status"] as? String).orEmpty().ifBlank { "PENDING" },
                    sortOrder = (a["sortOrder"] as? Number)?.toInt() ?: idx,
                    isFixedCommitment = (a["fixedCommitment"] as? Boolean) ?: false
                )
            }
            RoutineWithDetails(
                routine = routine,
                versions = versions,
                activities = activities
            )
        }

        return CloudWorkspacePull(
            profile = profile,
            preferences = prefs,
            routines = routines
        )
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback
    }
}
