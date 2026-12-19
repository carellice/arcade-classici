package com.giochiclassici.arcade.menu

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.ui.ArcadeBackground
import com.giochiclassici.arcade.ui.BlinkPixelText
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.PixelText
import com.giochiclassici.arcade.ui.Look
import com.giochiclassici.arcade.ui.drawPixelArt
import com.giochiclassici.arcade.ui.drawPixelText
import com.giochiclassici.arcade.ui.pixelRectPath
import com.giochiclassici.arcade.ui.NeonIcons.back
import com.giochiclassici.arcade.ui.NeonIcons.play
import com.giochiclassici.arcade.ui.NeonIcons.trophy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import com.giochiclassici.arcade.core.Haptics
import kotlin.math.roundToInt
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.games.blocks.Piece
import com.giochiclassici.arcade.games.blocks.drawBlock
import com.giochiclassici.arcade.games.breakout.Brick
import com.giochiclassici.arcade.games.invaders.SHIP
import com.giochiclassici.arcade.games.invaders.SPRITES
import com.giochiclassici.arcade.games.invaders.drawSprite
import com.giochiclassici.arcade.games.breakout.drawBall
import com.giochiclassici.arcade.games.breakout.drawBrick
import com.giochiclassici.arcade.games.breakout.drawPaddle
import com.giochiclassici.arcade.games.mines.MineDiff
import com.giochiclassici.arcade.games.sudoku.SudokuDiff
import com.giochiclassici.arcade.games.mines.NumberColors
import com.giochiclassici.arcade.games.mines.drawFlag
import com.giochiclassici.arcade.games.mines.drawHiddenTile
import com.giochiclassici.arcade.games.mines.drawRevealedTile
import com.giochiclassici.arcade.games.snake.drawApple
import com.giochiclassici.arcade.games.snake.drawSnake
import com.giochiclassici.arcade.games.pong.drawPongPreview
import com.giochiclassici.arcade.games.tris.drawTrisPreview
import com.giochiclassici.arcade.games.flipper.drawFlipperPreview
import com.giochiclassici.arcade.ui.IconBtn
import com.giochiclassici.arcade.ui.Raised
import com.giochiclassici.arcade.ui.Surface3D
import com.giochiclassici.arcade.ui.recessed
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.NeonIcons.gear
import com.giochiclassici.arcade.ui.NeonIcons.music
import com.giochiclassici.arcade.ui.NeonIcons.sound
import com.giochiclassici.arcade.ui.NeonIcons.vibrate
import com.giochiclassici.arcade.ui.formatTime
import com.giochiclassici.arcade.update.Updater
import com.giochiclassici.arcade.ui.pressable
import com.giochiclassici.arcade.ui.rememberTime
import kotlin.math.abs
import kotlin.math.sin

enum class GameId(val title: String, val tagline: String, private val tint: () -> Color, val about: String) {
    SNAKE("SNAKE", "Scorri, mangia, cresci", { Neon.Green },
        "Guida il serpente con uno swipe: ogni frutto lo allunga e fa salire i punti. Ogni tanto compare una stella bonus che vale di più, ma dura poco. Non mordere la tua coda!"),
    MINES("CAMPO MINATO", "Logica esplosiva", { Neon.Cyan },
        "Scopri tutte le caselle senza far saltare una mina. Ogni numero dice quante mine toccano la casella: ragiona, pianta le bandierine e batti il tuo tempo."),
    BREAKOUT("BREAKOUT", "Distruggi ogni mattone", { Neon.Pink },
        "Muovi la racchetta e fai rimbalzare la pallina contro il muro di mattoni. Sgombra lo schermo per passare al livello successivo."),
    INVADERS("INVASORI", "Difendi la Terra dagli alieni", { Neon.Purple },
        "Le ondate aliene scendono verso di te. Spostati, spara e riparati dietro le difese: ogni ondata arriva più veloce della precedente."),
    BLOCKS("BLOCCHI", "Incastra i pezzi, cancella le righe", { Neon.Orange },
        "I pezzi cadono uno dopo l'altro: ruotali e incastrali per completare righe intere. Più righe cancelli insieme, più punti fai."),
    PONG("PONG", "Il duello originale · 1v1 o 1vCPU", { Neon.Teal },
        "Due racchette e una pallina. Sfida un amico sullo stesso telefono oppure la CPU, scegliendo tra tre difficoltà."),
    SUDOKU("SUDOKU", "Nove numeri, una sola soluzione", { Neon.Yellow },
        "Riempi la griglia: ogni riga, colonna e riquadro contiene i numeri da 1 a 9 una sola volta. Tre difficoltà e un tempo da battere."),
    TRIS("TRIS", "Tre in fila · 1v1 o 1vCPU", { Neon.Purple },
        "Metti tre simboli in fila per vincere. Gioca contro un amico o contro la CPU, scegliendo quanto deve essere furba."),
    FLIPPER("FLIPPER", "Livelli, multiball e palline extra", { Neon.Red },
        "Carica la molla, lancia la pallina e tienila in gioco con le alette tra bumper, fionde e bersagli. Livelli, multiball e palline extra."),
    ;

    /** Colore del gioco: segue lo stile grafico scelto. */
    val color: Color get() = tint()
}

/** Tutti i record salvati di un gioco, come coppie etichetta → valore. */
fun gameRecords(g: GameId): List<Pair<String, String>> {
    val prefs = Services.prefs
    fun high(key: String) = prefs.best(key).takeIf { it > 0 }?.let { listOf("Record" to it.toString()) } ?: emptyList()
    return when (g) {
        GameId.PONG, GameId.TRIS -> emptyList()
        GameId.SNAKE -> high("best_snake")
        GameId.BREAKOUT -> high("best_breakout")
        GameId.INVADERS -> high("best_invaders")
        GameId.BLOCKS -> high("best_blocks")
        GameId.FLIPPER -> high("best_flipper")
        GameId.SUDOKU -> SudokuDiff.entries.mapNotNull { d -> prefs.best(d.bestKey).takeIf { it > 0 }?.let { d.label to formatTime(it) } }
        GameId.MINES -> MineDiff.entries.mapNotNull { d -> prefs.best(d.bestKey).takeIf { it > 0 }?.let { d.label to formatTime(it) } }
    }
}

/** Una riga sola da mettere sul cabinato. */
internal fun recordLine(g: GameId): String = when (g) {
    GameId.PONG, GameId.TRIS -> "1V1 LOCALE · CPU"
    else -> gameRecords(g).lastOrNull()?.let { (l, v) -> if (l == "Record") "RECORD $v" else "RECORD ${l.uppercase()} $v" } ?: "NUOVO!"
}

@Composable
fun MenuScreen(initial: String?, onSelect: (GameId) -> Unit, onOpen: (GameId) -> Unit, onSettings: () -> Unit) {
    if (Look.dueffe) { DueffeMenu(onOpen, onSettings); return }
    if (Look.neon) { NeonMenu(onOpen, onSettings); return }
    val prefs = Services.prefs
    // Ordine salvato; i giochi nuovi (o mai spostati) finiscono in fondo.
    val order = remember {
        val saved = prefs.order("game_order").mapNotNull { n -> GameId.entries.firstOrNull { it.name == n } }
        (saved + GameId.entries.filter { it !in saved }).toMutableStateList()
    }
    val pager = rememberPagerState(initialPage = order.indexOfFirst { it.name == initial }.coerceAtLeast(0)) { order.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collect { Haptics.tick() }
    }
    LaunchedEffect(pager.settledPage) { order.getOrNull(pager.settledPage)?.let(onSelect) }

    Box(Modifier.fillMaxSize()) {
        ArcadeBackground()
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Marquee(Modifier.padding(horizontal = 18.dp).widthIn(max = 460.dp).fillMaxWidth())
            Updater.availableVersion?.let { v -> UpdateBanner(v, onSettings) }
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val cardW = minOf(maxWidth * 0.76f, 380.dp)
                HorizontalPager(
                    pager,
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2),
                    pageSpacing = 4.dp,
                    key = { order[it] },
                ) { page ->
                    val g = order[page]
                    Cabinet(
                        g,
                        recordLine(g),
                        active = pager.settledPage == page,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            val o = (pager.currentPage - page) + pager.currentPageOffsetFraction
                            val a = abs(o).coerceAtMost(1f)
                            scaleX = 1f - 0.14f * a
                            scaleY = 1f - 0.14f * a
                            alpha = 1f - 0.5f * a
                            rotationY = o.coerceIn(-1f, 1f) * 24f
                            cameraDistance = 14f * density
                        },
                    ) {
                        if (pager.currentPage == page) onOpen(g)
                        else scope.launch { pager.animateScrollToPage(page) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            CartridgeStrip(order, pager.currentPage, onPick = { scope.launch { pager.animateScrollToPage(it) } }) { moved ->
                prefs.saveOrder("game_order", order.map { it.name })
                scope.launch { pager.scrollToPage(order.indexOf(moved)) }
            }
            Spacer(Modifier.height(6.dp))
            PixelText("TIENI PREMUTA UNA CARTUCCIA PER RIORDINARE", Neon.TextDim.copy(alpha = 0.7f), 7.sp, shadow = null)
            Row(
                Modifier.padding(top = 10.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingToggle("Musica", prefs.music, { prefs.toggleMusic() }) { c -> music(c, prefs.music) }
                SettingToggle("Effetti", prefs.sfx, { prefs.toggleSfx() }) { c -> sound(c, prefs.sfx) }
                SettingToggle("Vibraz.", prefs.haptics, { prefs.toggleHaptics() }) { c -> vibrate(c, prefs.haptics) }
                Box {
                    SettingToggle("Opzioni", true, onSettings) { c -> gear(c) }
                    if (Updater.availableVersion != null) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(end = 2.dp).size(12.dp)
                                .drawBehind {
                                    drawRect(Neon.Bezel)
                                    drawRect(Neon.Yellow, Offset(2.dp.toPx(), 2.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()))
                                },
                        )
                    }
                }
            }
        }
    }
}

/** L'insegna luminosa della sala: titolo a pixel e lampadine che si rincorrono sul bordo. */
@Composable
private fun Marquee(modifier: Modifier = Modifier) {
    val time = rememberTime()
    Box(
        modifier.height(96.dp).drawBehind {
            val st = 4.dp.toPx()
            val body = pixelRectPath(0f, 0f, size.width, size.height, st)
            drawPath(body, Brush.verticalGradient(listOf(Color(0xFF2B1238), Color(0xFF14091C))))
            drawPath(body, Neon.Pink, style = Stroke(2.dp.toPx()))
            // Lampadine sul perimetro: una ogni 14dp, ogni terza accesa, e il gruppo avanza.
            val gap = 14.dp.toPx()
            val inset = 9.dp.toPx()
            val w = size.width - inset * 2
            val h = size.height - inset * 2
            val per = 2 * (w + h)
            val n = (per / gap).toInt()
            val shift = (time.value * 8f).toInt()
            for (i in 0 until n) {
                var d = i * per / n
                val pos = when {
                    d < w -> Offset(inset + d, inset)
                    d < w + h -> { d -= w; Offset(inset + w, inset + d) }
                    d < 2 * w + h -> { d -= w + h; Offset(inset + w - d, inset + h) }
                    else -> { d -= 2 * w + h; Offset(inset, inset + h - d) }
                }
                val lit = (i + shift) % 3 == 0
                val r = 2.2.dp.toPx()
                if (lit) drawRect(Neon.Yellow.copy(alpha = 0.25f), pos - Offset(r * 2, r * 2), Size(r * 4, r * 4))
                drawRect(if (lit) Neon.Cream else Color(0xFF5A3A20), pos - Offset(r, r), Size(r * 2, r * 2))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val bob by remember { derivedStateOf { if ((time.value * 2f).toInt() % 2 == 0) 0f else 1f } }
            PixelText("ARCADIO", Neon.Yellow, 40.sp, Modifier.graphicsLayer { translationY = bob * 2.dp.toPx() }, bloom = true, shadow = Color(0xFFB3261E))
            Spacer(Modifier.height(4.dp))
            PixelText("SALA GIOCHI", Neon.Cyan, 11.sp, shadow = null)
        }
    }
}

@Composable
private fun UpdateBanner(version: String, onClick: () -> Unit) {
    Raised(Surface3D.solid(Neon.Yellow), Modifier.padding(top = 10.dp), corner = 14.dp, depth = 4.dp, onClick = onClick) {
        PixelText(
            "★ NUOVA VERSIONE $version ★", Neon.Bezel, 11.sp,
            Modifier.padding(horizontal = 14.dp, vertical = 9.dp), shadow = Color.White.copy(alpha = 0.4f),
        )
    }
}

@Composable
private fun SettingToggle(label: String, on: Boolean, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconBtn(if (on) Neon.Cyan else Neon.TextDim, size = 48.dp, description = label, onClick = onClick, icon = icon)
        Spacer(Modifier.height(5.dp))
        PixelText(label.uppercase(), Neon.TextDim, 8.sp, shadow = null)
    }
}

/**
 * Un cabinato da sala giochi: insegna col nome, monitor con l'anteprima animata
 * e plancia con joystick e pulsanti. Toccarlo apre la scheda del gioco.
 */
@Composable
private fun Cabinet(game: GameId, record: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Raised(Surface3D.panel(game.color), modifier, corner = 20.dp, depth = 10.dp, onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Insegna
            Box(
                Modifier.fillMaxWidth().height(58.dp).drawBehind {
                    val p = pixelRectPath(0f, 0f, size.width, size.height, 3.dp.toPx())
                    drawPath(p, Brush.verticalGradient(listOf(lerp(game.color, Color.White, 0.35f), game.color, lerp(game.color, Color.Black, 0.25f))))
                    // Riflesso della luce dietro l'insegna
                    drawRect(Color.White.copy(alpha = 0.22f), Offset(6.dp.toPx(), 4.dp.toPx()), Size(size.width - 12.dp.toPx(), 3.dp.toPx()))
                    drawPath(p, Neon.Bezel, style = Stroke(2.dp.toPx()))
                },
                contentAlignment = Alignment.Center,
            ) {
                PixelText(game.title, Neon.Bezel, 22.sp, Modifier.padding(horizontal = 10.dp), autoFit = true, shadow = Color.White.copy(alpha = 0.45f))
            }
            Spacer(Modifier.height(10.dp))
            // Monitor
            BoxWithConstraints(
                Modifier.fillMaxWidth().weight(1f).recessed(18.dp).padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Schermo quadrato, grande quanto ci sta (le anteprime sono disegnate per un quadrato).
                Box(
                    Modifier.size(minOf(maxWidth, maxHeight))
                        .clip(RoundedCornerShape(10.dp)).background(Neon.Bg0),
                ) {
                    GamePreview(game)
                    // Vetro curvo: riflesso in alto a sinistra
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), Offset.Zero, Offset(size.width * 0.5f, size.height * 0.5f)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // Plancia
            Row(Modifier.fillMaxWidth().height(70.dp).recessed(14.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(40.dp)) { drawJoystick(game.color) }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PixelText(game.tagline, Neon.Text, 9.sp, textAlign = TextAlign.Center, shadow = null)
                    Spacer(Modifier.height(6.dp))
                    PixelText(record, Neon.Yellow, 9.sp, autoFit = true, shadow = null)
                }
                Canvas(Modifier.size(40.dp)) { drawButtons(game.color) }
            }
            Spacer(Modifier.height(8.dp))
            if (active) BlinkPixelText("TOCCA PER GIOCARE", Neon.Cream, 10.sp)
            else PixelText("TOCCA PER GIOCARE", Neon.Cream, 10.sp, alpha = 0f)
        }
    }
}

private fun DrawScope.drawJoystick(color: Color) {
    val px = size.minDimension / 10f
    drawPixelArt(
        listOf(
            "...####...", "..######..", "..######..", "...####...", "....##....",
            "....##....", "....##....", ".########.", "##########", ".########.",
        ),
        Offset.Zero, px, mapOf('#' to Color.Transparent),
    )
    // pomello
    drawPixelArt(listOf(".####.", "######", "######", ".####."), Offset(px * 2, px * 0), px, mapOf('#' to color))
    drawRect(Color.White.copy(alpha = 0.6f), Offset(px * 3, px * 1), Size(px, px))
    drawRect(Neon.TextDim, Offset(px * 4.5f, px * 4), Size(px, px * 3))
    drawPixelArt(listOf(".########.", "##########"), Offset(0f, px * 7), px, mapOf('#' to Neon.Plastic))
}

private fun DrawScope.drawButtons(color: Color) {
    val px = size.minDimension / 10f
    val btn = listOf(".##.", "####", "####", ".##.")
    drawPixelArt(btn, Offset(px * 0.5f, px * 4.5f), px, mapOf('#' to color))
    drawPixelArt(btn, Offset(px * 5.5f, px * 1.5f), px, mapOf('#' to Neon.Yellow))
    drawRect(Color.White.copy(alpha = 0.6f), Offset(px * 1.5f, px * 5.5f), Size(px, px))
    drawRect(Color.White.copy(alpha = 0.6f), Offset(px * 6.5f, px * 2.5f), Size(px, px))
}

/**
 * Fila di cartucce, una per gioco: tocco = vai al gioco,
 * tieni premuto e trascina = cambia l'ordine (salvato come prima).
 */
@Composable
private fun CartridgeStrip(order: MutableList<GameId>, current: Int, onPick: (Int) -> Unit, onReordered: (GameId) -> Unit) {
    var dragged by remember { mutableStateOf<GameId?>(null) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val itemW = 28.dp
    val gap = 6.dp
    val step = with(LocalDensity.current) { (itemW + gap).toPx() }
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        order.forEachIndexed { i, g -> key(g) {
            val dragging = dragged == g
            val sel = i == current
            val lift by animateFloatAsState(if (sel || dragging) 1f else 0f, spring(stiffness = 500f), label = "cart")
            Box(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .size(itemW, 38.dp)
                    .graphicsLayer {
                        translationX = if (dragging) dragX else 0f
                        translationY = -lift * 6.dp.toPx()
                        scaleX = if (dragging) 1.15f else 1f
                        scaleY = if (dragging) 1.15f else 1f
                    }
                    .pointerInput(g) {
                        detectTapGestures(onTap = { Haptics.tick(); onPick(order.indexOf(g)) })
                    }
                    .pointerInput(g) {
                        val end = { dragged = null; dragX = 0f; onReordered(g) }
                        detectDragGesturesAfterLongPress(
                            onDragStart = { dragged = g; dragX = 0f; Haptics.bump() },
                            onDrag = { change, amount ->
                                change.consume()
                                dragX += amount.x
                                val from = order.indexOf(g)
                                val to = (from + (dragX / step).roundToInt()).coerceIn(0, order.lastIndex)
                                if (to != from) {
                                    order.add(to, order.removeAt(from))
                                    dragX -= (to - from) * step
                                    Haptics.tick()
                                }
                            },
                            onDragEnd = end,
                            onDragCancel = end,
                        )
                    }
                    .drawBehind {
                        val st = 2.dp.toPx()
                        val body = pixelRectPath(0f, 0f, size.width, size.height, st)
                        drawPath(pixelRectPath(2.dp.toPx(), 3.dp.toPx(), size.width, size.height, st), Color.Black.copy(alpha = 0.5f))
                        drawPath(body, if (sel) g.color else lerp(g.color, Neon.Plastic, 0.65f))
                        // Etichetta della cartuccia
                        drawRect(Neon.Bezel.copy(alpha = 0.35f), Offset(4.dp.toPx(), 5.dp.toPx()), Size(size.width - 8.dp.toPx(), 2.dp.toPx()))
                        drawPath(body, if (sel) Neon.Cream else Neon.Bezel, style = Stroke(2.dp.toPx()))
                        drawPixelText(
                            g.title.take(1), Offset(size.width / 2f, size.height * 0.62f), 1.6.dp.toPx(),
                            if (sel) Neon.Bezel else Neon.Text.copy(alpha = 0.8f), null,
                        )
                    },
            )
        } }
    }
}

/** Scheda di un gioco: anteprima grande, descrizione, record e il pulsante per giocare. */
@Composable
fun GameDetailScreen(game: GameId, onPlay: () -> Unit, onBack: () -> Unit) {
    if (Look.dueffe) { DueffeDetail(game, onPlay, onBack); return }
    BackHandler { onBack() }
    val records = remember { gameRecords(game) }
    Box(Modifier.fillMaxSize()) {
        GameBackground(game.color)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(game.color, description = "Indietro", onClick = onBack) { back(it) }
                PixelText(game.title, game.color, 24.sp, Modifier.weight(1f).padding(horizontal = 8.dp), textAlign = TextAlign.Center, bloom = true, autoFit = true)
                Spacer(Modifier.width(46.dp))
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Stagger(0) {
                    Box(
                        Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f).recessed(22.dp).padding(10.dp)
                            .clip(RoundedCornerShape(12.dp)).background(Neon.Bg0),
                    ) { GamePreview(game) }
                }
                Stagger(1) {
                    PixelText(game.tagline.uppercase(), Neon.Cream, 12.sp, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                Stagger(2) {
                    Text(
                        game.about, color = Neon.Text, fontSize = 15.sp, lineHeight = 22.sp,
                        fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 480.dp),
                    )
                }
                Stagger(3) {
                    Column(
                        Modifier.widthIn(max = 480.dp).fillMaxWidth().recessed(16.dp).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(18.dp)) { trophy(Neon.Yellow) }
                            Spacer(Modifier.width(8.dp))
                            PixelText("RECORD", Neon.Yellow, 13.sp)
                        }
                        when {
                            game == GameId.PONG || game == GameId.TRIS ->
                                PixelText("SFIDA UN AMICO O LA CPU: 3 DIFFICOLTÀ", Neon.TextDim, 10.sp)
                            records.isEmpty() -> PixelText("NESSUN RECORD: SARAI IL PRIMO!", Neon.TextDim, 10.sp)
                            else -> records.forEach { (l, v) ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    PixelText(l.uppercase(), Neon.Text, 11.sp, Modifier.weight(1f))
                                    PixelText(v, game.color, 15.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            Raised(
                Surface3D.solid(game.color),
                Modifier.padding(horizontal = 18.dp).padding(top = 8.dp, bottom = 16.dp).widthIn(max = 480.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                corner = 20.dp, depth = 8.dp,
                onClick = { Audio.play(Sfx.Start); onPlay() },
                sound = false,
            ) {
                Row(Modifier.padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Canvas(Modifier.size(18.dp)) { play(Neon.Bezel) }
                    Spacer(Modifier.width(10.dp))
                    PixelText("GIOCA", Neon.Bezel, 22.sp, shadow = Color.White.copy(alpha = 0.4f))
                }
            }
        }
    }
}

/** Entrata a cascata: ogni blocco sale e compare un po' dopo il precedente. */
@Composable
private fun Stagger(index: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(140L + index * 90L)
        a.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Box(Modifier.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 26.dp.toPx() }) { content() }
}

@Composable
internal fun GamePreview(game: GameId) {
    val time by rememberTime()
    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
        val t = time
        when (game) {
            GameId.PONG -> drawPongPreview(t)
            GameId.TRIS -> drawTrisPreview(t)
            GameId.FLIPPER -> drawFlipperPreview(t)
            GameId.SUDOKU -> {
                // Griglia 3×3 che si riempie una casella alla volta.
                val c = size.width / 3f
                val filled = ((t * 1.5f).toInt() % 10)
                for (i in 0 until 9) {
                    val tl = Offset(i % 3 * c, i / 3 * c)
                    if (i < filled) drawRect(if (i % 2 == 0) Neon.Yellow else Neon.Cyan, tl + Offset(c * 0.18f, c * 0.18f), androidx.compose.ui.geometry.Size(c * 0.64f, c * 0.64f), alpha = 0.85f)
                }
                for (k in 0..3) {
                    drawLine(Neon.Yellow.copy(alpha = 0.6f), Offset(k * c, 0f), Offset(k * c, size.height), 2f)
                    drawLine(Neon.Yellow.copy(alpha = 0.6f), Offset(0f, k * c), Offset(size.width, k * c), 2f)
                }
            }
            GameId.SNAKE -> {
                val cell = size.width / 6f
                // Percorso ad anello su una griglia 6×6
                fun pos(p: Float): Offset {
                    val q = ((p % 16f) + 16f) % 16f
                    return when {
                        q < 4f -> Offset(1f + q, 1f)
                        q < 8f -> Offset(5f, 1f + (q - 4f))
                        q < 12f -> Offset(5f - (q - 8f), 5f)
                        else -> Offset(1f, 5f - (q - 12f))
                    }
                }
                val head = t * 3f
                val pts = (0..16).map { pos(head - it * 0.25f) * cell }
                drawApple(Offset(3f, 3f) * cell, cell * 1.3f, t)
                drawSnake(pts, cell, t)
            }
            GameId.MINES -> {
                val cell = size.width / 4f
                val order = listOf(5, 9, 6, 10, 1, 2, 4, 8, 13, 14, 0, 12)
                val shown = ((t * 3f) % 18f).toInt()
                val numbers = mapOf(1 to 1, 2 to 2, 4 to 1, 5 to 1, 6 to 3, 8 to 1, 9 to 2, 10 to 1, 13 to 1, 14 to 2)
                for (i in 0 until 16) {
                    val tl = Offset((i % 4) * cell, (i / 4) * cell)
                    val k = order.indexOf(i)
                    if (k in 0 until shown) {
                        drawRevealedTile(tl, cell, 1f)
                        numbers[i]?.let { n ->
                            drawPixelText(n.toString(), tl + Offset(cell / 2, cell * 0.56f), cell * 0.085f, NumberColors[n], Color.Black.copy(alpha = 0.7f))
                        }
                    } else {
                        drawHiddenTile(tl, cell)
                        if (i == 7 || i == 11 && shown > 10) drawFlag(tl + Offset(cell / 2, cell / 2), cell, t + i)
                    }
                }
            }
            GameId.INVADERS -> {
                val p = size.width / 62f
                val frame = ((t * 2f).toInt()) % 2
                val fx = sin(t * 1.2f) * p * 6f
                for (r in 0 until 3) for (c in 0 until 4) {
                    val sp = SPRITES[if (r == 0) 0 else if (r == 1) 1 else 2]
                    val cx = size.width * (0.17f + c * 0.22f) + fx
                    drawSprite(sp, frame, Offset(cx - sp.w * p / 2, size.height * 0.06f + r * p * 11f), p, glow = false)
                }
                val shipX = size.width / 2 + sin(t * 0.9f) * size.width * 0.3f
                val by = size.height * (0.8f - ((t * 1.3f) % 1f) * 0.45f)
                drawLine(Neon.Cyan, Offset(shipX, by), Offset(shipX, by + p * 3f), p * 0.9f)
                drawSprite(SHIP, 0, Offset(shipX - SHIP.w * p / 2, size.height * 0.82f), p, glow = false)
            }
            GameId.BLOCKS -> {
                val c = size.width / 6f
                // Fondo con un buco: il pezzo cade, lo riempie e la riga si accende
                val p = (t * 0.6f) % 1f
                val colors = listOf(Neon.Cyan, Neon.Pink, Neon.Yellow, Neon.Green, Neon.Purple, Neon.Teal)
                val flash = if (p > 0.7f) 1f - (p - 0.7f) / 0.3f else 0f
                for (x in 0 until 6) if (x != 2) drawBlock(Offset(x * c, 5 * c), c, colors[x], flash = flash)
                for (x in listOf(0, 4, 5)) drawBlock(Offset(x * c, 4 * c), c, colors[5 - x], flash = flash)
                val y = (-3f + minOf(p / 0.7f, 1f) * 6f) * c
                for ((x, yy) in Piece.T.shape(2)) drawBlock(Offset((1 + x) * c, y + yy * c), c, Piece.T.color)
            }
            GameId.BREAKOUT -> {
                val s = size.width / 100f
                scale(s, s, pivot = Offset.Zero) {
                    val colors = listOf(Neon.Pink, Neon.Yellow, Neon.Cyan)
                    for (r in 0 until 3) for (c in 0 until 5) {
                        if ((r + c + (t * 1.5f).toInt()) % 7 == 0) continue
                        drawBrick(Brick(4f + c * 19f, 6f + r * 10f, 16f, 7f, 1, 1, false, colors[r], 0f))
                    }
                    val bx = 10f + tri(t * 0.45f) * 80f
                    val by = 42f + tri(t * 0.8f) * 42f
                    drawBall(Offset(bx, by), 3.5f, emptyList(), false)
                    drawPaddle(bx.coerceIn(14f, 86f), 92f, 26f, 5f)
                }
            }
        }
    }
}

private fun tri(x: Float): Float {
    val f = x % 1f
    return if (f < 0.5f) f * 2f else 2f - f * 2f
}
