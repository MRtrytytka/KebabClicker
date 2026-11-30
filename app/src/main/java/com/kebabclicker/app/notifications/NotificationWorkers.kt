package com.kebabclicker.app.notifications

import android.content.Context
import androidx.work.*
import com.kebabclicker.app.KebabApp
import com.kebabclicker.app.data.Settings
import com.kebabclicker.app.game.EventManager
import com.kebabclicker.app.model.GameState
import java.util.concurrent.TimeUnit

class InactivityReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? KebabApp ?: return Result.success()
        val repo = app.repository
        val settings = repo.loadSettingsSnapshot()
        if (!settings.notificationsEnabled) return Result.success()

        val meta = repo.readNotificationMeta()
        val now = System.currentTimeMillis()

        if (NotificationDecision.shouldSendInactivity(settings, meta, now)) {
            if (GameNotificationManager.hasPermission(applicationContext)) {
                GameNotificationManager.showInactivity(applicationContext, settings)
                repo.markInactivityNotified(meta.lastPlayedAtMs)
            }
        }

        // Also opportunistically check event/reward state while awake
        BackgroundNotificationEvaluator.evaluateEventsAndRewards(applicationContext, app, settings)
        return Result.success()
    }
}

class EventCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? KebabApp ?: return Result.success()
        val repo = app.repository
        val settings = repo.loadSettingsSnapshot()
        if (!settings.notificationsEnabled) return Result.success()

        val meta = repo.readNotificationMeta()
        val now = System.currentTimeMillis()
        if (NotificationDecision.shouldSendInactivity(settings, meta, now)) {
            if (GameNotificationManager.hasPermission(applicationContext)) {
                GameNotificationManager.showInactivity(applicationContext, settings)
                repo.markInactivityNotified(meta.lastPlayedAtMs)
            }
        }

        BackgroundNotificationEvaluator.evaluateEventsAndRewards(applicationContext, app, settings)
        return Result.success()
    }
}

object BackgroundNotificationEvaluator {
    suspend fun evaluateEventsAndRewards(context: Context, app: KebabApp, settings: Settings) {
        if (!settings.notificationsEnabled || !GameNotificationManager.hasPermission(context)) return
        val repo = app.repository
        val meta = repo.readNotificationMeta()
        val now = System.currentTimeMillis()
        val snapshot = EventManager.evaluate(now)
        val state = repo.load() ?: GameState()

        NotificationDecision.pendingEventNotification(settings, meta, snapshot)?.let { candidate ->
            GameNotificationManager.showEventCandidate(context, settings, candidate)
            repo.markNotifiedKey(candidate.key)
        }

        val updatedMeta = repo.readNotificationMeta()
        NotificationDecision.pendingRewardNotification(settings, updatedMeta, state, snapshot)?.let { reward ->
            GameNotificationManager.showRewardCandidate(context, settings, reward)
            repo.markNotifiedKey(reward.key)
        }
    }
}

object NotificationScheduler {
    private const val WORK_INACTIVITY = "kebab_inactivity_reminder"
    private const val WORK_EVENT_MONITOR = "kebab_event_monitor"

    fun scheduleInactivityReminder(context: Context, settings: Settings, delayMs: Long = INACTIVITY_THRESHOLD_MS) {
        val wm = WorkManager.getInstance(context)
        if (!settings.notificationsEnabled || !settings.notifyInactivity) {
            wm.cancelUniqueWork(WORK_INACTIVITY)
            return
        }
        val request = OneTimeWorkRequestBuilder<InactivityReminderWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(1000L), TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniqueWork(WORK_INACTIVITY, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelInactivityReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_INACTIVITY)
    }

    fun syncPeriodicMonitor(context: Context, settings: Settings) {
        val wm = WorkManager.getInstance(context)
        val needsMonitor = settings.notificationsEnabled &&
            (settings.notifyEvents || settings.notifyRewards || settings.notifyInactivity)
        if (!needsMonitor) {
            wm.cancelUniqueWork(WORK_EVENT_MONITOR)
            wm.cancelUniqueWork(WORK_INACTIVITY)
            return
        }
        val periodic = PeriodicWorkRequestBuilder<EventCheckWorker>(6, TimeUnit.HOURS).build()
        wm.enqueueUniquePeriodicWork(WORK_EVENT_MONITOR, ExistingPeriodicWorkPolicy.KEEP, periodic)
    }
}
