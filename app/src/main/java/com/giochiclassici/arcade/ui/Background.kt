package com.giochiclassici.arcade.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.max
import kotlin.random.Random

/** Una forma della moquette da sala giochi: triangoli, anelli, zig-zag, croci e quadrati sparsi. */
private class CarpetShape(val x: Float, val y: Float, val kind: Int, val color: Color, val size: Float, val rot: Float, val spin: Float)

private val CARPET_COLORS = listOf(Neon.Pink, Neon.Cyan, Neon.Yellow, Neon.Purple, Neon.Green, Neon.Orange)

private fun carpet(seed: Int, n: Int): List<CarpetShape> {
    val rnd = Random(seed)
    return List(n) {
        CarpetShape(
            rnd.nextFloat(), rnd.nextFloat(), rnd.nextInt(5), CARPET_COLORS[rnd.nextInt(CARPET_COLORS.size)],
            10f + rnd.nextFloat() * 16f, rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 20f,
        )
    }
}

private fun DrawScope.drawCarpet(shapes: List<CarpetShape>, time: Float, alpha: Float, drift: Float) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(2.2f * density)
    for (s in shapes) {
        val y = ((s.y + time * drift) % 1f) * (h + 60f * density) - 30f * density
        val c = Offset(s.x * w, y)
        val r = s.size * density
        rotate(s.rot + time * s.spin, c) {
            when (s.kind) {
                0 -> drawPath(Path().apply {
                    moveTo(c.x, c.y - r); lineTo(c.x + r * 0.87f, c.y + r * 0.5f); lineTo(c.x - r * 0.87f, c.y + r * 0.5f); close()
                }, s.color, alpha = alpha, style = stroke)
                1 -> drawCircle(s.color, r * 0.7f, c, alpha = alpha, style = stroke)
                2 -> drawPath(Path().apply {
                    moveTo(c.x - r, c.y); lineTo(c.x - r * 0.5f, c.y - r * 0.4f); lineTo(c.x, c.y)
                    lineTo(c.x + r * 0.5f, c.y - r * 0.4f); lineTo(c.x + r, c.y)
                }, s.color, alpha = alpha, style = stroke)
                3 -> {
                    drawRect(s.color, Offset(c.x - r * 0.6f, c.y - 1.2f * density), Size(r * 1.2f, 2.4f * density), alpha)
                    drawRect(s.color, Offset(c.x - 1.2f * density, c.y - r * 0.6f), Size(2.4f * density, r * 1.2f), alpha)
                }
                else -> drawRect(s.color, Offset(c.x - r * 0.45f, c.y - r * 0.45f), Size(r * 0.9f, r * 0.9f), alpha, style = stroke)
            }
        }
    }
}

private fun DrawScope.vignette(strength: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = max(size.width, size.height) * 0.75f
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = strength)), c, r))
}

/** Sfondo del menu: la moquette cosmica di una sala giochi, al buio. */
@Composable
fun ArcadeBackground(modifier: Modifier = Modifier) {
    if (Look.dueffe) { AuroraBackground(modifier); return }
    if (Look.neon) { SynthwaveBackground(modifier); return }
    val time by rememberTime()
    val shapes = remember { carpet(11, 70) }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0914), Color(0xFF130F1E), Color(0xFF0B0914))))
        drawCarpet(shapes, time, 0.17f, 0.012f)
        vignette(0.75f)
    }
}

/** Sfondo per le schermate di gioco: la stessa moquette, appena accennata nel colore del gioco. */
@Composable
fun GameBackground(accent: Color, modifier: Modifier = Modifier) {
    if (Look.dueffe) { AuroraBackground(modifier, accent = accent, calm = true); return }
    if (Look.neon) { NeonGameBackground(accent, modifier); return }
    val time by rememberTime()
    val shapes = remember(accent) {
        carpet(accent.hashCode(), 40).map { CarpetShape(it.x, it.y, it.kind, if (it.kind % 2 == 0) accent else it.color, it.size, it.rot, it.spin) }
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Neon.Bg0, Neon.Bg1, Neon.Bg0)))
        drawCarpet(shapes, time, 0.07f, 0.006f)
        vignette(0.7f)
    }
}

/**
 * Effetto monitor CRT sopra a tutta l'app: righe di scansione e bordi più scuri.
 * Le righe sono una texture 1×3 ripetuta, quindi costano un solo rettangolo.
 */
@Composable
fun CrtOverlay(modifier: Modifier = Modifier) {
    val brush = remember {
        val b = android.graphics.Bitmap.createBitmap(1, 3, android.graphics.Bitmap.Config.ARGB_8888)
        b.setPixel(0, 0, android.graphics.Color.TRANSPARENT)
        b.setPixel(0, 1, android.graphics.Color.TRANSPARENT)
        b.setPixel(0, 2, android.graphics.Color.argb(52, 0, 0, 0))
        ShaderBrush(ImageShader(b.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(brush)
        vignette(0.35f)
    }
}
