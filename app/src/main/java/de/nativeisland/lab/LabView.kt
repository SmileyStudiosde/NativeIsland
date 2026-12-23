package de.nativeisland.lab

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

private val baseMint = 0xffb1f3ce.toInt()
private val white = 0xfff4f6f5.toInt()
private val ink = 0xff111816.toInt()
private val muted = 0xffaebbb7.toInt()
/** One local drawing surface. All media operations are delegated to Sessions. */
class LabView(context: Context) : View(context), Choreographer.FrameCallback {
    val motion = Motion()
    val shape = Shape()
    var onTarget: (Boolean) -> Unit = {}
    var tuning = Tuning()
        set(value) {
            if (field == value) return
            field = value
            graphDirty = true
            invalidate()
        }
    var running = false
        set(value) {
            field = value
            if (value) refresh() else {
                abandonTouch()
                stopFrames()
            }
        }
    private var song: Song? = null
    var command: (Song, Int) -> Unit = { _, _ -> }
    val playing get() = song?.playing == true
    private val mint get() = song?.accent ?: baseMint
    private val title get() = song?.title ?: "Keine Wiedergabe"
    private val artist get() = song?.artist ?: "Medien verbinden und Musik starten"
    private val status get() = song?.let { if (playing) "Wiedergabe" else "Pausiert / wartet" } ?: "Lab-Vorschau"
    fun bind(value: Song?) {
        lengths.fill(-1)
        song = value
        refresh()
    }
    private val dp = resources.displayMetrics.density
    private val shortened = arrayOfNulls<String>(2)
    private val lengths = intArrayOf(-1,-1)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bold = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    private val heavy = Typeface.create("sans-serif", Typeface.BOLD)
    private val path = Path()
    private val clip = Path()
    private val plot = Path()
    private val box = RectF()
    private val art = RectF()
    private val controls = RectF()
    private var graphDirty = true
    private var chartWidth = -1f
    private var chartHeight = -1f
    private var cameraX = 0f
    private var cameraY = 0f
    private var cutoutTop = 0f
    private var openH = 0f
    private var openW = 0f
    private var compact = false
    private var ph = 0f
    private var framePending = false
    private var previousTime = 0L
    private var top = 0f
    private var controlSpacing = 0f
    private val clock = Choreographer.getInstance()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val location = IntArray(2)
    private var tracking: VelocityTracker? = null
    private var pointer = -1
    private var downY = 0f
    private var downX = 0f
    private var startProgress = 0.0
    private var longPress = false
    private var hit = false
    private val expandAction = Runnable {
        if (hit && tracking != null && !motion.dragging && motion.closed && motion.progress.position > .94) {
            longPress = true
            motion.expansion.aim(if (motion.expanded) 0.0 else 1.0)
            refresh()
        }
    }

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "Simulierter Player. Nach oben wischen oder doppelt tippen."
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        graphDirty = true
        updateCutout(rootWindowInsets)
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        updateCutout(insets)
        return insets
    }

    private fun updateCutout(insets: WindowInsets?) {
        getLocationInWindow(location)
        val rect = insets?.displayCutout?.boundingRectTop
        val relativeX = (rect?.exactCenterX() ?: 0f) - location[0]
        if (rect != null && !rect.isEmpty && relativeX in width * .35f..width * .65f &&
            location[1] <= rect.top && rect.width() < width * .28f) {
            cameraX = relativeX / dp
            cameraY = (rect.exactCenterY() - location[1]) / dp - 3f
            cutoutTop = (rect.bottom - location[1]) / dp
        } else {
            cameraX = 0f
            cameraY = 22f
            cutoutTop = 0f
        }
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestApplyInsets()
        refresh()
    }

    override fun onDetachedFromWindow() {
        abandonTouch()
        stopFrames()
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) refresh() else {
            abandonTouch()
            stopFrames()
        }
    }

    private fun stopFrames() {
        if (framePending) clock.removeFrameCallback(this)
        previousTime = 0L
        framePending = false
    }

    private fun needsFrame() = motion.active ||
        (playing && motion.closed && !motion.dragging && motion.progress.position > .78)

    private fun refresh() {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            if (!motion.dragging) motion.progress.finish()
            motion.expansion.finish()
            stopFrames()
        } else if (needsFrame() && !framePending && running && isAttachedToWindow && hasWindowFocus()) {
            framePending = true
            clock.postFrameCallback(this)
        }
        if (!framePending) previousTime = 0L
        invalidate()
    }

    override fun doFrame(frameTimeNanos: Long) {
        framePending = false
        if (!running || !isAttachedToWindow || !hasWindowFocus()) return
        val dt = if (previousTime > 0) ((frameTimeNanos - previousTime) * 1e-9).coerceIn(0.0, .1) else 0.0
        previousTime = frameTimeNanos
        advance(dt)
        refresh()
    }

    internal fun advance(dt: Double) {
        motion.step(dt, tuning)
        if (playing && motion.closed) ph = (ph + dt.toFloat() * 8f) % 628.31854f
    }

    fun moveTo(island: Boolean) {
        if (tracking != null) clearTracking()
        motion.aim(island)
        announceTarget()
        refresh()
    }

    private fun announceTarget() {
        onTarget(motion.closed)
        contentDescription = if (motion.closed) "Simulierte Island. Doppelt tippen zum Öffnen."
        else "Simulierter Player. Nach oben wischen oder doppelt tippen."
    }

    override fun performClick(): Boolean {
        super.performClick()
        moveTo(!motion.closed)
        return true
    }

    private fun label(canvas: Canvas, text: String, x: Float, y: Float, size: Float, color: Int,
                      face: Typeface = regular, align: Paint.Align = Paint.Align.LEFT) {
        paint.color = color
        paint.textSize = size
        paint.typeface = face
        paint.textAlign = align
        val limit = when {
            text == title || text == artist -> if (align == Paint.Align.LEFT) max(25f,box.right - x - 60f)
                else if (openH < 320f && !motion.closed) openW * .55f else openW - 30f
            else -> Float.MAX_VALUE
        }
        val count = paint.breakText(text,true,limit,null)
        if (count < text.length) {
            val slot = if (text == title) 0 else 1
            if (lengths[slot] != count) {
                shortened[slot] = text.take(max(0,count-2))+"…"
                lengths[slot] = count
            }
            canvas.drawText(shortened[slot]!!,x,y,paint)
        }
        else canvas.drawText(text, x, y, paint)
    }

    private fun fill(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float, color: Int) {
        paint.color = color
        canvas.drawRoundRect(l, t, r, b, radius, radius, paint)
    }

    private fun album(canvas: Canvas, l: Float, t: Float, side: Float, radius: Float, alpha: Float = 1f) {
        art.set(l, t, l + side, t + side)
        clip.rewind()
        clip.addRoundRect(art, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        paint.color = Color.WHITE
        paint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        val cover = song?.art
        if (cover != null) canvas.drawBitmap(cover, null, art, paint)
        else {
            canvas.drawColor(0xff304840.toInt())
            label(canvas,"♫",art.centerX(),art.centerY()+side*.14f,side*.44f,mint,bold,Paint.Align.CENTER)
        }
        canvas.restore()
    }

    private fun drawHeader(c: Canvas, x: Float, y: Float, width: Float) {
        if (width < 238f) return
        fill(c, x, y - 10, x + 34, y + 10, 10f, mint)
        paint.color = ink
        c.drawCircle(x + 10f, y, 4f, paint)
        for (i in 0..2) {
            val a = if (i == 1) 5f else 2.5f
            fill(c, x + 19 + 3.5f * i, y - a, x + 21 + 3.5f * i, y + a, 1f, ink)
        }
        label(c, "NativeIsland", x + 43, y + 6, 18f, white, heavy)
        fill(c, x + width - 94f, y - 13f, x + width, y + 13f, 13f, 0xff25352f.toInt())
        label(c, song?.source ?: "LAB", x + width - 47f, y + 3.6f, 10.5f, mint, bold, Paint.Align.CENTER)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val widthDp = width / dp
        val heightDp = height / dp
        if (widthDp < 90f || heightDp < 90f) return
        canvas.save()
        canvas.scale(dp, dp)
        val cx = widthDp * .5f
        openW = min(448f, widthDp - 32f)
        val islandY = max(cameraY, tuning.height * .5f + 2f)
        val reserve = max(cutoutTop, islandY + tuning.offset + tuning.height * .5f)
        compact = heightDp < 410f
        top = if (compact) min(reserve + 12f, heightDp * .38f)
            else min(max(reserve + 58f, 96f), heightDp * .38f)
        openH = max(1f, min(628f, heightDp - top - 8f))
        val activeTop = top + max(0f, (heightDp - top - 8f - openH) * .5f)
        val cy = activeTop + openH / 2
        val x0 = cx - openW * .5f
        val p = motion.progress.position.toFloat()
        val expansion = motion.expansion.position.toFloat()
        val headerAlpha = (1f - ramp(.04f, .29f, p) + ramp(.79f, .99f, p)) *
            (1f - ramp(0f, .38f, expansion))
        if (headerAlpha > 0) {
            if (!compact) drawHeader(canvas, x0 + 2, activeTop - 31f, openW - 4f)
            else label(canvas, song?.source ?: "LAB", cx, top - 4f, 10f, mint, bold, Paint.Align.CENTER)
            if (headerAlpha < 1f) fill(canvas, 0f, 0f, widthDp, activeTop, 0f,
                Color.argb(((1f - headerAlpha) * 255).toInt(), 16, 20, 22))
        }
        if (p > .43 && song == null) drawChart(canvas, x0, activeTop, openW, openH)
        shape.update(motion, tuning, cx, cy, openW, openH,
            if (cameraX == 0f) cx else cameraX, islandY)
        val s = shape
        box.set(s.x - s.w / 2, s.y - s.h / 2, s.x + s.w / 2, s.y + s.h / 2)
        path.rewind()
        path.addRoundRect(box, s.radius, s.radius, Path.Direction.CW)
        val bg = (s.playerAlpha * 255f).roundToInt()
        paint.color = Color.rgb(29 * bg / 255, 37 * bg / 255, 39 * bg / 255)
        canvas.drawPath(path, paint)
        canvas.save()
        canvas.clipPath(path)
        controls.setEmpty()
        if (s.playerAlpha > 0f) {
            canvas.save()
            canvas.translate(s.x, s.y)
            val scale = max(s.w / openW, s.h / openH)
            canvas.scale(scale, scale)
            canvas.translate(-openW / 2f, -openH / 2f)
            drawPlayer(canvas, openW, openH, box.left, box.top)
            if (s.playerAlpha < 1f) canvas.drawColor(Color.argb(((1f - s.playerAlpha) * 255f).toInt(), 0, 0, 0))
            canvas.restore()
        }
        drawSharedCover(canvas, s, p)
        if (s.islandAlpha > 0f) drawIsland(canvas, s)
        canvas.restore()
        if (song != null && p > .93f && s.detail < .1f && motion.closed) {
            val row = min(activeTop+28f, heightDp-120f)
            label(canvas,title,cx,row,19f,white,heavy,Paint.Align.CENTER)
            label(canvas,artist,cx,row+23f,14f,muted,regular,Paint.Align.CENTER)
            label(canvas,status,cx,row+44f,12f,mint,bold,Paint.Align.CENTER)
            buttons(canvas,cx,row+89f,25f,min(75f,openW*.23f),0f,0f)
        }
        canvas.restore()
    }

    private fun drawChart(c: Canvas, x0: Float, y0: Float, w: Float, h: Float) {
        val alpha = ramp(.43f, .85f, motion.progress.position.toFloat())
        c.save()
        c.translate(x0, y0)
        val short = h < 280f
        val y = if (short) 6f else max(30f, (h - 288f) * .5f)
        if (!short) {
            label(c, "Federverlauf", w / 2, y + 22f, 25f, white, heavy, Paint.Align.CENTER)
            label(c, "Simulation aus der Ruhe · 0,8 s", w / 2, y + 47f, 14f, muted, regular, Paint.Align.CENTER)
        }
        val l = 22f
        val t = if (short) 12f else y + 75f
        val a = w - 44f
        val b = min(138f, max(26f, h - t - 65f))
        if (h >= 110f) {
            if (graphDirty || a != chartWidth || b != chartHeight) {
                val spring = Spring()
                spring.aim(1.0)
                plot.rewind()
                plot.moveTo(0f, b)
                for (i in 1..160) {
                    spring.step(.005, tuning)
                    plot.lineTo(a * i / 160f, b * (1f - .71f * spring.position.toFloat()))
                }
                chartWidth = a
                chartHeight = b
                graphDirty = false
            }
            c.save()
            c.translate(l, t)
            for (i in 0..4) fill(c, i * a / 4f, 0f, i * a / 4f + 1f, b, 0f, 0xff24302e.toInt())
            fill(c, 0f, b * .29f, a, b * .29f + 1, 0f, 0xff527765.toInt())
            paint.color = mint
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.6f
            c.drawPath(plot, paint)
            paint.style = Paint.Style.FILL
            c.restore()
        }
        if (h > 72f) {
            val info = if (motion.expanded) "Antippen zum Öffnen" else "Tippen zum Öffnen"
            val baseline = min(h - 26f, t + b + 37f)
            label(c, info, w * .5f, baseline, 15f, white, bold, Paint.Align.CENTER)
            label(c, if (motion.expanded) "Außerhalb tippen zum Verkleinern" else "Gedrückt halten für den Mini-Player",
                w * .5f, baseline + 21f, min(13f, w / 18f), muted, regular, Paint.Align.CENTER)
        }
        if (alpha < 1f) fill(c, 0f, 0f, w, h, 0f, Color.argb(((1f - alpha) * 255).toInt(), 16, 20, 22))
        c.restore()
    }

    private fun drawPlayer(c: Canvas, w: Float, h: Float, left: Float, top: Float) {
        val cx = w / 2f
        val short = h < 320f
        if (h < 110f) {
            label(c, "↑  Zur Island", cx, h * .55f, 16f, white, bold, Paint.Align.CENTER)
            return
        }
        if (short) {
            val side = min(w * .31f, h * .48f)
            val first = min(22f, w * .06f)
            val center = (w + first + side) / 2f
            label(c, title, center, h * .27f, min(19f, w * .062f), white, heavy, Paint.Align.CENTER)
            if (h > 152f) label(c, artist, center, h * .27f + 20f, 13f, muted, regular, Paint.Align.CENTER)
            buttons(c, center, h * .6f, min(21f, h * .135f), min(w * .187f, 59f), left, top)
        } else {
            val side = min(min(w - 62f, h - 214f), 370f)
            val topArt = 16f + max(0f, (h - 214f - side) * .43f)
            val titleY = topArt + side + 35f
            label(c, title, cx, titleY, 24f, white, heavy, Paint.Align.CENTER)
            label(c, artist, cx, titleY + 22f, 14f, muted, regular, Paint.Align.CENTER)
            val seek = titleY + 44f
            label(c, status, cx, seek + 4f, 12f, mint, bold, Paint.Align.CENTER)
            buttons(c, cx, seek + 47f, 27f, min(76f, w * .23f), left, top)
        }
        val hint = 1f - ramp(.06f, .34f, motion.progress.position.toFloat())
        if (h >= 142f && hint > 0) {
            label(c, "Im Player nach oben wischen", cx, h - 24f, min(12.5f, w * .053f),
                Color.argb((hint * 255f).toInt(), 174, 187, 183), regular, Paint.Align.CENTER)
        }
        fill(c, cx - 21f, h - 13f, cx + 21f, h - 9f, 2f, Color.argb((hint * 255f).toInt(),135,152,147))
    }

    // The cover has one continuous trajectory in both directions. Draw it exactly
    // once, outside the fading player content but inside the moving window mask.
    private fun drawSharedCover(c: Canvas, s: Shape, p: Float) {
        if (openH < 110f && s.islandAlpha <= 0f) return
        val short = openH < 320f
        val sourceSide = if (short) min(openW * .31f, openH * .48f) else
            min(min(openW - 62f, openH - 214f), 370f)
        val sourceLeft = if (short) min(22f, openW * .06f) else (openW - sourceSide) * .5f
        val sourceTop = if (short) (openH - sourceSide) * .44f else
            16f + max(0f, (openH - 214f - sourceSide) * .43f)
        val scale = max(s.w / openW, s.h / openH)
        val u = ramp(.32f, .976f, p)
        val small = min(s.h - 10f, mix(min(tuning.height - 10f, s.w * .24f), 49f, s.detail))
        val side = mix(sourceSide * scale, small, u)
        val endX = box.left + mix(min((s.h - small) * .5f, 12f), 20f, s.detail)
        val endY = box.top + mix((s.h - small) * .5f, 34f, s.detail)
        val x = mix(s.x + (sourceLeft - openW * .5f) * scale, endX, u)
        val y = mix(s.y + (sourceTop - openH * .5f) * scale, endY, u)
        album(c, x, y, side, side * mix(if (short) .11f else .079f, .30f, u))
    }

    private fun drawIsland(c: Canvas, s: Shape) {
        val t = s.detail
        val side = art.width()
        val x = art.left
        val y = art.top
        if (t > .68f) {
            val a = (ramp(.68f, .98f, t) * 255f).toInt()
            label(c, title, x + side + 13f, y + 20f, min(17f, s.w * .057f),
                Color.argb(a, 250, 250, 250), heavy)
            label(c, artist, x + side + 13f, y + 39f, 13f, Color.argb(a, 179, 193, 188))
            if (t > .97f) label(c,status,s.x,box.bottom-62f,10f,mint,bold,Paint.Align.CENTER)
            buttons(c, s.x, box.bottom - 34f, 21f * ramp(.68f, 1f, t), s.w * .21f, 0f, 0f)
        }
        val center = box.right - mix(min(29f, s.w * .20f), 37f, t)
        val waveY = mix(s.y, box.top + 58f, t)
        for (i in 0..4) {
            val half = if (playing) (3f + abs(sin(ph * (1f + i * .12f) + i * 1.31f)) *
                (8.5f - abs(i - 2) * 1.7f)) else 1.8f
            val bar = center + (i - 2) * 5.3f
            fill(c, bar - 1.55f, waveY - half, bar + 1.55f, waveY + half, 1.55f,
                Color.argb((s.islandAlpha * 255f).toInt(), Color.red(mint), Color.green(mint), Color.blue(mint)))
        }
    }

    private fun triangle(c: Canvas, x: Float, y: Float, size: Float, color: Int) {
        paint.color = color
        path.rewind()
        path.moveTo(x - size * .5f, y - size * .65f)
        path.lineTo(x + size * .6f, y)
        path.lineTo(x - size * .5f, y + size * .65f)
        path.close()
        c.drawPath(path, paint)
    }

    private fun buttons(c: Canvas, x: Float, y: Float, radius: Float, gap: Float, left: Float, top: Float) {
        controlSpacing = gap
        controls.set(left + x - gap - 24f, top + y - 25f, left + x + gap + 24f, top + y + 25f)
        val flags = song?.actions ?: 0L
        val toggle = android.media.session.PlaybackState.ACTION_PLAY_PAUSE or
            (if (playing) android.media.session.PlaybackState.ACTION_PAUSE else android.media.session.PlaybackState.ACTION_PLAY)
        paint.color = if (flags and toggle != 0L) mint else 0xff52615d.toInt()
        c.drawCircle(x, y, radius, paint)
        val z = radius / 26f
        for (sign in -1..1 step 2) {
            val mid = x + sign * gap
            c.save()
            c.scale(sign * z, z, mid, y)
            val flag = if (sign < 0) android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS
                else android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT
            val color = if (flags and flag != 0L) white else 0xff61706c.toInt()
            triangle(c, mid - 1.7f, y, 13f, color)
            fill(c, mid + 6f, y - 9f, mid + 9.5f, y + 9f, 2f, color)
            c.restore()
            if (playing) fill(c, x + (sign * 4.5f - 2.4f) * z, y - 9f * z,
                x + (sign * 4.5f + 2.4f) * z, y + 9f * z, 1.6f * z, ink)
        }
        if (!playing) triangle(c, x + 1.2f, y, 16f * z, ink)
    }

    private fun tap(x: Float, y: Float) {
        if (controls.contains(x, y)) {
            val dx = x - controls.centerX()
            song?.let { command(it, if (abs(dx) <= controlSpacing * .5f) 0 else if (dx > 0) 1 else -1) }
        } else if (!hit && motion.expanded) {
            motion.expansion.aim(0.0)
            refresh()
        } else if (hit && motion.closed) performClick()
        else if (hit && y > box.bottom - 46f) moveTo(true)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (tracking != null) abandonTouch()
                hit = box.contains(x / dp, y / dp)
                if (!hit && !controls.contains(x / dp, y / dp) && !motion.expanded && !motion.active) return false
                pointer = event.getPointerId(0)
                downY = y
                downX = x
                longPress = false
                tracking = VelocityTracker.obtain().also { it.addMovement(event) }
                if (motion.closed && hit && !controls.contains(x / dp, y / dp)) {
                    postDelayed(expandAction, ViewConfiguration.getLongPressTimeout().toLong())
                }
                return true
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> {
                abandonTouch()
                return true
            }
        }
        val velocity = tracking ?: return false
        if (event.getPointerId(0) != pointer) {
            abandonTouch()
            return true
        }
        velocity.addMovement(event)
        val dy = downY - y
        val distance = max(105f, openH * .72f) * dp
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (longPress) return true
                if (abs(dy) > slop || abs(x - downX) > slop) removeCallbacks(expandAction)
                if (!motion.dragging && hit && abs(dy) > slop && abs(dy) > abs(x - downX)) {
                    startProgress = motion.progress.position.coerceIn(0.0, 1.0)
                    motion.beginDrag()
                }
                if (motion.dragging) {
                    motion.progress.drag(startProgress + (dy - slop * sign(dy)) / distance)
                    refresh()
                }
            }
            MotionEvent.ACTION_UP -> {
                if (motion.dragging) {
                    velocity.computeCurrentVelocity(1000)
                    motion.release(-velocity.getYVelocity(pointer).toDouble() / distance, tuning, false)
                    announceTarget()
                    refresh()
                } else if (!longPress && abs(dy) < slop && abs(x - downX) < slop) {
                    if (motion.active) performClick() else tap(x / dp, y / dp)
                }
                clearTracking()
            }
        }
        return true
    }

    private fun clearTracking() {
        removeCallbacks(expandAction)
        tracking?.recycle()
        tracking = null
        pointer = -1
    }

    private fun abandonTouch() {
        clearTracking()
        if (motion.dragging) {
            motion.release(0.0, tuning, true)
            refresh()
        }
    }
}
