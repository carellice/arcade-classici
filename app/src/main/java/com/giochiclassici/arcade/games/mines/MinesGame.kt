package com.giochiclassici.arcade.games.mines

import androidx.compose.runtime.getValue
import com.giochiclassici.arcade.ui.Look
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.drawPixelArt
import androidx.compose.ui.graphics.lerp
import kotlin.math.max
import kotlin.math.roundToInt
import com.giochiclassici.arcade.ui.ParticleSystem
import com.giochiclassici.arcade.ui.glowCircle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class MineDiff(val label: String, val cols: Int, val rows: Int, val mines: Int) {
    EASY("Facile", 8, 10, 10),
    MEDIUM("Medio", 10, 14, 22),
    HARD("Difficile", 12, 18, 42);

    val bestKey get() = "best_mines_${name.lowercase()}"
}

enum class MinesPhase { READY, PLAYING, WON, LOST }
enum class Face { HAPPY, WOW, DEAD, COOL }

class MinesGame(val diff: MineDiff) {
    val cols = diff.cols
    val rows = diff.rows
    val n = cols * rows
    val mine = BooleanArray(n)
    val adj = IntArray(n)
    val revealed = BooleanArray(n)
    val flagged = BooleanArray(n)
    val revealAt = FloatArray(n) { Float.MAX_VALUE }
    val boomAt = FloatArray(n) { Float.MAX_VALUE }
    private val boomDone = BooleanArray(n)

    var exploded = -1
        private set
    var phase by mutableStateOf(MinesPhase.READY)
        private set
    var flags by mutableIntStateOf(0)
        private set
    var seconds by mutableIntStateOf(0)
        private set
    var face by mutableStateOf(Face.HAPPY)
        private set
    var frame by mutableLongStateOf(0L)
        private set

    private var elapsed = 0f
    private var faceTimer = 0f
    private var revealedCount = 0
    var clock = 0f
        private set
    var shake = 0f
        private set
    var endTime = 0f
        private set
    val particles = ParticleSystem()
    /** Diventa true quando è il momento di mostrare il pannello finale. */
    var showResult by mutableStateOf(false)
        private set

    val minesLeft get() = diff.mines - flags
    val finished get() = phase == MinesPhase.WON || phase == MinesPhase.LOST

    fun x(i: Int) = i % cols
    fun y(i: Int) = i / cols

    private inline fun forNeighbors(i: Int, f: (Int) -> Unit) {
        val cx = x(i); val cy = y(i)
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0) continue
            val nx = cx + dx; val ny = cy + dy
            if (nx in 0 until cols && ny in 0 until rows) f(ny * cols + nx)
        }
    }

    private fun placeMines(safe: Int) {
        val forbidden = HashSet<Int>().apply { add(safe); forNeighbors(safe) { add(it) } }
        val candidates = (0 until n).filter { it !in forbidden }.shuffled()
        for (i in candidates.take(diff.mines)) mine[i] = true
        for (i in 0 until n) {
            var c = 0
            forNeighbors(i) { if (mine[it]) c++ }
            adj[i] = c
        }
    }

    fun tap(i: Int, flagMode: Boolean) = if (flagMode) toggleFlag(i) else open(i)
    fun longPress(i: Int, flagMode: Boolean) = if (flagMode) open(i) else toggleFlag(i)

    private fun open(i: Int) {
        if (finished || flagged[i]) return
        if (revealed[i]) { chord(i); return }
        if (phase == MinesPhase.READY) {
            placeMines(i)
            phase = MinesPhase.PLAYING
            Audio.play(Sfx.Start)
        }
        if (mine[i]) { lose(i); return }
        val count = flood(i)
        Audio.play(Sfx.Reveal, rate = if (count > 1) 1.3f else 1f)
        Haptics.tick()
        wow()
        checkWin()
    }

    private fun flood(start: Int): Int {
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(start to 0)
        var count = 0
        while (queue.isNotEmpty()) {
            val (i, d) = queue.removeFirst()
            if (revealed[i] || flagged[i] || mine[i]) continue
            revealed[i] = true
            revealAt[i] = clock + d * 0.028f
            revealedCount++
            count++
            if (adj[i] == 0) forNeighbors(i) { if (!revealed[it]) queue.add(it to d + 1) }
        }
        return count
    }

    private fun chord(i: Int) {
        if (adj[i] == 0) return
        var f = 0
        forNeighbors(i) { if (flagged[it]) f++ }
        if (f != adj[i]) return
        var opened = 0
        var hitMine = -1
        forNeighbors(i) {
            if (!revealed[it] && !flagged[it]) {
                if (mine[it]) hitMine = it else opened += flood(it)
            }
        }
        if (hitMine >= 0) { lose(hitMine); return }
        if (opened > 0) {
            Audio.play(Sfx.Reveal, rate = 1.15f)
            Haptics.tick()
            wow()
            checkWin()
        }
    }

    private fun toggleFlag(i: Int) {
        if (finished || revealed[i]) return
        flagged[i] = !flagged[i]
        if (flagged[i]) {
            flags++
            Audio.play(Sfx.Flag)
            particles.burst(x(i) + 0.5f, y(i) + 0.5f, Neon.Pink, 8, 3f, 0.08f, 0.4f)
        } else {
            flags--
            Audio.play(Sfx.Unflag)
        }
        Haptics.bump()
    }

    private fun wow() { face = Face.WOW; faceTimer = 0.25f }

    private fun lose(i: Int) {
        phase = MinesPhase.LOST
        face = Face.DEAD
        endTime = clock
        exploded = i
        revealed[i] = true
        revealAt[i] = clock
        boomAt[i] = clock
        val ex = x(i); val ey = y(i)
        val others = (0 until n).filter { mine[it] && it != i && !flagged[it] }
            .sortedBy { hypot((x(it) - ex).toFloat(), (y(it) - ey).toFloat()) }
        val step = min(0.08f, 2.2f / max(1, others.size))
        others.forEachIndexed { k, m -> boomAt[m] = clock + 0.45f + k * step }
        shake = 1f
        Audio.play(Sfx.Boom)
        Haptics.heavy()
    }

    private fun checkWin() {
        if (revealedCount != n - diff.mines) return
        phase = MinesPhase.WON
        face = Face.COOL
        endTime = clock
        for (i in 0 until n) if (mine[i] && !flagged[i]) { flagged[i] = true; flags++ }
        Audio.play(Sfx.Win)
        Haptics.bump()
        val colors = listOf(Neon.Cyan, Neon.Pink, Neon.Yellow, Neon.Green, Neon.Purple)
        repeat(6) { k ->
            particles.burst(
                Random.nextFloat() * cols, Random.nextFloat() * rows * 0.6f,
                colors[k % colors.size], 26, 9f, 0.16f, 1.4f, gravity = 6f, drag = 1.2f,
            )
        }
    }

    fun update(dt: Float, frozen: Boolean) {
        clock += dt
        if (phase == MinesPhase.PLAYING && !frozen) {
            elapsed += dt
            seconds = elapsed.toInt()
        }
        if (faceTimer > 0f) {
            faceTimer -= dt
            if (faceTimer <= 0f && !finished) face = Face.HAPPY
        }
        if (phase == MinesPhase.LOST) {
            var played = 0
            for (i in 0 until n) {
                if (!boomDone[i] && clock >= boomAt[i]) {
                    boomDone[i] = true
                    val cx = x(i) + 0.5f; val cy = y(i) + 0.5f
                    particles.burst(cx, cy, Neon.Orange, 16, 6f, 0.14f, 0.6f)
                    particles.burst(cx, cy, Neon.Red, 10, 4f, 0.2f, 0.5f)
                    if (i != exploded && played < 1) {
                        Audio.play(Sfx.Brick, rate = 0.55f + Random.nextFloat() * 0.2f, volume = 0.6f)
                        played++
                    }
                    if (i != exploded) shake = max(shake, 0.25f)
                }
            }
        }
        if (!showResult && finished) {
            val delay = if (phase == MinesPhase.WON) 1.2f else 3.2f
            if (clock - endTime > delay) showResult = true
        }
        shake = max(0f, shake - dt * 2.2f)
        particles.update(dt)
        frame++
    }
}

// ---------- Disegno condiviso ----------

val NumberColors get() = listOf(
    Color.Transparent, Neon.Cyan, Neon.Green, Neon.Pink, Neon.Purple,
    Neon.Orange, Neon.Teal, Neon.Yellow, Color.White,
)

private val TileFace = Color(0xFF3B3552)
private val TileLight = Color(0xFF7C74A6)
private val TileDark = Color(0xFF17131F)

/** Casella coperta: un tasto a pixel con smusso chiaro in alto a sinistra e scuro in basso a destra. */
fun DrawScope.drawHiddenTile(topLeft: Offset, cell: Float, highlight: Float = 0f) {
    if (Look.neon) return drawHiddenTileNeon(topLeft, cell, highlight)
    if (Look.dueffe) return drawHiddenTileSmooth(topLeft, cell, highlight)
    val b = max(1f, (cell * 0.1f).roundToInt().toFloat())
    drawRect(TileDark, topLeft, Size(cell, cell))
    drawRect(TileLight, topLeft, Size(cell - b, cell - b))
    drawRect(lerp(TileFace, Neon.Pink, highlight * 0.6f), topLeft + Offset(b, b), Size(cell - 2 * b, cell - 2 * b))
    // Puntino di luce nell'angolo
    drawRect(Color.White.copy(alpha = 0.35f), topLeft + Offset(b * 1.5f, b * 1.5f), Size(b, b))
}

/** Casella scoperta: piatta e scura; si "accende" un attimo quando appare. */
fun DrawScope.drawRevealedTile(topLeft: Offset, cell: Float, anim: Float, danger: Boolean = false) {
    if (Look.neon) return drawRevealedTileNeon(topLeft, cell, anim, danger)
    if (Look.dueffe) return drawRevealedTileSmooth(topLeft, cell, anim, danger)
    val b = max(1f, (cell * 0.05f).roundToInt().toFloat())
    drawRect(Color(0xFF0B0A12), topLeft, Size(cell, cell))
    drawRect(if (danger) Color(0xFF8A1020) else Color(0xFF14121D), topLeft + Offset(b, b), Size(cell - b, cell - b))
    if (anim < 1f) drawRect(Neon.Cyan, topLeft, Size(cell, cell), alpha = (1f - anim) * 0.4f)
}

private val FLAG_A = listOf(
    "..##....",
    "..####..",
    "..######",
    "..####..",
    "..##....",
    "..W.....",
    "..W.....",
    ".WWWW...",
)
private val FLAG_B = listOf(
    "..###...",
    "..#####.",
    "..#####.",
    "..###...",
    "..#.....",
    "..W.....",
    "..W.....",
    ".WWWW...",
)

/** Bandierina a pixel che sventola a due fotogrammi. */
fun DrawScope.drawFlag(center: Offset, cell: Float, time: Float) {
    if (Look.neon) return drawFlagNeon(center, cell, time)
    if (Look.dueffe) return drawFlagSmooth(center, cell, time)
    val px = cell * 0.09f
    val art = if ((time * 3f).toInt() % 2 == 0) FLAG_A else FLAG_B
    drawPixelArt(art, center - Offset(px * 4f, px * 4f), px, mapOf('#' to Neon.Pink, 'W' to Neon.Text))
}

private val MINE = listOf(
    "....#....",
    ".#.###.#.",
    "..#####..",
    ".##W####.",
    "####R####",
    ".#######.",
    "..#####..",
    ".#.###.#.",
    "....#....",
)

/** Mina a pixel con la spia rossa che lampeggia. */
fun DrawScope.drawMine(center: Offset, cell: Float, time: Float) {
    if (Look.neon) return drawMineNeon(center, cell, time)
    if (Look.dueffe) return drawMineSmooth(center, cell, time)
    val px = cell * 0.08f
    val on = sin(time * 10f) > 0f
    drawPixelArt(MINE, center - Offset(px * 4.5f, px * 4.5f), px, mapOf('#' to Color(0xFF0A0910), 'W' to Color.White, 'R' to if (on) Neon.Red else Color(0xFF5A1018)))
}

/** Croce a pixel sulle bandierine sbagliate. */
fun DrawScope.drawCross(center: Offset, cell: Float) {
    if (Look.neon) return drawCrossNeon(center, cell)
    if (Look.dueffe) return drawCrossSmooth(center, cell)
    val px = cell * 0.08f
    val o = center - Offset(px * 3.5f, px * 3.5f)
    for (i in 0 until 7) {
        drawRect(Neon.Red, o + Offset(i * px, i * px), Size(px, px))
        drawRect(Neon.Red, o + Offset((6 - i) * px, i * px), Size(px, px))
    }
}
