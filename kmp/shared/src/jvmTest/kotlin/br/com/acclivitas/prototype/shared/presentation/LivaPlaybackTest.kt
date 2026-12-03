package br.com.acclivitas.prototype.shared.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LivaPlaybackTest {
    @Test fun reducedMotionBackgroundAndHiddenStatesUseTheStaticFallback() {
        val active = LivaMotionState(foreground = true, reducedMotion = false)
        val playback = LivaPlayback(frames = 120, fps = 20, loop = true)

        assertTrue(active.permitsAnimation(visible = true))
        assertFalse(active.permitsAnimation(visible = false))
        assertFalse(LivaMotionState(foreground = false, reducedMotion = false).permitsAnimation(visible = true))

        val reducedMotion = LivaMotionState(foreground = true, reducedMotion = true)
        assertFalse(reducedMotion.permitsAnimation(visible = true))
        assertNull(playback.frame(0, "3d", reducedMotion.permitsAnimation(visible = true)))
        assertEquals(0, playback.frame(0, "3d", active.permitsAnimation(visible = true)))
    }

    @Test fun oneShotEndsAndDoesNotReplayAfterVariantChangeOrPause() {
        val playback = LivaPlayback(frames = 30, fps = 20, loop = false)
        assertEquals(0, playback.frame(0, "3d", true))
        assertEquals(29, playback.frame(1499, "3d", true))
        assertNull(playback.frame(1500, "3d", true))
        assertNull(playback.frame(0, "2d", true))
        val paused = LivaPlayback(30, 20, false)
        assertEquals(5, paused.frame(250, "3d", true))
        assertNull(paused.frame(300, "3d", false))
        assertNull(paused.frame(0, "3d", true))
    }

    @Test fun idleLoopsAndVisibilityBeforeFirstFrameDoesNotConsumeTheEvent() {
        val idle = LivaPlayback(120, 20, true)
        assertEquals(0, idle.frame(6000, "2d", true))
        assertEquals(1, idle.frame(6050, "3d", true))
        assertNull(idle.frame(0, "3d", false))
        assertEquals(0, idle.frame(0, "3d", true))
        val hidden = LivaPlayback(30, 20, false)
        assertNull(hidden.frame(0, "3d", false))
        assertEquals(0, hidden.frame(0, "3d", true))
    }
}
