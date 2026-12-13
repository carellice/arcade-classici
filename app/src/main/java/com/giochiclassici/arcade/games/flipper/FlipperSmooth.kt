package com.giochiclassici.arcade.games.flipper

import androidx.compose.ui.geometry.CornerRadius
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
import kotlin.math.cos
import kotlin.math.sin

// Disegno vettoriale fluido dei giochi: lo usa lo stile Dueffe (quello a pixel è per lo stile retro).


private fun DrawScope.neonLineSmooth(a: Offset, b: Offset, color: Color, width: Float = 6f) {
    drawLine(color.copy(alpha = 0.08f), a, b, width * 2.5f, StrokeCap.Round)
    drawLine(color, a, b, width, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.5f), a, b, width * 0.3f, StrokeCap.Round)
}


private fun DrawScope.neonSegSmooth(s: Seg, color: Color, width: Float = 6f) =
    neonLineSmooth(Offset(s.ax, s.ay), Offset(s.bx, s.by), color, width)

/** Flipper a goccia: largo al perno, sottile in punta. */
fun DrawScope.drawFlipperBatSmooth(pivot: Offset, tip: Offset, r: Float, color: Color) {
    val dx = tip.x - pivot.x; val dy = tip.y - pivot.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy)
    val nx = -dy / len; val ny = dx / len
    val r0 = r * 1.15f; val r1 = r * 0.75f
    val p = Path().apply {
        moveTo(pivot.x + nx * r0, pivot.y + ny * r0)
        lineTo(tip.x + nx * r1, tip.y + ny * r1)
        lineTo(tip.x - nx * r1, tip.y - ny * r1)
        lineTo(pivot.x - nx * r0, pivot.y - ny * r0)
        close()
    }
    drawPath(p, Color.Black.copy(alpha = 0.45f), style = Stroke(r * 0.6f))
    drawLine(color.copy(alpha = 0.22f), pivot, tip, r * 3.4f, StrokeCap.Round)
    drawPath(p, Brush.linearGradient(listOf(Color.White, color, lerp(color, Neon.Bg0, 0.4f)), pivot, tip))
    drawCircle(color, r1, tip)
    drawCircle(lerp(color, Color.White, 0.3f), r0, pivot)
    drawCircle(Neon.Bg0, r0 * 0.4f, pivot)
}

fun DrawScope.drawPinballSmooth(c: Offset, r: Float, trail: List<Pair<Float, Float>> = emptyList()) {
    trail.forEachIndexed { i, (x, y) ->
        val a = 1f - i / (trail.size + 1f)
        drawCircle(Neon.Cyan, r * (0.35f + 0.6f * a), Offset(x, y), alpha = a * 0.22f)
    }
    glowCircle(Neon.Cyan, c, r, r * 1.2f, 0.4f)
    drawCircle(
        Brush.radialGradient(listOf(Color.White, Color(0xFFB9C3D6), Color(0xFF4A5068)), c - Offset(r * 0.35f, r * 0.4f), r * 1.4f),
        r, c,
    )
}


fun DrawScope.drawBumperSmooth(c: Offset, r: Float, color: Color, flash: Float) {
    drawCircle(Color.Black.copy(alpha = 0.45f), r * 1.05f, c + Offset(0f, r * 0.18f))
    glowCircle(color, c, r, r * (0.7f + flash * 0.8f), 0.35f + flash * 0.4f)
    drawCircle(lerp(color, Neon.Bg0, 0.45f), r * 0.78f, c)
    drawCircle(lerp(color, Color.White, 0.25f + flash * 0.6f), r * 0.52f, c)
    drawCircle(Color.White, r * 0.78f, c, alpha = 0.6f, style = Stroke(r * 0.08f))
    if (flash > 0f) drawCircle(Color.White, r * (1f + (1f - flash) * 0.7f), c, alpha = flash * 0.6f, style = Stroke(5f))
}


fun DrawScope.drawFlipperTableSmooth(g: FlipperGame) {
    val w = FlipperGame.W; val h = FlipperGame.H
    // Ogni livello ha il suo colore di pareti e griglia.
    val tint = listOf(Neon.Red, Neon.Purple, Neon.Green)[(g.level - 1) % 3]
    // Piano del tavolo
    drawRect(Brush.verticalGradient(listOf(Neon.Bg1, Neon.Panel, Neon.Bg0)), Offset.Zero, Size(w, h))
    for (y in 1..16) drawLine(tint.copy(alpha = 0.04f), Offset(40f, y * 100f), Offset(885f, y * 100f), 2f)
    for (x in 1..8) drawLine(tint.copy(alpha = 0.04f), Offset(x * 100f + 40f, 300f), Offset(x * 100f + 40f, h), 2f)
    // Freccia guida dello scivolo, al centro
    for (k in 0..2) {
        val y = 1060f + k * 38f
        val a = if (((g.clock * 3).toInt() % 3) == k) 0.9f else 0.25f
        drawPath(Path().apply { moveTo(422f, y); lineTo(462f, y - 26f); lineTo(502f, y) }, Neon.Yellow, alpha = a, style = Stroke(6f, cap = StrokeCap.Round))
    }
    // Moltiplicatore stampato sul tavolo
    for (m in 1..5) {
        val c = Offset(262f + (m - 1) * 50f, 1000f)
        val on = m <= g.multiplier
        drawCircle(if (on) Neon.Yellow else Neon.TextDim, 15f, c, alpha = if (on) 0.95f else 0.2f)
    }

    for (s in g.walls) neonSegSmooth(s, tint)
    // Corridoio di lancio
    drawRect(tint.copy(alpha = 0.06f), Offset(885f, 560f), Size(75f, h - 560f))

    // Rollover in alto
    for (r in g.rollovers) {
        val c = Offset(r.x, r.y)
        drawLine(Neon.TextDim.copy(alpha = 0.35f), c - Offset(0f, 46f), c + Offset(0f, 46f), 3f)
        if (r.lit) glowCircle(Neon.Yellow, c, 13f, 22f, 0.6f) else drawCircle(Neon.TextDim, 13f, c, alpha = 0.35f, style = Stroke(3f))
    }

    // Bersagli abbattibili
    for (t in g.targets) {
        val s = t.seg
        if (t.down) {
            drawLine(Neon.Green.copy(alpha = 0.25f), Offset(s.ax, s.ay), Offset(s.bx, s.by), 4f, StrokeCap.Round)
        } else {
            val tl = Offset(s.ax, s.ay - 12f)
            glowRoundRect(Neon.Green, tl, Size(s.bx - s.ax, 24f), 8f, glow = 8f + t.flash * 10f,
                fill = Brush.verticalGradient(listOf(Color.White, Neon.Green, lerp(Neon.Green, Neon.Bg0, 0.4f)), tl.y, tl.y + 24f))
        }
    }

    // Fionde
    for (s in g.slings) {
        val p = Path().apply {
            moveTo(s.a.ax, s.a.ay); lineTo(s.others[0].bx, s.others[0].by); lineTo(s.a.bx, s.a.by); close()
        }
        drawPath(p, Neon.Pink.copy(alpha = 0.12f + s.flash * 0.35f))
        for (o in s.others) neonSegSmooth(o, Neon.Purple, 5f)
        neonSegSmooth(s.a, lerp(Neon.Pink, Color.White, s.flash * 0.7f), 7f + s.flash * 4f)
    }

    for (p in g.posts) {
        glowCircle(Neon.Purple, Offset(p.x, p.y), p.r, p.r * (0.8f + p.flash), 0.4f + p.flash * 0.4f)
        drawCircle(Color.White, p.r * 0.45f, Offset(p.x, p.y), alpha = 0.5f + p.flash * 0.5f)
    }
    val colors = listOf(Neon.Pink, Neon.Cyan, Neon.Orange)
    g.bumpers.forEachIndexed { i, b -> drawBumperSmooth(Offset(b.x, b.y), b.r, colors[i % colors.size], b.flash) }

    // Molla
    val top = FlipperGame.PLUNGER_Y + g.charge * 50f
    drawRect(Neon.TextDim.copy(alpha = 0.5f), Offset(905f, top + 8f), Size(34f, h - top))
    var y = top + 14f
    while (y < h) { drawLine(Neon.Orange, Offset(900f, y), Offset(944f, y + 8f), 4f); y += 22f - g.charge * 8f }
    drawRoundRect(Neon.Orange, Offset(893f, top - 2f), Size(58f, 14f), CornerRadius(6f))

    for (f in g.flippers) drawFlipperBatSmooth(Offset(f.px, f.py), Offset(f.tipX, f.tipY), Flipper.RADIUS, Neon.Cyan)

    if (g.phase != FPhase.DRAINED && g.phase != FPhase.OVER) for (b in g.balls) drawPinballSmooth(Offset(b.x, b.y), FlipperGame.R, b.trail.toList())
}

/** Miniatura animata per il menu e il tutorial. */
fun DrawScope.drawFlipperPreviewSmooth(time: Float) {
    val w = size.width; val h = size.height
    val s = w / 100f
    neonLineSmooth(Offset(6 * s, 0f), Offset(6 * s, h * 0.62f), Neon.Red, 1.6f * s)
    neonLineSmooth(Offset(94 * s, 0f), Offset(94 * s, h * 0.62f), Neon.Red, 1.6f * s)
    neonLineSmooth(Offset(6 * s, h * 0.62f), Offset(30 * s, h * 0.82f), Neon.Red, 1.6f * s)
    neonLineSmooth(Offset(94 * s, h * 0.62f), Offset(70 * s, h * 0.82f), Neon.Red, 1.6f * s)
    val pulse = ((time * 1.6f) % 1f)
    drawBumperSmooth(Offset(32 * s, h * 0.22f), 9 * s, Neon.Pink, if (pulse < 0.3f) 1f - pulse / 0.3f else 0f)
    drawBumperSmooth(Offset(68 * s, h * 0.22f), 9 * s, Neon.Cyan, if (abs(pulse - 0.5f) < 0.15f) 1f else 0f)
    drawBumperSmooth(Offset(50 * s, h * 0.42f), 9 * s, Neon.Orange, 0f)
    val flipL = if ((time * 1.6f) % 2f < 0.25f) -0.45f else 0.5f
    val flipR = if (((time * 1.6f) + 1f) % 2f < 0.25f) -0.45f else 0.5f
    val len = 17f * s
    val pl = Offset(30 * s, h * 0.83f); val pr = Offset(70 * s, h * 0.83f)
    drawFlipperBatSmooth(pl, pl + Offset(cos(flipL) * len, sin(flipL) * len), 2.4f * s, Neon.Cyan)
    drawFlipperBatSmooth(pr, pr + Offset(-cos(flipR) * len, sin(flipR) * len), 2.4f * s, Neon.Cyan)
    val bx = 50f + sin(time * 2.1f) * 30f
    val by = 0.55f - abs(sin(time * 1.6f * Math.PI.toFloat() / 2f)) * 0.42f
    drawPinballSmooth(Offset(bx * s, h * by), 4f * s)
}
