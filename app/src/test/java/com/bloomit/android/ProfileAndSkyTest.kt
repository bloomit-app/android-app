package com.bloomit.android

import com.bloomit.android.data.model.DayPeriod
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.ProfileQuestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests of the answer codes of the profile and of the sky period of the day */

class ProfileAndSkyTest {

    @Test
    fun oldFrenchAnswersBecomeCodes() {
        assertEquals("regular", ProfileQuestions.normalize("Marcheur régulier"))
        assertEquals("three_to_five", ProfileQuestions.normalize("3 à 5 fois par semaine"))
        assertEquals("advanced", ProfileQuestions.normalize("advanced"))
        assertNull(ProfileQuestions.normalize("Astronaute"))
    }

    @Test
    fun suggestedGoalsUseTheCodes() {
        val sporty = mapOf(
            ProfileQuestionType.WALKER_TYPE to "sporty",
            ProfileQuestionType.FITNESS_LEVEL to "advanced",
        )
        assertEquals(12_000f, ProfileQuestions.suggestedSteps(sporty))
        assertEquals(2f, ProfileQuestions.suggestedWater(sporty))
        assertEquals(8_000f, ProfileQuestions.suggestedSteps(emptyMap()))
    }

    @Test
    fun skyFollowsTheHour() {
        assertEquals(DayPeriod.NIGHT, DayPeriod.ofHour(5))
        assertEquals(DayPeriod.MORNING, DayPeriod.ofHour(6))
        assertEquals(DayPeriod.MORNING, DayPeriod.ofHour(10))
        assertEquals(DayPeriod.NOON, DayPeriod.ofHour(11))
        assertEquals(DayPeriod.NOON, DayPeriod.ofHour(16))
        assertEquals(DayPeriod.EVENING, DayPeriod.ofHour(17))
        assertEquals(DayPeriod.EVENING, DayPeriod.ofHour(20))
        assertEquals(DayPeriod.NIGHT, DayPeriod.ofHour(21))
        assertEquals(DayPeriod.NIGHT, DayPeriod.ofHour(0))
    }
}
