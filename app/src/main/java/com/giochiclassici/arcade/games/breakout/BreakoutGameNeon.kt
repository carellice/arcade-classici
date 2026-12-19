package com.giochiclassici.arcade.games.breakout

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.ParticleSystem
import com.giochiclassici.arcade.ui.glowCircle
import com.giochiclassici.arcade.ui.glowRoundRect
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// ---------- Disegno condiviso ----------

internal fun DrawScope.drawBrickNeon(br: Brick, yOffset: Float = 0f, alpha: Float = 1f) {
    val depth = br.h * 0.2f
    val tl = Offset(br.x, br.y + yOffset)
    val s = Size(br.w, br.h - depth)
    val r = br.h * 0.26f
    // Ombra e fianco: danno spessore al mattone
    drawRoundRect(Color.Black, tl + Offset(0f, depth + 3f), s, CornerRadius(r), alpha = 0.35f * alpha)
    val sideColor = if (br.steel) Color(0xFF353B4A) else lerp(br.color, Color.Black, 0.55f)
    drawRoundRect(sideColor, tl + Offset(0f, depth), s, CornerRadius(r), alpha = alpha)
    if (br.steel) {
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFFC9D1E0), Color(0xFF5B6478)), tl.y, tl.y + s.height),
            tl, s, CornerRadius(r), alpha = alpha,
        )
        drawRoundRect(Color.White, tl, s, CornerRadius(r), alpha = 0.35f * alpha, style = Stroke(2f))
        for (dx in listOf(0.15f, 0.85f)) drawCircle(Color(0xFF3A4152), 3.5f, tl + Offset(s.width * dx, s.height / 2), alpha = alpha)
    } else {
        val dmg = 1f - br.hp / br.maxHp.toFloat()
        val base = lerp(br.color, Color(0xFF2A2050), dmg * 0.45f)
        glowRoundRect(
            base, tl, s, r, glow = 9f, intensity = 0.22f * alpha,
            fill = Brush.verticalGradient(listOf(lerp(base, Color.White, 0.3f), base, lerp(base, Color.Black, 0.25f)), tl.y, tl.y + s.height),
        )
        drawRoundRect(Color.White, tl + Offset(s.width * 0.08f, s.height * 0.12f), Size(s.width * 0.84f, s.height * 0.16f), CornerRadius(r), alpha = 0.3f * alpha)
        // Indicatori di resistenza
        for (k in 1 until br.hp) {
            val inset = 5f + (k - 1) * 5f
            drawRoundRect(
                Color.White, tl + Offset(inset, inset), Size(s.width - 2 * inset, s.height - 2 * inset),
                CornerRadius(r * 0.6f), alpha = 0.45f * alpha, style = Stroke(2f),
            )
        }
        if (dmg > 0f) {
            val p = Path().apply {
                moveTo(tl.x + s.width * 0.3f, tl.y)
                lineTo(tl.x + s.width * 0.42f, tl.y + s.height * 0.45f)
                lineTo(tl.x + s.width * 0.34f, tl.y + s.height * 0.6f)
                lineTo(tl.x + s.width * 0.48f, tl.y + s.height)
                moveTo(tl.x + s.width * 0.42f, tl.y + s.height * 0.45f)
                lineTo(tl.x + s.width * 0.62f, tl.y + s.height * 0.35f)
            }
            drawPath(p, Color.Black, alpha = 0.5f * alpha, style = Stroke(2.5f))
        }
    }
    if (br.flash > 0f) drawRoundRect(Color.White, tl, s, CornerRadius(r), alpha = br.flash * 0.7f * alpha)
}

internal fun DrawScope.drawPaddleNeon(cx: Float, cy: Float, w: Float, h: Float, bounce: Float = 0f, color: Color = Neon.Cyan) {
    val sq = 1f - bounce * 0.15f
    val hh = h * sq
    val ww = w * (1f + bounce * 0.05f)
    val tl = Offset(cx - ww / 2, cy - hh / 2 + (h - hh))
    drawRoundRect(Color.Black, tl + Offset(0f, h * 0.55f + 4f), Size(ww, hh), CornerRadius(hh / 2), alpha = 0.4f)
    drawRoundRect(lerp(color, Color.Black, 0.6f), tl + Offset(0f, h * 0.4f), Size(ww, hh), CornerRadius(hh / 2))
    glowRoundRect(
        color, tl, Size(ww, hh), hh / 2, glow = 16f, intensity = 0.35f,
        fill = Brush.verticalGradient(listOf(Color.White, color, lerp(color, Neon.Bg0, 0.4f)), tl.y, tl.y + hh),
    )
    drawRoundRect(Neon.Pink, Offset(cx - ww / 2 + 6f, tl.y + hh * 0.35f), Size(14f, hh * 0.3f), CornerRadius(4f))
    drawRoundRect(Neon.Pink, Offset(cx + ww / 2 - 20f, tl.y + hh * 0.35f), Size(14f, hh * 0.3f), CornerRadius(4f))
}

internal fun DrawScope.drawBallNeon(b: Offset, r: Float, trail: List<Offset>, fire: Boolean) {
    val c = if (fire) Neon.Orange else Color.White
    val glow = if (fire) Neon.Yellow else Neon.Cyan
    for ((i, p) in trail.withIndex()) {
        val a = 1f - i / trail.size.toFloat()
        drawCircle(glow, r * (0.3f + 0.7f * a), p, alpha = a * 0.25f)
    }
    glowCircle(glow, b, r * 1.05f, r * 1.8f, 0.5f)
    drawCircle(c, r * 0.85f, b)
}

internal fun DrawScope.drawCapsuleNeon(center: Offset, type: PowerType, time: Float) {
    val w = 64f; val h = 30f
    val tl = center - Offset(w / 2, h / 2)
    val pulse = 0.5f + 0.5f * sin(time * 8f)
    glowRoundRect(
        type.color, tl, Size(w, h), h / 2, glow = 10f + 6f * pulse, intensity = 0.35f,
        fill = Brush.verticalGradient(listOf(Color.White, type.color, lerp(type.color, Neon.Bg0, 0.5f)), tl.y, tl.y + h),
    )
}
