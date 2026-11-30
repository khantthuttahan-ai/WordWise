package com.example.wordwise.domain

import java.time.LocalDate
import javax.inject.Inject

// ===== Spaced repetition =====

/** How well the learner remembered a card during a review. */
enum class Rating { FORGOT, ALMOST, GOT_IT }

/** Where a card goes after a review: its new Leitner box and the day it is due again. */
data class ScheduleResult(val box: Int, val dueEpochDay: Long)

/**
 * A simple Leitner-box spaced repetition scheduler.
 *
 * Each card sits in a box from 0 (new or forgotten) to [MAX_BOX] (well known).
 * Remembering a card moves it up one box, and higher boxes wait longer before
 * the next review. Forgetting a card sends it back to box 0.
 *
 * This is plain Kotlin with no Android code, so it is easy to unit test.
 */
object SpacedRepetition {

    /** Days to wait before the next review, indexed by box number. */
    val INTERVAL_DAYS = listOf(1, 2, 4, 7, 14, 30)

    const val MAX_BOX = 5

    /** A card counts as "learned" once it reaches this box. */
    const val LEARNED_BOX = 3

    fun schedule(currentBox: Int, rating: Rating, todayEpochDay: Long): ScheduleResult {
        val safeBox = currentBox.coerceIn(0, MAX_BOX)
        val newBox = when (rating) {
            Rating.FORGOT -> 0
            Rating.ALMOST -> safeBox
            Rating.GOT_IT -> (safeBox + 1).coerceAtMost(MAX_BOX)
        }
        return ScheduleResult(
            box = newBox,
            dueEpochDay = todayEpochDay + INTERVAL_DAYS[newBox],
        )
    }
}

// ===== Kind streaks =====

/**
 * Works out a "kind" learning streak.
 *
 * Strict streaks punish a single missed day, which pushes people to open the
 * app out of guilt. Here a learner can skip up to [ALLOWED_REST_DAYS] day(s)
 * in a row and still keep their streak.
 */
object StreakCalculator {

    /** How many days in a row can be skipped without breaking the streak. */
    const val ALLOWED_REST_DAYS = 1

    /**
     * Returns the current streak, counted in days with at least one review.
     *
     * @param reviewDays epoch days on which the learner reviewed at least one card
     * @param today today's epoch day
     */
    fun currentStreak(reviewDays: Collection<Long>, today: Long): Int {
        val days = reviewDays.filter { it <= today }.distinct().sortedDescending()
        if (days.isEmpty()) return 0

        // Days missed since the last review. Today isn't over yet, so it doesn't count as missed.
        val missedSinceLastReview = today - days.first() - 1
        if (missedSinceLastReview > ALLOWED_REST_DAYS) return 0

        var streak = 1
        for (i in 1 until days.size) {
            val missed = days[i - 1] - days[i] - 1
            if (missed > ALLOWED_REST_DAYS) break
            streak++
        }
        return streak
    }

    /** Returns the longest streak ever reached, using the same rest-day rule. */
    fun longestStreak(reviewDays: Collection<Long>): Int {
        val days = reviewDays.distinct().sorted()
        if (days.isEmpty()) return 0

        var longest = 1
        var current = 1
        for (i in 1 until days.size) {
            val missed = days[i] - days[i - 1] - 1
            current = if (missed <= ALLOWED_REST_DAYS) current + 1 else 1
            longest = maxOf(longest, current)
        }
        return longest
    }
}

// ===== Starter words =====

/** A small starter deck of useful academic words, so new learners can begin straight away. */
object StarterWords {
    val ACADEMIC = listOf(
        "evidence", "hypothesis", "evaluate", "significant", "concept",
        "derive", "interpret", "framework", "assess", "context",
    )
}

// ===== Today =====

/**
 * Gives today's date as an epoch day (the number of days since 1 January 1970).
 * Hiding the clock behind an interface lets unit tests choose any "today".
 */
fun interface TodayProvider {
    fun today(): Long
}

/** The real implementation, using the phone's clock and time zone. */
class SystemTodayProvider @Inject constructor() : TodayProvider {
    override fun today(): Long = LocalDate.now().toEpochDay()
}
