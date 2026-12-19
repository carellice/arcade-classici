package com.giochiclassici.arcade.menu
import androidx.compose.foundation.text.TextAutoSize

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.IconBtn
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.NeonIcons.gear
import com.giochiclassici.arcade.ui.NeonIcons.music
import com.giochiclassici.arcade.ui.NeonIcons.sound
import com.giochiclassici.arcade.ui.NeonIcons.vibrate
import com.giochiclassici.arcade.ui.NeonText
import com.giochiclassici.arcade.ui.Raised
import com.giochiclassici.arcade.ui.Surface3D
import com.giochiclassici.arcade.ui.SynthwaveBackground
import com.giochiclassici.arcade.ui.drawRaised
import com.giochiclassici.arcade.ui.recessed
import com.giochiclassici.arcade.update.Updater
import com.giochiclassici.arcade.ui.rememberTime
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** Stile Neon: il menu di prima del cabinato, con le schede dei giochi in colonna (tieni premuto per riordinarle). */
@Composable
internal fun NeonMenu(onPlay: (GameId) -> Unit, onSettings: () -> Unit) {
    val prefs = Services.prefs
    val time by rememberTime()
    // Ordine salvato; i giochi nuovi (o mai spostati) finiscono in fondo.
    val order = remember {
        val saved = prefs.order("game_order").mapNotNull { n -> GameId.entries.firstOrNull { it.name == n } }
        (saved + GameId.entries.filter { it !in saved }).toMutableStateList()
    }
    var dragged by remember { mutableStateOf<GameId?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    // Altezza scheda (106 + 8 di spessore) più lo spazio tra le schede.
    val step = with(LocalDensity.current) { (106.dp + 8.dp + 14.dp).toPx() }
    Box(Modifier.fillMaxSize()) {
        SynthwaveBackground()
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(22.dp))
            Column(
                Modifier.graphicsLayer { translationY = sin(time * 1.4f) * 6.dp.toPx() },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NeonText("D ARCADE", Neon.Pink, 54.sp, letterSpacing = 6.sp, glow = 40f, autoSize = TextAutoSize.StepBased(24.sp, 54.sp, 1.sp))
                NeonText("SALA GIOCHI", Neon.Cyan, 20.sp, letterSpacing = 9.sp, glow = 24f)
            }
            Updater.availableVersion?.let { v -> NeonUpdateBanner(v, onSettings) }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.weight(1f).widthIn(max = 500.dp).verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                order.forEachIndexed { i, g -> key(g) {
                    val record = gameRecords(g).lastOrNull()?.let { (l, v) -> if (l == "Record") "Record: $v" else "Record $l: $v" }
                        ?: if (g == GameId.PONG || g == GameId.TRIS) "1v1 locale · 3 difficoltà CPU" else "Nuovo!"
                    val dragging = dragged == g
                    // Tieni premuta una scheda e trascinala per cambiare l'ordine dei giochi.
                    val reorder = Modifier.zIndex(if (dragging) 1f else 0f).graphicsLayer {
                        if (dragging) { translationY = dragY; scaleX = 1.04f; scaleY = 1.04f }
                    }.pointerInput(g) {
                        val end = { dragged = null; dragY = 0f; prefs.saveOrder("game_order", order.map { it.name }) }
                        detectDragGesturesAfterLongPress(
                            onDragStart = { dragged = g; dragY = 0f; Haptics.bump() },
                            onDrag = { change, amount ->
                                change.consume()
                                dragY += amount.y
                                val from = order.indexOf(g)
                                val to = (from + (dragY / step).roundToInt()).coerceIn(0, order.lastIndex)
                                if (to != from) {
                                    order.add(to, order.removeAt(from))
                                    dragY -= (to - from) * step
                                    Haptics.tick()
                                }
                            },
                            onDragEnd = end,
                            onDragCancel = end,
                        )
                    }
                    NeonGameCard(g, record, i, reorder) { onPlay(g) }
                } }
            }
            Row(
                Modifier.padding(top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NeonSettingToggle("Musica", prefs.music, { prefs.toggleMusic() }) { c -> music(c, prefs.music) }
                NeonSettingToggle("Effetti", prefs.sfx, { prefs.toggleSfx() }) { c -> sound(c, prefs.sfx) }
                NeonSettingToggle("Vibrazione", prefs.haptics, { prefs.toggleHaptics() }) { c -> vibrate(c, prefs.haptics) }
                Box {
                    NeonSettingToggle("Impostazioni", true, onSettings) { c -> gear(c) }
                    if (Updater.availableVersion != null) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(end = 6.dp).size(14.dp)
                                .drawBehind {
                                    drawCircle(Neon.Bg0, size.minDimension / 2 + 2.dp.toPx())
                                    drawCircle(Neon.Yellow, size.minDimension / 2)
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonUpdateBanner(version: String, onClick: () -> Unit) {
    Raised(Surface3D.solid(Neon.Yellow), Modifier.padding(top = 10.dp), corner = 18.dp, depth = 4.dp, onClick = onClick) {
        Text(
            "★ NUOVA VERSIONE $version DISPONIBILE",
            color = Neon.Bg0, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun NeonSettingToggle(label: String, on: Boolean, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconBtn(if (on) Neon.Cyan else Neon.TextDim, size = 50.dp, onClick = onClick, icon = icon)
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), color = Neon.TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun NeonGameCard(game: GameId, record: String, index: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120L + index * 110L)
        enter.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    Raised(
        Surface3D.panel(game.color),
        modifier
            .graphicsLayer {
                alpha = enter.value
                translationX = (1f - enter.value) * 60.dp.toPx() * (if (index % 2 == 0) -1 else 1)
            }
            .fillMaxWidth(),
        corner = 22.dp,
        depth = 8.dp,
        glow = 8.dp,
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxWidth().height(106.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(86.dp).recessed(16.dp).padding(3.dp).clip(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) { GamePreview(game) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                NeonText(game.title, game.color, 22.sp, glow = 18f, letterSpacing = 1.sp)
                Text(game.tagline, color = Neon.Text, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text(record.uppercase(), color = Neon.Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            NeonPlayBadge(game.color)
        }
    }
}

/** Piccolo tasto "play" in rilievo (decorativo: il tocco è gestito dalla scheda). */
@Composable
private fun NeonPlayBadge(color: Color) {
    Box(
        Modifier.size(42.dp, 46.dp).drawBehind {
            drawRaised(Surface3D.solid(color), 4.dp.toPx(), 0f, 21.dp.toPx())
        }.padding(bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp)) {
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.15f, 0f); lineTo(size.width, size.height / 2); lineTo(size.width * 0.15f, size.height); close()
            }
            drawPath(p, Neon.Bg0)
        }
    }
}

