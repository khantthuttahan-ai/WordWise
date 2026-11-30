package com.example.wordwise.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.wordwise.MainActivity
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.domain.TodayProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

// ===== Notification =====

/** Creates the reminder notification channel and shows the daily reminder. */
object ReminderNotifications {

    const val CHANNEL_ID = "study_reminders"
    private const val NOTIFICATION_ID = 1001

    /** Reminders get their own channel, so users can mute just this in system settings. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Study reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "One gentle reminder a day, at the time you choose."
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** True if the app is allowed to post notifications (Android 13+ asks the user). */
    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Checked by canPostNotifications() first.
    fun showReminder(context: Context) {
        if (!canPostNotifications(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        // Friendly wording on purpose: no guilt, no "your streak is dying!"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("A few words today?")
            .setContentText("Your cards are ready whenever you are. A rest day won't break your streak.")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

// ===== Daily worker =====

/**
 * Runs once a day, scheduled by WorkManager. It only shows a reminder when the
 * learner has words but hasn't reviewed anything yet today, so there is never
 * more than one nudge a day.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    /** Lets this worker get objects from Hilt without extra libraries. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReminderWorkerEntryPoint {
        fun wordRepository(): WordRepository
        fun todayProvider(): TodayProvider
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            ReminderWorkerEntryPoint::class.java,
        )
        val repository = entryPoint.wordRepository()
        val today = entryPoint.todayProvider().today()

        val reviewedToday = repository.observeReviewsOn(today).first()
        val hasWords = repository.observeWordCount().first() > 0

        if (hasWords && reviewedToday == 0) {
            ReminderNotifications.showReminder(applicationContext)
        }
        return Result.success()
    }
}

// ===== Scheduler =====

/** Schedules or cancels the optional daily reminder. */
interface ReminderScheduler {
    fun schedule(hour: Int)
    fun cancel()
}

class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {

    override fun schedule(hour: Int) {
        // Wait until the next time the clock reaches the chosen hour.
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delayMinutes = Duration.between(now, next).toMinutes()

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request,
        )
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "daily_study_reminder"
    }
}
