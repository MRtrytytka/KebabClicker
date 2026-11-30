package com.kebabclicker.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kebabclicker.app.MainActivity
import com.kebabclicker.app.R
import com.kebabclicker.app.data.Settings
import com.kebabclicker.app.model.AchievementDef
import com.kebabclicker.app.ui.components.formatNumber
import java.util.Locale

object GameNotificationManager {
    const val CH_INACTIVITY = "kebab_inactivity"
    const val CH_EVENTS = "kebab_events"
    const val CH_ACHIEVEMENTS = "kebab_achievements"
    const val CH_REWARDS = "kebab_rewards"
    const val CH_UPDATES = "kebab_updates"

    const val ID_INACTIVITY = 1001
    const val ID_EVENT = 1002
    const val ID_REWARD = 1003
    const val ID_UPDATE = 1004
    const val ID_ACHIEVEMENT_BASE = 2000

    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun localizedResources(context: Context, language: String): Resources {
        val locale = Locale(if (language == "pl") "pl" else "en")
        val cfg = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return context.createConfigurationContext(cfg).resources
    }

    fun ensureChannels(context: Context, language: String = "en") {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val res = localizedResources(context, language)
        val channels = listOf(
            NotificationChannel(CH_INACTIVITY, res.getString(R.string.notif_ch_inactivity_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = res.getString(R.string.notif_ch_inactivity_desc)
            },
            NotificationChannel(CH_EVENTS, res.getString(R.string.notif_ch_events_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = res.getString(R.string.notif_ch_events_desc)
            },
            NotificationChannel(CH_ACHIEVEMENTS, res.getString(R.string.notif_ch_achievements_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = res.getString(R.string.notif_ch_achievements_desc)
            },
            NotificationChannel(CH_REWARDS, res.getString(R.string.notif_ch_rewards_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = res.getString(R.string.notif_ch_rewards_desc)
            },
            NotificationChannel(CH_UPDATES, res.getString(R.string.notif_ch_updates_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = res.getString(R.string.notif_ch_updates_desc)
            },
        )
        mgr.createNotificationChannels(channels)
    }

    private fun launchIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun post(context: Context, channelId: String, id: Int, title: String, body: String, language: String) {
        if (!hasPermission(context)) return
        ensureChannels(context, language)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_kebab)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(launchIntent(context))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    fun showInactivity(context: Context, settings: Settings) {
        if (!settings.notificationsEnabled || !settings.notifyInactivity) return
        val res = localizedResources(context, settings.language)
        post(
            context, CH_INACTIVITY, ID_INACTIVITY,
            res.getString(R.string.notif_inactivity_title),
            res.getString(R.string.notif_inactivity_body),
            settings.language,
        )
    }

    fun clearInactivity(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(ID_INACTIVITY) }
    }

    fun showEventCandidate(context: Context, settings: Settings, candidate: EventNotifCandidate) {
        if (!settings.notificationsEnabled || !settings.notifyEvents) return
        val res = localizedResources(context, settings.language)
        val def = candidate.window.def
        val (title, body) = when (candidate) {
            is EventNotifCandidate.EventStarted -> {
                if (def.isChristmas) {
                    res.getString(R.string.notif_xmas_start_title) to res.getString(R.string.notif_xmas_start_body)
                } else {
                    res.getString(R.string.notif_event_start_title, def.emoji, res.getString(def.nameRes)) to
                        res.getString(R.string.notif_event_start_body)
                }
            }
            is EventNotifCandidate.EventEndingSoon -> {
                res.getString(R.string.notif_event_ending_title, def.emoji, res.getString(def.nameRes)) to
                    res.getString(R.string.notif_event_ending_body)
            }
        }
        post(context, CH_EVENTS, ID_EVENT, title, body, settings.language)
    }

    fun showRewardCandidate(context: Context, settings: Settings, candidate: RewardNotifCandidate) {
        if (!settings.notificationsEnabled || !settings.notifyRewards) return
        val res = localizedResources(context, settings.language)
        val body = when (candidate) {
            is RewardNotifCandidate.ChristmasDailyGift -> res.getString(R.string.notif_reward_body_xmas_daily)
            is RewardNotifCandidate.EventChallengeReady -> res.getString(R.string.notif_reward_body_challenge)
        }
        post(context, CH_REWARDS, ID_REWARD, res.getString(R.string.notif_reward_title), body, settings.language)
    }

    fun showAchievement(context: Context, settings: Settings, achievement: AchievementDef) {
        if (!settings.notificationsEnabled || !settings.notifyAchievements) return
        val res = localizedResources(context, settings.language)
        val title = res.getString(R.string.notif_achievement_title)
        val body = res.getString(
            R.string.notif_achievement_body,
            achievement.emoji,
            res.getString(achievement.nameRes),
            formatNumber(achievement.reward),
        )
        post(context, CH_ACHIEVEMENTS, ID_ACHIEVEMENT_BASE + achievement.id.hashCode(), title, body, settings.language)
    }

    fun showUpdateNotice(context: Context, settings: Settings) {
        if (!settings.notificationsEnabled || !settings.notifyUpdates) return
        val res = localizedResources(context, settings.language)
        post(
            context, CH_UPDATES, ID_UPDATE,
            res.getString(R.string.notif_update_title),
            res.getString(R.string.notif_update_body),
            settings.language,
        )
    }
}
