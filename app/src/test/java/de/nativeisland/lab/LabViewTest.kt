package de.nativeisland.lab

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewConfiguration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], qualifiers = "w412dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LabViewTest {
    private fun findLab(v: View): LabView? {
        if (v is LabView) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findLab(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun render(root: View, name: String) {
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val directory = File(requireNotNull(System.getProperty("nativeisland.previewDir")))
        directory.mkdirs()
        File(directory, "$name.png").outputStream().use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue(bitmap.width > 0 && bitmap.height > 0)
    }

    private fun screen(block: (LabView, View) -> Unit) {
        val ctrl = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val root = ctrl.get().window.decorView
            shadowOf(Looper.getMainLooper()).idleFor(80, TimeUnit.MILLISECONDS)
            val view = requireNotNull(findLab(root))
            assertTrue(view.width > 0 && view.height > 0)
            block(view, root)
        } finally {
            ctrl.pause().stop().destroy()
        }
    }

    private fun touch(v: View, action: Int, x: Float, y: Float, ms: Long) {
        val e = MotionEvent.obtain(100L, 100L + ms, action, x, y, 0)
        v.dispatchTouchEvent(e)
        e.recycle()
    }

    @Test @Config(sdk = [31, 35], qualifiers = "w360dp-h720dp-xhdpi")
    fun earlierApiSmokeTest() = screen { v, root ->
        render(root, "API-" + android.os.Build.VERSION.SDK_INT)
        assertTrue(v.shape.w > 200 && v.shape.h > 140)
    }

    @Test fun controlsAndLiveTuning() = screen { v, root ->
        val main = shadowOf(Looper.getMainLooper())
        val d = v.resources.displayMetrics.density
        val initialHeight = v.height
        fun tap(x: Float, y: Float) {
            touch(root, MotionEvent.ACTION_DOWN, x, y, 0)
            touch(root, MotionEvent.ACTION_UP, x, y, 35)
            main.idleFor(200, TimeUnit.MILLISECONDS)
        }
        render(root, "Dashboard")
        tap(root.width * .17f, initialHeight + 83 * d)
        assertEquals(Profile.SMOOTH, v.tuning.profile)
        tap(root.width * .79f, initialHeight + 83 * d)
        assertEquals(Profile.EXTRA, v.tuning.profile)
        tap(root.width * .22f, initialHeight + 143 * d)
        render(root, "Regler")
        assertTrue(initialHeight > v.height)
        val before = v.tuning.stiffness
        tap(root.width * .80f, v.height + 178 * d)
        assertTrue(v.tuning.stiffness > before)
        tap(root.width * .72f, initialHeight + 142 * d)
        assertTrue(v.motion.closed)
    }

    @Test fun centeredCutoutReplacesEstimation() = screen { v, root ->
        val cutout = android.view.DisplayCutout.Builder()
            .setBoundingRectTop(android.graphics.Rect(v.width / 2 - 28, 54, v.width / 2 + 28, 138))
            .setSafeInsets(android.graphics.Insets.of(0, 138, 0, 0))
            .build()
        v.dispatchApplyWindowInsets(android.view.WindowInsets.Builder().setDisplayCutout(cutout).build())
        v.moveTo(true)
        v.motion.progress.finish()
        render(root, "Ausschnitt")
        assertEquals(87f, v.shape.y * v.resources.displayMetrics.density, .02f)
    }

    @Test fun playingSpotifyWinsTiesButNotAgainstPaused() {
        val active = android.media.session.PlaybackState.STATE_PLAYING
        val paused = android.media.session.PlaybackState.STATE_PAUSED
        assertTrue(priority(active,"com.spotify.music") > priority(active,"other"))
        assertTrue(priority(active,"other") > priority(paused,"com.spotify.music"))
        assertEquals(0, priority(android.media.session.PlaybackState.STATE_STOPPED,"com.spotify.music"))
    }

    @Test fun mediaControlsAndColor() = screen { v, root ->
        val session = android.media.session.MediaSession(v.context, "Test")
        try {
            val art = Bitmap.createBitmap(72,72,Bitmap.Config.ARGB_8888)
            art.eraseColor(android.graphics.Color.RED)
            val color = accentFor(art)
            assertTrue(android.graphics.Color.red(color) > android.graphics.Color.blue(color))
            val song = Song("Prüftitel", "Testband", true, art, color, session.sessionToken, -1L, "Spotify")
            v.bind(song)
            val taps = mutableListOf<Int>()
            v.command = { received, dir -> assertEquals(song, received); taps += dir }
            v.moveTo(true)
            v.motion.progress.finish()
            render(root,"Medien-Kompakt")
            val d = v.resources.displayMetrics.density
            val y = (v.shape.y + 217f)*d
            fun press(x:Float,py:Float) {
                touch(v, MotionEvent.ACTION_DOWN, x, py, 0)
                touch(v, MotionEvent.ACTION_UP, x, py, 40)
            }
            for(i in -1..1) press(v.width/2f+i*75f*d,y)
            assertEquals(listOf(-1,0,1),taps)
            v.motion.expansion.aim(1.0)
            v.motion.expansion.finish()
            render(root,"Medien-Details")
            press(v.width/2f,(v.shape.y+v.shape.h/2-34)*d)
            assertEquals(listOf(-1,0,1,0),taps)
            v.bind(null)
            assertFalse(v.playing)
        } finally { session.release() }
    }

    @Test fun playerGestureAndReverseTap() = screen { v, root ->
        render(root, "Player")
        val x = v.width * .5f
        val y = v.height * .76f
        touch(v, MotionEvent.ACTION_DOWN, x, y, 0)
        touch(v, MotionEvent.ACTION_MOVE, x, y - .25f * v.height, 60)
        assertTrue(v.motion.dragging)
        assertTrue(v.motion.progress.position in .1.. .85)
        render(root, "Geste")
        touch(v, MotionEvent.ACTION_UP, x, y - .34f * v.height, 100)
        assertTrue(v.motion.closed)
        v.motion.progress.finish()
        shadowOf(Looper.getMainLooper()).idleFor(32, TimeUnit.MILLISECONDS)
        render(root, "Island")
        val iy = v.shape.y * v.resources.displayMetrics.density
        touch(v, MotionEvent.ACTION_DOWN, x, iy, 0)
        touch(v, MotionEvent.ACTION_UP, x, iy, 60)
        assertFalse(v.motion.closed)
    }

    @Test fun cancelAndLongPress() = screen { v, root ->
        render(root, "Player")
        val x = v.width * .5f
        val y = v.height * .72f
        touch(v, MotionEvent.ACTION_DOWN, x, y, 0)
        touch(v, MotionEvent.ACTION_MOVE, x, y * .3f, 90)
        assertTrue(v.motion.dragging)
        touch(v, MotionEvent.ACTION_CANCEL, x, y * .3f, 100)
        assertFalse(v.motion.dragging)
        assertFalse(v.motion.closed)
        v.moveTo(true)
        v.motion.progress.finish()
        shadowOf(Looper.getMainLooper()).idleFor(64, TimeUnit.MILLISECONDS)
        render(root, "Island-Ruhe")
        val d = v.resources.displayMetrics.density
        val iy = v.shape.y * d
        assertTrue(iy > 0)
        touch(v, MotionEvent.ACTION_DOWN, x, iy, 0)
        shadowOf(Looper.getMainLooper()).idleFor(ViewConfiguration.getLongPressTimeout() + 40L, TimeUnit.MILLISECONDS)
        touch(v, MotionEvent.ACTION_UP, x, iy, 700)
        assertTrue(v.motion.expanded)
        v.motion.expansion.finish()
        shadowOf(Looper.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS)
        render(root, "Mini-Player")
        val playY = (v.shape.y + v.shape.h / 2f - 34f) * d
        touch(v, MotionEvent.ACTION_DOWN, x, playY, 0)
        touch(v, MotionEvent.ACTION_UP, x, playY, 60)
        assertFalse(v.playing)
    }

    @Test @Config(qualifiers = "w892dp-h412dp-land-xhdpi")
    fun landscapeLaunch() = screen { v, root ->
        render(root, "Querformat")
        assertTrue(v.shape.w > 100 && v.shape.h > 100)
    }

    @Test @Config(qualifiers = "w412dp-h892dp-xhdpi")
    fun choreographedRoundTrip() = screen { v, root ->
        // Fixed-step rendering is for repeatable visual inspection, never for FPS claims.
        v.running = false
        val movie = java.lang.Boolean.getBoolean("nativeisland.movie")
        val dir = File(requireNotNull(System.getProperty("nativeisland.previewDir")), "frames")
        if (movie) dir.mkdirs()
        val frame = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        val main = shadowOf(Looper.getMainLooper())
        root.draw(canvas)
        for (i in 0 until 414) {
            when (i) {
                36 -> v.motion.beginDrag()
                in 37..62 -> {
                    val u = (i - 36) / 26.0
                    v.motion.progress.drag(.55 * u * u)
                }
                63 -> {
                    v.motion.release(2.55, v.tuning, false)
                    v.moveTo(true)
                }
                117 -> v.motion.expansion.aim(1.0)
                179 -> v.motion.expansion.aim(0.0)
                218 -> v.moveTo(false)
                285 -> v.moveTo(true)
                351 -> v.moveTo(false)
            }
            v.advance(1.0 / 60)
            if (movie || i % 15 == 0) {
                v.invalidate()
                main.idleFor(if (i % 3 == 0) 16 else 17, TimeUnit.MILLISECONDS)
                root.draw(canvas)
                assertTrue(v.shape.w > 0 && v.shape.h > 0)
                if (movie) File(dir, "frame%04d.png".format(i)).outputStream().use {
                    check(frame.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
        }
        assertFalse(v.motion.closed)
        assertFalse(v.motion.active)
    }
}
