package com.giochiclassici.arcade.games.flipper

import org.junit.Assert.*
import org.junit.Test

class FlipperGameTest {
    private val dt = 1f / 120f

    private fun FlipperGame.run(seconds: Float, until: (FlipperGame) -> Boolean = { false }) {
        repeat((seconds / dt).toInt()) { update(dt); if (until(this)) return }
    }

    @Test fun fullLaunchCarriesBallOverTheArcIntoThePlayfield() {
        val g = FlipperGame()
        g.restart()
        g.press(left = false, down = true)
        g.run(1.5f)
        g.press(left = false, down = false)
        assertEquals(FPhase.PLAYING, g.phase)
        var top = Float.MAX_VALUE
        g.run(3f) { top = minOf(top, it.by); !it.inLane && it.by > 500f }
        assertTrue("arriva in cima: $top", top < 200f)
        // Il paletto la manda verso il centro, non giù lungo la parete
        var maxX = 0f
        g.run(1.5f) { maxX = maxOf(maxX, it.bx); false }
        assertTrue("entra nel campo: $maxX", maxX > 200f)
        assertFalse("esce dal corridoio", g.inLane)
    }

    @Test fun ballBetweenFlippersDrainsAndNextBallIsReady() {
        val g = FlipperGame()
        g.restart()
        g.place(462f, 1300f, 0f, 0f)
        g.run(3f)
        assertEquals(2, g.ball)
        assertEquals(FPhase.READY, g.phase)
    }

    @Test fun heldFlipperCradlesTheBall() {
        val g = FlipperGame()
        g.restart()
        g.place(380f, 1250f, 0f, 0f)
        g.press(left = true, down = true)
        g.run(2f)
        assertEquals(FPhase.PLAYING, g.phase)
        assertTrue("resta sul flipper: ${g.by}", g.by < 1500f)
    }

    @Test fun flipperHitSendsBallUpTheTable() {
        val g = FlipperGame()
        g.restart()
        g.place(370f, 1360f, 0f, 0f)
        g.run(0.2f)
        g.press(left = true, down = true)
        var minY = g.by
        g.run(1f) { minY = minOf(minY, it.by); false }
        assertTrue("colpo verso l'alto: $minY", minY < 900f)
    }

    @Test fun threeDrainsEndTheGame() {
        val g = FlipperGame()
        g.restart()
        repeat(FlipperGame.BALLS) {
            g.place(462f, 1300f, 0f, 0f)
            g.run(3f)
        }
        assertEquals(FPhase.OVER, g.phase)
    }

    @Test fun bumperScoresAndPushesAway() {
        val g = FlipperGame()
        g.restart()
        val b = g.bumpers[2]
        g.place(b.x, b.y - 150f, 0f, 600f)
        g.run(0.3f)
        assertTrue(g.score >= 100)
        assertTrue(g.vy < 0f || g.by < b.y - b.r)
    }

    @Test fun ballDroppedDownTheSideReachesTheFlipperOrDrains() {
        // Lungo le pareti non ci sono tasche: la pallina non resta mai ferma.
        for (x in listOf(70f, 100f, 850f)) {
            val g = FlipperGame()
            g.restart()
            g.place(x, 1000f, 0f, 0f)
            g.run(6f)
            assertEquals("x=$x", 2, g.ball)
        }
    }
}
