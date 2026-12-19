package com.giochiclassici.arcade.games.breakout

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.core.AppState
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.GameLoop
import com.giochiclassici.arcade.ui.GameTopBar
import com.giochiclassici.arcade.ui.LivesBox
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.Look
import com.giochiclassici.arcade.ui.drawPixelText
import com.giochiclassici.arcade.ui.NeonText
import com.giochiclassici.arcade.ui.ResultPanel
import com.giochiclassici.arcade.ui.StatBox
import com.giochiclassici.arcade.ui.TutorialOverlay
import com.giochiclassici.arcade.ui.easeOutCubic
import kotlin.random.Random

private const val BEST_KEY = "best_breakout"

@Composable
fun BreakoutScreen(onExit: () -> Unit) {
    val prefs = Services.prefs
    val accent = Neon.Pink
    var showTutorial by remember { mutableStateOf(!prefs.tutorialSeen("breakout")) }
    var best by remember { mutableStateOf(prefs.best(BEST_KEY)) }
    // Record a inizio partita: il punteggio viene salvato anche a metà, così il confronto resta corretto
    var startBest by remember { mutableStateOf(best) }

    Box(Modifier.fillMaxSize()) {
        GameBackground(accent)
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val density = LocalDensity.current
            val canvasW = with(density) { maxWidth.toPx() }
            val canvasH = with(density) { (maxHeight - 64.dp).toPx() }
            val worldH = canvasH / canvasW * 1000f
            val game = remember { BreakoutGame(worldH) }

            val fg by AppState.foreground
            LaunchedEffect(fg) { if (!fg) game.pause() }
            GameLoop { dt -> game.update(dt, frozen = showTutorial) }
            // Il record si salva a fine partita ma anche in pausa, a fine livello e all'uscita,
            // così non si perde abbandonando una partita lunga
            val saveScore = {
                prefs.submitHigh(BEST_KEY, game.score)
                best = prefs.best(BEST_KEY)
            }
            val restart = { saveScore(); startBest = best; game.restart() }
            val exit = { saveScore(); onExit() }
            LaunchedEffect(game.phase) {
                if (game.phase == BPhase.OVER || game.phase == BPhase.PAUSED || game.phase == BPhase.CLEAR) saveScore()
            }
            DisposableEffect(game) { onDispose { saveScore() } }
            BackHandler { if (game.phase == BPhase.PLAYING) game.pause() else exit() }

            Column(Modifier.fillMaxSize()) {
                GameTopBar(
                    accent = accent,
                    onBack = exit,
                    onHelp = { game.pause(); showTutorial = true },
                    onPause = { game.pause() },
                ) {
                    StatBox("Punti", game.score.toString(), accent)
                    StatBox("Livello", game.level.toString(), Neon.Cyan)
                    // Il record da battere, quello di inizio partita: solo se ce n'è uno.
                    if (startBest > 0) StatBox("Record", startBest.toString(), Neon.Yellow)
                    LivesBox(game.lives)
                }
                Box(Modifier.fillMaxSize()) {
                    BreakoutBoard(game)
                    if (game.combo >= 3 && game.phase == BPhase.PLAYING) {
                        NeonText(
                            "COMBO ×${game.combo}", Neon.Yellow, (16 + minOf(game.combo, 12)).sp,
                            Modifier.align(Alignment.TopCenter).padding(top = 6.dp), glow = 18f,
                        )
                    }
                    if (game.attached && game.phase == BPhase.PLAYING && !showTutorial) {
                        LaunchHint(Modifier.align(Alignment.BottomCenter).padding(bottom = 150.dp))
                    }
                    ActivePowers(game, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
                    LevelClearBanner(game.phase == BPhase.CLEAR, game.level, Modifier.align(Alignment.Center))
                }
            }

            ResultPanel(
                visible = game.phase == BPhase.PAUSED && !showTutorial,
                accent = accent,
                title = "PAUSA",
                lines = listOf("Punti" to game.score.toString(), "Livello" to game.level.toString(), "Record" to best.toString()),
                highlight = null,
                primary = "Riprendi" to { game.resume() },
                tertiary = "Ricomincia" to restart,
                secondary = "Menu" to exit,
            )
            ResultPanel(
                visible = game.showResult,
                accent = accent,
                title = "GAME OVER",
                lines = listOf("Punti" to game.score.toString(), "Livello" to game.level.toString(), "Record" to best.toString()),
                highlight = if (game.score > startBest) "★ NUOVO RECORD! ★" else null,
                primary = "Riprova" to restart,
                secondary = "Menu" to exit,
            )
            TutorialOverlay(
                visible = showTutorial,
                accent = accent,
                gameTitle = "BREAKOUT",
                pages = breakoutTutorial(),
                onDone = { showTutorial = false; prefs.markTutorialSeen("breakout") },
            )
        }
    }
}

@Composable
private fun LevelClearBanner(visible: Boolean, level: Int, modifier: Modifier) {
    AnimatedVisibility(
        visible,
        modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.6f),
        exit = fadeOut(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NeonText("LIVELLO $level", Neon.Cyan, 26.sp, textAlign = TextAlign.Center)
            NeonText("COMPLETATO!", Neon.Yellow, 34.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun LaunchHint(modifier: Modifier) {
    val a by rememberInfiniteTransition(label = "hint").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a",
    )
    NeonText("TOCCA PER LANCIARE", Neon.Text, 16.sp, modifier.graphicsLayer { alpha = a })
}

@Composable
private fun ActivePowers(game: BreakoutGame, modifier: Modifier) {
    game.frame
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        val list = listOf(
            Triple("LARGA", game.wideT, Neon.Cyan),
            Triple("LENTA", game.slowT, Neon.Green),
            Triple("FUOCO", game.fireT, Neon.Orange),
        )
        for ((label, t, c) in list) {
            if (t > 0f) com.giochiclassici.arcade.ui.PixelText("$label ${t.toInt() + 1}S", c, 11.sp)
        }
    }
}

@Composable
private fun BreakoutBoard(game: BreakoutGame) {
    val scaleRef = remember { floatArrayOf(1f) }
    Canvas(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(game) {
                // Trascina per muovere la racchetta, rilascia (o tocca) per lanciare
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var lastX = down.position.x
                    while (true) {
                        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            game.launch()
                            break
                        }
                        game.movePaddle((ch.position.x - lastX) / scaleRef[0])
                        lastX = ch.position.x
                        ch.consume()
                    }
                }
            },
    ) {
        game.frame
        val s = size.width / game.W
        scaleRef[0] = s
        val shake = game.shake * 14f
        val sx = if (shake > 0f) (Random.nextFloat() - 0.5f) * shake else 0f
        val sy = if (shake > 0f) (Random.nextFloat() - 0.5f) * shake else 0f
        translate(sx * s, sy * s) {
            scale(s, s, pivot = Offset.Zero) {
                if (Look.neon) {
                    // Neon: bordi del campo luminosi e zona pericolo rossa
                    drawRect(Brush.horizontalGradient(listOf(Neon.Pink.copy(alpha = 0.35f), Color.Transparent), 0f, 18f), Offset.Zero, Size(18f, game.worldH))
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Neon.Pink.copy(alpha = 0.35f)), game.W - 18f, game.W), Offset(game.W - 18f, 0f), Size(18f, game.worldH))
                    drawLine(Neon.Pink, Offset(2f, 0f), Offset(2f, game.worldH), 3f, alpha = 0.8f)
                    drawLine(Neon.Pink, Offset(game.W - 2f, 0f), Offset(game.W - 2f, game.worldH), 3f, alpha = 0.8f)
                    drawLine(Neon.Pink, Offset(0f, 2f), Offset(game.W, 2f), 3f, alpha = 0.8f)
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Neon.Red.copy(alpha = 0.18f)), game.worldH - 60f, game.worldH), Offset(0f, game.worldH - 60f), Size(game.W, 60f))
                } else if (Look.dueffe) {
                    // Bordi del campo: velo caldo e filo oro
                    drawRect(Brush.horizontalGradient(listOf(Neon.Yellow.copy(alpha = 0.16f), Color.Transparent), 0f, 18f), Offset.Zero, Size(18f, game.worldH))
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Neon.Yellow.copy(alpha = 0.16f)), game.W - 18f, game.W), Offset(game.W - 18f, 0f), Size(18f, game.worldH))
                    drawLine(Neon.Yellow, Offset(2f, 0f), Offset(2f, game.worldH), 2f, alpha = 0.55f)
                    drawLine(Neon.Yellow, Offset(game.W - 2f, 0f), Offset(game.W - 2f, game.worldH), 2f, alpha = 0.55f)
                    drawLine(Neon.Yellow, Offset(0f, 2f), Offset(game.W, 2f), 2f, alpha = 0.55f)
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Neon.Red.copy(alpha = 0.14f)), game.worldH - 60f, game.worldH), Offset(0f, game.worldH - 60f), Size(game.W, 60f))
                } else {
                // Bordi del campo: muretti di blocchi a pixel
                val bw = 12f
                var yy = 0f
                var k = 0
                while (yy < game.worldH) {
                    val c = if (k % 2 == 0) Color(0xFF6B2A55) else Color(0xFF4A1C3B)
                    drawRect(c, Offset(0f, yy), Size(bw, 24f))
                    drawRect(c, Offset(game.W - bw, yy), Size(bw, 24f))
                    drawRect(Neon.Pink.copy(alpha = 0.5f), Offset(0f, yy), Size(bw, 3f))
                    drawRect(Neon.Pink.copy(alpha = 0.5f), Offset(game.W - bw, yy), Size(bw, 3f))
                    yy += 24f; k++
                }
                var xx = 0f
                k = 0
                while (xx < game.W) {
                    drawRect(if (k % 2 == 0) Color(0xFF6B2A55) else Color(0xFF4A1C3B), Offset(xx, 0f), Size(24f, bw))
                    xx += 24f; k++
                }
                // Zona pericolo: righe rosse tratteggiate in fondo
                var dx = 0f
                while (dx < game.W) {
                    drawRect(Neon.Red, Offset(dx, game.worldH - 6f), Size(16f, 4f), alpha = 0.35f)
                    dx += 28f
                }
                }

                for (br in game.bricks) {
                    if (!br.alive) continue
                    val p = ((game.clock - br.appearAt) / 0.45f).coerceIn(0f, 1f)
                    if (p <= 0f) continue
                    drawBrick(br, yOffset = -(1f - easeOutCubic(p)) * 300f, alpha = p)
                }
                for (pu in game.powerUps) drawCapsule(Offset(pu.x, pu.y), pu.type, game.clock)
                if (game.phase != BPhase.OVER) {
                    drawPaddle(
                        game.paddleX, game.paddleY, game.paddleW, game.paddleH, game.paddleBounce,
                        if (game.fireT > 0f) Neon.Orange else Neon.Cyan,
                    )
                }
                for (b in game.balls) drawBall(Offset(b.x, b.y), game.ballR, b.trail.toList(), game.fireT > 0f)
                game.particles.draw(this)
            }
            for (pu in game.powerUps) {
                drawPixelText(pu.type.label, Offset(pu.x * s, pu.y * s), 2.dp.toPx(), Neon.Bezel, null)
            }
        }
    }
}
