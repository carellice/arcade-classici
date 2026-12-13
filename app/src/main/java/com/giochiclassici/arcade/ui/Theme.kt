package com.giochiclassici.arcade.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * I colori dell'app. Cambiano con lo stile scelto nelle Opzioni:
 * - retro: nero da sala giochi e colori a fosfori pieni, come su un monitor CRT;
 * - dueffe: fondo quasi nero, superfici calde, avorio e oro, con tinte morbide per distinguere i pezzi dei giochi.
 * Sono letti a ogni disegno, quindi il cambio di stile si vede subito ovunque.
 * (Il nome Neon resta per non toccare ogni gioco.)
 */
object Neon {
    private fun pick(retro: Color, dueffe: Color) = if (Look.dueffe) dueffe else retro

    val Bg0 get() = pick(Color(0xFF0A0910), DF.Bg)
    val Bg1 get() = pick(Color(0xFF15131D), DF.BgElevated)
    val Panel get() = pick(Color(0xFF1B1924), DF.Surface)
    val PanelHi get() = pick(Color(0xFF292636), DF.SurfaceHigh)
    val Cyan get() = pick(Color(0xFF3FD8F2), Color(0xFFA9DCE3))
    val Pink get() = pick(Color(0xFFFF4F9A), DF.Error)
    val Yellow get() = pick(Color(0xFFFFCB2F), DF.Primary)
    val Green get() = pick(Color(0xFF4BE36B), DF.Success)
    val Orange get() = pick(Color(0xFFFF8A2A), DF.PrimaryStrong)
    val Purple get() = pick(Color(0xFFA07CFF), Color(0xFFCBB4F0))
    val Red get() = pick(Color(0xFFFF4343), Color(0xFFFF7A66))
    val Teal get() = pick(Color(0xFF2FD4AE), Color(0xFF93E2CC))
    val Text get() = pick(Color(0xFFF3EEDF), DF.Text)
    val TextDim get() = pick(Color(0xFF8F8A9E), DF.Muted)

    /** Cornice del monitor e plastica scura del cabinato. */
    val Bezel get() = pick(Color(0xFF050407), DF.Bg)
    val Plastic get() = pick(Color(0xFF1F1C27), DF.Surface)
    val Cream get() = pick(Color(0xFFFFF1C9), DF.Secondary)
}

/** Cerchio con alone luminoso. */
fun DrawScope.glowCircle(
    color: Color,
    center: Offset,
    radius: Float,
    glow: Float = radius * 0.9f,
    intensity: Float = 0.32f,
) {
    // Alone contenuto: un bagliore da fosfori, non un neon. In Dueffe solo un velo appena accennato.
    val g = glow * (if (Look.dueffe) 0.35f else 0.6f)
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
