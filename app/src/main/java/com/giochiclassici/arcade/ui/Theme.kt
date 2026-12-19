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
 * - dueffe: fondo quasi nero, superfici calde, avorio e oro, con tinte morbide per distinguere i pezzi dei giochi;
 * - neon: blu notte synthwave e colori neon accesi, quelli di prima del cabinato.
 * Sono letti a ogni disegno, quindi il cambio di stile si vede subito ovunque.
 * (Il nome Neon resta per non toccare ogni gioco.)
 */
object Neon {
    private fun pick(retro: Color, dueffe: Color, neon: Color = retro) = if (Look.dueffe) dueffe else if (Look.neon) neon else retro

    val Bg0 get() = pick(Color(0xFF0A0910), DF.Bg, Color(0xFF07061A))
    val Bg1 get() = pick(Color(0xFF15131D), DF.BgElevated, Color(0xFF140B36))
    val Panel get() = pick(Color(0xFF1B1924), DF.Surface, Color(0xFF181240))
    val PanelHi get() = pick(Color(0xFF292636), DF.SurfaceHigh, Color(0xFF241A5C))
    val Cyan get() = pick(Color(0xFF3FD8F2), Color(0xFFA9DCE3), Color(0xFF22F2FF))
    val Pink get() = pick(Color(0xFFFF4F9A), DF.Error, Color(0xFFFF3EA5))
    val Yellow get() = pick(Color(0xFFFFCB2F), DF.Primary, Color(0xFFFFE14D))
    val Green get() = pick(Color(0xFF4BE36B), DF.Success, Color(0xFF3DFF8B))
    val Orange get() = pick(Color(0xFFFF8A2A), DF.PrimaryStrong, Color(0xFFFF8A3D))
    val Purple get() = pick(Color(0xFFA07CFF), Color(0xFFCBB4F0), Color(0xFFA56BFF))
    val Red get() = pick(Color(0xFFFF4343), Color(0xFFFF7A66), Color(0xFFFF4D5E))
    val Teal get() = pick(Color(0xFF2FD4AE), Color(0xFF93E2CC), Color(0xFF2DE2B5))
    val Text get() = pick(Color(0xFFF3EEDF), DF.Text, Color(0xFFEDEBFF))
    val TextDim get() = pick(Color(0xFF8F8A9E), DF.Muted, Color(0xFF9C97C9))

    /** Cornice del monitor e plastica scura del cabinato. */
    val Bezel get() = pick(Color(0xFF050407), DF.Bg, Color(0xFF07061A))
    val Plastic get() = pick(Color(0xFF1F1C27), DF.Surface, Color(0xFF181240))
    val Cream get() = pick(Color(0xFFFFF1C9), DF.Secondary, Color(0xFFEDEBFF))
}

/** Cerchio con alone luminoso. Senza [glow] e [intensity] valgono quelli dello stile (in Neon l'alone pieno di prima). */
fun DrawScope.glowCircle(
    color: Color,
    center: Offset,
    radius: Float,
    glow: Float = Float.NaN,
    intensity: Float = Float.NaN,
) {
    if (Look.neon) {
        val g = if (glow.isNaN()) radius * 1.6f else glow
        val a = if (intensity.isNaN()) 0.55f else intensity
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = a), Color.Transparent), center, radius + g), radius + g, center)
        drawCircle(color, radius, center)
        return
    }
    val gl = if (glow.isNaN()) radius * 0.9f else glow
    val inten = if (intensity.isNaN()) 0.32f else intensity
    // Alone contenuto: un bagliore da fosfori, non un neon. In Dueffe solo un velo appena accennato.
    val g = gl * (if (Look.dueffe) 0.35f else 0.6f)
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = inten * 0.6f), Color.Transparent), center, radius + g),
        radius + g,
        center,
    )
    drawCircle(color, radius, center)
}

/** Rettangolo arrotondato con alone a strati. Senza [glow] e [intensity] valgono quelli dello stile. */
fun DrawScope.glowRoundRect(
    color: Color,
    topLeft: Offset,
    size: Size,
    corner: Float,
    glow: Float = Float.NaN,
    intensity: Float = Float.NaN,
    fill: Brush? = null,
) {
    if (Look.neon) {
        val gl = if (glow.isNaN()) 10f else glow
        val a = if (intensity.isNaN()) 0.3f else intensity
        for (i in 3 downTo 1) {
            val g = gl * i / 3f
            drawRoundRect(color.copy(alpha = a / 3f), Offset(topLeft.x - g, topLeft.y - g), Size(size.width + 2 * g, size.height + 2 * g), CornerRadius(corner + g))
        }
        drawRoundRect(fill ?: SolidColor(color), topLeft, size, CornerRadius(corner))
        return
    }
    val gl = if (glow.isNaN()) 6f else glow
    val inten = if (intensity.isNaN()) 0.18f else intensity
    for (i in 2 downTo 1) {
        val g = gl * 0.6f * i / 2f
        drawRoundRect(
            color.copy(alpha = inten * 0.25f),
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
