package com.giochiclassici.arcade.games.flipper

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
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.AppState
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.GameLoop
import com.giochiclassici.arcade.ui.GameTopBar
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.NeonText
import com.giochiclassici.arcade.ui.ParticleSystem
import com.giochiclassici.arcade.ui.ResultPanel
import com.giochiclassici.arcade.ui.StatBox
import com.giochiclassici.arcade.ui.TutorialOverlay

private const val BEST_KEY = "best_flipper"

private data class FHud(val score: Int, val ball: Int, val multiplier: Int, val phase: FPhase)
private fun FlipperGame.hud() = FHud(score, ball, multiplier, phase)

@Composable
fun FlipperScreen(onExit: () -> Unit) {
    val prefs = Services.prefs
    val accent = Neon.Red
    var showTutorial by remember { mutableStateOf(!prefs.tutorialSeen("flipper")) }
    var best by remember { mutableStateOf(prefs.best(BEST_KEY)) }
    // Record a inizio partita, per capire a fine partita se è stato battuto
    var startBest by remember { mutableStateOf(best) }
    val particles = remember { ParticleSystem(600) }
    val game = remember {
        FlipperGame { e, x, y ->
            when (e) {
                FEvent.FLIPPER -> Audio.play(Sfx.Paddle, rate = 1.5f, volume = 0.7f)
                FEvent.WALL -> Audio.play(Sfx.Wall, volume = 0.5f)
                FEvent.BUMPER -> { Audio.play(Sfx.Bumper); Haptics.tick(); particles.burst(x, y, Neon.Yellow, 10, 380f, 6f, 0.35f) }
                FEvent.SLING -> { Audio.play(Sfx.BrickHard, rate = 1.3f); Haptics.tick(); particles.burst(x, y, Neon.Pink, 8, 300f, 5f, 0.3f) }
                FEvent.TARGET -> { Audio.play(Sfx.Brick); Haptics.tick(); particles.burst(x, y, Neon.Green, 14, 340f, 6f, 0.45f, gravity = 500f) }
                FEvent.TARGETS_DONE -> { Audio.play(Sfx.LevelClear); Haptics.bump(); particles.burst(x, y, Neon.Green, 40, 600f, 7f, 0.9f, gravity = 400f) }
                FEvent.ROLLOVER -> { Audio.play(Sfx.Reveal); particles.burst(x, y, Neon.Yellow, 6, 180f, 4f, 0.3f) }
                FEvent.ROLLOVERS_DONE -> { Audio.play(Sfx.Bonus); Haptics.bump(); particles.burst(x, y, Neon.Yellow, 40, 600f, 7f, 0.9f) }
                FEvent.LAUNCH -> { Audio.play(Sfx.PowerUp, rate = 0.8f); Haptics.bump() }
                FEvent.DRAIN -> { Audio.play(Sfx.LifeLost); Haptics.heavy() }
                FEvent.OVER -> Audio.play(Sfx.Die)
            }
        }
    }
    var hud by remember { mutableStateOf(game.hud()) }
    val frame = remember { mutableLongStateOf(0L) }
    // Il record si salva a fine partita, in pausa e all'uscita
    val saveScore = {
        prefs.submitHigh(BEST_KEY, game.score)
        best = prefs.best(BEST_KEY)
    }
    val restart = { saveScore(); startBest = best; particles.clear(); game.restart() }
    val exit = { saveScore(); onExit() }

    Box(Modifier.fillMaxSize()) {
        GameBackground(accent)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val fg by AppState.foreground
            LaunchedEffect(fg) { if (!fg) game.pause() }
            GameLoop { dt ->
                if (!showTutorial) game.update(dt)
                particles.update(dt)
                hud = game.hud()
                frame.longValue++
            }
            LaunchedEffect(hud.phase) { if (hud.phase == FPhase.OVER || hud.phase == FPhase.PAUSED) saveScore() }
            DisposableEffect(game) { onDispose { saveScore() } }
            BackHandler { if (hud.phase == FPhase.PLAYING || hud.phase == FPhase.READY) game.pause() else exit() }

            GameTopBar(
                accent = accent,
                onBack = exit,
                onHelp = { game.pause(); showTutorial = true },
                onPause = { game.pause() },
            ) {
                StatBox("Punti", hud.score.toString(), accent)
                StatBox("Palla", "${hud.ball}/${FlipperGame.BALLS}", Neon.Cyan)
                StatBox("Molt.", "×${hud.multiplier}", Neon.Yellow)
                if (startBest > 0) StatBox("Record", startBest.toString(), Neon.Yellow)
            }
            Box(Modifier.fillMaxSize()) {
                FlipperBoard(game, particles, frame)
                if (hud.phase == FPhase.READY && !showTutorial) {
                    LaunchHint(Modifier.align(Alignment.Center).padding(bottom = 120.dp))
                }
                DrainBanner(hud.phase == FPhase.DRAINED, hud.ball < FlipperGame.BALLS, Modifier.align(Alignment.Center))
            }
        }

        ResultPanel(
            visible = hud.phase == FPhase.PAUSED && !showTutorial,
            accent = accent,
            title = "PAUSA",
            lines = listOf("Punti" to hud.score.toString(), "Palla" to "${hud.ball}/${FlipperGame.BALLS}", "Record" to best.toString()),
            highlight = null,
            primary = "Riprendi" to { game.resume() },
            tertiary = "Ricomincia" to restart,
            secondary = "Menu" to exit,
        )
        ResultPanel(
            visible = hud.phase == FPhase.OVER,
            accent = accent,
            title = "GAME OVER",
            lines = listOf("Punti" to hud.score.toString(), "Record" to best.toString()),
            highlight = if (hud.score > startBest) "★ NUOVO RECORD! ★" else null,
            primary = "Riprova" to restart,
            secondary = "Menu" to exit,
        )
        TutorialOverlay(
            visible = showTutorial,
            accent = accent,
            gameTitle = "FLIPPER",
            pages = flipperTutorial(),
            onDone = { showTutorial = false; prefs.markTutorialSeen("flipper") },
        )
    }
}

@Composable
private fun DrainBanner(visible: Boolean, more: Boolean, modifier: Modifier) {
    AnimatedVisibility(visible, modifier, enter = fadeIn() + scaleIn(initialScale = 0.6f), exit = fadeOut()) {
        NeonText(if (more) "PALLA PERSA" else "ULTIMA PALLA PERSA", Neon.Red, 30.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LaunchHint(modifier: Modifier) {
    val a by rememberInfiniteTransition(label = "hint").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a",
    )
    Column(
        modifier.graphicsLayer { alpha = a }
            .background(Neon.Bg0.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NeonText("TIENI PREMUTO", Neon.Text, 18.sp)
        NeonText("rilascia per lanciare", Neon.TextDim, 13.sp, glow = 8f)
    }
}

@Composable
private fun FlipperBoard(game: FlipperGame, particles: ParticleSystem, frame: State<Long>) {
    Canvas(
        Modifier.fillMaxSize().clipToBounds().pointerInput(game) {
            // Metà sinistra dello schermo: flipper sinistro; metà destra: flipper destro. Più dita insieme.
            awaitEachGesture {
                val owners = mutableMapOf<PointerId, Boolean>()
                val down = awaitFirstDown(requireUnconsumed = false)
                owners[down.id] = down.position.x < size.width / 2f
                game.press(owners.getValue(down.id), true)
                down.consume()
                do {
                    val event = awaitPointerEvent()
                    for (c in event.changes) {
                        if (c.pressed && !c.previousPressed && c.id !in owners) {
                            owners[c.id] = c.position.x < size.width / 2f
                            game.press(owners.getValue(c.id), true)
                        } else if (!c.pressed) {
                            owners.remove(c.id)?.let { left ->
                                // L'altro dito può tenere ancora premuto lo stesso flipper
                                if (owners.values.none { it == left }) game.press(left, false)
                            }
                        }
                        c.consume()
                    }
                } while (event.changes.any { it.pressed })
                owners.values.toSet().forEach { game.press(it, false) }
            }
        },
    ) {
        frame.value
        val s = minOf(size.width / FlipperGame.W, size.height / FlipperGame.H)
        translate((size.width - FlipperGame.W * s) / 2, (size.height - FlipperGame.H * s) / 2) {
            scale(s, s, pivot = Offset.Zero) {
                drawFlipperTable(game)
                particles.draw(this)
            }
        }
    }
}
