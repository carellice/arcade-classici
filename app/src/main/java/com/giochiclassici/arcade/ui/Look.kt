package com.giochiclassici.arcade.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.R
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.core.Services
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Lo stile grafico scelto nelle Opzioni. Letto dentro composizione e disegno: cambiarlo ridisegna tutto. */
object Look {
    val dueffe: Boolean get() = Services.ready && Services.prefs.style == "dueffe"
    /** Lo stile Neon/synthwave di prima del cabinato: colori accesi, aloni e testi luminosi. */
    val neon: Boolean get() = Services.ready && Services.prefs.style == "neon"

    /** Misuratore di testo condiviso, per scrivere dentro i Canvas nello stile Dueffe. Impostato da ArcadeApp. */
    var measurer: TextMeasurer? = null
}

// ---------------------------------------------------------------------------
// Token del design system Dueffe (fondo quasi nero, superfici calde, avorio e oro)
// ---------------------------------------------------------------------------

object DF {
    val Bg = Color(0xFF050505)
    val BgElevated = Color(0xFF0B0A08)
    val Surface = Color(0xFF11100D)
    val SurfaceHigh = Color(0xFF1A1711)
    val SurfaceHigher = Color(0xFF242016)
    val Text = Color(0xFFFFFAF0)
    val Muted = Color(0xFFB8AA8D)
    val Line = Color(0x29FFDC80)
    val LineStrong = Color(0x57FFD84D)
    val Primary = Color(0xFFFFD84D)
    val PrimaryStrong = Color(0xFFFFB800)
    val Secondary = Color(0xFFFFF0AD)
    val OnPrimary = Color(0xFF161006)
    val Success = Color(0xFFA8F0B0)
    val Error = Color(0xFFFF9B85)
}

/** Curve del design system. */
object Motion {
    val Reveal = CubicBezierEasing(.22f, .78f, .16f, 1f)
    val Letter = CubicBezierEasing(.16f, .86f, .24f, 1f)
    val Standard = CubicBezierEasing(.4f, 0f, .2f, 1f)
}

@OptIn(ExperimentalTextApi::class)
private fun bricolage(weight: Int) = Font(
    R.font.bricolage, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: Int) = Font(
    R.font.inter, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val DisplayFont = FontFamily(bricolage(500), bricolage(600), bricolage(700), bricolage(800))
val BodyFont = FontFamily(inter(400), inter(500), inter(600), inter(700))

/** Stili di testo del design system. */
object DfType {
    val displayM = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 38.sp, lineHeight = 40.sp, letterSpacing = (-0.03).em)
    val displayS = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.02).em)
    val headlineS = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = (-0.01).em)
    val titleL = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp)
    val titleM = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp)
    val bodyL = TextStyle(fontFamily = BodyFont, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyM = TextStyle(fontFamily = BodyFont, fontSize = 14.sp, lineHeight = 20.sp)
    val labelL = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
    val labelS = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.04.em)
}

/** Stile per un testo che nel tema retro era a pixel: titoli in Bricolage, etichette piccole in Inter. */
fun dfStyle(size: TextUnit): TextStyle = if (size.value >= 13f)
    TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = size * 1.05f, letterSpacing = (-0.01).em)
else TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = size * 1.1f, letterSpacing = 0.02.em)

private val ACRONYMS = setOf("CPU", "CRT", "APK", "GITHUB", "MB", "G1", "G2")

/**
 * I testi del tema retro sono tutti maiuscoli; in Dueffe diventano frasi normali:
 * "TOCCA PER GIOCARE" → "Tocca per giocare". Restano com'erano le sigle e le parole con numeri.
 */
fun dfCase(text: String): String {
    val letters = text.filter { it.isLetter() }
    if (letters.isEmpty() || letters != letters.uppercase()) return text
    var first = true
    return text.split(' ').joinToString(" ") { w ->
        val core = w.trim { !it.isLetterOrDigit() }
        val out = when {
            core == "1VCPU" -> w.replace("1VCPU", "1vCPU")
            core == "1V1" -> w.replace("1V1", "1v1")
            core.isEmpty() || core.any { it.isDigit() } || core.uppercase() in ACRONYMS -> w
            first -> w.lowercase().replaceFirstChar { it.uppercase() }
            else -> w.lowercase()
        }
        if (core.any { it.isLetter() }) first = false
        out
    }
}

fun luminance(c: Color): Float = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

/** Testo sopra un colore d'accento: scuro se l'accento è chiaro, avorio altrimenti. */
fun onAccent(c: Color): Color = if (luminance(c) > 0.45f) DF.OnPrimary else DF.Text

// ---------------------------------------------------------------------------
// Movimento
// ---------------------------------------------------------------------------

/** Click con "molla": si comprime mentre è premuto e rimbalza al rilascio. Suono e vibrazione come il resto dell'app. */
fun Modifier.pressScale(
    pressedScale: Float = 0.94f,
    sound: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        spring(dampingRatio = if (pressed) 1f else 0.42f, stiffness = if (pressed) 900f else 380f),
        label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(
            interactionSource = source, indication = null,
            onLongClick = onLongClick?.let { l -> { Haptics.bump(); l() } },
        ) {
            if (sound) Audio.play(Sfx.Click)
            Haptics.tick()
            onClick()
        }
}

/** Entrata a cascata: dissolvenza, salita di 42 e zoom da 0,94, con ritardo per indice. */
fun Modifier.reveal(index: Int, step: Long = 55): Modifier = composed {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(10) * step)
        p.animateTo(1f, tween(620, easing = Motion.Letter))
    }
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 42.dp.toPx()
        val s = 0.94f + 0.06f * p.value
        scaleX = s; scaleY = s
    }
}

/** Respiro lento per gli elementi decorativi (0..1..0). */
@Composable
fun breathing(periodMs: Int = 3200): Float {
    val t = rememberInfiniteTransition(label = "breath")
    return t.animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = Motion.Standard), RepeatMode.Reverse), label = "b").value
}

// ---------------------------------------------------------------------------
// Componenti
// ---------------------------------------------------------------------------

/** Card: gradiente da Surface High a Surface, bordo Linea, raggio 26. */
fun Modifier.dfCard(corner: Dp = 26.dp, accent: Color? = null): Modifier {
    val shape = RoundedCornerShape(corner)
    return clip(shape)
        .background(Brush.verticalGradient(listOf(if (accent != null) lerp(DF.SurfaceHigh, accent, 0.06f) else DF.SurfaceHigh, DF.Surface)))
        .border(1.dp, if (accent != null) accent.copy(alpha = 0.22f) else DF.Line, shape)
}

/** Una riga che si rimpicciolisce invece di essere tagliata (minimo 8sp). */
@Composable
fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(
        text, modifier, color = color, style = style, maxLines = 1, softWrap = false, textAlign = textAlign,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    )
}

/** Tasto principale (oro pieno, o l'accento del gioco) o secondario (superficie con linea forte). */
@Composable
fun GoldButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    accent: Color = DF.Primary,
    dense: Boolean = false,
    sound: Boolean = true,
    icon: (DrawScope.(Color) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(if (dense) 14.dp else 18.dp)
    Row(
        modifier
            .pressScale(0.95f, sound, onClick = onClick)
            .clip(shape)
            .then(
                if (filled) Modifier.background(Brush.linearGradient(listOf(accent, lerp(accent, DF.PrimaryStrong, 0.35f))))
                else Modifier.background(DF.Surface).border(1.dp, DF.LineStrong, shape),
            )
            .then(if (dense) Modifier.padding(horizontal = 10.dp, vertical = 10.dp) else Modifier.padding(horizontal = 18.dp, vertical = 15.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = if (filled) onAccent(accent) else DF.Text
        if (icon != null) {
            Canvas(Modifier.size(18.dp)) { icon(fg) }
            Spacer(Modifier.width(8.dp))
        }
        FitText(dfCase(text), DfType.labelL.copy(fontSize = if (dense) 13.sp else 15.sp), fg)
    }
}

/** Chip: pillola Superficie con bordo Linea; selezionato diventa oro pieno. */
@Composable
fun DfChip(text: String, selected: Boolean, modifier: Modifier = Modifier, accent: Color = DF.Primary, icon: (DrawScope.(Color) -> Unit)? = null, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) accent else DF.Surface, tween(260), label = "chipBg")
    val fg by animateColorAsState(if (selected) onAccent(accent) else DF.Text, tween(260), label = "chipFg")
    val border by animateColorAsState(if (selected) accent else DF.Line, tween(260), label = "chipBorder")
    Row(
        modifier
            .pressScale(0.92f, onClick = onClick)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Canvas(Modifier.size(16.dp)) { icon(fg) }
        FitText(text, DfType.labelL, fg)
    }
}

/** Etichetta in un colore, con sfondo al 14% e bordo al 32% dello stesso colore. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = DF.Primary) {
    Text(
        text,
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.32f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        style = DfType.labelS,
        color = color,
        maxLines = 1,
    )
}

/** Tasto tondo con icona e descrizione per i lettori di schermo. */
@Composable
fun DfRoundButton(color: Color, size: Dp, description: String?, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    Box(
        Modifier
            .size(size)
            .then(if (description != null) Modifier.semantics { contentDescription = description; role = Role.Button } else Modifier)
            .pressScale(0.9f, onClick = onClick)
            .clip(CircleShape)
            .background(DF.Surface)
            .border(1.dp, DF.LineStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.42f)) { icon(color) }
    }
}

/** Interruttore: binario Surface Higher, pallino avorio che scivola a molla e diventa oro. */
@Composable
fun DfSwitch(on: Boolean, accent: Color = DF.Primary) {
    val t by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "sw")
    Canvas(Modifier.size(50.dp, 30.dp)) {
        val h = size.height
        val r = androidx.compose.ui.geometry.CornerRadius(h / 2)
        drawRoundRect(lerp(DF.SurfaceHigher, accent, t), cornerRadius = r)
        drawRoundRect(if (on) accent else DF.LineStrong, cornerRadius = r, style = Stroke(1.dp.toPx()))
        val k = h / 2 - 4.dp.toPx()
        drawCircle(lerp(DF.Muted, DF.OnPrimary, t), k, Offset(h / 2 + (size.width - h) * t, h / 2))
    }
}

/** Barra di avanzamento alta 4, binario Surface Higher, estremità tonde. */
@Composable
fun DfProgress(progress: Float, accent: Color = DF.Primary, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val h = 4.dp.toPx()
        val y = size.height / 2
        drawLine(DF.SurfaceHigher, Offset(h / 2, y), Offset(size.width - h / 2, y), h, StrokeCap.Round)
        drawLine(accent, Offset(h / 2, y), Offset(h / 2 + (size.width - h) * progress.coerceIn(0f, 1f), y), h, StrokeCap.Round)
    }
}

// ---------------------------------------------------------------------------
// Sfondi e momenti di brand
// ---------------------------------------------------------------------------

private class Dust(val x: Float, val y: Float, val speed: Float, val r: Float)

private fun seed(i: Int): Float {
    val v = sin(i * 12.9898f) * 43758.547f
    return v - kotlin.math.floor(v)
}

private fun DrawScope.blob(center: Offset, radius: Float, color: Color) {
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center, radius), radius, center)
}

/**
 * Aurora: sul fondo tre nebulose oro e ambra che derivano in 32s e pulviscolo avorio che sale.
 * [accent] colora appena la prima nebulosa (il colore del gioco, nelle schermate di gioco).
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, accent: Color? = null, calm: Boolean = false) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(32_000, easing = LinearEasing)), label = "a")
    val dust = remember { List(34) { i -> Dust(seed(i * 3 + 1), seed(i * 7 + 2), 0.35f + seed(i * 11 + 3), 0.6f + seed(i * 5 + 4) * 1.8f) } }
    Canvas(modifier.fillMaxSize()) {
        drawRect(DF.Bg)
        val w = size.width
        val h = size.height
        val k = if (calm) 0.6f else 1f
        val first = accent?.let { lerp(Color(0xFFFFB800), it, 0.55f) } ?: Color(0xFFFFB800)
        blob(Offset(w * (0.18f + 0.14f * cos(a)), h * 0.06f + 50f * sin(a * 2)), w * 0.95f, first.copy(alpha = 0.22f * k))
        blob(Offset(w * (0.95f + 0.08f * sin(a)), h * (0.38f + 0.05f * cos(a))), w * 0.75f, Color(0xFFFFD84D).copy(alpha = 0.14f * k))
        blob(Offset(w * (0.35f + 0.2f * sin(a + 1.3f)), h * (0.92f + 0.04f * sin(a * 3))), w * 1.05f, Color(0xFF8A5A00).copy(alpha = 0.12f * k))
        val phase = a / (2 * PI).toFloat()
        dust.forEach { d ->
            val y = ((d.y - phase * d.speed) % 1f + 1f) % 1f
            val twinkle = 0.5f + 0.5f * sin(a * 6 * d.speed + d.x * 20)
            drawCircle(
                DF.Secondary.copy(alpha = (0.08f + 0.28f * twinkle * (1f - y * 0.6f)) * k),
                radius = d.r * density,
                center = Offset(w * d.x + 14f * sin(a * 2 + d.y * 9), h * y),
            )
        }
    }
}

/** Titolo grande: le parole salgono una alla volta ruotando in avanti, poi la parola oro riceve la sottolineatura. */
@Composable
fun AnimatedHeadline(lines: List<String>, goldWord: String, modifier: Modifier = Modifier, style: TextStyle = DfType.displayM) {
    val words = remember(lines) { lines.map { it.split(' ') } }
    val total = words.sumOf { it.size }
    val anims = remember(total) { List(total) { Animatable(0f) } }
    val underline = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anims.forEachIndexed { i, a -> launch { delay(i * 70L); a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 260f)) } }
        delay(total * 70L + 250)
        underline.animateTo(1f, tween(700, easing = Motion.Reveal))
    }
    Column(modifier) {
        var index = 0
        words.forEach { line ->
            Row {
                line.forEachIndexed { wi, word ->
                    val a = anims[index++]
                    val gold = word.trim(',', '.', '!') == goldWord
                    Text(
                        word + if (wi < line.lastIndex) " " else "",
                        style = style,
                        color = if (gold) DF.Primary else DF.Text,
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = a.value.coerceIn(0f, 1f)
                                translationY = (1f - a.value) * 28.dp.toPx()
                                rotationX = (1f - a.value) * -50f
                            }
                            .then(
                                if (gold) Modifier.drawWithContent {
                                    drawContent()
                                    val p = underline.value
                                    if (p > 0f) {
                                        val y = size.height * 0.94f
                                        val path = Path().apply {
                                            moveTo(0f, y)
                                            for (s in 1..24) {
                                                val f = s / 24f
                                                if (f > p) break
                                                lineTo(size.width * 0.92f * f, y + sin(f * PI.toFloat() * 2.2f) * 3.dp.toPx() - f * 4.dp.toPx())
                                            }
                                        }
                                        drawPath(path, DF.PrimaryStrong, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
                                    }
                                } else Modifier,
                            ),
                    )
                }
            }
        }
    }
}
