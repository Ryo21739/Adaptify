package com.example.domain.usecase

data class SparkSuggestion(
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val description: String,
    val vibe: String
)

class SparkIdeaEngine {

    fun getRandomSpark(availableMinutes: Int): SparkSuggestion {
        val ideas = listOf(
            SparkSuggestion(
                title = "10-Min Desk & Mind Declutter",
                category = "HOUSEHOLD",
                durationMinutes = 10,
                description = "Clear your immediate workspace, drink a glass of water, and write down 3 clear breaths.",
                vibe = "Calming & Grounding"
            ),
            SparkSuggestion(
                title = "15-Min Focused Chapter Skim",
                category = "STUDY",
                durationMinutes = 15,
                description = "Open your textbook or lecture notes and summarize just 3 key takeaway bullet points.",
                vibe = "Low-Friction Progress"
            ),
            SparkSuggestion(
                title = "10-Min Posture & Spine Stretch",
                category = "FITNESS",
                durationMinutes = 10,
                description = "Gentle neck rolls, shoulder openers, and cat-cow stretches to release desk tension.",
                vibe = "Physical Refresh"
            ),
            SparkSuggestion(
                title = "5-Min Gratitude & Intention Note",
                category = "PERSONAL",
                durationMinutes = 5,
                description = "Jot down one win from today and one gentle intention for the rest of your evening.",
                vibe = "Mindful Reset"
            ),
            SparkSuggestion(
                title = "20-Min Deep Focus Sprint",
                category = "WORK",
                durationMinutes = 20,
                description = "Tackle the single task you've been putting off with notifications silenced.",
                vibe = "Momentum Builder"
            )
        )

        return ideas.filter { it.durationMinutes <= availableMinutes }.randomOrNull() ?: ideas.first()
    }
}
