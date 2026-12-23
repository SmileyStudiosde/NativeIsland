package de.nativeisland.lab

import kotlin.math.*

enum class Profile(val label: String, val k: Float, val ratio: Float, val bounce: Float, val stretch: Float) {
    SMOOTH("Smooth", 360f, .78f, .65f, .25f),
    BOUNCY("Bouncy", 390f, .51f, 1f, .65f),
    EXTRA("Extra Bouncy", 365f, .38f, 1.18f, .88f)
}

data class Tuning(
    val profile: Profile = Profile.BOUNCY,
    val stiffness: Float = profile.k,
    val damping: Float = profile.ratio,
    val speed: Float = if (profile == Profile.BOUNCY) .87f else 1f,
    val overshoot: Float = profile.bounce,
    val velocity: Float = 1f,
    val stretch: Float = profile.stretch,
    val radius: Float = 32f,
    val width: Float = 150f,
    val height: Float = 36f,
    val offset: Float = 0f
) {
    fun preset(p: Profile) = Tuning(p, width = width, height = height, radius = radius, offset = offset)
}

enum class Knob(val title: String, val low: Float, val high: Float, val unit: String = "") {
    STIFFNESS("Federstärke", 150f, 800f),
    DAMPING("Dämpfung", .32f, .94f),
    SPEED("Tempo", .55f, 1.65f, "×"),
    OVERSHOOT("Überschwingen", 0f, 1.5f, "×"),
    VELOCITY("Wischimpuls", 0f, 1.8f, "×"),
    STRETCH("Dehnung", 0f, 1.2f, "×"),
    RADIUS("Ecken des Players", 6f, 54f, " dp"),
    WIDTH("Island-Breite", 116f, 238f, " dp"),
    HEIGHT("Island-Höhe", 30f, 66f, " dp"),
    OFFSET("Y-Position", -8f, 46f, " dp");

    fun value(t: Tuning) = when (this) {
        STIFFNESS -> t.stiffness
        DAMPING -> t.damping
        SPEED -> t.speed
        OVERSHOOT -> t.overshoot
        VELOCITY -> t.velocity
        STRETCH -> t.stretch
        RADIUS -> t.radius
        WIDTH -> t.width
        HEIGHT -> t.height
        OFFSET -> t.offset
    }

    fun set(t: Tuning, v: Float): Tuning {
        if (!v.isFinite()) return t
        val x = v.coerceIn(low, high)
        return when (this) {
            STIFFNESS -> t.copy(stiffness = x)
            DAMPING -> t.copy(damping = x)
            SPEED -> t.copy(speed = x)
            OVERSHOOT -> t.copy(overshoot = x)
            VELOCITY -> t.copy(velocity = x)
            STRETCH -> t.copy(stretch = x)
            RADIUS -> t.copy(radius = x)
            WIDTH -> t.copy(width = x)
            HEIGHT -> t.copy(height = x)
            OFFSET -> t.copy(offset = x)
        }
    }
}

/** Unit mass. Closed-form solution for the supported underdamped range.
 * v is in screen-progress units per real second, even when speed changes. */
class Spring(initial: Double = 0.0) {
    var position = initial
        private set
    var v = 0.0
        private set
    var target = initial
        private set
    val moving get() = position != target || v != 0.0

    fun aim(destination: Double, velocity: Double = v) {
        target = destination
        v = velocity
    }

    fun drag(x: Double) {
        position = x.coerceIn(0.0, 1.0)
        v = 0.0
    }

    fun finish() {
        position = target
        v = 0.0
    }

    fun step(seconds: Double, tuning: Tuning) {
        if (seconds <= 0.0 || !moving) return
        val w = sqrt(tuning.stiffness.toDouble()) * tuning.speed
        val decay = tuning.damping * w
        val frequency = sqrt(w * w - decay * decay)
        val time = seconds.coerceAtMost(2.0)
        val x = position - target
        val envelope = exp(-decay * time)
        val c = cos(frequency * time)
        val s = sin(frequency * time) / frequency
        position = target + envelope * (x * c + (v + decay * x) * s)
        v = envelope * (v * c - (decay * v + w * w * x) * s)
        if (abs(position - target) < .00045 && abs(v) < .013) finish()
    }
}

class Motion {
    val progress = Spring()
    val expansion = Spring()
    var dragging = false
        private set
    val closed get() = progress.target == 1.0
    val expanded get() = expansion.target == 1.0
    val active get() = !dragging && progress.moving || expansion.moving

    fun aim(island: Boolean) {
        dragging = false
        expansion.aim(0.0)
        progress.aim(if (island) 1.0 else 0.0)
    }

    fun beginDrag() {
        dragging = true
        expansion.aim(0.0)
    }

    fun release(upPerSecond: Double, tuning: Tuning, cancelled: Boolean) {
        val destination = when {
            cancelled -> closed
            abs(upPerSecond) >= .9 -> upPerSecond > 0
            else -> progress.position > if (closed) .64 else .34
        }
        aim(destination)
        if (!cancelled) {
            val speed = sqrt(tuning.stiffness.toDouble()) * tuning.speed
            progress.aim(progress.target, (upPerSecond * tuning.velocity).coerceIn(-.65 * speed, .65 * speed))
        }
    }

    fun step(dt: Double, tuning: Tuning) {
        if (!dragging) progress.step(dt, tuning)
        expansion.step(dt, tuning)
    }
}

fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
fun ramp(lo: Float, hi: Float, p: Float): Float {
    val u = ((p - lo) / (hi - lo)).coerceIn(0f, 1f)
    return u * u * (3f - 2f * u)
}

/** Geometry in dp. Overshoot changes the small shape without sending a full task
 * through the top of the display. Reused in place by the renderer. */
class Shape {
    var x = 0f
    var y = 0f
    var w = 0f
    var h = 0f
    var radius = 0f
    var playerAlpha = 1f
    var detail = 0f
    var islandAlpha = 0f

    fun update(motion: Motion, tune: Tuning, cx: Float, cy: Float, areaWidth: Float,
               openHeight: Float, cameraX: Float, cameraY: Float) {
        val p = motion.progress.position.toFloat()
        val e = motion.expansion.position.toFloat()
        val t = ramp(0f, 1f, p)
        detail = ramp(0f, 1f, e) * t
        val maxW = areaWidth.coerceAtLeast(1f)
        val smallW = min(maxW, max(tune.width, tune.height * 2.45f))
        val smallH = min(tune.height, smallW * .45f)
        val stretch = tune.stretch * t * (1f - t) * 4f
        val rebound = (.34f * tanh((p - 1f) * 4f) * tune.overshoot * ramp(.86f, 1f, p))
        val opening = .054f * tanh(-p * 4f) * tune.overshoot * (1f - ramp(0f, .18f, p))
        val pop = 1f + .06f * tanh((e - 1f) * 5f) * ramp(.80f, 1f, e)
        val compactW = smallW * (1f + rebound)
        val compactH = smallH * (1f - rebound * .45f)
        val finalH = mix(compactH, 150f * pop, detail)
        val finalW = mix(compactW, min(maxW, 348f) * pop, detail)
        w = (mix(maxW, finalW, t) * (1f - .09f * stretch + opening * .55f)).coerceIn(1f, maxW * 1.035f)
        h = (mix(openHeight, finalH, t) * (1f + .064f * stretch + opening)).coerceAtLeast(1f)
        x = mix(cx, mix(cameraX, cx, detail), t)
        val center = max(cameraY + tune.offset, smallH * .5f + 2f)
        y = mix(cy, center + (finalH - compactH) * .5f + rebound * 16f, t)
        y = max(y, h * .5f + 1f)
        radius = min(mix(tune.radius, mix(h * .5f, 32f, detail), t), min(h, w) * .5f)
        playerAlpha = 1f - ramp(.50f, .86f, t)
        islandAlpha = ramp(.64f, .96f, t)
    }
}
