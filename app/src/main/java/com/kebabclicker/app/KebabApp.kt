package com.kebabclicker.app

import android.app.Application
import com.kebabclicker.app.audio.GameAudio
import com.kebabclicker.app.data.GameRepository
import com.kebabclicker.app.notifications.GameNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class KebabApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val repository by lazy { GameRepository(this, appScope) }
    val audio by lazy { GameAudio(this) }

    override fun onCreate() {
        super.onCreate()
        GameNotificationManager.ensureChannels(this)
    }
}
