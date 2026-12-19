package com.giochiclassici.arcade.games.mines

// Stile Neon: la grafica di prima del cabinato retro (fino alla v1.11), ripresa così com'era.

import androidx.compose.runtime.getValue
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
import com.giochiclassici.arcade.ui.ParticleSystem
import com.giochiclassici.arcade.ui.glowCircle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val TileTopNeon = Color(0xFF5141B5)

private val TileBottomNeon = Color(0xFF2B2274)

private val TileSideNeon = Color(0xFF120C3A)

/** Casella coperta: un piccolo tasto in rilievo. */
internal fun DrawScope.drawHiddenTileNeon(topLeft: Offset, cell: Float, highlight: Float = 0f) {
    val g = cell * 0.05f
    val w = cell - 2 * g
    val d = cell * 0.09f
    val fh = w - d
    val tl = topLeft + Offset(g, g)
    val r = CornerRadius(cell * 0.18f)
    drawRoundRect(Color.Black, tl + Offset(0f, d + cell * 0.025f), Size(w, fh), r, alpha = 0.35f)
    drawRoundRect(TileSideNeon, tl + Offset(0f, d), Size(w, fh), r)
    drawRoundRect(Brush.verticalGradient(listOf(TileTopNeon, TileBottomNeon), tl.y, tl.y + fh), tl, Size(w, fh), r)
    val i = cell * 0.04f
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0f)), tl.y + i, tl.y + fh * 0.5f),
        tl + Offset(i, i), Size(w - 2 * i, fh * 0.46f), CornerRadius(cell * 0.14f),
    )
    drawRoundRect(Neon.Cyan, tl, Size(w, fh), r, alpha = 0.22f + highlight * 0.5f, style = Stroke(cell * 0.025f))
}

/** Casella scoperta: incavata, con un piccolo "pop" quando appare. */
internal fun DrawScope.drawRevealedTileNeon(topLeft: Offset, cell: Float, anim: Float, danger: Boolean = false) {
    val g = cell * 0.05f
    val scale = 0.7f + 0.3f * com.giochiclassici.arcade.ui.easeOutBack(anim)
    val s = (cell - 2 * g) * scale
    val c = topLeft + Offset(cell / 2, cell / 2)
    val tl = c - Offset(s / 2, s / 2)
    val r = CornerRadius(cell * 0.16f)
    drawRoundRect(if (danger) Color(0xFF7A0F2A) else Color(0xFF0D0A27), tl, Size(s, s), r)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), tl.y, tl.y + s * 0.35f),
        tl, Size(s, s * 0.35f), r,
    )
    drawRoundRect(Color.White, tl, Size(s, s), r, alpha = 0.07f, style = Stroke(cell * 0.02f))
    if (anim < 1f) drawRoundRect(Neon.Cyan, tl, Size(s, s), r, alpha = (1f - anim) * 0.45f)
}

internal fun DrawScope.drawFlagNeon(center: Offset, cell: Float, time: Float) {
    val h = cell * 0.56f
    val base = center + Offset(-cell * 0.1f, h / 2)
    val top = base - Offset(0f, h)
    drawLine(Neon.Text, base, top, cell * 0.06f, StrokeCap.Round)
    drawLine(Neon.Text, base + Offset(-cell * 0.16f, 0f), base + Offset(cell * 0.2f, 0f), cell * 0.06f, StrokeCap.Round)
    val wave = sin(time * 6f) * cell * 0.04f
    val p = Path().apply {
        moveTo(top.x, top.y)
        quadraticTo(top.x + cell * 0.2f, top.y + cell * 0.06f + wave, top.x + cell * 0.38f, top.y + cell * 0.14f + wave)
        quadraticTo(top.x + cell * 0.2f, top.y + cell * 0.22f - wave, top.x, top.y + cell * 0.3f)
        close()
    }
    drawCircle(
        Brush.radialGradient(listOf(Neon.Pink.copy(alpha = 0.45f), Color.Transparent), top + Offset(cell * 0.15f, cell * 0.15f), cell * 0.45f),
        cell * 0.45f, top + Offset(cell * 0.15f, cell * 0.15f),
    )
    drawPath(p, Neon.Pink)
}

internal fun DrawScope.drawMineNeon(center: Offset, cell: Float, time: Float) {
    val r = cell * 0.22f
    for (k in 0 until 8) {
        val a = k * PI.toFloat() / 4f
        drawLine(Color(0xFF2A2440), center, center + Offset(cos(a), sin(a)) * (r * 1.55f), cell * 0.07f, StrokeCap.Round)
    }
    glowCircle(Color(0xFF2A2440), center, r, cell * 0.35f, 0f)
    drawCircle(Neon.Red, r * 0.35f, center, alpha = 0.6f + 0.4f * sin(time * 10f))
    drawCircle(Color.White, r * 0.22f, center + Offset(-r * 0.4f, -r * 0.4f), alpha = 0.6f)
}

internal fun DrawScope.drawCrossNeon(center: Offset, cell: Float) {
    val r = cell * 0.3f
    drawLine(Neon.Red, center - Offset(r, r), center + Offset(r, r), cell * 0.08f, StrokeCap.Round)
    drawLine(Neon.Red, center + Offset(r, -r), center + Offset(-r, r), cell * 0.08f, StrokeCap.Round)
}
