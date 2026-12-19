package com.giochiclassici.arcade.games.blocks

import androidx.activity.compose.BackHandler
import com.giochiclassici.arcade.ui.Look
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.core.AppState
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.EmbossText
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.GameLoop
import com.giochiclassici.arcade.ui.GameTopBar
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.drawPixelArt
import com.giochiclassici.arcade.ui.NeonText
import com.giochiclassici.arcade.ui.Raised
import com.giochiclassici.arcade.ui.ResultPanel
import com.giochiclassici.arcade.ui.StatBox
import com.giochiclassici.arcade.ui.Surface3D
import com.giochiclassici.arcade.ui.TutorialOverlay
import com.giochiclassici.arcade.ui.recessed
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

private const val BEST_KEY = "best_blocks"

@Composable
fun BlocksScreen(onExit: () -> Unit) {
    val prefs = Services.prefs
    val accent = Neon.Orange
    var showTutorial by remember { mutableStateOf(!prefs.tutorialSeen("blocks")) }
    var best by remember { mutableStateOf(prefs.best(BEST_KEY)) }
    // Record a inizio partita: il punteggio viene salvato anche a metà, così il confronto resta corretto
    var startBest by remember { mutableStateOf(best) }
    val game = remember { BlocksGame() }

    val fg by AppState.foreground
    LaunchedEffect(fg) { if (!fg) game.pause() }
    GameLoop { dt -> game.update(dt, frozen = showTutorial) }
    val saveScore = {
        prefs.submitHigh(BEST_KEY, game.score)
        best = prefs.best(BEST_KEY)
    }
    val restart = { saveScore(); startBest = best; game.restart() }
    val exit = { saveScore(); onExit() }
    LaunchedEffect(game.phase) {
        if (game.phase == BlPhase.OVER || game.phase == BlPhase.PAUSED) saveScore()
    }
    DisposableEffect(game) { onDispose { saveScore() } }
    BackHandler { if (game.phase == BlPhase.PLAYING) game.pause() else exit() }

    Box(Modifier.fillMaxSize()) {
        GameBackground(accent)
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val density = LocalDensity.current
            val sideW = 78.dp
            val areaW = with(density) { (maxWidth - 24.dp - sideW - 10.dp).toPx() }
            val areaH = with(density) { (maxHeight - 64.dp - 28.dp).toPx() }
            val cell = floor(min(areaW / game.cols, areaH / game.rows))

            Column(Modifier.fillMaxSize()) {
                GameTopBar(
                    accent = accent,
                    onBack = exit,
                    onHelp = { game.pause(); showTutorial = true },
                    onPause = { game.pause() },
                ) {
                    StatBox("Punti", game.score.toString(), accent)
                    StatBox("Righe", game.lines.toString(), Neon.Cyan)
                    StatBox("Livello", game.level.toString(), Neon.Green)
                }
                Box(
                    Modifier.fillMaxSize().padding(bottom = 16.dp).blocksControls(game, cell),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        val wDp = with(density) { (cell * game.cols).toDp() }
                        val hDp = with(density) { (cell * game.rows).toDp() }
                        Box(Modifier.size(wDp, hDp)) {
                            BlocksBoard(game, cell)
                            BlocksBanner(game.banner, Modifier.align(Alignment.Center))
                            if (game.phase == BlPhase.READY && !showTutorial) {
                                ReadyHint(Modifier.align(Alignment.Center))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        SidePanel(game, startBest, sideW, hDp)
                    }
                }
            }

            ResultPanel(
                visible = game.phase == BlPhase.PAUSED && !showTutorial,
                accent = accent,
                title = "PAUSA",
                lines = listOf("Punti" to game.score.toString(), "Righe" to game.lines.toString(), "Record" to best.toString()),
                highlight = null,
                primary = "Riprendi" to { game.resume() },
                tertiary = "Ricomincia" to restart,
                secondary = "Menu" to exit,
            )
            ResultPanel(
                visible = game.showResult,
                accent = Neon.Pink,
                title = "GAME OVER",
                lines = listOf("Punti" to game.score.toString(), "Righe" to game.lines.toString(), "Record" to best.toString()),
                highlight = if (game.score > startBest) "★ NUOVO RECORD! ★" else null,
                primary = "Riprova" to restart,
                secondary = "Menu" to exit,
            )
            TutorialOverlay(
                visible = showTutorial,
                accent = accent,
                gameTitle = "BLOCCHI",
                pages = blocksTutorial(),
                onDone = { showTutorial = false; prefs.markTutorialSeen("blocks") },
            )
        }
    }
}

/**
 * Comandi a gesti: tocco = ruota, trascina di lato = sposta.
 * Il movimento verticale del dito viene ignorato: far precipitare il pezzo
 * è possibile solo con il tasto CADUTA, così non succede per errore.
 */
private fun Modifier.blocksControls(game: BlocksGame, cell: Float): Modifier = pointerInput(game, cell) {
    val slop = 10.dp.toPx()
    awaitEachGesture {
        // I tocchi già gestiti dal tasto CADUTA non arrivano ai gesti
        val down = awaitFirstDown(requireUnconsumed = true)
        val t0 = down.uptimeMillis
        var anchorX = down.position.x
        var moved = false
        while (true) {
            val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            val total = ch.position - down.position
            if (!ch.pressed) {
                val dt = ch.uptimeMillis - t0
                when {
                    game.phase == BlPhase.READY -> game.start()
                    !moved && dt < 350 -> game.rotate()
                }
                break
            }
            if (abs(total.x) > slop || abs(total.y) > slop) moved = true
            // Spostamento orizzontale: un passo per ogni cella percorsa dal dito
            while (ch.position.x - anchorX > cell * 0.9f) { game.move(1); anchorX += cell * 0.9f }
            while (anchorX - ch.position.x > cell * 0.9f) { game.move(-1); anchorX -= cell * 0.9f }
            ch.consume()
        }
    }
}

@Composable
private fun SidePanel(game: BlocksGame, best: Int, width: Dp, height: Dp) {
    Column(Modifier.width(width).height(height), horizontalAlignment = Alignment.CenterHorizontally) {
        com.giochiclassici.arcade.ui.PixelText("PROSSIMO", Neon.TextDim, 9.sp, shadow = null)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.size(width).recessed(14.dp).padding(10.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                game.frame
                drawPiecePreview(game.next, size.width)
            }
        }
        Spacer(Modifier.height(14.dp))
        // In alto, lontano dal fondo dove il pollice tocca per ruotare: così non si preme per errore
        DropButton(Modifier.width(width)) {
            if (game.phase == BlPhase.READY) game.start() else game.hardDrop()
        }
        Spacer(Modifier.height(14.dp))
        // Il record da battere, quello di inizio partita: solo se ce n'è uno.
        if (best > 0) StatBox("Record", best.toString(), Neon.Yellow)
    }
}

/** Tasto dedicato alla caduta immediata del pezzo. */
@Composable
private fun DropButton(modifier: Modifier, onClick: () -> Unit) {
    Raised(Surface3D.solid(Neon.Orange), modifier, corner = 16.dp, depth = 6.dp, glow = 8.dp, sound = false, onClick = onClick) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(26.dp)) { drawDropIcon(Neon.Bg0, size.minDimension) }
            Spacer(Modifier.height(6.dp))
            EmbossText("CADUTA", Neon.Bg0, 11.sp, letterSpacing = 1.sp, shadow = Color.White.copy(alpha = 0.35f))
        }
    }
}

/** Doppia freccia verso il basso che termina su una barra, in un quadrato di lato [s]. */
fun DrawScope.drawDropIcon(color: Color, s: Float) {
    if (Look.neon) return drawDropIconNeon(color, s)
    if (Look.dueffe) return drawDropIconSmooth(color, s)
    drawPixelArt(
        listOf(
            "#.......#", ".#.....#.", "..#...#..", "...#.#...", "#...#...#",
            ".#.....#.", "..#...#..", "...#.#...", "....#....", ".........", "#########",
        ),
        Offset((s - s / 11f * 9f) / 2f, 0f), s / 11f, mapOf('#' to color),
    )
}

/** Disegna un pezzo centrato in un riquadro quadrato di lato [box]. */
fun DrawScope.drawPiecePreview(p: Piece, box: Float, offset: Offset = Offset.Zero) {
    val cells = p.shape(0)
    val minX = cells.minOf { it.first }; val maxX = cells.maxOf { it.first }
    val minY = cells.minOf { it.second }; val maxY = cells.maxOf { it.second }
    val c = box / 4.2f
    val ox = offset.x + (box - (maxX - minX + 1) * c) / 2f
    val oy = offset.y + (box - (maxY - minY + 1) * c) / 2f
    for ((x, y) in cells) drawBlock(Offset(ox + (x - minX) * c, oy + (y - minY) * c), c, p.color)
}

/** Blocco a pixel: smusso chiaro in alto a sinistra, scuro in basso a destra, punto di luce. */
fun DrawScope.drawBlock(tl: Offset, s: Float, color: Color, alpha: Float = 1f, flash: Float = 0f) {
    if (Look.neon) return drawBlockNeon(tl, s, color, alpha, flash)
    if (Look.dueffe) return drawBlockSmooth(tl, s, color, alpha, flash)
    val u = s / 8f
    drawRect(lerp(color, Color.Black, 0.55f), tl, Size(s, s), alpha = alpha)
    drawRect(lerp(color, Color.White, 0.5f), tl, Size(s - u, s - u), alpha = alpha)
    drawRect(color, tl + Offset(u, u), Size(s - 2 * u, s - 2 * u), alpha = alpha)
    drawRect(Color.White, tl + Offset(u * 2, u * 2), Size(u, u), alpha = 0.7f * alpha)
    if (flash > 0f) drawRect(Color.White, tl, Size(s, s), alpha = flash * 0.7f * alpha)
}

@Composable
private fun BlocksBoard(game: BlocksGame, cell: Float) {
    Canvas(Modifier.fillMaxSize()) {
        game.frame // lettura per ridisegnare ad ogni frame
        val sh = game.shake * cell * 0.35f
        val sx = if (sh > 0f) (Random.nextFloat() - 0.5f) * sh else 0f
        val sy = if (sh > 0f) (Random.nextFloat() - 0.5f) * sh else 0f
        val w = cell * game.cols
        val h = cell * game.rows
        translate(sx, sy) {
            if (Look.neon) {
                // Neon: pozzo blu notte con griglia e bordo arancio luminoso
                drawRoundRect(Color(0xCC07061A), Offset.Zero, Size(w, h), CornerRadius(cell * 0.3f))
                for (c in 1 until game.cols) drawLine(Neon.Orange, Offset(c * cell, 0f), Offset(c * cell, h), 1f, alpha = 0.08f)
                for (r in 1 until game.rows) drawLine(Neon.Orange, Offset(0f, r * cell), Offset(w, r * cell), 1f, alpha = 0.08f)
                drawRoundRect(Neon.Orange, Offset.Zero, Size(w, h), CornerRadius(cell * 0.3f), alpha = 0.7f, style = Stroke(3f))
            } else if (Look.dueffe) {
                // Pozzo: vetro scuro, griglia appena accennata e bordo oro sottile
                drawRoundRect(Color(0xE6080705), Offset.Zero, Size(w, h), CornerRadius(cell * 0.3f))
                for (c in 1 until game.cols) drawLine(Neon.Yellow, Offset(c * cell, 0f), Offset(c * cell, h), 1f, alpha = 0.06f)
                for (r in 1 until game.rows) drawLine(Neon.Yellow, Offset(0f, r * cell), Offset(w, r * cell), 1f, alpha = 0.06f)
                drawRoundRect(Neon.Yellow, Offset.Zero, Size(w, h), CornerRadius(cell * 0.3f), alpha = 0.35f, style = Stroke(2f))
            } else {
            val u = cell / 8f
            drawRect(Neon.Bezel, Offset(-u * 2, -u * 2), Size(w + u * 4, h + u * 4))
            drawRect(Color(0xFF0B0A12), Offset.Zero, Size(w, h))
            for (c in 1 until game.cols) for (r in 1 until game.rows) {
                drawRect(Neon.Orange, Offset(c * cell - u / 2, r * cell - u / 2), Size(u, u), alpha = 0.18f)
            }
            for (k in 0 until (h / (cell / 2)).toInt() + 1) {
                val c = if (k % 2 == 0) Color(0xFF6B3A12) else Color(0xFF8A4C18)
                drawRect(c, Offset(-u * 2, k * cell / 2), Size(u * 2, cell / 2))
                drawRect(c, Offset(w, k * cell / 2), Size(u * 2, cell / 2))
            }
            }

            // Blocchi fermi
            val clearP = if (game.clearing.isNotEmpty()) 1f - game.clearT / 0.38f else 0f
            for (r in 0 until game.rows) {
                val clearingRow = r in game.clearing
                for (c in 0 until game.cols) {
                    val col = game.grid[r][c] ?: continue
                    if (clearingRow) {
                        // La riga si accende e si restringe verso il centro
                        val k = 1f - clearP
                        val cx = (c + 0.5f) * cell
                        val mid = w / 2f
                        drawBlock(Offset(mid + (cx - mid) * (0.4f + 0.6f * k) - cell / 2f, r * cell), cell, col, alpha = k, flash = 1f)
                    } else {
                        drawBlock(Offset(c * cell, r * cell), cell, col, flash = if (game.isLocked(c, r)) game.lockFlash * 0.6f else 0f)
                    }
                }
            }

            if (game.phase != BlPhase.OVER && game.clearing.isEmpty()) {
                // Ombra di atterraggio
                val gy = game.ghostY()
                for ((x, y) in game.cells(y = gy)) {
                    if (y < 0) continue
                    if (Look.dueffe || Look.neon) {
                        val i = cell * 0.1f
                        drawRoundRect(
                            game.piece.color, Offset(x * cell + i, y * cell + i), Size(cell - 2 * i, cell - 2 * i),
                            CornerRadius(cell * 0.14f), alpha = 0.45f, style = Stroke(2.5f),
                        )
                        continue
                    }
                    // Ombra a puntini, come un retino
                    val q = cell / 4f
                    for (dy in 0 until 4) for (dx in 0 until 4) if ((dx + dy) % 2 == 0) {
                        drawRect(game.piece.color, Offset(x * cell + dx * q, y * cell + dy * q), Size(q, q), alpha = 0.35f)
                    }
                }
                // Pezzo in caduta
                for ((x, y) in game.cells()) if (y >= 0) drawBlock(Offset(x * cell, y * cell), cell, game.piece.color)
            }
            game.particles.draw(this, cell)
        }
    }
}

@Composable
private fun BlocksBanner(text: String?, modifier: Modifier) {
    AnimatedVisibility(
        text != null,
        modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.5f),
        exit = fadeOut(),
    ) {
        // Mantiene l'ultimo testo durante l'animazione di uscita
        val last = remember { mutableStateOf("") }
        if (text != null) last.value = text
        NeonText(last.value, Neon.Yellow, 30.sp, textAlign = TextAlign.Center, glow = 24f)
    }
}

@Composable
private fun ReadyHint(modifier: Modifier) {
    val a by rememberInfiniteTransition(label = "hint").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a",
    )
    Column(modifier.graphicsLayer { alpha = a }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        NeonText("TOCCA PER\nINIZIARE", Neon.Text, 18.sp, textAlign = TextAlign.Center)
    }
}
