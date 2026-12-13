package com.giochiclassici.arcade.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Palette "cabinato": nero da sala giochi e colori a fosfori pieni, come su un monitor CRT.
 * (Il nome Neon resta per non toccare ogni gioco.)
 */
object Neon {
    val Bg0 = Color(0xFF0A0910)
    val Bg1 = Color(0xFF15131D)
    val Panel = Color(0xFF1B1924)
    val PanelHi = Color(0xFF292636)
    val Cyan = Color(0xFF3FD8F2)
    val Pink = Color(0xFFFF4F9A)
    val Yellow = Color(0xFFFFCB2F)
    val Green = Color(0xFF4BE36B)
    val Orange = Color(0xFFFF8A2A)
    val Purple = Color(0xFFA07CFF)
    val Red = Color(0xFFFF4343)
    val Teal = Color(0xFF2FD4AE)
    val Text = Color(0xFFF3EEDF)
    val TextDim = Color(0xFF8F8A9E)

    /** Cornice del monitor e plastica scura del cabinato. */
    val Bezel = Color(0xFF050407)
    val Plastic = Color(0xFF1F1C27)
    val Cream = Color(0xFFFFF1C9)
}

/** Cerchio con alone luminoso. */
fun DrawScope.glowCircle(
    color: Color,
    center: Offset,
    radius: Float,
    glow: Float = radius * 0.9f,
    intensity: Float = 0.32f,
) {
    // Alone contenuto: un bagliore da fosfori, non un neon.
    val g = glow * 0.6f
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = intensity * 0.6f), Color.Transparent), center, radius + g),
        radius + g,
        center,
    )
    drawCircle(color, radius, center)
}

/** Rettangolo arrotondato con alone a strati. */
fun DrawScope.glowRoundRect(
    color: Color,
    topLeft: Offset,
    size: Size,
    corner: Float,
    glow: Float = 6f,
    intensity: Float = 0.18f,
    fill: Brush? = null,
) {
    for (i in 2 downTo 1) {
        val g = glow * 0.6f * i / 2f
        drawRoundRect(
            color.copy(alpha = intensity * 0.25f),
            Offset(topLeft.x - g, topLeft.y - g),
            Size(size.width + 2 * g, size.height + 2 * g),
            CornerRadius(corner + g),
        )
    }
    drawRoundRect(fill ?: SolidColor(color), topLeft, size, CornerRadius(corner))
}

fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}

fun easeOutCubic(t: Float): Float {
    val x = 1f - t
    return 1f - x * x * x
}
