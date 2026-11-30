package com.example.wordwise.ui.navigation

import kotlinx.serialization.Serializable

/*
 * Type-safe navigation routes (Navigation Compose 2.8+).
 * Each screen is a @Serializable object or class instead of a plain string,
 * so the compiler catches typos and wrong argument types.
 */

@Serializable
object HomeRoute

@Serializable
object WordsRoute

@Serializable
object StatsRoute

@Serializable
object SettingsRoute

/** The review (activity) screen. [extraPractice] means optional practice beyond today's due cards. */
@Serializable
data class ReviewRoute(val extraPractice: Boolean = false)
