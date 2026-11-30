package com.example.wordwise

import android.app.Application
import com.example.wordwise.reminders.ReminderNotifications
import dagger.hilt.android.HiltAndroidApp

/** Starting point of the app. @HiltAndroidApp sets up dependency injection. */
@HiltAndroidApp
class WordWiseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.createChannel(this)
    }
}
