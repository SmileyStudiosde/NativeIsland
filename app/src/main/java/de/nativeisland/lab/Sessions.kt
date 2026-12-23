package de.nativeisland.lab

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.*
import android.media.session.PlaybackState.*
import android.os.*
import android.service.notification.NotificationListenerService
import kotlin.math.max

// No posted-notification callbacks. Android grants session access to an enabled listener.
class SessionAccess : NotificationListenerService() {
    companion object { var changed: (() -> Unit)? = null }
    override fun onListenerConnected() { changed?.invoke() }
    override fun onListenerDisconnected() { changed?.invoke() }
}

data class Song(val title: String, val artist: String, val playing: Boolean, val art: Bitmap?,
                val accent: Int, val token: MediaSession.Token, val actions: Long, val source: String)

internal fun accentFor(bitmap: Bitmap?): Int {
    if (bitmap == null) return 0xffb1f3ce.toInt()
    val hsv = FloatArray(3)
    var best = 0f
    var result = 0xffb1f3ce.toInt()
    for (x in 0..11) for (y in 0..11) {
        val pixel = bitmap.getPixel(bitmap.width*x/12, bitmap.height*y/12)
        Color.colorToHSV(pixel, hsv)
        val score = hsv[1]*hsv[2]*Color.alpha(pixel)
        if (score > best) {
            best = score
            hsv[1] = hsv[1].coerceIn(.22f,.48f)
            hsv[2] = 1f
            result = Color.HSVToColor(hsv)
        }
    }
    return result
}

internal fun priority(state: Int, pkg: String): Int {
    val rank = when (state) {
        STATE_PLAYING -> 6
        STATE_BUFFERING, STATE_CONNECTING -> 4
        STATE_PAUSED -> 2
        else -> return 0
    }
    return rank + if (pkg == "com.spotify.music") 1 else 0
}

class Sessions(context: Context, private val output: (Boolean, Song?) -> Unit) {
    private val app = context.applicationContext
    private val component = ComponentName(app, SessionAccess::class.java)
    private val manager = app.getSystemService(MediaSessionManager::class.java)!!
    private val notifications = app.getSystemService(NotificationManager::class.java)!!
    private val main = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("LabMedia").apply { start() }
    private val io = Handler(thread.looper)
    @Volatile private var generation = 0
    private var controllers = emptyList<MediaController>()
    private var selected: MediaController? = null
    private var cached: MediaMetadata? = null
    private var image: Bitmap? = null
    private var tint = accentFor(null)
    private var epoch = 0
    private var observer: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var callback: MediaController.Callback? = null

    private fun allowed() = notifications.isNotificationListenerAccessGranted(component)
    private fun send(access: Boolean, song: Song?) {
        val id = epoch
        main.post { if (id == generation) output(access, song) }
    }
    private fun clear() {
        observer?.let { runCatching { manager.removeOnActiveSessionsChangedListener(it) } }
        observer = null
        callback?.let { cb -> controllers.forEach { runCatching { it.unregisterCallback(cb) } } }
        callback = null
        controllers = emptyList()
        selected = null
        cached = null
        image = null
        tint = accentFor(null)
    }
    fun resume() {
        val id = ++generation
        io.post {
            clear()
            epoch = id
            if (generation == id) subscribe()
        }
    }
    fun pause() {
        generation++
        io.post { clear() }
    }
    fun destroy() { pause(); thread.quitSafely() }

    private fun subscribe() {
        val id = epoch
        clear()
        try {
            if (!allowed()) return send(false, null)
            val listener = MediaSessionManager.OnActiveSessionsChangedListener {
                if (id == generation) subscribe()
            }
            observer = listener
            manager.addOnActiveSessionsChangedListener(listener, component, io)
            controllers = manager.getActiveSessions(component)
            val cb = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    if (generation == id) render(true)
                }
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    if (generation == id) render(false)
                }
                override fun onSessionDestroyed() {
                    if (generation == id) subscribe()
                }
            }
            callback = cb
            controllers.forEach { it.registerCallback(cb, io) }
            render(true)
        } catch (_: RuntimeException) { clear(); send(false, null) }
    }

    private fun render(metadataChanged: Boolean) {
        try {
            if (!allowed()) { clear(); return send(false, null) }
            val winner = controllers.mapNotNull { c ->
                val state = c.playbackState ?: return@mapNotNull null
                val rank = priority(state.state, c.packageName)
                if (rank == 0) null else Triple(c, state, rank)
            }.maxByOrNull { it.third }
            if (winner == null) {
                selected = null
                image = null
                cached = null
                return send(true, null)
            }
            val (c, state) = winner
            if (metadataChanged || c !== selected) {
                cached = c.metadata
                image = runCatching {
                    val raw = cached?.description?.iconBitmap ?: return@runCatching null
                    val scale = minOf(1f, 900f / max(raw.width,raw.height))
                    val scaled = Bitmap.createScaledBitmap(raw, max(1,(raw.width*scale).toInt()),
                        max(1,(raw.height*scale).toInt()), true)
                    if (scaled.config == Bitmap.Config.HARDWARE) scaled.copy(Bitmap.Config.ARGB_8888,false) else scaled
                }.getOrNull()
                tint = runCatching { accentFor(image) }.getOrDefault(accentFor(null))
            }
            selected = c
            val desc = cached?.description
            val title = cached?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: desc?.title?.toString() ?: "Ohne Titel"
            val artist = cached?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: desc?.subtitle?.toString() ?: "Unbekannt"
            send(true, Song(title.take(150),artist.take(150),state.state == STATE_PLAYING,
                image,tint,c.sessionToken,state.actions,if(c.packageName=="com.spotify.music") "Spotify" else "Medien"))
        } catch (_: RuntimeException) { selected = null; send(false, null) }
    }

    fun control(song: Song, direction: Int) {
        val id = generation
        io.post {
            try {
                val c = selected ?: return@post
                if (id != generation || c.sessionToken != song.token || !allowed()) return@post
                val state = c.playbackState ?: return@post
                val a = state.actions
                val remote = c.transportControls
                when {
                    direction < 0 && a and ACTION_SKIP_TO_PREVIOUS != 0L -> remote.skipToPrevious()
                    direction > 0 && a and ACTION_SKIP_TO_NEXT != 0L -> remote.skipToNext()
                    direction == 0 && state.state == STATE_PLAYING && a and (ACTION_PAUSE or ACTION_PLAY_PAUSE) != 0L -> remote.pause()
                    direction == 0 && state.state != STATE_PLAYING && a and (ACTION_PLAY or ACTION_PLAY_PAUSE) != 0L -> remote.play()
                }
            } catch (_: RuntimeException) { if (generation == id) render(true) }
        }
    }
}
