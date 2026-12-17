package com.giochiclassici.arcade.menu

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.AnimatedHeadline
import com.giochiclassici.arcade.ui.AuroraBackground
import com.giochiclassici.arcade.ui.DF
import com.giochiclassici.arcade.ui.DfChip
import com.giochiclassici.arcade.ui.DfRoundButton
import com.giochiclassici.arcade.ui.DfType
import com.giochiclassici.arcade.ui.FitText
import com.giochiclassici.arcade.ui.GoldButton
import com.giochiclassici.arcade.ui.NeonIcons.back
import com.giochiclassici.arcade.ui.NeonIcons.gear
import com.giochiclassici.arcade.ui.NeonIcons.music
import com.giochiclassici.arcade.ui.NeonIcons.next
import com.giochiclassici.arcade.ui.NeonIcons.play
import com.giochiclassici.arcade.ui.NeonIcons.sound
import com.giochiclassici.arcade.ui.NeonIcons.trophy
import com.giochiclassici.arcade.ui.NeonIcons.vibrate
import com.giochiclassici.arcade.ui.Pill
import com.giochiclassici.arcade.ui.breathing
import com.giochiclassici.arcade.ui.dfCard
import com.giochiclassici.arcade.ui.dfCase
import com.giochiclassici.arcade.ui.pressScale
import com.giochiclassici.arcade.ui.reveal
import com.giochiclassici.arcade.update.Updater
import kotlin.math.roundToInt

/** Riga del record per la card: "Record 120", "Record difficile 3:05", "Nuovo", o le modalità di gioco. */
private fun recordPill(g: GameId): String = when (g) {
    GameId.PONG, GameId.TRIS -> "1v1 o contro la CPU"
    else -> gameRecords(g).lastOrNull()?.let { (l, v) -> if (l == "Record") "Record $v" else "Record ${l.lowercase()} $v" } ?: "Nuovo"
}

/**
 * Home nello stile Dueffe: titolo animato con la parola oro, interruttori rapidi a chip
 * e l'elenco dei giochi in card. Tenendo premuta una card la si trascina per cambiare l'ordine.
 */
@Composable
fun DueffeMenu(onOpen: (GameId) -> Unit, onSettings: () -> Unit) {
    val prefs = Services.prefs
    // Ordine salvato (lo stesso del tema retro); i giochi nuovi finiscono in fondo.
    val order = remember {
        val saved = prefs.order("game_order").mapNotNull { n -> GameId.entries.firstOrNull { it.name == n } }
        (saved + GameId.entries.filter { it !in saved }).toMutableStateList()
    }
    var dragged by remember { mutableStateOf<GameId?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val step = with(LocalDensity.current) { (CARD_H + 12.dp).toPx() }

    Box(Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState(), enabled = dragged == null),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("D Arcade · sala giochi", Modifier.reveal(0))
                Spacer(Modifier.weight(1f))
                Box(Modifier.reveal(1)) {
                    DfRoundButton(DF.Text, 46.dp, "Opzioni", onSettings) { gear(it) }
                    if (Updater.availableVersion != null) {
                        Box(Modifier.align(Alignment.TopEnd).size(12.dp).clip(CircleShape).background(DF.Error).border(2.dp, DF.Bg, CircleShape))
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            AnimatedHeadline(listOf("Scegli a cosa", "giocare oggi."), goldWord = "giocare", modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                "Nove classici da sala giochi. Tieni premuta una card per cambiarne l'ordine.",
                Modifier.padding(horizontal = 20.dp).reveal(2), style = DfType.bodyM, color = DF.Muted,
            )
            Updater.availableVersion?.let { v ->
                Spacer(Modifier.height(16.dp))
                UpdateBanner(v, onSettings, Modifier.padding(horizontal = 20.dp).reveal(3))
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.padding(horizontal = 20.dp).reveal(3), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DfChip("Musica", prefs.music, icon = { c -> music(c, prefs.music) }) { prefs.toggleMusic() }
                DfChip("Effetti", prefs.sfx, icon = { c -> sound(c, prefs.sfx) }) { prefs.toggleSfx() }
                DfChip("Vibrazione", prefs.haptics, Modifier.weight(1f, fill = false), icon = { c -> vibrate(c, prefs.haptics) }) { prefs.toggleHaptics() }
            }
            Spacer(Modifier.height(26.dp))
            Column(Modifier.padding(horizontal = 20.dp).reveal(4)) {
                Text("I giochi", style = DfType.headlineS, color = DF.Text)
                Text("${order.size} classici, sempre a portata di mano", style = DfType.bodyM, color = DF.Muted)
            }
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier.padding(horizontal = 20.dp).widthIn(max = 560.dp).align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                order.forEachIndexed { i, g -> key(g) {
                    val dragging = dragged == g
                    val lift by animateFloatAsState(if (dragging) 1f else 0f, label = "lift")
                    GameCard(
                        g,
                        Modifier
                            .reveal(5 + i)
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer {
                                if (dragging) translationY = dragY
                                val k = 1f + 0.03f * lift
                                scaleX = k; scaleY = k
                            }
                            .pointerInput(g) {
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
                            },
                    ) { onOpen(g) }
                } }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

private val CARD_H = 104.dp

/** Card di un gioco: anteprima animata in uno squircle, nome, frase e record nel colore del gioco. */
@Composable
private fun GameCard(game: GameId, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .height(CARD_H)
            .pressScale(0.97f, onClick = onClick)
            .dfCard()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(22.dp)
        Box(
            Modifier.size(80.dp).clip(shape)
                .background(Brush.radialGradient(listOf(lerp(DF.SurfaceHigh, game.color, 0.18f), DF.Bg)))
                .border(1.dp, DF.Line, shape),
        ) { GamePreview(game) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            FitText(dfCase(game.title), DfType.titleL, DF.Text)
            Text(game.tagline, style = DfType.bodyM, color = DF.Muted, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Pill(recordPill(game), color = game.color)
        }
        Canvas(Modifier.size(18.dp)) { next(DF.Muted) }
    }
}

/** Banner oro con riflesso che scorre, per la nuova versione. */
@Composable
private fun UpdateBanner(version: String, onClick: () -> Unit, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "banner")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "x")
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier.fillMaxWidth().pressScale(0.97f, onClick = onClick).clip(shape)
            .background(Brush.linearGradient(listOf(DF.Primary, DF.PrimaryStrong)))
            .drawBehind {
                val w = size.width
                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent), Offset(w * x - w * 0.3f, 0f), Offset(w * x, size.height)))
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Nuova versione $version", style = DfType.titleM, color = DF.OnPrimary)
            Text("Tocca per aggiornare dalle Opzioni", style = DfType.bodyM, color = DF.OnPrimary.copy(alpha = 0.75f))
        }
        Canvas(Modifier.size(18.dp)) { next(DF.OnPrimary) }
    }
}

/** Scheda di un gioco nello stile Dueffe: anteprima grande con l'alone del colore del gioco, descrizione e record. */
@Composable
fun DueffeDetail(game: GameId, onPlay: () -> Unit, onBack: () -> Unit) {
    BackHandler { onBack() }
    val records = remember { gameRecords(game) }
    val glow = breathing()
    Box(Modifier.fillMaxSize()) {
        AuroraBackground(accent = game.color)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                DfRoundButton(DF.Text, 46.dp, "Indietro", onBack) { back(it) }
                Spacer(Modifier.weight(1f))
                Pill(game.tagline, color = game.color)
                Spacer(Modifier.width(6.dp))
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(dfCase(game.title), Modifier.reveal(0).padding(top = 4.dp), style = DfType.displayS, color = DF.Text)
                // Anteprima in un grande squircle, con un alone che respira nel colore del gioco
                Box(Modifier.reveal(1).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f)
                            .drawBehind {
                                val r = size.minDimension * (0.62f + 0.06f * glow)
                                drawCircle(Brush.radialGradient(listOf(game.color.copy(alpha = 0.22f), Color.Transparent), center, r), r)
                            }
                            .padding(10.dp)
                            .clip(RoundedCornerShape(27))
                            .background(Brush.verticalGradient(listOf(DF.SurfaceHigh, DF.Bg)))
                            .border(1.dp, game.color.copy(alpha = 0.32f), RoundedCornerShape(27))
                            .padding(8.dp),
                    ) { GamePreview(game) }
                }
                Text(game.about, Modifier.reveal(2), style = DfType.bodyL, color = DF.Text)
                Column(Modifier.reveal(3).fillMaxWidth().dfCard(20.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(18.dp)) { trophy(DF.Primary) }
                        Spacer(Modifier.width(10.dp))
                        Text("Record", style = DfType.titleM, color = DF.Text)
                    }
                    when {
                        game == GameId.PONG || game == GameId.TRIS ->
                            Text("Sfida un amico sullo stesso telefono o la CPU, con tre difficoltà.", style = DfType.bodyM, color = DF.Muted)
                        records.isEmpty() -> Text("Ancora nessun record: il primo sarà il tuo.", style = DfType.bodyM, color = DF.Muted)
                        else -> records.forEach { (l, v) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(l, Modifier.weight(1f), style = DfType.bodyL, color = DF.Text)
                                Text(v, style = DfType.titleL, color = game.color)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            GoldButton(
                "Gioca",
                Modifier.padding(20.dp).widthIn(max = 560.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                accent = game.color,
                sound = false,
                icon = { play(it) },
            ) { Audio.play(Sfx.Start); onPlay() }
        }
    }
}
