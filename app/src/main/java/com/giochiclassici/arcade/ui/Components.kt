package com.giochiclassici.arcade.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.ui.NeonIcons.back
import com.giochiclassici.arcade.ui.NeonIcons.help
import com.giochiclassici.arcade.ui.NeonIcons.pause
import kotlin.math.min

/** Tempo in secondi aggiornato ad ogni frame, da leggere nei Canvas. */
@Composable
fun rememberTime(): State<Float> {
    val s = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { s.floatValue = (it - start) / 1e9f }
    }
    return s
}

/** Loop di gioco: chiama onFrame(dt) ad ogni frame. */
@Composable
fun GameLoop(onFrame: (Float) -> Unit) {
    val cb = remember { arrayOf(onFrame) }
    cb[0] = onFrame
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                cb[0](dt)
            }
        }
    }
}

fun Modifier.pressable(sound: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(stiffness = 700f), label = "press")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(src, null) {
            if (sound) Audio.play(Sfx.Click)
            Haptics.tick()
            onClick()
        }
}

// ---------------------------------------------------------------------------
// Sistema "cabinato": tasti e pannelli a pixel con spessore pieno, bordo scuro e niente aloni.
// ---------------------------------------------------------------------------

/** Colori di una superficie in rilievo. */
class Surface3D(
    val faceTop: Color,
    val faceBottom: Color,
    val side: Color,
    val rim: Color,
    val glow: Color? = null,
    /** Per lo stile Dueffe: che tipo di superficie è e il suo colore. */
    val kind: Int = DARK,
    val accent: Color = rim,
) {
    companion object {
        const val SOLID = 1
        const val DARK = 2
        const val PANEL = 3

        /** Tasto colorato pieno (azione principale), come un pulsante da cabinato. */
        fun solid(c: Color): Surface3D = if (Look.neon) NeonSurfaces.solid(c) else Surface3D(
            faceTop = lerp(c, Color.White, 0.5f),
            faceBottom = c,
            side = lerp(c, Color.Black, 0.6f),
            rim = Neon.Bezel,
            glow = c,
            kind = SOLID,
            accent = c,
        )

        /** Tasto in plastica scura con bordo colorato (azione secondaria). */
        fun dark(accent: Color): Surface3D = if (Look.neon) NeonSurfaces.dark(accent) else Surface3D(
            faceTop = lerp(Neon.PanelHi, accent, 0.22f),
            faceBottom = Neon.Plastic,
            side = Color(0xFF0B0A10),
            rim = accent.copy(alpha = 0.9f),
            kind = DARK,
            accent = accent,
        )

        /** Pannello / schermo grande. */
        fun panel(accent: Color): Surface3D = if (Look.neon) NeonSurfaces.panel(accent) else Surface3D(
            faceTop = lerp(Color(0xFF15131C), accent, 0.18f),
            faceBottom = Color(0xFF110F17),
            side = lerp(Neon.Bezel, accent, 0.4f),
            rim = accent,
            glow = accent,
            kind = PANEL,
            accent = accent,
        )
    }
}

/** Lato dello scalino degli angoli a pixel, ricavato dal vecchio raggio. */
private fun DrawScope.stepFor(corner: Float) = (corner / 5f).coerceIn(2f * density, 4f * density)

/** Disegna una superficie in rilievo: ombra netta, fianco pieno, faccia piatta con filo di luce e bordo. */
fun DrawScope.drawRaised(
    s: Surface3D,
    depth: Float,
    press: Float,
    corner: Float,
    glowSize: Float = 0f,
) {
    if (Look.neon) return drawRaisedNeon(s, depth, press, corner, glowSize)
    val w = size.width
    val fh = size.height - depth
    if (w <= 0f || fh <= 0f) return
    val st = stepFor(corner)
    val off = depth * press
    val line = 2f * density
    // Ombra netta, spostata in basso a destra come negli sprite
    drawPath(pixelRectPath(line, depth + line, w, fh, st), Color.Black.copy(alpha = 0.45f * (1f - press * 0.6f)))
    // Fianco
    drawPath(pixelRectPath(0f, depth, w, fh, st), s.side)
    // Faccia
    val face = pixelRectPath(0f, off, w, fh, st)
    drawPath(face, s.faceBottom)
    // Filo di luce in alto e d'ombra in basso, dentro la faccia
    drawRect(s.faceTop, Offset(st * 2f, off + st), Size(w - st * 4f, line))
    drawRect(s.side.copy(alpha = 0.55f), Offset(st * 2f, off + fh - st - line), Size(w - st * 4f, line))
    // Bordo
    drawPath(face, s.rim, style = Stroke(line))
}

/**
 * Contenitore in rilievo. Se [onClick] non è nullo diventa un tasto che si abbassa alla pressione.
 * Lo spessore [depth] viene aggiunto sotto al contenuto.
 */
@Composable
fun Raised(
    surface: Surface3D,
    modifier: Modifier = Modifier,
    corner: Dp = 16.dp,
    depth: Dp = 6.dp,
    glow: Dp = 0.dp,
    sound: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    if (Look.dueffe) {
        // Dueffe: niente spessore né ombre; gradienti, bordi sottili e pressione a molla.
        val shape = RoundedCornerShape(corner.coerceIn(14.dp, 26.dp))
        val face = when (surface.kind) {
            Surface3D.SOLID -> Modifier.clip(shape).background(Brush.linearGradient(listOf(surface.accent, lerp(surface.accent, DF.PrimaryStrong, 0.35f))))
            Surface3D.PANEL -> Modifier.dfCard(corner.coerceIn(20.dp, 26.dp))
            else -> Modifier.clip(shape).background(DF.Surface).border(1.dp, DF.LineStrong, shape)
        }
        Box(
            modifier
                .then(if (onClick != null) Modifier.pressScale(0.95f, sound, onLongClick, onClick) else Modifier)
                .then(face),
            contentAlignment = Alignment.Center,
            propagateMinConstraints = true,
        ) { Box(contentAlignment = Alignment.Center, content = content) }
        return
    }
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(stiffness = if (Look.neon) 1200f else 1600f), label = "press3d")
    val clickMod = if (onClick != null && onLongClick != null) {
        Modifier.combinedClickable(src, null, onLongClick = { Haptics.bump(); onLongClick() }) {
            if (sound) Audio.play(Sfx.Click)
            Haptics.tick()
            onClick()
        }
    } else if (onClick != null) {
        Modifier.clickable(src, null) {
            if (sound) Audio.play(Sfx.Click)
            Haptics.tick()
            onClick()
        }
    } else Modifier
    Box(
        modifier
            .then(clickMod)
            .drawBehind { drawRaised(surface, depth.toPx(), press, corner.toPx(), glow.toPx()) }
            .padding(bottom = depth),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier.graphicsLayer { translationY = press * depth.toPx() },
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** Superficie incavata (display dell'HUD, binari): vetro nero con ombra interna. */
fun Modifier.recessed(corner: Dp = 18.dp): Modifier = if (Look.neon) recessedNeon(corner) else if (Look.dueffe) {
    val shape = RoundedCornerShape(corner.coerceAtMost(22.dp))
    clip(shape).background(DF.BgElevated).border(1.dp, DF.Line, shape)
} else drawBehind {
    val st = stepFor(corner.toPx())
    val p = pixelRectPath(0f, 0f, size.width, size.height, st)
    drawPath(p, Color(0xFF060509))
    drawRect(Color.Black.copy(alpha = 0.6f), Offset(st * 2f, 0f), Size(size.width - st * 4f, 3.dp.toPx()))
    drawPath(p, Color.White.copy(alpha = 0.09f), style = Stroke(1.5.dp.toPx()))
}

// ---------------------------------------------------------------------------

/** Testo dei titoli e dei numeri: font a pixel. I parametri di prima restano per compatibilità. */
@Composable
fun NeonText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Black,
    letterSpacing: TextUnit = 2.sp,
    glow: Float = 22f,
    textAlign: TextAlign? = null,
    fontFamily: FontFamily? = null,
    autoSize: TextAutoSize? = null,
) {
    if (Look.neon) {
        NeonGlowText(text, color, fontSize, modifier, glow = glow, textAlign = textAlign, autoFit = autoSize != null, weight = weight, letterSpacing = letterSpacing, fontFamily = fontFamily)
        return
    }
    PixelText(
        text, color, fontSize, modifier,
        textAlign = textAlign ?: TextAlign.Start,
        bloom = glow >= 24f,
        autoFit = autoSize != null,
    )
}

/** Testo a pixel con ombra netta, per titoli e tasti. */
@Composable
fun EmbossText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    letterSpacing: TextUnit = 2.sp,
    shadow: Color = Color.Black.copy(alpha = 0.45f),
) {
    if (Look.neon) return NeonGlowText(text, color, fontSize, modifier, glow = 0f, shadow = shadow, letterSpacing = letterSpacing)
    PixelText(text, color, fontSize, modifier, shadow = shadow)
}

/** Tasto principale. [filled] = colore pieno, altrimenti plastica scura con bordo colorato. */
@Composable
fun NeonButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    if (Look.dueffe) {
        GoldButton(text, modifier, filled = filled, accent = if (color == Neon.TextDim) DF.Primary else color, onClick = onClick)
        return
    }
    if (Look.neon) {
        Raised(if (filled) Surface3D.solid(color) else Surface3D.dark(color), modifier, corner = 16.dp, depth = 6.dp, glow = if (filled) 10.dp else 0.dp, onClick = onClick) {
            NeonGlowText(
                text.uppercase(), if (filled) Neon.Bg0 else color, 16.sp, Modifier.padding(horizontal = 22.dp, vertical = 15.dp),
                glow = 0f, shadow = if (filled) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.6f),
                textAlign = TextAlign.Center, autoFit = true,
            )
        }
        return
    }
    Raised(
        if (filled) Surface3D.solid(color) else Surface3D.dark(color),
        modifier,
        corner = 16.dp,
        depth = 6.dp,
        onClick = onClick,
    ) {
        PixelText(
            text.uppercase(),
            if (filled) Neon.Bezel else color,
            15.sp,
            Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            textAlign = TextAlign.Center,
            shadow = if (filled) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.7f),
            autoFit = true,
        )
    }
}

/** Tasto quadrato a pixel con icona. */
@Composable
fun IconBtn(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    description: String? = null,
    onClick: () -> Unit,
    icon: DrawScope.(Color) -> Unit,
) {
    if (Look.dueffe) {
        DfRoundButton(color, size, description, onClick, icon)
        return
    }
    val depth = 4.dp
    val neon = Look.neon
    Raised(
        if (neon) NeonSurfaces.round(color) else Surface3D.dark(color),
        modifier.size(size, size + depth).then(
            if (description != null) Modifier.semantics { contentDescription = description; role = Role.Button } else Modifier
        ),
        corner = if (neon) size else 20.dp,
        depth = depth,
        onClick = onClick,
    ) {
        Canvas(Modifier.size(size * if (neon) 0.44f else 0.46f)) { icon(color) }
    }
}

@Composable
fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Se lo spazio non basta, etichetta e valore si rimpiccioliscono invece di andare a capo o tagliarsi.
        if (Look.neon) {
            NeonGlowText(label.uppercase(), Neon.TextDim, 10.sp, glow = 0f, shadow = null, autoFit = true, weight = FontWeight.Bold, letterSpacing = 1.5.sp)
            NeonGlowText(value, color, 21.sp, glow = 14f, autoFit = true, letterSpacing = 0.sp, fontFamily = FontFamily.Monospace)
            return@Column
        }
        PixelText(label.uppercase(), Neon.TextDim, 9.sp, autoFit = true, shadow = null)
        Spacer(Modifier.height(3.dp))
        PixelText(value, color, 20.sp, autoFit = true)
    }
}

private val HEART = listOf(
    ".##...##.",
    "####.####",
    "#########",
    "#########",
    ".#######.",
    "..#####..",
    "...###...",
    "....#....",
)

/** Le vite: un cuore a pixel con dentro il numero. */
@Composable
fun LivesBox(lives: Int, modifier: Modifier = Modifier) {
    if (Look.neon) return NeonLivesBox(lives, modifier)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        PixelText("VITE", Neon.TextDim, 9.sp, shadow = null)
        Spacer(Modifier.height(3.dp))
        Canvas(Modifier.size(width = 32.dp, height = 28.dp)) {
            if (Look.dueffe) {
                // Cuore vettoriale con il numero dentro
                val w = size.width; val h = size.height
                val heart = Path().apply {
                    moveTo(w / 2, h * 0.96f)
                    cubicTo(w * 0.14f, h * 0.68f, -w * 0.02f, h * 0.38f, w * 0.12f, h * 0.16f)
                    cubicTo(w * 0.26f, -h * 0.04f, w * 0.46f, h * 0.04f, w / 2, h * 0.24f)
                    cubicTo(w * 0.54f, h * 0.04f, w * 0.74f, -h * 0.04f, w * 0.88f, h * 0.16f)
                    cubicTo(w * 1.02f, h * 0.38f, w * 0.86f, h * 0.68f, w / 2, h * 0.96f)
                    close()
                }
                drawPath(heart, Brush.verticalGradient(listOf(Neon.Red, lerp(Neon.Red, DF.PrimaryStrong, 0.3f))))
                drawPixelText(lives.toString(), Offset(w / 2f, h * 0.48f), 1.4.dp.toPx(), DF.OnPrimary, null)
                return@Canvas
            }
            val px = size.width / 9f
            val o = Offset(0f, (size.height - px * 8f) / 2f)
            drawPixelArt(HEART, o + Offset(px * 0.6f, px * 0.6f), px, mapOf('#' to Color.Black.copy(alpha = 0.6f)))
            drawPixelArt(HEART, o, px, mapOf('#' to Neon.Red))
            drawRect(Color.White.copy(alpha = 0.7f), o + Offset(px, px), Size(px, px))
            drawPixelText(lives.toString(), Offset(size.width / 2f, o.y + px * 3.4f), px * 0.55f, Color.White, Color(0xFF7A0F1A))
        }
    }
}

/** Barra superiore comune a tutti i giochi: tasti a pixel e display incassato con i numeri. */
@Composable
fun GameTopBar(
    accent: Color,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onPause: (() -> Unit)?,
    center: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBtn(accent, description = "Indietro", onClick = onBack) { back(it) }
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier.weight(1f).height(54.dp).recessed(16.dp).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            center()
        }
        Spacer(Modifier.width(8.dp))
        IconBtn(accent, description = "Come si gioca", onClick = onHelp) { help(it) }
        if (onPause != null) {
            Spacer(Modifier.width(6.dp))
            IconBtn(accent, description = "Pausa", onClick = onPause) { pause(it) }
        }
    }
}

/**
 * Pannello sovrapposto (pausa, game over, tutorial).
 * Entra come l'accensione di un vecchio monitor: prima una linea, poi l'immagine che si apre.
 */
@Composable
fun OverlayPanel(visible: Boolean, accent: Color, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(tween(160)), exit = fadeOut(tween(200))) {
        val dueffe = Look.dueffe
        val neon = Look.neon
        val p by transition.animateFloat(
            transitionSpec = {
                if (dueffe) tween(if (targetState == EnterExitState.Visible) 520 else 220, easing = Motion.Reveal)
                else tween(if (targetState == EnterExitState.Visible) 460 else 220)
            },
            label = "crt",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(if (neon) Color(0xD905040F) else Color(0xE0050407)) }
                .pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.Center,
        ) {
            Raised(
                Surface3D.panel(accent),
                Modifier
                    .graphicsLayer {
                        if (neon) {
                            // Neon: il pannello cresce dall'85% e appare, come prima
                            alpha = (p * 1.5f).coerceAtMost(1f)
                            val k = 0.85f + 0.15f * easeOutCubic(p)
                            scaleX = k; scaleY = k
                        } else if (dueffe) {
                            // Dueffe: il pannello sale del 7% e appare
                            alpha = p
                            translationY = (1f - p) * size.height * 0.07f
                            val k = 0.96f + 0.04f * p
                            scaleX = k; scaleY = k
                        } else {
                            val a = (p / 0.35f).coerceIn(0f, 1f)
                            val b = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                            scaleX = 0.2f + 0.8f * easeOutCubic(a)
                            scaleY = 0.02f + 0.98f * easeOutBack(b)
                            alpha = (p * 3f).coerceAtMost(1f)
                        }
                    }
                    .padding(20.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                corner = 20.dp,
                depth = 10.dp,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content,
                )
            }
        }
    }
}

/** Testo che lampeggia a scatti, come "INSERT COIN". */
@Composable
fun BlinkPixelText(text: String, color: Color, fontSize: TextUnit, modifier: Modifier = Modifier, period: Int = 900) {
    if (Look.dueffe) {
        // Dueffe: niente lampeggio a scatti, un respiro morbido
        val b = breathing(period * 2)
        PixelText(text, color, fontSize, modifier, textAlign = TextAlign.Center, alpha = 0.45f + 0.55f * b)
        return
    }
    val t by rememberTime()
    val on = ((t * 1000f / period).toInt() % 2) == 0
    PixelText(text, color, fontSize, modifier, textAlign = TextAlign.Center, alpha = if (on) 1f else 0.25f)
}

/** Pannello standard di fine partita / pausa. */
@Composable
fun ResultPanel(
    visible: Boolean,
    accent: Color,
    title: String,
    lines: List<Pair<String, String>>,
    highlight: String?,
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>,
    tertiary: Pair<String, () -> Unit>? = null,
) {
    OverlayPanel(visible, accent) {
        PixelText(title, accent, 32.sp, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, bloom = true)
        if (highlight != null) {
            BlinkPixelText(highlight, Neon.Yellow, 14.sp, Modifier.fillMaxWidth(), period = 450)
        }
        if (lines.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().recessed(16.dp).padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                for ((l, v) in lines) StatBox(l, v, Neon.Text)
            }
        }
        Spacer(Modifier.height(2.dp))
        NeonButton(primary.first, accent, Modifier.fillMaxWidth(), filled = true, onClick = primary.second)
        tertiary?.let { NeonButton(it.first, accent, Modifier.fillMaxWidth(), onClick = it.second) }
        NeonButton(secondary.first, Neon.TextDim, Modifier.fillMaxWidth(), onClick = secondary.second)
    }
}

fun formatTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
