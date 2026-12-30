package com.an0obis.magicduel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import com.an0obis.magicduel.game.DailyCalendar
import com.an0obis.magicduel.game.Economy
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/**
 * The reminder of the duel of the day, for players who asked for it ("Remind me" on its card, or Options): one
 * notification on the day after the last visit, about the time they played ([at]), and then none until they
 * have been back. The phone's job scheduler wakes it; nothing goes through a server.
 *
 * The activity plans it when the game goes out of sight and calls it off when the game comes back.
 */
object Reminder {
    private const val JOB = 1
    private const val TRY_OUT_JOB = 2
    private const val NOTE = 1
    private const val CHANNEL = "duel_of_the_day"

    /** Set on the intent of a tapped reminder: the game opens the duel of the day's card. */
    const val OPEN_DAILY = "openDaily"

    /** The hours a reminder may come in: nobody is woken by it. */
    private val EARLIEST: LocalTime = LocalTime.of(10, 0)
    private val LATEST: LocalTime = LocalTime.of(20, 30)

    /** When to remind a player who leaves the game at [now]: tomorrow about the same time, but by day. */
    fun at(now: LocalDateTime): LocalDateTime =
        now.toLocalDate().plusDays(1).atTime(now.toLocalTime().coerceIn(EARLIEST, LATEST))

    /** Whether the phone lets the game show notifications. */
    fun allowed(context: Context): Boolean = notes(context).areNotificationsEnabled()

    fun plan(context: Context, now: LocalDateTime = LocalDateTime.now()) {
        plan(context, JOB, Duration.between(now, at(now)), Duration.ofHours(1))
        // A try-out build (app/build.gradle.kts) also shows it after a minute.
        if (BuildConfig.TRY_OUT) plan(context, TRY_OUT_JOB, Duration.ofMinutes(1), Duration.ofSeconds(20))
    }

    private fun plan(context: Context, job: Int, wait: Duration, window: Duration) {
        jobs(context).schedule(
            JobInfo.Builder(job, ComponentName(context, ReminderService::class.java))
                .setMinimumLatency(wait.toMillis())
                .setOverrideDeadline((wait + window).toMillis())
                .setPersisted(true) // also after the phone was restarted
                .build()
        )
    }

    /** Calls off the planned reminder and clears one that is showing. */
    fun callOff(context: Context) {
        jobs(context).cancel(JOB)
        jobs(context).cancel(TRY_OUT_JOB)
        notes(context).cancel(NOTE)
    }

    /** Shows the reminder: whose day it is, in the language chosen in the game. */
    internal fun show(context: Context) {
        val language = context.getSharedPreferences("magic_duel", Context.MODE_PRIVATE).getString("language", null)
        val config = Configuration(context.resources.configuration).apply { if (language != null) setLocale(Locale(language)) }
        val str = context.createConfigurationContext(config).resources
        val title = str.getString(R.string.day_title)
        val notes = notes(context)
        notes.createNotificationChannel(NotificationChannel(CHANNEL, title, NotificationManager.IMPORTANCE_DEFAULT))
        val mage = DailyCalendar.mage(LocalDate.now().toEpochDay())
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(OPEN_DAILY, true)
        val text = str.getString(R.string.remind_text_fmt, str.getStringArray(R.array.daily_names)[mage.ordinal], Economy.DUEL_REWARD)
        notes.notify(
            NOTE,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_reminder)
                .setColor(0xFF6FE8FF.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun jobs(context: Context) = context.getSystemService(JobScheduler::class.java)
    private fun notes(context: Context) = context.getSystemService(NotificationManager::class.java)
}

/** Runs when the time planned by [Reminder.plan] has come. */
class ReminderService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        Reminder.show(this)
        return false // done
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
