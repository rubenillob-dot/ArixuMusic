package com.imarixu.arixumusic.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Process
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommands
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.imarixu.arixumusic.MainActivity
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.player.ArixuMediaSessionTransportHub

/**
 * Servicio en primer plano basado en AndroidX Media3 para mantener la reproducción
 * en segundo plano y exponer automáticamente controles multimedia en la notificación
 * y en la pantalla de bloqueo.
 */
class ArixuPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Buffer afinado para streaming de audio MP3: arranque rápido (1.5 s) y menor huella en RAM
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                45_000, // maxBufferMs
                1_500,  // bufferForPlaybackMs
                3_000,  // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val sessionPlayer = ArixuSessionForwardingPlayer(player)

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setBitmapLoader(CacheBitmapLoader(DataSourceBitmapLoader.Builder(this).build()))
            .setCallback(ArixuSessionCallback())
            .build()
    }

    /**
     * Envoltorio oficial de Media3 que sincroniza los comandos externos de anterior/siguiente
     * (notificación, pantalla de bloqueo, auriculares Bluetooth, Android Auto) con [PlayerManager]
     * a través de [ArixuMediaSessionTransportHub], respetando aleatorio, repetición y umbral de reinicio.
     *
     * No produce bucles porque [AndroidAudioPlayerController] navega con `seekTo(index, 0L)` y
     * nunca invoca `seekToNext*` ni `seekToPrevious*`.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private class ArixuSessionForwardingPlayer(
        player: Player,
    ) : ForwardingPlayer(player) {

        override fun hasNextMediaItem(): Boolean =
            ArixuMediaSessionTransportHub.canSkipNext() ?: super.hasNextMediaItem()

        override fun hasPreviousMediaItem(): Boolean =
            ArixuMediaSessionTransportHub.canSkipPrevious() ?: super.hasPreviousMediaItem()

        override fun isCommandAvailable(command: Int): Boolean = when (command) {
            COMMAND_SEEK_TO_NEXT,
            COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            -> ArixuMediaSessionTransportHub.canSkipNext() ?: super.isCommandAvailable(command)

            COMMAND_SEEK_TO_PREVIOUS,
            COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            -> ArixuMediaSessionTransportHub.canSkipPrevious() ?: super.isCommandAvailable(command)

            else -> super.isCommandAvailable(command)
        }

        override fun getAvailableCommands(): Player.Commands {
            val base = super.getAvailableCommands()
            val canNext = ArixuMediaSessionTransportHub.canSkipNext()
            val canPrev = ArixuMediaSessionTransportHub.canSkipPrevious()
            if (canNext == null && canPrev == null) return base
            val builder = base.buildUpon()
            if (canNext == true) {
                builder.add(COMMAND_SEEK_TO_NEXT)
                builder.add(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            } else if (canNext == false) {
                builder.remove(COMMAND_SEEK_TO_NEXT)
                builder.remove(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            }
            if (canPrev == true) {
                builder.add(COMMAND_SEEK_TO_PREVIOUS)
                builder.add(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            } else if (canPrev == false) {
                builder.remove(COMMAND_SEEK_TO_PREVIOUS)
                builder.remove(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            }
            return builder.build()
        }

        override fun seekToNext() {
            if (!ArixuMediaSessionTransportHub.dispatchNext()) {
                super.seekToNext()
            }
        }

        override fun seekToNextMediaItem() {
            if (!ArixuMediaSessionTransportHub.dispatchNext()) {
                super.seekToNextMediaItem()
            }
        }

        override fun seekToPrevious() {
            if (!ArixuMediaSessionTransportHub.dispatchPrevious()) {
                super.seekToPrevious()
            }
        }

        override fun seekToPreviousMediaItem() {
            if (!ArixuMediaSessionTransportHub.dispatchPrevious()) {
                super.seekToPreviousMediaItem()
            }
        }
    }

    /**
     * Política estricta de acceso para `MediaSession`:
     * - Nuestra propia app (mismo UID/paquete) recibe control total de reproducción y cola.
     * - Controladores de sistema confiables (notificación multimedia, Bluetooth/SystemUI, Android Auto)
     *   reciben únicamente comandos de transporte y lectura (sin modificar ni inyectar URIs en la cola).
     * - Aplicaciones de terceros no confiables son rechazadas.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private inner class ArixuSessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val isOwnApp = controller.uid == Process.myUid() || controller.packageName == packageName
            if (isOwnApp) {
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
            }

            val isTrustedSystemController = session.isMediaNotificationController(controller) ||
                session.isAutoCompanionController(controller) ||
                controller.packageName in TRUSTED_SYSTEM_PACKAGES

            if (isTrustedSystemController) {
                val limitedPlayerCommands = Player.Commands.Builder()
                    .addAll(
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_STOP,
                        Player.COMMAND_SEEK_TO_NEXT,
                        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                        Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_GET_METADATA,
                        Player.COMMAND_GET_TIMELINE,
                    )
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(SessionCommands.EMPTY)
                    .setAvailablePlayerCommands(limitedPlayerCommands)
                    .build()
            }

            return MediaSession.ConnectionResult.reject()
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val validated = mediaItems.filter { item ->
                val uri = item.localConfiguration?.uri?.toString()
                    ?: item.requestMetadata.mediaUri?.toString()
                uri != null && UrlSecurityValidator.isValidMediaUrl(uri)
            }.toMutableList()
            return Futures.immediateFuture(validated)
        }
    }

    companion object {
        private val TRUSTED_SYSTEM_PACKAGES: Set<String> = setOf(
            "com.android.systemui",
            "com.android.bluetooth",
            "com.google.android.bluetooth",
            "com.google.android.projection.gearhead",
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
