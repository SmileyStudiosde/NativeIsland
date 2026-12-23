package de.nativeisland.lab

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class MotionTest {
    @Test fun bouncyIsTheDefaultAndProfilesHaveOrderedOvershoot() {
        assertEquals(Profile.BOUNCY, Tuning().profile)
        val peaks = Profile.entries.map { profile ->
            val t = Tuning(profile)
            val s = Spring()
            s.aim(1.0)
            var peak = 1.0
            repeat(480) {
                s.step(1.0 / 240, t)
                peak = max(peak, s.position)
            }
            assertFalse(s.moving)
            assertEquals(1.0, s.position, 0.0)
            peak - 1
        }
        assertTrue(peaks[0] in 0.0..0.04)
        assertTrue(peaks[1] in .12.. .2)
        assertTrue(peaks[2] > peaks[1])
    }

    @Test fun fixedAndVariableIntervalsFollowSameTrajectory() {
        val springs = List(3) { Spring().also { it.aim(1.0, 3.2) } }
        for (i in 0..11) {
            springs[0].step(1.0 / 60, Tuning())
            repeat(2) { springs[1].step(1.0 / 120, Tuning()) }
            springs[2].step(.004, Tuning())
            springs[2].step(1.0 / 60 - .004, Tuning())
            for (s in springs) {
                assertEquals(springs[0].position, s.position, 1e-10)
                assertEquals(springs[0].v, s.v, 1e-10)
            }
        }
    }

    @Test fun reversalKeepsBothStateVariables() {
        val motion = Motion()
        motion.aim(true)
        motion.step(.055, Tuning())
        val x = motion.progress.position
        val v = motion.progress.v
        assertTrue(v > 0.0)
        motion.aim(false)
        assertEquals(x, motion.progress.position, 0.0)
        assertEquals(v, motion.progress.v, 0.0)
        repeat(240) { motion.step(1.0 / 120, Tuning()) }
        assertFalse(motion.active)
        assertEquals(0.0, motion.progress.position, 0.0)
    }

    @Test fun cancelReturnsToThePreviousTarget() {
        for (closed in listOf(false, true)) {
            val m = Motion()
            m.aim(closed)
            m.progress.finish()
            m.beginDrag()
            m.progress.drag(if (closed) .05 else .95)
            m.release(if (closed) -8.0 else 8.0, Tuning(), true)
            repeat(240) { m.step(1.0 / 120, Tuning()) }
            assertEquals(closed, m.closed)
            assertFalse(m.active)
        }
    }

    @Test fun slowAndFastReleasesUseDistanceAndVelocity() {
        val m = Motion()
        m.beginDrag()
        m.progress.drag(.16)
        m.release(.05, Tuning(), false)
        assertFalse(m.closed)
        m.beginDrag()
        m.progress.drag(.16)
        m.release(1000.0, Tuning(), false)
        assertTrue(m.closed)
        assertTrue(m.progress.v in 0.0..13.0)
        m.beginDrag()
        m.progress.drag(.99)
        m.release(-2.0, Tuning(), false)
        assertFalse(m.closed)
        assertEquals(-2.0, m.progress.v, 0.0)
    }

    @Test fun boundsStayFiniteAcrossProfilesAndExtremeValues() {
        val m = Motion()
        val g = Shape()
        val extremes = listOf(Knob.entries.fold(Tuning()) { t, k -> k.set(t, k.low) },
            Knob.entries.fold(Tuning()) { t, k -> k.set(t, k.high) })
        for (t in extremes + Profile.entries.map { Tuning(it) }) {
            for (i in 0..1100) {
                if (i % 71 == 0) m.aim(!m.closed)
                if (i % 131 == 0 && m.closed) m.expansion.aim(1.0)
                m.step(1.0 / (if (i % 2 == 0) 60 else 120), t)
                g.update(m, t, 206f, 355f, 380f, 500f, 206f, 20f)
                assertTrue(g.x.isFinite() && g.y.isFinite() && g.w in 1f..394f && g.h > 0)
                assertTrue(g.y - g.h / 2 >= 0)
                assertTrue(g.radius in 0f..min(g.w, g.h) / 2f)
                assertTrue(g.playerAlpha in 0f..1f && g.islandAlpha in 0f..1f)
            }
        }
    }

    @Test fun overshootIsVisibleWithoutLosingTheCutout() {
        val m = Motion()
        val g = Shape()
        m.aim(true)
        val t = Tuning()
        var widest = 0f
        var narrowest = 1000f
        repeat(240) {
            m.step(1.0 / 120, t)
            g.update(m, t, 206f, 355f, 380f, 500f, 206f, 24f)
            if (m.progress.position >= 1.0) {
                widest = max(widest, g.w)
                assertTrue(24f in g.y - g.h / 2..g.y + g.h / 2)
            } else if (widest > 0f) narrowest = min(narrowest, g.w)
        }
        assertTrue(widest > 170f)
        assertTrue(narrowest < 150f)
        assertEquals(150f, g.w, .001f)
        assertEquals(36f, g.h, .001f)
    }

    @Test fun tuningCannotInjectInvalidPhysics() {
        val t = Tuning()
        assertEquals(t, Knob.STIFFNESS.set(t, Float.NaN))
        assertEquals(Knob.DAMPING.high, Knob.DAMPING.set(t, 12f).damping)
        assertEquals(Knob.WIDTH.low, Knob.WIDTH.set(t, -100f).width)
    }
}
