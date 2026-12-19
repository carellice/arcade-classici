package com.giochiclassici.arcade.games.flipper

import androidx.compose.ui.geometry.CornerRadius
import com.giochiclassici.arcade.ui.Look
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.glowCircle
import com.giochiclassici.arcade.ui.glowRoundRect
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.math.cos
import kotlin.math.sin

/** Linea "rasterizzata": una catena di quadratini allineati alla griglia, come su un vecchio monitor. */
private fun DrawScope.pixLine(a: Offset, b: Offset, color: Color, px: Float, alpha: Float = 1f) {
    val len = (b - a).getDistance()
    val n = (len / (px * 0.5f)).toInt().coerceAtLeast(1)
    var lastX = Float.NaN; var lastY = Float.NaN
    for (i in 0..n) {
        val p = a + (b - a) * (i / n.toFloat())
        val x = floor(p.x / px) * px; val y = floor(p.y / px) * px
        if (x == lastX && y == lastY) continue
        lastX = x; lastY = y
        drawRect(color, Offset(x - px / 2, y - px / 2), Size(px, px), alpha)
    }
}

/** Disco a pixel: righe di quadratini dentro il cerchio. */
private fun DrawScope.pixDisc(c: Offset, r: Float, px: Float, color: Color, alpha: Float = 1f) {
    val n = ceil(r / px).toInt()
    for (j in -n until n) {
        val y = (j + 0.5f) * px
        val half = sqrt(max(0f, r * r - y * y))
        val cols = floor(half / px).toInt()
        if (cols > 0) drawRect(color, Offset(floor(c.x / px) * px - cols * px, floor(c.y / px) * px + j * px), Size(cols * 2 * px, px), alpha)
    }
}

private fun DrawScope.neonLine(a: Offset, b: Offset, color: Color, width: Float = 6f) {
    val px = max(width * 1.3f, 2f)
    pixLine(a + Offset(px * 0.6f, px * 0.8f), b + Offset(px * 0.6f, px * 0.8f), Color.Black, px, 0.5f)
    pixLine(a, b, color, px)
}

private fun DrawScope.neonSeg(s: Seg, color: Color, width: Float = 6f) =
    neonLine(Offset(s.ax, s.ay), Offset(s.bx, s.by), color, width)

/** Aletta a pixel: dischi che si assottigliano dal perno alla punta. */
fun DrawScope.drawFlipperBat(pivot: Offset, tip: Offset, r: Float, color: Color) {
    if (Look.neon) return drawFlipperBatNeon(pivot, tip, r, color)
    if (Look.dueffe) return drawFlipperBatSmooth(pivot, tip, r, color)
    val px = max(r * 0.4f, 1.5f)
    val n = 10
    for (k in 0..n) {
        val t = k / n.toFloat()
        val c = pivot + (tip - pivot) * t
        pixDisc(c + Offset(px, px * 1.5f), r * (1.15f - 0.4f * t), px, Color.Black, 0.45f)
    }
    for (k in 0..n) {
        val t = k / n.toFloat()
        val c = pivot + (tip - pivot) * t
        pixDisc(c, r * (1.15f - 0.4f * t), px, lerp(color, Color.Black, 0.3f))
    }
    for (k in 0..n) {
        val t = k / n.toFloat()
        val c = pivot + (tip - pivot) * t
        pixDisc(c - Offset(0f, px), r * (0.8f - 0.35f * t), px, color)
    }
    pixDisc(pivot, r * 0.45f, px, Neon.Bezel)
}

fun DrawScope.drawPinball(c: Offset, r: Float, trail: List<Pair<Float, Float>> = emptyList()) {
    if (Look.neon) return drawPinballNeon(c, r, trail)
    if (Look.dueffe) return drawPinballSmooth(c, r, trail)
    val px = max(r / 4f, 1.5f)
    trail.forEachIndexed { i, (x, y) ->
        val a = 1f - i / (trail.size + 1f)
        val h = r * (0.3f + 0.5f * a)
        drawRect(Neon.Cyan, Offset(x - h, y - h), Size(h * 2, h * 2), alpha = a * 0.25f)
    }
    pixDisc(c + Offset(px, px * 1.5f), r, px, Color.Black, 0.4f)
    pixDisc(c, r, px, Color(0xFF6A7088))
    pixDisc(c - Offset(px * 0.5f, px * 0.5f), r * 0.8f, px, Color(0xFFC9D0E0))
    drawRect(Color.White, Offset(floor((c.x - r * 0.45f) / px) * px, floor((c.y - r * 0.45f) / px) * px), Size(px, px))
}

/** Bumper a pixel: anello scuro, cappello colorato, centro chiaro; quando viene colpito si accende. */
fun DrawScope.drawBumper(c: Offset, r: Float, color: Color, flash: Float) {
    if (Look.neon) return drawBumperNeon(c, r, color, flash)
    if (Look.dueffe) return drawBumperSmooth(c, r, color, flash)
    val px = max(r / 7f, 1.5f)
    pixDisc(c + Offset(0f, r * 0.18f), r * 1.05f, px, Color.Black, 0.45f)
    pixDisc(c, r, px, lerp(color, Color.White, flash * 0.6f))
    pixDisc(c, r * 0.78f, px, lerp(color, Neon.Bg0, 0.45f))
    pixDisc(c, r * 0.52f, px, lerp(color, Color.White, 0.25f + flash * 0.6f))
    if (flash > 0f) {
        // Anello di quadratini che si allarga
        val rr = r * (1f + (1f - flash) * 0.7f)
        for (k in 0 until 16) {
            val ang = k * Math.PI.toFloat() / 8f
            drawRect(Color.White, c + Offset(cos(ang) * rr - px / 2, sin(ang) * rr - px / 2), Size(px, px), alpha = flash * 0.8f)
        }
    }
}

fun DrawScope.drawFlipperTable(g: FlipperGame) {
    if (Look.neon) return drawFlipperTableNeon(g)
    if (Look.dueffe) return drawFlipperTableSmooth(g)
    val w = FlipperGame.W; val h = FlipperGame.H
    // Ogni livello ha il suo colore di pareti e griglia.
    val tint = listOf(Neon.Red, Neon.Purple, Neon.Green)[(g.level - 1) % 3]
    // Piano del tavolo
    drawRect(Color(0xFF0B0A12), Offset.Zero, Size(w, h))
    // Puntini di griglia
    for (y in 1..16) for (x in 0..8) drawRect(tint, Offset(x * 100f + 40f - 3f, y * 100f - 3f), Size(6f, 6f), alpha = 0.12f)
    // Freccia guida dello scivolo, al centro
    for (k in 0..2) {
        val y = 1060f + k * 38f
        val a = if (((g.clock * 3).toInt() % 3) == k) 0.9f else 0.25f
        pixLine(Offset(422f, y), Offset(462f, y - 26f), Neon.Yellow, 8f, a)
        pixLine(Offset(462f, y - 26f), Offset(502f, y), Neon.Yellow, 8f, a)
    }
    // Moltiplicatore stampato sul tavolo
    for (m in 1..5) {
        val c = Offset(262f + (m - 1) * 50f, 1000f)
        val on = m <= g.multiplier
        pixDisc(c, 15f, 5f, if (on) Neon.Yellow else Neon.TextDim, if (on) 0.95f else 0.2f)
    }

    for (s in g.walls) neonSeg(s, tint)
    // Corridoio di lancio
    drawRect(tint.copy(alpha = 0.06f), Offset(885f, 560f), Size(75f, h - 560f))

    // Rollover in alto
    for (r in g.rollovers) {
        val c = Offset(r.x, r.y)
        pixLine(c - Offset(0f, 46f), c + Offset(0f, 46f), Neon.TextDim, 4f, 0.35f)
        if (r.lit) pixDisc(c, 14f, 4f, Neon.Yellow) else pixDisc(c, 14f, 4f, Neon.TextDim, 0.35f)
    }

    // Bersagli abbattibili
    for (t in g.targets) {
        val s = t.seg
        if (t.down) {
            pixLine(Offset(s.ax, s.ay), Offset(s.bx, s.by), Neon.Green, 5f, 0.25f)
        } else {
            val tl = Offset(s.ax, s.ay - 12f)
            val sz = Size(s.bx - s.ax, 24f)
            drawRect(Color.Black, tl + Offset(4f, 6f), sz, alpha = 0.45f)
            drawRect(lerp(Neon.Green, Color.Black, 0.45f), tl, sz)
            drawRect(lerp(Neon.Green, Color.White, t.flash * 0.7f), tl, Size(sz.width - 4f, sz.height - 6f))
            drawRect(Color.White, tl + Offset(4f, 4f), Size(sz.width - 12f, 4f), alpha = 0.6f)
        }
    }

    // Fionde
    for (s in g.slings) {
        val p = Path().apply {
            moveTo(s.a.ax, s.a.ay); lineTo(s.others[0].bx, s.others[0].by); lineTo(s.a.bx, s.a.by); close()
        }
        drawPath(p, Neon.Pink.copy(alpha = 0.12f + s.flash * 0.35f))
        for (o in s.others) neonSeg(o, Neon.Purple, 5f)
        neonSeg(s.a, lerp(Neon.Pink, Color.White, s.flash * 0.7f), 7f + s.flash * 4f)
    }

    for (p in g.posts) {
        pixDisc(Offset(p.x, p.y), p.r, max(p.r / 4f, 2f), lerp(Neon.Purple, Color.White, p.flash * 0.6f))
        pixDisc(Offset(p.x, p.y), p.r * 0.45f, max(p.r / 4f, 2f), Color.White, 0.5f + p.flash * 0.5f)
    }
    val colors = listOf(Neon.Pink, Neon.Cyan, Neon.Orange)
    g.bumpers.forEachIndexed { i, b -> drawBumper(Offset(b.x, b.y), b.r, colors[i % colors.size], b.flash) }

    // Molla
    val top = FlipperGame.PLUNGER_Y + g.charge * 50f
    drawRect(Neon.TextDim.copy(alpha = 0.5f), Offset(905f, top + 8f), Size(34f, h - top))
    var y = top + 14f
    while (y < h) { drawRect(Neon.Orange, Offset(900f, y), Size(44f, 6f)); y += 22f - g.charge * 8f }
    drawRect(Neon.Orange, Offset(893f, top - 2f), Size(58f, 14f))

    for (f in g.flippers) drawFlipperBat(Offset(f.px, f.py), Offset(f.tipX, f.tipY), Flipper.RADIUS, Neon.Cyan)

    if (g.phase != FPhase.DRAINED && g.phase != FPhase.OVER) for (b in g.balls) drawPinball(Offset(b.x, b.y), FlipperGame.R, b.trail.toList())
}

/** Miniatura animata per il menu e il tutorial. */
fun DrawScope.drawFlipperPreview(time: Float) {
    if (Look.neon) return drawFlipperPreviewNeon(time)
    if (Look.dueffe) return drawFlipperPreviewSmooth(time)
    val w = size.width; val h = size.height
    val s = w / 100f
    neonLine(Offset(6 * s, 0f), Offset(6 * s, h * 0.62f), Neon.Red, 1.6f * s)
    neonLine(Offset(94 * s, 0f), Offset(94 * s, h * 0.62f), Neon.Red, 1.6f * s)
    neonLine(Offset(6 * s, h * 0.62f), Offset(30 * s, h * 0.82f), Neon.Red, 1.6f * s)
    neonLine(Offset(94 * s, h * 0.62f), Offset(70 * s, h * 0.82f), Neon.Red, 1.6f * s)
    val pulse = ((time * 1.6f) % 1f)
    drawBumper(Offset(32 * s, h * 0.22f), 9 * s, Neon.Pink, if (pulse < 0.3f) 1f - pulse / 0.3f else 0f)
    drawBumper(Offset(68 * s, h * 0.22f), 9 * s, Neon.Cyan, if (abs(pulse - 0.5f) < 0.15f) 1f else 0f)
    drawBumper(Offset(50 * s, h * 0.42f), 9 * s, Neon.Orange, 0f)
    val flipL = if ((time * 1.6f) % 2f < 0.25f) -0.45f else 0.5f
    val flipR = if (((time * 1.6f) + 1f) % 2f < 0.25f) -0.45f else 0.5f
    val len = 17f * s
    val pl = Offset(30 * s, h * 0.83f); val pr = Offset(70 * s, h * 0.83f)
    drawFlipperBat(pl, pl + Offset(cos(flipL) * len, sin(flipL) * len), 2.4f * s, Neon.Cyan)
    drawFlipperBat(pr, pr + Offset(-cos(flipR) * len, sin(flipR) * len), 2.4f * s, Neon.Cyan)
    val bx = 50f + sin(time * 2.1f) * 30f
    val by = 0.55f - abs(sin(time * 1.6f * Math.PI.toFloat() / 2f)) * 0.42f
    drawPinball(Offset(bx * s, h * by), 4f * s)
}
