package com.mayank.eyesinteractive.service

import android.app.Notification
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.palette.graphics.Palette
import com.mayank.eyesinteractive.island.IslandInteractionHandler
import com.mayank.eyesinteractive.island.IslandMode
import com.mayank.eyesinteractive.island.IslandState
import com.mayank.eyesinteractive.island.IslandStateController

/**
 * Bridges system notifications and active [MediaController] sessions into the
 * Dynamic Island state machine, extracting album-art colors with [Palette] and
 * exposing live playback transport controls.
 */
class IslandNotificationListener : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeMediaController: MediaController? = null

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindController(controllers?.firstOrNull())
    }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishCurrentMedia()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishCurrentMedia()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        val component = ComponentName(this, IslandNotificationListener::class.java)
        runCatching {
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionListener, component)
            bindController(mediaSessionManager?.getActiveSessions(component)?.firstOrNull())
        }
        registerExternalControls()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionListener) }
        activeMediaController?.unregisterCallback(mediaCallback)
        activeMediaController = null
        IslandStateController.externalHandler = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification
        val extras = notification.extras

        if (notification.category == Notification.CATEGORY_CALL) {
            val caller = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().ifBlank { "Incoming Call" }
            val sub = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().ifBlank { sbn.packageName }
            IslandStateController.publishPersistentState(
                IslandState.Call(callerName = caller, subtitle = sub, isIncoming = true),
                targetMode = IslandMode.EXPANDED
            )
            return
        }

        if (notification.category == Notification.CATEGORY_ALARM || extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)) {
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().ifBlank { "Timer" }
            val baseWhen = notification.`when`
            val remaining = (baseWhen - System.currentTimeMillis()).coerceAtLeast(0L)
            IslandStateController.publishPersistentState(
                IslandState.Timer(
                    label = title,
                    remainingMs = if (remaining > 0L) remaining else 60_000L,
                    totalMs = if (remaining > 0L) remaining else 60_000L,
                    isStopwatch = remaining == 0L,
                    isRunning = true
                ),
                targetMode = IslandMode.COMPACT
            )
            return
        }

        if (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val appLabel = runCatching {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(sbn.packageName)

        IslandStateController.publishTransientState(
            IslandState.NotificationAlert(
                title = title.ifBlank { appLabel },
                body = body,
                appName = appLabel,
                packageName = sbn.packageName
            ),
            targetMode = IslandMode.EXPANDED,
            durationMs = 4_000L
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        val current = IslandStateController.state.value
        if (current is IslandState.Call && sbn.notification.category == Notification.CATEGORY_CALL) {
            IslandStateController.dismissToIdle()
        }
    }

    private fun bindController(controller: MediaController?) {
        if (activeMediaController?.sessionToken == controller?.sessionToken) return
        activeMediaController?.unregisterCallback(mediaCallback)
        activeMediaController = controller
        controller?.registerCallback(mediaCallback)
        if (controller != null) publishCurrentMedia()
    }

    private fun publishCurrentMedia() {
        val controller = activeMediaController ?: return
        val metadata = controller.metadata ?: return
        val playback = controller.playbackState

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: controller.packageName
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(1_000L)
        val position = (playback?.position ?: 0L).coerceIn(0L, duration)
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING
        val art: Bitmap? = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)

        val (primaryColor, secondaryColor) = extractPaletteColors(art)
        IslandStateController.publishPersistentState(
            IslandState.Music(
                title = title,
                artist = artist,
                packageName = controller.packageName,
                isPlaying = isPlaying,
                progressMs = position,
                durationMs = duration,
                accentColorArgb = primaryColor,
                secondaryColorArgb = secondaryColor,
                albumArt = art
            ),
            targetMode = IslandMode.COMPACT
        )
    }

    private fun extractPaletteColors(bitmap: Bitmap?): Pair<Int, Int> {
        if (bitmap == null) return 0xFF0A84FF.toInt() to 0xFF5E5CE6.toInt()
        val palette = Palette.from(bitmap).generate()
        val primary = palette.getVibrantColor(palette.getDominantColor(0xFF0A84FF.toInt()))
        val secondary = palette.getLightVibrantColor(palette.getMutedColor(0xFF5E5CE6.toInt()))
        return primary to secondary
    }

    private fun registerExternalControls() {
        IslandStateController.externalHandler = object : IslandInteractionHandler {
            override fun onPlayPause() {
                val controller = activeMediaController ?: return
                val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                if (playing) controller.transportControls.pause() else controller.transportControls.play()
            }

            override fun onNextTrack() {
                activeMediaController?.transportControls?.skipToNext()
            }

            override fun onPreviousTrack() {
                activeMediaController?.transportControls?.skipToPrevious()
            }

            override fun onSeekTo(positionMs: Long) {
                activeMediaController?.transportControls?.seekTo(positionMs)
            }

            override fun onToggleTimer() = Unit
            override fun onResetTimer() = Unit
            override fun onAcceptCall() = Unit
            override fun onDeclineCall() = Unit
            override fun onToggleMute() = Unit
            override fun onToggleSpeaker() = Unit

            override fun onCopyClipboard(text: String) {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("EyesInteractive", text))
            }

            override fun onDismiss() = Unit
        }
    }
}
