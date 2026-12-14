package com.example.domain.model

import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

enum class RoutinesTabFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    DISCOVER("Discover"),
    PRESETS("Presets")
}

enum class RoutineThemeVisual {
    EVENING_STUDY,
    MORNING_FOCUS,
    FITNESS_ENERGY,
    RELAX_RECHARGE,
    WEEKEND_RESET
}

data class FeaturedRoutineTemplate(
    val id: String,
    val title: String,
    val categoryMode: String,
    val purpose: String,
    val description: String,
    val durationMinutes: Int,
    val durationBadge: String,
    val timeRangeLabel: String,
    val startTime: String,
    val endTime: String,
    val preferredDaysCsv: String,
    val activityCategory: ActivityCategory,
    val themeVisual: RoutineThemeVisual,
    val benefits: List<String> = emptyList()
)

data class UpcomingRoutineDisplayMeta(
    val themeVisual: RoutineThemeVisual,
    val categoryLabel: String,
    val scheduledDateTimeLabel: String,
    val timeRangeLabel: String,
    val durationMinutes: Int,
    val durationLabel: String,
    val statusLabel: String,
    val priorityLabel: String,
    val stepCount: Int
)

data class SuggestedRoutineItem(
    val id: String,
    val title: String,
    val description: String,
    val durationMinutes: Int,
    val category: ActivityCategory,
    val categoryLabel: String,
    val priority: ActivityPriority,
    val instructions: String,
    val reason: String,
    val themeVisual: RoutineThemeVisual
)

data class RoutinePlanBundle(
    val routine: RoutineEntity,
    val normalActivities: List<RoutineActivityEntity>,
    val shorterActivities: List<RoutineActivityEntity>,
    val minimumActivities: List<RoutineActivityEntity>,
    val normalSummary: String,
    val shorterSummary: String,
    val minimumSummary: String
)

object FeaturedRoutineCatalog {

    val featuredRoutines: List<FeaturedRoutineTemplate> = listOf(
        FeaturedRoutineTemplate(
            id = "evening_study_recharge",
            title = "Evening Study & Recharge",
            categoryMode = "Deep Focus",
            purpose = "Focused evening coursework paired with restorative breaks and calm wind-down.",
            description = "Structured deep focus blocks balanced with mindful recall, energizing breaks, and gentle evening wind-down.",
            durationMinutes = 170,
            durationBadge = "2 hr 50 min",
            timeRangeLabel = "6:00 PM – 9:30 PM",
            startTime = "18:00",
            endTime = "21:30",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI",
            activityCategory = ActivityCategory.STUDY,
            themeVisual = RoutineThemeVisual.EVENING_STUDY
        ),
        FeaturedRoutineTemplate(
            id = "morning_productivity",
            title = "Morning Productivity",
            categoryMode = "Productivity",
            purpose = "Energize early hours with light movement, clear planning, and your #1 priority block.",
            description = "Start the day clear-headed with morning stretch, daily prioritization, and protected deep work.",
            durationMinutes = 85,
            durationBadge = "1 hr 25 min",
            timeRangeLabel = "7:30 AM – 9:00 AM",
            startTime = "07:30",
            endTime = "09:00",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI",
            activityCategory = ActivityCategory.WORK,
            themeVisual = RoutineThemeVisual.MORNING_FOCUS
        ),
        FeaturedRoutineTemplate(
            id = "fitness_energy",
            title = "Fitness & Energy",
            categoryMode = "Vitality",
            purpose = "Restore physical energy and mobility without burnout through smart pacing and recovery.",
            description = "An adaptable movement flow combining strength, walking, targeted mobility stretching, and recovery.",
            durationMinutes = 75,
            durationBadge = "1 hr 15 min",
            timeRangeLabel = "5:00 PM – 6:15 PM",
            startTime = "17:00",
            endTime = "18:15",
            preferredDaysCsv = "MON,WED,FRI,SAT",
            activityCategory = ActivityCategory.FITNESS,
            themeVisual = RoutineThemeVisual.FITNESS_ENERGY
        ),
        FeaturedRoutineTemplate(
            id = "relax_recharge",
            title = "Relax & Recharge",
            categoryMode = "Relaxation",
            purpose = "Unplug from screens, calm nervous system stress, and prepare for deep restorative sleep.",
            description = "Mindful breathwork, screen-free quiet time, and soothing sleep prep for high-pressure evenings.",
            durationMinutes = 75,
            durationBadge = "1 hr 15 min",
            timeRangeLabel = "8:30 PM – 9:45 PM",
            startTime = "20:30",
            endTime = "21:45",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            activityCategory = ActivityCategory.RELAXATION,
            themeVisual = RoutineThemeVisual.RELAX_RECHARGE
        ),
        FeaturedRoutineTemplate(
            id = "weekend_reset",
            title = "Weekend Reset",
            categoryMode = "Balanced Reset",
            purpose = "Tidy your space, reflect on weekly wins, and gently map next week's priorities.",
            description = "Clear physical clutter, align weekly goals, and carve out guilt-free personal time.",
            durationMinutes = 115,
            durationBadge = "1 hr 55 min",
            timeRangeLabel = "10:00 AM – 12:00 PM",
            startTime = "10:00",
            endTime = "12:00",
            preferredDaysCsv = "SAT,SUN",
            activityCategory = ActivityCategory.HOUSEHOLD,
            themeVisual = RoutineThemeVisual.WEEKEND_RESET
        )
    )

    val presetRoutines: List<FeaturedRoutineTemplate> = featuredRoutines + listOf(
        FeaturedRoutineTemplate(
            id = "deep_work_sprint_preset",
            title = "90-Min Deep Work Sprint",
            categoryMode = "Deep Focus",
            purpose = "Single-task work sprint with built-in micro-rest.",
            description = "Compact deep focus preset for days with tight deadlines and limited calendar space.",
            durationMinutes = 90,
            durationBadge = "1 hr 30 min",
            timeRangeLabel = "2:00 PM – 3:30 PM",
            startTime = "14:00",
            endTime = "15:30",
            preferredDaysCsv = "MON,TUE,WED,THU",
            activityCategory = ActivityCategory.WORK,
            themeVisual = RoutineThemeVisual.MORNING_FOCUS
        ),
        FeaturedRoutineTemplate(
            id = "quick_study_rescue_preset",
            title = "Exam Recall & Recovery",
            categoryMode = "Study Flow",
            purpose = "High-retention active recall without late-night fatigue.",
            description = "Active recall flashcards paired with a posture reset and calm wrap-up.",
            durationMinutes = 65,
            durationBadge = "1 hr 5 min",
            timeRangeLabel = "7:00 PM – 8:05 PM",
            startTime = "19:00",
            endTime = "20:05",
            preferredDaysCsv = "TUE,THU,SUN",
            activityCategory = ActivityCategory.STUDY,
            themeVisual = RoutineThemeVisual.EVENING_STUDY
        )
    )

    val personalizedTemplates: List<FeaturedRoutineTemplate> = listOf(
        FeaturedRoutineTemplate(
            id = "rec_deep_focus_study",
            title = "Deep Focus Study",
            categoryMode = "Deep Focus",
            purpose = "Sustained, distraction-free study momentum tailored to your coursework and learning priorities.",
            description = "Structured deep-work intervals paired with active note synthesis to make real progress without fatigue.",
            durationMinutes = 65,
            durationBadge = "1 hr 5 min",
            timeRangeLabel = "Flexible 65-min block",
            startTime = "18:00",
            endTime = "19:05",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI",
            activityCategory = ActivityCategory.STUDY,
            themeVisual = RoutineThemeVisual.EVENING_STUDY,
            benefits = listOf(
                "Improves retention by isolating deep study from digital interruptions",
                "Breaks demanding coursework into realistic, finishable intervals",
                "Scales down cleanly if your evening runs shorter than planned"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_quick_review",
            title = "Quick Review & Recall",
            categoryMode = "Study Recall",
            purpose = "Reinforce key concepts and formulas in under 30 minutes without full study burnout.",
            description = "High-retention active recall flashcards, 3-bullet recap, and rapid practice checks.",
            durationMinutes = 30,
            durationBadge = "30 min",
            timeRangeLabel = "Quick 30-min block",
            startTime = "18:30",
            endTime = "19:00",
            preferredDaysCsv = "MON,WED,FRI,SUN",
            activityCategory = ActivityCategory.STUDY,
            themeVisual = RoutineThemeVisual.MORNING_FOCUS,
            benefits = listOf(
                "Locks in recent lesson material using fast active-recall prompts",
                "Fits neatly between classes, work, or evening commitments",
                "Preserves study continuity even on low-energy days"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_short_productivity",
            title = "Short Productivity Session",
            categoryMode = "Productivity",
            purpose = "Make meaningful headway during an open window without overstuffing your calendar.",
            description = "Rapid priority pick, single-task 25-minute sprint, and calm progress log.",
            durationMinutes = 40,
            durationBadge = "40 min",
            timeRangeLabel = "Open 40-min window",
            startTime = "14:00",
            endTime = "14:40",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI",
            activityCategory = ActivityCategory.WORK,
            themeVisual = RoutineThemeVisual.MORNING_FOCUS,
            benefits = listOf(
                "Turns unexpected free pockets into concrete completed outcomes",
                "Prevents procrastination with a clear single-task launch step",
                "Leaves intentional breathing room before your next block"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_relaxation_break",
            title = "Relaxation & Mindful Break",
            categoryMode = "Relaxation",
            purpose = "Restore mental clarity and lower tension during open time between responsibilities.",
            description = "Guided breathing, gentle mobility release, and a screen-free quiet pause.",
            durationMinutes = 25,
            durationBadge = "25 min",
            timeRangeLabel = "Anytime recharge",
            startTime = "16:00",
            endTime = "16:25",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            activityCategory = ActivityCategory.RELAXATION,
            themeVisual = RoutineThemeVisual.RELAX_RECHARGE,
            benefits = listOf(
                "Replenishes focus reserves before evening tasks",
                "Reduces eye strain and desk posture tension quickly",
                "Supports steadier mood across busy weekdays"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_quick_reset",
            title = "Quick Reset",
            categoryMode = "Quick Reset",
            purpose = "Reclaim calm and clarity on packed days when your schedule feels tight.",
            description = "10-minute desk tidy, breath reset, and 15-minute triage of what truly matters today.",
            durationMinutes = 25,
            durationBadge = "25 min",
            timeRangeLabel = "Rapid 25-min reset",
            startTime = "17:30",
            endTime = "17:55",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            activityCategory = ActivityCategory.HOUSEHOLD,
            themeVisual = RoutineThemeVisual.WEEKEND_RESET,
            benefits = listOf(
                "Clears visual and mental clutter when plans shift unexpectedly",
                "Replaces guilt with a realistic 25-minute win",
                "Smoothly bridges work/classes into evening rest"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_priority_tasks",
            title = "Priority Tasks Sprint",
            categoryMode = "Priority Focus",
            purpose = "Protect your highest-impact commitments when your remaining time is limited.",
            description = "Focus exclusively on 1–2 essential tasks while safely deferring non-urgent items.",
            durationMinutes = 35,
            durationBadge = "35 min",
            timeRangeLabel = "Focused 35-min sprint",
            startTime = "18:00",
            endTime = "18:35",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI",
            activityCategory = ActivityCategory.WORK,
            themeVisual = RoutineThemeVisual.MORNING_FOCUS,
            benefits = listOf(
                "Eliminates decision fatigue on overloaded schedules",
                "Ensures urgent deadlines move forward on time",
                "Adapts cleanly inside Minimum Effort or Shorter flows"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_evening_wind_down",
            title = "Evening Wind Down",
            categoryMode = "Relaxation",
            purpose = "Release the day's cognitive load and signal your body that rest is arriving.",
            description = "Dim screen light, light mobility stretch, calming tea, and soothing evening reading.",
            durationMinutes = 40,
            durationBadge = "40 min",
            timeRangeLabel = "8:45 PM – 9:25 PM",
            startTime = "20:45",
            endTime = "21:25",
            preferredDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            activityCategory = ActivityCategory.RELAXATION,
            themeVisual = RoutineThemeVisual.RELAX_RECHARGE,
            benefits = listOf(
                "Improves sleep onset by lowering evening screen stimulation",
                "Releases shoulder and lower-back tension from sitting",
                "Creates a dependable boundary after evening work or study"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_night_preparation",
            title = "Night Preparation",
            categoryMode = "Evening Prep",
            purpose = "Set tomorrow up gently tonight so morning starts calmly with zero friction.",
            description = "Pack essentials, pick tomorrow's top priority, and run a 10-minute space reset.",
            durationMinutes = 25,
            durationBadge = "25 min",
            timeRangeLabel = "9:00 PM – 9:25 PM",
            startTime = "21:00",
            endTime = "21:25",
            preferredDaysCsv = "SUN,MON,TUE,WED,THU",
            activityCategory = ActivityCategory.HOUSEHOLD,
            themeVisual = RoutineThemeVisual.EVENING_STUDY,
            benefits = listOf(
                "Cuts morning decision stress in half before you wake up",
                "Takes only 25 gentle minutes with clear step cues",
                "Builds reliable day-to-day routine rhythm"
            )
        ),
        FeaturedRoutineTemplate(
            id = "rec_energizing_mobility",
            title = "Energizing Mobility Flow",
            categoryMode = "Fitness",
            purpose = "Shake off stiffness and restore physical vitality without high-fatigue exertion.",
            description = "Guided posture warm-up, core activation, and full-body flexibility release.",
            durationMinutes = 30,
            durationBadge = "30 min",
            timeRangeLabel = "5:30 PM – 6:00 PM",
            startTime = "17:30",
            endTime = "18:00",
            preferredDaysCsv = "MON,WED,FRI,SAT",
            activityCategory = ActivityCategory.FITNESS,
            themeVisual = RoutineThemeVisual.FITNESS_ENERGY,
            benefits = listOf(
                "Boosts circulation and posture after study or desk hours",
                "Adaptable to low energy without skipping movement",
                "Keeps energy steady for the rest of your day"
            )
        )
    )

    fun findById(id: String): FeaturedRoutineTemplate =
        (presetRoutines + personalizedTemplates).firstOrNull { it.id == id }
            ?: featuredRoutines.first()
}

object DynamicSuggestedRoutineEngine {

    fun generateForFeatured(featured: FeaturedRoutineTemplate): List<SuggestedRoutineItem> =
        generateForContext(
            title = featured.title,
            category = featured.categoryMode,
            purpose = "${featured.purpose} ${featured.description}",
            defaultVisual = featured.themeVisual
        )

    fun generateForContext(
        title: String,
        category: String,
        purpose: String,
        defaultVisual: RoutineThemeVisual = RoutineThemeVisual.EVENING_STUDY
    ): List<SuggestedRoutineItem> {
        val text = "$title $category $purpose".lowercase(Locale.ROOT)
        return when {
            containsAny(text, "deep focus study", "study", "exam", "course", "recall", "learn") &&
                !containsAny(text, "weekend", "weekly planning", "priority tasks", "short productivity") -> listOf(
                SuggestedRoutineItem(
                    id = "sug_deep_focus_session",
                    title = "Deep Focus Session",
                    description = "A distraction-free study session for completing important tasks.",
                    durationMinutes = 50,
                    category = ActivityCategory.STUDY,
                    categoryLabel = "Deep Focus",
                    priority = ActivityPriority.HIGH,
                    instructions = "Mute notifications, open one target resource, and work in two focused 25-minute intervals.",
                    reason = "Matches the core focus goal of $title.",
                    themeVisual = RoutineThemeVisual.EVENING_STUDY
                ),
                SuggestedRoutineItem(
                    id = "sug_quick_review_recall",
                    title = "Quick Review & Recall",
                    description = "A short review session to reinforce what you've learned.",
                    durationMinutes = 25,
                    category = ActivityCategory.STUDY,
                    categoryLabel = "Active Recall",
                    priority = ActivityPriority.HIGH,
                    instructions = "Close your notes and write 3–5 key takeaways from memory before checking details.",
                    reason = "Boosts long-term retention after your main study block.",
                    themeVisual = RoutineThemeVisual.MORNING_FOCUS
                ),
                SuggestedRoutineItem(
                    id = "sug_study_break_reset",
                    title = "Study Break & Reset",
                    description = "A refreshing break to restore your energy.",
                    durationMinutes = 15,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Recharge",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Step away from screens, hydrate, and stretch your neck, shoulders, and wrists.",
                    reason = "Prevents mental fatigue during $title.",
                    themeVisual = RoutineThemeVisual.FITNESS_ENERGY
                ),
                SuggestedRoutineItem(
                    id = "sug_night_preparation",
                    title = "Night Preparation",
                    description = "Organize tomorrow's tasks and prepare for a productive day.",
                    durationMinutes = 20,
                    category = ActivityCategory.HOUSEHOLD,
                    categoryLabel = "Evening Prep",
                    priority = ActivityPriority.LOW,
                    instructions = "Tidy your desk, pack tomorrow's essentials, and jot down your top priority for morning.",
                    reason = "Closes the evening calmly so you transition smoothly into rest.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                )
            )

            containsAny(text, "morning", "productivity", "workday", "launch", "deep work", "priority") -> listOf(
                SuggestedRoutineItem(
                    id = "sug_morning_stretch",
                    title = "Morning Stretch",
                    description = "Gentle mobility flow to wake up your spine, hips, and circulation.",
                    durationMinutes = 15,
                    category = ActivityCategory.FITNESS,
                    categoryLabel = "Mobility",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Do slow cat-cow stretches, shoulder openers, and deep nasal breathing near natural light.",
                    reason = "Shakes off stiffness before focused work.",
                    themeVisual = RoutineThemeVisual.FITNESS_ENERGY
                ),
                SuggestedRoutineItem(
                    id = "sug_daily_planning",
                    title = "Daily Planning",
                    description = "Map your realistic time blocks and anchor today's top three outcomes.",
                    durationMinutes = 15,
                    category = ActivityCategory.WORK,
                    categoryLabel = "Planning",
                    priority = ActivityPriority.HIGH,
                    instructions = "Check fixed meetings, then circle one high-impact priority to complete first.",
                    reason = "Aligns your $title block with clear daily priorities.",
                    themeVisual = RoutineThemeVisual.MORNING_FOCUS
                ),
                SuggestedRoutineItem(
                    id = "sug_priority_tasks",
                    title = "Priority Tasks",
                    description = "Dedicated work block focused strictly on your highest-value deliverable.",
                    durationMinutes = 45,
                    category = ActivityCategory.WORK,
                    categoryLabel = "Deep Work",
                    priority = ActivityPriority.HIGH,
                    instructions = "Stay out of inboxes until one meaningful milestone is done.",
                    reason = "Protects peak focus before interruptions start.",
                    themeVisual = RoutineThemeVisual.EVENING_STUDY
                ),
                SuggestedRoutineItem(
                    id = "sug_mindful_start",
                    title = "Mindful Start",
                    description = "Drink a full glass of water and set a calm, intentional pace.",
                    durationMinutes = 10,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Mindfulness",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Enjoy water or tea screen-free while taking 5 slow breaths.",
                    reason = "Keeps productivity grounded and calm.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                )
            )

            containsAny(text, "fitness", "energy", "workout", "strength", "vitality", "mobility") &&
                !containsAny(text, "relax", "wind down", "night prep") -> listOf(
                SuggestedRoutineItem(
                    id = "sug_quick_workout",
                    title = "Quick Workout",
                    description = "Low-barrier bodyweight circuit designed to elevate energy smoothly.",
                    durationMinutes = 25,
                    category = ActivityCategory.FITNESS,
                    categoryLabel = "Strength",
                    priority = ActivityPriority.HIGH,
                    instructions = "Cycle 3 gentle rounds of squats, incline push-ups, glute bridges, and planks.",
                    reason = "Builds strength and stamina within your $title goal.",
                    themeVisual = RoutineThemeVisual.FITNESS_ENERGY
                ),
                SuggestedRoutineItem(
                    id = "sug_walking_session",
                    title = "Walking Session",
                    description = "Steady outdoor or indoor walk to boost mood and mental clarity.",
                    durationMinutes = 20,
                    category = ActivityCategory.FITNESS,
                    categoryLabel = "Cardio",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Keep a comfortable conversational pace and focus on relaxed posture.",
                    reason = "Great low-fatigue movement option that restores momentum.",
                    themeVisual = RoutineThemeVisual.MORNING_FOCUS
                ),
                SuggestedRoutineItem(
                    id = "sug_stretching",
                    title = "Stretching",
                    description = "Targeted flexibility session for tight neck, back, and hip muscles.",
                    durationMinutes = 15,
                    category = ActivityCategory.FITNESS,
                    categoryLabel = "Flexibility",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Hold each stretch for 30 seconds while exhaling slowly.",
                    reason = "Reduces stiffness and keeps joints feeling light.",
                    themeVisual = RoutineThemeVisual.FITNESS_ENERGY
                ),
                SuggestedRoutineItem(
                    id = "sug_recovery_time",
                    title = "Recovery Time",
                    description = "Hydrate, cool down heart rate, and check in with your energy level.",
                    durationMinutes = 15,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Recovery",
                    priority = ActivityPriority.LOW,
                    instructions = "Drink electrolytes or water, lie flat or sit comfortably, and slow your breath.",
                    reason = "Completes the fitness cycle without overtraining.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                )
            )

            containsAny(text, "relax", "calm", "sleep", "unwind", "detox", "meditation") -> listOf(
                SuggestedRoutineItem(
                    id = "sug_meditation",
                    title = "Meditation",
                    description = "Quiet mindfulness pause to let go of today's lingering stress.",
                    durationMinutes = 15,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Mindfulness",
                    priority = ActivityPriority.HIGH,
                    instructions = "Sit comfortably, soften your gaze, and gently notice breathing sensations.",
                    reason = "Directly supports the calm purpose of $title.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                ),
                SuggestedRoutineItem(
                    id = "sug_breathing_exercise",
                    title = "Breathing Exercise",
                    description = "Guided 4-7-8 slow breathwork to signal safety and relaxation.",
                    durationMinutes = 10,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Breathwork",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Inhale for 4 seconds, hold for 7 seconds, exhale softly for 8 seconds across 6 cycles.",
                    reason = "Quickly reduces heart rate and tension.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                ),
                SuggestedRoutineItem(
                    id = "sug_digital_detox",
                    title = "Digital Detox",
                    description = "Screen-free evening block to rest your eyes and attention.",
                    durationMinutes = 30,
                    category = ActivityCategory.PERSONAL,
                    categoryLabel = "Unplug",
                    priority = ActivityPriority.HIGH,
                    instructions = "Place your phone across the room and read, journal, or listen to ambient audio.",
                    reason = "Eliminates late-evening notification overload.",
                    themeVisual = RoutineThemeVisual.EVENING_STUDY
                ),
                SuggestedRoutineItem(
                    id = "sug_sleep_preparation",
                    title = "Sleep Preparation",
                    description = "Gentle evening cues to transition smoothly toward restful sleep.",
                    durationMinutes = 20,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Sleep Prep",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Dim room lighting, cool the bedroom, and finish hygiene without rushing.",
                    reason = "Prepares body and mind for uninterrupted rest.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                )
            )

            containsAny(text, "weekend", "organization", "tidy", "goal review", "balanced reset") -> listOf(
                SuggestedRoutineItem(
                    id = "sug_room_organization",
                    title = "Room Organization",
                    description = "Refresh your living and study space for a clear start to the week.",
                    durationMinutes = 30,
                    category = ActivityCategory.HOUSEHOLD,
                    categoryLabel = "Environment",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Put away clothes, clear desk surfaces, and take out recycling in one timed sweep.",
                    reason = "Creates visual calm as part of $title.",
                    themeVisual = RoutineThemeVisual.WEEKEND_RESET
                ),
                SuggestedRoutineItem(
                    id = "sug_weekly_planning",
                    title = "Weekly Planning",
                    description = "Sketch realistic commitments and buffer windows for the next seven days.",
                    durationMinutes = 25,
                    category = ActivityCategory.WORK,
                    categoryLabel = "Planning",
                    priority = ActivityPriority.HIGH,
                    instructions = "Spot tight days early and choose shorter or minimum routines where needed.",
                    reason = "Prevents mid-week overwhelm before Monday begins.",
                    themeVisual = RoutineThemeVisual.MORNING_FOCUS
                ),
                SuggestedRoutineItem(
                    id = "sug_personal_time",
                    title = "Personal Time",
                    description = "Guilt-free block for a creative hobby, reading, or outdoor walk.",
                    durationMinutes = 40,
                    category = ActivityCategory.PERSONAL,
                    categoryLabel = "Personal",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Pick one restorative activity purely for enjoyment—no productivity pressure.",
                    reason = "Protects rest and personal joy inside $title.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                ),
                SuggestedRoutineItem(
                    id = "sug_goal_review",
                    title = "Goal Review",
                    description = "Reflect on wins from the past week and refine your top focus.",
                    durationMinutes = 20,
                    category = ActivityCategory.STUDY,
                    categoryLabel = "Reflection",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Write 2 things that worked well and 1 small tweak to test next week.",
                    reason = "Turns weekly reflection into adaptive momentum.",
                    themeVisual = RoutineThemeVisual.EVENING_STUDY
                )
            )

            else -> listOf(
                SuggestedRoutineItem(
                    id = "sug_custom_focus_${title.hashCode()}",
                    title = "$title Anchor Block",
                    description = "Focused starter block designed specifically around $title.",
                    durationMinutes = 30,
                    category = ActivityCategory.WORK,
                    categoryLabel = category.ifBlank { "Focus" },
                    priority = ActivityPriority.HIGH,
                    instructions = "Spend 30 uninterrupted minutes advancing the core aim of $title.",
                    reason = "Directly reflects your custom routine theme.",
                    themeVisual = defaultVisual
                ),
                SuggestedRoutineItem(
                    id = "sug_custom_reset_${title.hashCode()}",
                    title = "Mid-Session Breath & Stretch",
                    description = "Quick mind-body reset to sustain steady momentum.",
                    durationMinutes = 10,
                    category = ActivityCategory.FITNESS,
                    categoryLabel = "Energy Reset",
                    priority = ActivityPriority.MEDIUM,
                    instructions = "Stand up, hydrate, and roll your shoulders for 10 minutes.",
                    reason = "Keeps energy balanced during $title.",
                    themeVisual = RoutineThemeVisual.FITNESS_ENERGY
                ),
                SuggestedRoutineItem(
                    id = "sug_custom_wrap_${title.hashCode()}",
                    title = "Next-Step Reflection",
                    description = "Capture progress made and queue one clear next action.",
                    durationMinutes = 15,
                    category = ActivityCategory.RELAXATION,
                    categoryLabel = "Wrap-Up",
                    priority = ActivityPriority.LOW,
                    instructions = "Jot down your main win and set a gentle cue for your next session.",
                    reason = "Ensures continuity after finishing $title.",
                    themeVisual = RoutineThemeVisual.RELAX_RECHARGE
                )
            )
        }
    }

    fun buildRoutineBundleFromSuggestion(
        suggestion: SuggestedRoutineItem,
        preferredStartTime: String = "18:00"
    ): RoutinePlanBundle {
        val start = parseTime(preferredStartTime, LocalTime.of(18, 0))
        val normalDur = suggestion.durationMinutes.coerceIn(10, 90)
        val shorterDur = (normalDur * 0.6f).toInt().coerceIn(8, normalDur)
        val minDur = (normalDur * 0.35f).toInt().coerceIn(5, shorterDur)

        val normalPrepDur = 5
        val normalMainEnd = start.plusMinutes(normalDur.toLong())
        val normalWrapStart = normalMainEnd.plusMinutes(5)
        val normalEnd = normalWrapStart.plusMinutes(normalPrepDur.toLong())

        val normalActs = listOf(
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.NORMAL.name,
                title = suggestion.title,
                description = suggestion.description,
                category = suggestion.category.name,
                durationMinutes = normalDur,
                priority = suggestion.priority.name,
                startTime = fmt(start),
                endTime = fmt(normalMainEnd),
                instructions = suggestion.instructions,
                sortOrder = 0
            ),
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.NORMAL.name,
                title = "Quick Wrap-Up & Check-In",
                description = "Note what you completed and reset your space.",
                category = ActivityCategory.RELAXATION.name,
                durationMinutes = normalPrepDur,
                priority = ActivityPriority.LOW.name,
                startTime = fmt(normalWrapStart),
                endTime = fmt(normalEnd),
                instructions = "Log one quick win before moving to your next block.",
                sortOrder = 1
            )
        )

        val shorterEnd = start.plusMinutes(shorterDur.toLong())
        val shorterActs = listOf(
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.SHORTER.name,
                title = "${suggestion.title} (Compact)",
                description = suggestion.description,
                category = suggestion.category.name,
                durationMinutes = shorterDur,
                priority = suggestion.priority.name,
                startTime = fmt(start),
                endTime = fmt(shorterEnd),
                instructions = suggestion.instructions,
                sortOrder = 0
            )
        )

        val minEnd = start.plusMinutes(minDur.toLong())
        val minActs = listOf(
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.MINIMUM.name,
                title = "Gentle ${suggestion.title}",
                description = "Minimum-effort version to keep your streak alive.",
                category = suggestion.category.name,
                durationMinutes = minDur,
                priority = ActivityPriority.HIGH.name,
                startTime = fmt(start),
                endTime = fmt(minEnd),
                instructions = "Focus on just the very first small step for $minDur minutes.",
                sortOrder = 0
            )
        )

        return RoutinePlanBundle(
            routine = RoutineEntity(
                name = suggestion.title,
                goal = suggestion.description,
                startTime = fmt(start),
                endTime = fmt(normalEnd),
                preferredDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
                activeVersionType = RoutineVersionType.NORMAL.name,
                isActiveToday = false
            ),
            normalActivities = normalActs,
            shorterActivities = shorterActs,
            minimumActivities = minActs,
            normalSummary = "Focused ${normalDur + normalPrepDur}-min session for ${suggestion.title}.",
            shorterSummary = "Compact ${shorterDur}-min session when short on time.",
            minimumSummary = "Gentle ${minDur}-min micro-win version."
        )
    }

    fun buildRoutineBundleFromTemplate(template: FeaturedRoutineTemplate): RoutinePlanBundle {
        val suggestions = generateForFeatured(template)
        val start = parseTime(template.startTime, LocalTime.of(18, 0))

        var cursor = start
        val normalActs = suggestions.mapIndexed { idx, s ->
            val actStart = cursor
            val actEnd = actStart.plusMinutes(s.durationMinutes.toLong())
            cursor = actEnd.plusMinutes(5)
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.NORMAL.name,
                title = s.title,
                description = s.description,
                category = s.category.name,
                durationMinutes = s.durationMinutes,
                priority = s.priority.name,
                startTime = fmt(actStart),
                endTime = fmt(actEnd),
                instructions = s.instructions,
                sortOrder = idx
            )
        }

        cursor = start
        val shorterActs = suggestions.take(3).mapIndexed { idx, s ->
            val dur = (s.durationMinutes * 0.6f).toInt().coerceAtLeast(10)
            val actStart = cursor
            val actEnd = actStart.plusMinutes(dur.toLong())
            cursor = actEnd.plusMinutes(5)
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.SHORTER.name,
                title = s.title,
                description = s.description,
                category = s.category.name,
                durationMinutes = dur,
                priority = s.priority.name,
                startTime = fmt(actStart),
                endTime = fmt(actEnd),
                instructions = s.instructions,
                sortOrder = idx
            )
        }

        cursor = start
        val minimumActs = suggestions.take(2).mapIndexed { idx, s ->
            val dur = (s.durationMinutes * 0.3f).toInt().coerceIn(5, 12)
            val actStart = cursor
            val actEnd = actStart.plusMinutes(dur.toLong())
            cursor = actEnd.plusMinutes(5)
            RoutineActivityEntity(
                routineId = 0,
                versionType = RoutineVersionType.MINIMUM.name,
                title = "Mini ${s.title}",
                description = s.description,
                category = s.category.name,
                durationMinutes = dur,
                priority = ActivityPriority.HIGH.name,
                startTime = fmt(actStart),
                endTime = fmt(actEnd),
                instructions = s.instructions,
                sortOrder = idx
            )
        }

        return RoutinePlanBundle(
            routine = RoutineEntity(
                name = template.title,
                goal = template.description,
                startTime = template.startTime,
                endTime = template.endTime,
                preferredDaysCsv = template.preferredDaysCsv,
                activeVersionType = RoutineVersionType.NORMAL.name,
                isActiveToday = false
            ),
            normalActivities = normalActs,
            shorterActivities = shorterActs,
            minimumActivities = minimumActs,
            normalSummary = "Full ${normalActs.sumOf { it.durationMinutes }}-min ${template.categoryMode.lowercase(Locale.ROOT)} routine.",
            shorterSummary = "Compact ${shorterActs.sumOf { it.durationMinutes }}-min flow for busy days.",
            minimumSummary = "Gentle ${minimumActs.sumOf { it.durationMinutes }}-min minimum essentials."
        )
    }

    fun filterPersonalRoutines(
        routines: List<RoutineWithDetails>,
        filter: RoutinesTabFilter,
        today: LocalDate = LocalDate.now()
    ): List<RoutineWithDetails> {
        val todayCode = dayCode(today.dayOfWeek)
        return when (filter) {
            RoutinesTabFilter.ALL -> routines
            RoutinesTabFilter.TODAY -> routines.filter { details ->
                val days = details.routine.preferredDaysCsv.split(",").map { it.trim().uppercase(Locale.ROOT) }
                details.routine.isActiveToday || todayCode in days
            }
            RoutinesTabFilter.UPCOMING -> routines.filter { details ->
                val activeActs = details.activities.filter {
                    it.versionType == details.routine.activeVersionType
                }
                val hasPending = activeActs.isEmpty() || activeActs.any {
                    !CompletionStatus.fromString(it.status).isDone
                }
                val days = details.routine.preferredDaysCsv.split(",").map { it.trim().uppercase(Locale.ROOT) }
                val hasFutureDays = days.any { it.isNotBlank() && it != todayCode }
                (!details.routine.isActiveToday && hasFutureDays) || hasPending
            }
            RoutinesTabFilter.COMPLETED -> routines.filter { details ->
                val activeActs = details.activities.filter {
                    it.versionType == details.routine.activeVersionType
                }
                activeActs.isNotEmpty() && activeActs.all {
                    CompletionStatus.fromString(it.status).isDone
                }
            }
            RoutinesTabFilter.DISCOVER, RoutinesTabFilter.PRESETS -> routines
        }
    }

    fun findDuplicateRoutine(
        routines: List<RoutineWithDetails>,
        candidateTitle: String
    ): RoutineWithDetails? {
        val normalized = candidateTitle.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank()) return null
        return routines.firstOrNull {
            it.routine.name.trim().lowercase(Locale.ROOT) == normalized
        }
    }

    private fun dayCode(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "MON"
        DayOfWeek.TUESDAY -> "TUE"
        DayOfWeek.WEDNESDAY -> "WED"
        DayOfWeek.THURSDAY -> "THU"
        DayOfWeek.FRIDAY -> "FRI"
        DayOfWeek.SATURDAY -> "SAT"
        DayOfWeek.SUNDAY -> "SUN"
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    private fun parseTime(raw: String, fallback: LocalTime): LocalTime = try {
        val parts = raw.split(":")
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    } catch (_: Exception) {
        fallback
    }

    private fun fmt(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)
}
