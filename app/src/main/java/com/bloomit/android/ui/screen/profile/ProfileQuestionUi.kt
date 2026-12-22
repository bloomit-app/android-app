package com.bloomit.android.ui.screen.profile

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bloomit.android.R
import com.bloomit.android.data.model.ProfileQuestionType

/** Labels and icons of the profile questions and answers, shared by setup, profile and edit screens */

@StringRes
fun ProfileQuestionType.titleRes(): Int = when (this) {
    ProfileQuestionType.WALKER_TYPE -> R.string.setup_question_walker_type
    ProfileQuestionType.FREQUENCY -> R.string.setup_question_frequency
    ProfileQuestionType.GOAL -> R.string.setup_question_goal
    ProfileQuestionType.FITNESS_LEVEL -> R.string.setup_question_fitness
}

@StringRes
fun ProfileQuestionType.shortTitleRes(): Int = when (this) {
    ProfileQuestionType.WALKER_TYPE -> R.string.profile_short_walker_type
    ProfileQuestionType.FREQUENCY -> R.string.profile_short_frequency
    ProfileQuestionType.GOAL -> R.string.profile_short_goal
    ProfileQuestionType.FITNESS_LEVEL -> R.string.profile_short_fitness
}

@StringRes
fun ProfileQuestionType.placeholderRes(): Int = when (this) {
    ProfileQuestionType.WALKER_TYPE -> R.string.setup_placeholder_walker_type
    ProfileQuestionType.FREQUENCY -> R.string.setup_placeholder_frequency
    ProfileQuestionType.GOAL -> R.string.setup_placeholder_goal
    ProfileQuestionType.FITNESS_LEVEL -> R.string.setup_placeholder_fitness
}

@DrawableRes
fun ProfileQuestionType.icon(): Int = when (this) {
    ProfileQuestionType.WALKER_TYPE -> R.drawable.ic_footprints
    ProfileQuestionType.FREQUENCY -> R.drawable.ic_calendar
    ProfileQuestionType.GOAL -> R.drawable.ic_target
    ProfileQuestionType.FITNESS_LEVEL -> R.drawable.ic_heart
}

@StringRes
fun answerLabelRes(code: String): Int = when (code) {
    "occasional" -> R.string.answer_occasional
    "regular" -> R.string.answer_regular
    "hiker" -> R.string.answer_hiker
    "sporty" -> R.string.answer_sporty
    "daily" -> R.string.answer_daily
    "three_to_five" -> R.string.answer_three_to_five
    "one_to_two" -> R.string.answer_one_to_two
    "rarely" -> R.string.answer_rarely
    "lose_weight" -> R.string.answer_lose_weight
    "stay_active" -> R.string.answer_stay_active
    "endurance" -> R.string.answer_endurance
    "less_stress" -> R.string.answer_less_stress
    "beginner" -> R.string.answer_beginner
    "intermediate" -> R.string.answer_intermediate
    "advanced" -> R.string.answer_advanced
    else -> R.string.profile_not_set
}

@Composable
fun answerLabel(code: String): String = stringResource(answerLabelRes(code))
