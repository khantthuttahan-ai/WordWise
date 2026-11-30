package com.example.wordwise.domain

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ===== Stats models =====

/** Number of reviews on one day, and how many were rated "Got it". Filled by a Room query. */
data class DailyStat(val epochDay: Long, val total: Int, val correct: Int)

/** A word and how many times the learner forgot it. Filled by a Room query. */
data class HardWord(val word: String, val misses: Int)

/** One bar in the "Last 7 days" chart on the Stats screen. */
data class DayBar(val epochDay: Long, val label: String, val total: Int, val correct: Int)

// ===== Stats calculations =====

/** Pure helper functions for the Stats screen, kept separate so they can be unit tested. */
object StatsCalculator {

    /**
     * Turns the days that have reviews into exactly [days] bars ending today.
     * Days without any reviews become bars with zero.
     */
    fun lastDays(
        stats: List<DailyStat>,
        today: Long,
        days: Int = 7,
        locale: Locale = Locale.getDefault(),
    ): List<DayBar> {
        val statsByDay = stats.associateBy { it.epochDay }
        return ((today - days + 1)..today).map { day ->
            val stat = statsByDay[day]
            DayBar(
                epochDay = day,
                label = LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                total = stat?.total ?: 0,
                correct = stat?.correct ?: 0,
            )
        }
    }

    /** Percentage of reviews rated "Got it", or null when there are no reviews yet. */
    fun accuracyPercent(correct: Int, total: Int): Int? =
        if (total <= 0) null else (correct * 100) / total
}
