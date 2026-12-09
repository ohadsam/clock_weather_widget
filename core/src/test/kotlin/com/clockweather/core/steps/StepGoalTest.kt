package com.clockweather.core.steps

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class StepGoalTest {
    private val today = LocalDate.of(2026, 12, 9)
    private fun d(n: Long) = today.minusDays(n)

    @Test fun streakCountsFinishedDaysAndIgnoresAnUnfinishedToday() {
        val days = mapOf(today to 1000, d(1) to 9000, d(2) to 8000, d(3) to 100)
        assertEquals(2, StepGoal.streak(days, today, 8000))
        assertEquals(3, StepGoal.streak(days + (today to 8500), today, 8000))
        assertEquals(0, StepGoal.streak(emptyMap(), today, 8000))
    }

    @Test fun weekHasSevenDaysOldestFirstAndProgressIsCapped() {
        val days = mapOf(today to 7, d(6) to 1)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 7), StepGoal.week(days, today))
        assertEquals(1f, StepGoal.weekProgress(mapOf(today to 999_999), today, 8000))
        assertEquals(0f, StepGoal.weekProgress(days, today, 0))
    }
}
