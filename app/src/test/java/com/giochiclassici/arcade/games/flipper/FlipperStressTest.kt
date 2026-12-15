package com.giochiclassici.arcade.games.flipper

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Partite lunghe con tocchi a caso: la pallina non deve uscire dal tavolo, attraversare pareti né restare incastrata. */
class FlipperStressTest {
    private fun inside(x: Float, y: Float): Boolean {
        val r = FlipperGame.R
        if (x < 40f + r - 3f || x > 960f - r + 3f) return false
        if (y < 500f) { val dx = x - 500f; val dy = y - 500f; if (dx * dx + dy * dy > (460f - r + 3f) * (460f - r + 3f)) return false }
        // Sotto gli scivoli, ai lati dei flipper, non si arriva.
        if (x < 290f && y > 1200f + (x - 40f) * 240f / 250f + r) return false
        if (x in 634f..885f && y > 1200f + (885f - x) * 240f / 251f + r) return false
        return true
    }

    @Test fun longRandomGamesStayOnTheTable() {
        val problems = ArrayList<String>()
        for (seed in 0 until 40) {
            val rnd = Random(seed)
            val g = FlipperGame()
            g.restart()
            var t = 0f
            var slow = 0f
            val dt = listOf(1f / 60f, 1f / 120f, 0.05f)[seed % 3]
            while (t < 300f && g.phase != FPhase.OVER) {
                if (g.phase == FPhase.READY) { g.press(false, true); repeat((rnd.nextFloat() * 90).toInt()) { g.update(dt) }; g.press(false, false) }
                if (rnd.nextFloat() < 0.08f) g.press(rnd.nextBoolean(), rnd.nextBoolean())
                g.update(dt); t += dt
                for (b in g.balls) {
                    if (!inside(b.x, b.y) && b.y < 1700f) problems += "seed $seed t=$t fuori: ${b.x},${b.y}"
                    // Lato campo, la pallina non deve finire dentro il corridoio di lancio passando dalla parete.
                    if (b.x > 885f - FlipperGame.R + 3f && b.x < 885f + FlipperGame.R - 3f && b.y in 600f..1690f) problems += "seed $seed t=$t nella parete del corridoio: ${b.x},${b.y}"
                }
                slow = if (g.phase == FPhase.PLAYING && g.flippers.none { it.pressed } && g.balls.all { it.vx * it.vx + it.vy * it.vy < 30f * 30f } && !g.inLane) slow + dt else 0f
                if (slow > 3f) { problems += "seed $seed t=$t ferma: ${g.bx},${g.by}"; slow = 0f }
            }
            if (problems.size > 20) break
        }
        assertTrue(problems.take(20).joinToString("\n"), problems.isEmpty())
    }
}
