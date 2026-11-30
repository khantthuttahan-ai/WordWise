package com.example.wordwise.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

// ===== Spaced repetition =====

class SpacedRepetitionTest {

    private val today = 1_000L

    @Test
    fun `got it moves the card up one box and waits longer`() {
        val result = SpacedRepetition.schedule(currentBox = 1, rating = Rating.GOT_IT, todayEpochDay = today)

        assertEquals(2, result.box)
        assertEquals(today + 4, result.dueEpochDay)
    }

    @Test
    fun `forgot sends the card back to box 0 and it is due tomorrow`() {
        val result = SpacedRepetition.schedule(currentBox = 4, rating = Rating.FORGOT, todayEpochDay = today)

        assertEquals(0, result.box)
        assertEquals(today + 1, result.dueEpochDay)
    }

    @Test
    fun `almost keeps the card in the same box`() {
        val result = SpacedRepetition.schedule(currentBox = 2, rating = Rating.ALMOST, todayEpochDay = today)

        assertEquals(2, result.box)
        assertEquals(today + 4, result.dueEpochDay)
    }

    @Test
    fun `got it never goes above the top box`() {
        val result = SpacedRepetition.schedule(
            currentBox = SpacedRepetition.MAX_BOX,
            rating = Rating.GOT_IT,
            todayEpochDay = today,
        )

        assertEquals(SpacedRepetition.MAX_BOX, result.box)
        assertEquals(today + 30, result.dueEpochDay)
    }

    @Test
    fun `out of range boxes are clamped instead of crashing`() {
        val tooLow = SpacedRepetition.schedule(currentBox = -3, rating = Rating.GOT_IT, todayEpochDay = today)
        val tooHigh = SpacedRepetition.schedule(currentBox = 99, rating = Rating.ALMOST, todayEpochDay = today)

        assertEquals(1, tooLow.box)
        assertEquals(SpacedRepetition.MAX_BOX, tooHigh.box)
    }

    @Test
    fun `every box has an interval`() {
        assertEquals(SpacedRepetition.MAX_BOX + 1, SpacedRepetition.INTERVAL_DAYS.size)
    }
}

// ===== Kind streaks =====

class StreakCalculatorTest {

    private val today = 100L

    @Test
    fun `no reviews means no streak`() {
        assertEquals(0, StreakCalculator.currentStreak(emptyList(), today))
    }

    @Test
    fun `reviewing today starts a streak of one`() {
        assertEquals(1, StreakCalculator.currentStreak(listOf(100L), today))
    }

    @Test
    fun `three days in a row gives a streak of three`() {
        assertEquals(3, StreakCalculator.currentStreak(listOf(98L, 99L, 100L), today))
    }

    @Test
    fun `streak is still alive if today's review isn't done yet`() {
        assertEquals(2, StreakCalculator.currentStreak(listOf(98L, 99L), today))
    }

    @Test
    fun `one rest day does not break the streak`() {
        // Day 98 was skipped.
        assertEquals(3, StreakCalculator.currentStreak(listOf(96L, 97L, 99L), today))
    }

    @Test
    fun `two missed days in a row break the streak`() {
        // Days 97 and 98 were skipped, so only day 99 counts.
        assertEquals(1, StreakCalculator.currentStreak(listOf(95L, 96L, 99L), today))
    }

    @Test
    fun `streak ends when the last review was too long ago`() {
        assertEquals(0, StreakCalculator.currentStreak(listOf(96L, 97L), today))
    }

    @Test
    fun `duplicate and future days are ignored`() {
        assertEquals(2, StreakCalculator.currentStreak(listOf(99L, 100L, 100L, 105L), today))
    }

    @Test
    fun `longest streak finds the best run`() {
        assertEquals(3, StreakCalculator.longestStreak(listOf(1L, 2L, 3L, 10L, 11L)))
    }

    @Test
    fun `longest streak also allows rest days`() {
        assertEquals(3, StreakCalculator.longestStreak(listOf(1L, 3L, 5L)))
        assertEquals(1, StreakCalculator.longestStreak(listOf(1L, 4L)))
    }
}

// ===== Stats =====

class StatsCalculatorTest {

    // 30 November 2026 is a Monday.
    private val today = LocalDate.of(2026, 11, 30).toEpochDay()

    @Test
    fun `last days always returns seven bars ending today`() {
        val bars = StatsCalculator.lastDays(emptyList(), today, days = 7, locale = Locale.ENGLISH)

        assertEquals(7, bars.size)
        assertEquals(today - 6, bars.first().epochDay)
        assertEquals(today, bars.last().epochDay)
        assertEquals("Mon", bars.last().label)
    }

    @Test
    fun `days without reviews are filled with zero`() {
        val stats = listOf(
            DailyStat(epochDay = today - 2, total = 8, correct = 6),
            DailyStat(epochDay = today, total = 4, correct = 4),
        )

        val bars = StatsCalculator.lastDays(stats, today, days = 7, locale = Locale.ENGLISH)

        assertEquals(listOf(0, 0, 0, 0, 8, 0, 4), bars.map { it.total })
        assertEquals(6, bars[4].correct)
    }

    @Test
    fun `stats older than the window are left out`() {
        val stats = listOf(DailyStat(epochDay = today - 30, total = 50, correct = 50))

        val bars = StatsCalculator.lastDays(stats, today, days = 7, locale = Locale.ENGLISH)

        assertEquals(0, bars.sumOf { it.total })
    }

    @Test
    fun `accuracy is null before any reviews`() {
        assertNull(StatsCalculator.accuracyPercent(correct = 0, total = 0))
    }

    @Test
    fun `accuracy is a whole percentage`() {
        assertEquals(75, StatsCalculator.accuracyPercent(correct = 3, total = 4))
        assertEquals(33, StatsCalculator.accuracyPercent(correct = 1, total = 3))
        assertEquals(100, StatsCalculator.accuracyPercent(correct = 5, total = 5))
    }
}
