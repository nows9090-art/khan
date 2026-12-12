package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.AppikdiaApplication
import com.example.MainActivity
import com.example.R
import com.example.utils.PersianDateUtils
import com.example.utils.PersianNumberUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_FOCUS = "appikdia_focus_channel"
    const val CHANNEL_COACH = "appikdia_coach_channel"
    const val NOTIFICATION_ID_FOCUS = 1001
    const val NOTIFICATION_ID_FOCUS_DONE = 1002

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val focusChannel = NotificationChannel(
            CHANNEL_FOCUS,
            context.getString(R.string.notification_channel_focus_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_focus_desc)
            setShowBadge(false)
        }
        val coachChannel = NotificationChannel(
            CHANNEL_COACH,
            context.getString(R.string.notification_channel_coach_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_coach_desc)
        }
        manager.createNotificationChannel(focusChannel)
        manager.createNotificationChannel(coachChannel)
    }

    fun showFocusCompletedNotification(context: Context, title: String, minutes: Int) {
        ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_COACH)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("جلسه تمرکز تکمیل شد")
            .setContentText("آفرین! «$title» به مدت ${PersianNumberUtils.formatInt(minutes)} دقیقه با موفقیت به پایان رسید.")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID_FOCUS_DONE, notification) }
    }
}

class FocusTimerForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.ensureChannels(this)

        when (intent?.action) {
            ACTION_STOP -> {
                timerJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START, null -> {
                val sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, -1L) ?: -1L
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "حالت تمرکز اپیکدیا"
                val endMillis = intent?.getLongExtra(EXTRA_END_MILLIS, 0L) ?: 0L

                if (endMillis <= System.currentTimeMillis()) {
                    scope.launch(Dispatchers.IO) {
                        val app = applicationContext as? AppikdiaApplication
                        val active = app?.focusSessionManager?.getActiveSession()
                        if (active != null) {
                            startCountdownLoop(active.id, active.title, active.endTimeMillis)
                        } else {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                } else {
                    startCountdownLoop(sessionId, title, endMillis)
                }
            }
        }
        return START_STICKY
    }

    private fun startCountdownLoop(sessionId: Long, title: String, endMillis: Long) {
        timerJob?.cancel()
        startForeground(
            NotificationHelper.NOTIFICATION_ID_FOCUS,
            buildOngoingNotification(title, endMillis - System.currentTimeMillis()),
        )

        timerJob = scope.launch {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            while (true) {
                val remaining = endMillis - System.currentTimeMillis()
                if (remaining <= 0L) {
                    val app = applicationContext as? AppikdiaApplication
                    val completedMinutes = app?.let {
                        val session = it.database.focusSessionDao().getLatestUnfinished()
                        it.focusSessionManager.completeIfExpired()
                        session?.targetDurationMinutes ?: 25
                    } ?: 25
                    NotificationHelper.showFocusCompletedNotification(this@FocusTimerForegroundService, title, completedMinutes)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                manager?.notify(
                    NotificationHelper.NOTIFICATION_ID_FOCUS,
                    buildOngoingNotification(title, remaining),
                )
                delay(1000L)
            }
        }
    }

    private fun buildOngoingNotification(title: String, remainingMillis: Long) =
        NotificationCompat.Builder(this, NotificationHelper.CHANNEL_FOCUS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$title فعال است")
            .setContentText("زمان باقی‌مانده: ${PersianDateUtils.formatTimeRemaining(remainingMillis)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    1,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()

    override fun onDestroy() {
        timerJob?.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.START_FOCUS"
        const val ACTION_STOP = "com.example.action.STOP_FOCUS"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_END_MILLIS = "extra_end_millis"
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            val app = context.applicationContext as? AppikdiaApplication
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app?.focusSessionManager?.restoreAfterBoot()
                    app?.commitmentLockManager?.getActiveLock()
                    HabitAnalysisWorker.schedule(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class HabitAnalysisWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AppikdiaApplication ?: return Result.success()
        runCatching {
            app.repository.syncUsageAndAnalyzeHabits()
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "appikdia_periodic_habit_analysis"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<HabitAnalysisWorker>(2, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
