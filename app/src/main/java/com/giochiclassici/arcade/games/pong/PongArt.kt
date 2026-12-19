package com.giochiclassici.arcade.games.pong

import androidx.compose.ui.geometry.CornerRadius
import com.giochiclassici.arcade.ui.Look
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.giochiclassici.arcade.ui.Neon
import androidx.compose.ui.graphics.lerp
import kotlin.math.sin

/** Racchetta a pixel: blocco pieno con ombra netta e filo di luce. */
fun DrawScope.drawPongPaddle(x: Float, y: Float, width: Float, height: Float, color: Color) {
    if (Look.neon) return drawPongPaddleNeon(x, y, width, height, color)
    if (Look.dueffe) return drawPongPaddleSmooth(x, y, width, height, color)
    val top = Offset(x - width / 2, y - height / 2)
    val u = width / 4f
    drawRect(Color.Black.copy(alpha = 0.5f), top + Offset(u, u * 1.5f), Size(width, height))
    drawRect(lerp(color, Color.Black, 0.5f), top, Size(width, height))
    drawRect(color, top, Size(width - u, height - u))
    drawRect(lerp(color, Color.White, 0.6f), top + Offset(u, u), Size(u, height - u * 3))
}

/** Pallina quadrata come nell'originale, con scia di quadratini. */
fun DrawScope.drawPongBall(center: Offset, radius: Float, trail: List<PongPoint> = emptyList()) {
    if (Look.neon) return drawPongBallNeon(center, radius, trail)
    if (Look.dueffe) return drawPongBallSmooth(center, radius, trail)
    trail.forEachIndexed { i, p ->
        val t = (i + 1f) / (trail.size + 1f)
        drawRect(Neon.Yellow.copy(alpha = t * 0.3f), Offset(p.x - radius * t, p.y - radius * t), Size(radius * 2 * t, radius * 2 * t))
    }
    drawRect(Color.Black.copy(alpha = 0.45f), center - Offset(radius, radius) + Offset(radius * 0.4f, radius * 0.5f), Size(radius * 2, radius * 2))
    drawRect(Neon.Yellow, center - Offset(radius, radius), Size(radius * 2, radius * 2))
    drawRect(Color.White, center - Offset(radius, radius), Size(radius * 1.5f, radius * 1.5f))
    drawRect(Neon.Yellow, center - Offset(radius * 0.5f, radius * 0.5f), Size(radius * 1.5f, radius * 1.5f))
}

/** Stessa miniatura animata nel menu e nella scelta della modalità. */
fun DrawScope.drawPongPreview(time: Float) {
    if (Look.neon) return drawPongPreviewNeon(time)
    if (Look.dueffe) return drawPongPreviewSmooth(time)
    val w = size.width
    val h = size.height
    for (i in 0..8) drawRect(Neon.TextDim.copy(alpha = 0.35f), Offset(w / 2 - w * 0.012f, h * i / 9), Size(w * 0.024f, h * 0.5f / 9))
    val ballX = w * (0.1f + (1 - kotlin.math.abs((time * 0.6f % 2) - 1)) * 0.8f)
    val ballY = h * (0.5f + sin(time * 2.2f) * 0.3f)
    drawPongPaddle(w * 0.08f, h * (0.5f + sin(time * 2.2f - 0.3f) * 0.3f), w * 0.06f, h * 0.3f, Neon.Teal)
    drawPongPaddle(w * 0.92f, h * (0.5f + sin(time * 2.2f + 0.3f) * 0.3f), w * 0.06f, h * 0.3f, Neon.Pink)
    drawPongBall(Offset(ballX, ballY), w * 0.045f)
}

fun DrawScope.drawPongArena(game: PongGame) {
    if (Look.neon) return drawPongArenaNeon(game)
    if (Look.dueffe) return drawPongArenaSmooth(game)
    val w = PongGame.WIDTH
    val h = PongGame.HEIGHT
    // Campo nero, rete a quadratini e muri a blocchi: come il cabinato originale
    drawRect(Neon.Bezel, Offset(-8f, -8f), Size(w + 16f, h + 16f))
    drawRect(Color(0xFF0B0A12), Offset.Zero, Size(w, h))
    for (i in 0..25) drawRect(Neon.TextDim.copy(alpha = 0.4f), Offset(w / 2 - 6f, 40f + i * 52f), Size(12f, 24f))
    for (y in listOf(PongGame.WALL, h - PongGame.WALL)) {
        var x = 0f
        var k = 0
        while (x < w) {
            drawRect(if (k % 2 == 0) Neon.Teal else lerp(Neon.Teal, Color.Black, 0.4f), Offset(x, y - 8f), Size(40f, 16f), alpha = 0.8f)
            x += 40f; k++
        }
    }
    if (game.flash > 0f) {
        val color = if (game.lastScorer == 1) Neon.Teal else Neon.Pink
        drawRect(color.copy(alpha = game.flash * 0.1f), size = Size(w, h))
    }
    drawPongPaddle(PongGame.PADDLE_X, game.leftY, PongGame.PADDLE_WIDTH, PongGame.PADDLE_HEIGHT, Neon.Teal)
    drawPongPaddle(w - PongGame.PADDLE_X, game.rightY, PongGame.PADDLE_WIDTH, PongGame.PADDLE_HEIGHT, Neon.Pink)
    drawPongBall(Offset(game.ballX, game.ballY), PongGame.BALL_RADIUS, game.trail.toList())
}
