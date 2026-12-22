package com.bloomit.android.data.model

/** Profile questions asked at setup, with answer codes shared with the server */

enum class ProfileQuestionType {
    WALKER_TYPE,
    FREQUENCY,
    GOAL,
    FITNESS_LEVEL,
}

data class ProfileQuestion(
    val type: ProfileQuestionType,
    val options: List<String>,
)

object ProfileQuestions {
    val all: List<ProfileQuestion> = listOf(
        ProfileQuestion(ProfileQuestionType.WALKER_TYPE, listOf("occasional", "regular", "hiker", "sporty")),
        ProfileQuestion(ProfileQuestionType.FREQUENCY, listOf("daily", "three_to_five", "one_to_two", "rarely")),
        ProfileQuestion(ProfileQuestionType.GOAL, listOf("lose_weight", "stay_active", "endurance", "less_stress")),
        ProfileQuestion(ProfileQuestionType.FITNESS_LEVEL, listOf("beginner", "intermediate", "advanced")),
    )

    // Answers saved by version 1.1 of the app were French labels
    private val legacyLabels = mapOf(
        "Marcheur occasionnel" to "occasional",
        "Marcheur régulier" to "regular",
        "Randonneur" to "hiker",
        "Marcheur sportif" to "sporty",
        "Tous les jours" to "daily",
        "3 à 5 fois par semaine" to "three_to_five",
        "1 à 2 fois par semaine" to "one_to_two",
        "Rarement" to "rarely",
        "Perdre du poids" to "lose_weight",
        "Rester actif" to "stay_active",
        "Améliorer mon endurance" to "endurance",
        "Réduire mon stress" to "less_stress",
        "Débutant" to "beginner",
        "Intermédiaire" to "intermediate",
        "Avancé" to "advanced",
    )

    fun normalize(answer: String): String? {
        val code = legacyLabels[answer] ?: answer
        return code.takeIf { candidate -> all.any { candidate in it.options } }
    }

    fun suggestedSteps(answers: Map<ProfileQuestionType, String>): Float {
        var steps = when (answers[ProfileQuestionType.FITNESS_LEVEL]) {
            "beginner" -> 6_000f
            "advanced" -> 10_000f
            else -> 8_000f
        }
        when (answers[ProfileQuestionType.WALKER_TYPE]) {
            "occasional" -> steps -= 1_000f
            "hiker", "sporty" -> steps += 2_000f
        }
        if (answers[ProfileQuestionType.FREQUENCY] == "rarely") steps -= 1_000f
        return steps.coerceIn(4_000f, 14_000f)
    }

    fun suggestedWater(answers: Map<ProfileQuestionType, String>): Float = when {
        answers[ProfileQuestionType.WALKER_TYPE] == "sporty" -> 2f
        answers[ProfileQuestionType.FITNESS_LEVEL] == "advanced" -> 2f
        else -> 1.5f
    }
}
