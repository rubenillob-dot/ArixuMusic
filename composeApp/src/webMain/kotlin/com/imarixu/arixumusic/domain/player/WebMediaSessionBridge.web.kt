package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.player.bindWebMediaSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob

actual fun bindPlatformMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
): PlatformMediaSessionBridge {
    val childJob = SupervisorJob(scope.coroutineContext[Job])
    val childScope = CoroutineScope(scope.coroutineContext + childJob)
    bindWebMediaSession(playerManager = playerManager, scope = childScope)
    return object : PlatformMediaSessionBridge {
        override fun dispose() {
            childJob.cancel()
        }
    }
}
