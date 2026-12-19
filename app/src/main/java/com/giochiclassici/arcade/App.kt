package com.giochiclassici.arcade

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.menu.GameDetailScreen
import com.giochiclassici.arcade.ui.CrtOverlay
import com.giochiclassici.arcade.ui.Look
import com.giochiclassici.arcade.ui.Motion
import androidx.compose.animation.slideInHorizontally
import androidx.compose.ui.text.rememberTextMeasurer
import com.giochiclassici.arcade.ui.easeOutCubic
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Songs
import com.giochiclassici.arcade.games.blocks.BlocksScreen
import com.giochiclassici.arcade.games.breakout.BreakoutScreen
import com.giochiclassici.arcade.games.flipper.FlipperScreen
import com.giochiclassici.arcade.games.invaders.InvadersScreen
import com.giochiclassici.arcade.games.mines.MinesScreen
import com.giochiclassici.arcade.games.snake.SnakeScreen
import com.giochiclassici.arcade.games.pong.PongScreen
import com.giochiclassici.arcade.menu.GameId
import com.giochiclassici.arcade.games.sudoku.SudokuScreen
import com.giochiclassici.arcade.games.tris.TrisScreen
import com.giochiclassici.arcade.menu.MenuScreen
import com.giochiclassici.arcade.menu.SettingsScreen
import com.giochiclassici.arcade.update.Updater
import com.giochiclassici.arcade.ui.Neon

private const val MENU = "menu"
private const val SETTINGS = "settings"
private const val DETAIL = "detail:"

@Composable
fun ArcadeApp() {
    // Schermata corrente: menu, impostazioni, scheda di un gioco ("detail:NOME") o il nome di un gioco
    var route by rememberSaveable { mutableStateOf(MENU) }
    // Il gioco in primo piano nel carosello: ci si torna uscendo da un gioco.
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    // Misuratore condiviso per i testi scritti nei Canvas nello stile Dueffe
    Look.measurer = rememberTextMeasurer(cacheSize = 64)
    val dueffe = Look.dueffe
    // Neon: come prima del cabinato, niente accensione da monitor né righe CRT.
    val neon = Look.neon
    LaunchedEffect(Unit) { Updater.checkOnStartup(scope) }
    LaunchedEffect(route) {
        Audio.music(
            when (route) {
                GameId.SNAKE.name -> Songs.snake
                GameId.MINES.name -> Songs.mines
                GameId.BREAKOUT.name -> Songs.breakout
                GameId.INVADERS.name -> Songs.invaders
                GameId.BLOCKS.name -> Songs.blocks
                GameId.PONG.name -> Songs.pong
                GameId.FLIPPER.name -> Songs.flipper
                // Un gioco di pensiero come Campo minato: la stessa musica tranquilla.
                GameId.SUDOKU.name -> Songs.mines
                GameId.TRIS.name -> Songs.mines
                else -> Songs.menu
            }
        )
    }
    Box(Modifier.fillMaxSize().background(Neon.Bg0)) {
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                if (dueffe) {
                    // Dueffe: la pagina entra scorrendo dell'8% e appare (460ms, curva Reveal)
                    (fadeIn(tween(460, easing = Motion.Reveal)) + slideInHorizontally(tween(460, easing = Motion.Reveal)) { it / 12 }) togetherWith
                        fadeOut(tween(200))
                } else if (neon) {
                    (fadeIn(tween(350)) + scaleIn(tween(350), initialScale = 0.94f)) togetherWith fadeOut(tween(220))
                } else fadeIn(tween(120)) togetherWith fadeOut(tween(260))
            },
            label = "screen",
        ) { r ->
            // Cambio schermata come un monitor che si spegne e si riaccende.
            val p by transition.animateFloat(
                transitionSpec = { tween(if (targetState == EnterExitState.Visible) 420 else 240) },
                label = "power",
            ) { if (it == EnterExitState.Visible) 1f else 0f }
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    if (dueffe || neon) return@graphicsLayer
                    val a = (p / 0.4f).coerceIn(0f, 1f)
                    val b = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    scaleX = 0.3f + 0.7f * easeOutCubic(a)
                    scaleY = 0.008f + 0.992f * easeOutCubic(b)
                }.drawWithContent {
                    drawContent()
                    // Lampo bianco dell'accensione
                    val flash = if (dueffe || neon) 0f else (1f - p) * 0.9f
                    if (flash > 0.01f) drawRect(Neon.Cream, alpha = flash)
                },
            ) {
                val exit = { route = MENU }
                when {
                    r == MENU -> MenuScreen(
                        initial = selected,
                        onSelect = { selected = it.name },
                        // Neon: dal menu si gioca subito, come prima; gli altri stili passano dalla scheda del gioco.
                        onOpen = { if (neon) { selected = it.name; route = it.name } else route = DETAIL + it.name },
                        onSettings = { route = SETTINGS },
                    )
                    r == SETTINGS -> SettingsScreen(onBack = exit)
                    r.startsWith(DETAIL) -> {
                        val g = GameId.valueOf(r.removePrefix(DETAIL))
                        GameDetailScreen(g, onPlay = { selected = g.name; route = g.name }, onBack = exit)
                    }
                    r == GameId.SNAKE.name -> SnakeScreen(onExit = exit)
                    r == GameId.MINES.name -> MinesScreen(onExit = exit)
                    r == GameId.BREAKOUT.name -> BreakoutScreen(onExit = exit)
                    r == GameId.INVADERS.name -> InvadersScreen(onExit = exit)
                    r == GameId.BLOCKS.name -> BlocksScreen(onExit = exit)
                    r == GameId.PONG.name -> PongScreen(onExit = exit)
                    r == GameId.SUDOKU.name -> SudokuScreen(onExit = exit)
                    r == GameId.TRIS.name -> TrisScreen(onExit = exit)
                    r == GameId.FLIPPER.name -> FlipperScreen(onExit = exit)
                }
            }
        }
        if (Services.prefs.crt && !dueffe && !neon) CrtOverlay()
    }
}
