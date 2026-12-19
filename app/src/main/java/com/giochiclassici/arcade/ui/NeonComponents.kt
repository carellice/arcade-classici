package com.giochiclassici.arcade.ui

// Stile Neon: superfici lucide con alone e testi luminosi, come prima del cabinato retro (fino alla v1.11).

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** Colori Neon delle superfici: lucide, con bordo chiaro o colorato. */
internal object NeonSurfaces {
    fun solid(c: Color) = Surface3D(
        faceTop = lerp(c, Color.White, 0.38f),
        faceBottom = lerp(c, Color.Black, 0.08f),
        side = lerp(c, Color.Black, 0.55f),
        rim = Color.White.copy(alpha = 0.45f),
        glow = c,
        kind = Surface3D.SOLID,
        accent = c,
    )

    fun dark(accent: Color) = Surface3D(
        faceTop = lerp(Color(0xFF2E2575), accent, 0.10f),
        faceBottom = Color(0xFF19133F),
        side = lerp(Color(0xFF07051A), accent, 0.25f),
        rim = accent.copy(alpha = 0.55f),
        kind = Surface3D.DARK,
        accent = accent,
    )

    fun panel(accent: Color) = Surface3D(
        faceTop = Color(0xFF2A2068),
        faceBottom = Color(0xFF151038),
        side = lerp(Color(0xFF05040F), accent, 0.45f),
        rim = accent.copy(alpha = 0.85f),
        glow = accent,
        kind = Surface3D.PANEL,
        accent = accent,
    )

    /** Il tasto rotondo con icona. */
    fun round(color: Color) = Surface3D(
        faceTop = lerp(Color(0xFF332A7A), color, 0.28f),
        faceBottom = lerp(Color(0xFF1A1442), color, 0.08f),
        side = lerp(Color(0xFF05040F), color, 0.35f),
        rim = color.copy(alpha = 0.7f),
    )
}

/** Superficie in rilievo Neon: ombra morbida, alone, fianco, faccia con gradiente, riflesso e bordo luminoso. */
internal fun DrawScope.drawRaisedNeon(s: Surface3D, depth: Float, press: Float, corner: Float, glowSize: Float) {
    val w = size.width
    val fh = size.height - depth
    if (w <= 0f || fh <= 0f) return
    val r = min(corner, min(w, fh) / 2f)
    val off = depth * press
    // Gli stili nuovi non passano più l'alone: i tasti pieni e i pannelli lo riprendono qui.
    val gs = if (glowSize > 0f) glowSize else when (s.kind) {
        Surface3D.SOLID -> 10.dp.toPx()
        Surface3D.PANEL -> 14.dp.toPx()
        else -> 0f
    }
    for (i in 1..3) {
        val g = i * 2.5f * density
        drawRoundRect(
            Color.Black.copy(alpha = 0.16f * (1f - press * 0.5f)),
            Offset(-g * 0.5f, depth + g * 0.6f), Size(w + g, fh),
            CornerRadius(r + g),
        )
    }
    if (s.glow != null && gs > 0f) {
        for (i in 3 downTo 1) {
            val g = gs * i / 3f
            drawRoundRect(
                s.glow.copy(alpha = 0.07f),
                Offset(-g, off - g), Size(w + 2 * g, fh + depth - off + 2 * g),
                CornerRadius(r + g),
            )
        }
    }
    drawRoundRect(s.side, Offset(0f, depth), Size(w, fh), CornerRadius(r))
    drawRoundRect(
        Brush.verticalGradient(listOf(s.faceTop, s.faceBottom), off, off + fh),
        Offset(0f, off), Size(w, fh), CornerRadius(r),
    )
    val inset = 2f * density
    val glossH = min(fh * 0.5f, 30f * density)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0f)), off + inset, off + inset + glossH),
        Offset(inset, off + inset), Size(w - 2 * inset, glossH), CornerRadius(min(r - inset, glossH / 2f).coerceAtLeast(0f)),
    )
    drawRoundRect(s.rim, Offset(0f, off), Size(w, fh), CornerRadius(r), style = Stroke(1.4f * density))
}

/** Superficie incavata Neon (binari, contenitori dell'HUD). */
internal fun Modifier.recessedNeon(corner: Dp): Modifier = drawBehind {
    val r = CornerRadius(min(corner.toPx(), size.minDimension / 2))
    drawRoundRect(Color(0xFF08061A), cornerRadius = r)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent), 0f, 10.dp.toPx()),
        cornerRadius = r,
    )
    drawRoundRect(Color.White.copy(alpha = 0.10f), cornerRadius = r, style = Stroke(1.dp.toPx()))
    drawRoundRect(
        Color.Black.copy(alpha = 0.5f), Offset(0f, 0f), Size(size.width, size.height - 1.dp.toPx()),
        cornerRadius = r, style = Stroke(1.5.dp.toPx()),
    )
}

/** Testo Neon: lettere piene e spaziate con alone del loro colore. Senza alone ([glow] 0) un'ombra scura sotto. */
@Composable
internal fun NeonGlowText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    glow: Float = 22f,
    shadow: Color? = Color.Black.copy(alpha = 0.45f),
    textAlign: TextAlign? = null,
    autoFit: Boolean = false,
    alpha: Float = 1f,
    weight: FontWeight = FontWeight.Black,
    letterSpacing: TextUnit = 2.sp,
    fontFamily: FontFamily? = null,
) {
    val sh = when {
        glow > 0f -> Shadow(color.copy(alpha = 0.85f), Offset.Zero, glow)
        shadow != null -> Shadow(shadow, Offset(0f, 2.5f), 2f)
        else -> null
    }
    Text(
        text,
        if (alpha < 1f) modifier.graphicsLayer { this.alpha = alpha } else modifier,
        maxLines = if (autoFit) 1 else Int.MAX_VALUE,
        softWrap = !autoFit,
        autoSize = if (autoFit) TextAutoSize.StepBased((fontSize.value * 0.45f).sp, fontSize, 0.5.sp) else null,
        color = color,
        fontSize = fontSize,
        fontWeight = weight,
        letterSpacing = letterSpacing,
        textAlign = textAlign,
        fontFamily = fontFamily,
        style = TextStyle(shadow = sh),
    )
}

/** Testo Neon centrato su [center] dentro un Canvas: [u] è l'unità del font a pixel (10 unità = altezza riga). */
internal fun DrawScope.drawNeonText(text: String, center: Offset, u: Float, color: Color, shadow: Color?, alpha: Float) {
    val m = Look.measurer ?: return
    val style = TextStyle(
        color = color, fontSize = (u * 9f).toSp(), fontWeight = FontWeight.Black, letterSpacing = (u * 0.6f).toSp(),
        shadow = Shadow(if (shadow != null) color.copy(alpha = 0.8f) else Color.Transparent, Offset.Zero, u * 3f),
    )
    val l = m.measure(text, style)
    drawText(l, topLeft = center - Offset(l.size.width / 2f, l.size.height / 2f), alpha = alpha)
}

/** Le vite Neon: un cuore liscio con alone e il numero dentro. */
@Composable
internal fun NeonLivesBox(lives: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("VITE", color = Neon.TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, maxLines = 1)
        Box(Modifier.size(width = 32.dp, height = 28.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                val heart = Path().apply {
                    moveTo(w / 2, h * 0.96f)
                    cubicTo(w * 0.14f, h * 0.68f, -w * 0.02f, h * 0.38f, w * 0.12f, h * 0.16f)
                    cubicTo(w * 0.26f, -h * 0.04f, w * 0.46f, h * 0.04f, w / 2, h * 0.24f)
                    cubicTo(w * 0.54f, h * 0.04f, w * 0.74f, -h * 0.04f, w * 0.88f, h * 0.16f)
                    cubicTo(w * 1.02f, h * 0.38f, w * 0.86f, h * 0.68f, w / 2, h * 0.96f)
                    close()
                }
                drawPath(heart, Neon.Red.copy(alpha = 0.35f), style = Stroke(width = 6f))
                drawPath(heart, Brush.verticalGradient(listOf(Neon.Red, Neon.Red.copy(alpha = 0.75f))))
            }
            Text(
                lives.toString(), Modifier.padding(bottom = 3.dp), color = Color.White,
                fontSize = 13.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace,
            )
        }
    }
}
