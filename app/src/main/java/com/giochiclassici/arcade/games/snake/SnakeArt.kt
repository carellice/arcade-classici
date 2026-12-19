package com.giochiclassici.arcade.games.snake

import androidx.compose.ui.geometry.CornerRadius
import com.giochiclassici.arcade.ui.Look
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.drawPixelArt
import com.giochiclassici.arcade.ui.easeOutBack
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object SnakeColors {
    val Head = Color(0xFF9CF25B)
    val Tail = Color(0xFF12B5A2)
    val Outline = Color(0xFF07322A)
    val Spot = Color(0xFF0A6B52)
    val DeadHead = Color(0xFFFF7A86)
    val DeadTail = Color(0xFF6E2335)
}

/** Campionamento della linea centrale del serpente. */
private class Samples(n: Int) {
    val x = FloatArray(n); val y = FloatArray(n); val r = FloatArray(n); val f = FloatArray(n); val d = FloatArray(n)
    var count = 0
}

private fun sample(points: List<Offset>, cell: Float, bulges: List<Float>): Samples {
    var total = 0f
    for (i in 1 until points.size) total += (points[i] - points[i - 1]).getDistance()
    val step = cell * 0.15f
    val s = Samples((total / step).toInt() + 3)
    fun add(p: Offset, dist: Float) {
        if (s.count >= s.x.size) return
        val f = if (total > 0f) dist / total else 0f
        var taper = 1f
        if (f > 0.5f) taper = 1f - 0.62f * ((f - 0.5f) / 0.5f).pow(1.25f)
        var r = cell * 0.39f * taper
        val dc = dist / cell
        for (b in bulges) {
            val k = dc - b
            r *= 1f + 0.34f * exp(-(k * k) / 0.32f)
        }
        val i = s.count++
        s.x[i] = p.x; s.y[i] = p.y; s.r[i] = max(r, cell * 0.1f); s.f[i] = f; s.d[i] = dist
    }
    add(points[0], 0f)
    var acc = 0f
    var next = step
    for (i in 1 until points.size) {
        val a = points[i - 1]; val b = points[i]
        val len = (b - a).getDistance()
        while (next <= acc + len && len > 0f) {
            add(a + (b - a) * ((next - acc) / len), next)
            next += step
        }
        acc += len
    }
    if (points.size > 1) add(points.last(), total)
    return s
}

/**
 * Serpente a pixel. [points] = linea centrale in pixel dalla testa alla coda.
 * Il movimento resta fluido, ma tutto viene allineato a una griglia di "pixel grossi" (1/8 di casella).
 * Se [board] non è nullo, il serpente viene disegnato anche "dall'altra parte" del campo
 * quando attraversa un bordo (va usato dentro un clipRect delle stesse dimensioni).
 */
fun DrawScope.drawSnake(
    points: List<Offset>,
    cell: Float,
    time: Float,
    dead: Boolean = false,
    bulges: List<Float> = emptyList(),
    board: Size? = null,
) {
    // Area a misura zero (anteprima schiacciata su schermi piccoli): cell 0 darebbe NaN e il crash.
    if (points.isEmpty() || !(cell > 0f)) return
    if (Look.neon) return drawSnakeNeon(points, cell, time, dead, bulges, board)
    if (Look.dueffe) return drawSnakeSmooth(points, cell, time, dead, bulges, board)
    val s = sample(points, cell, bulges)
    var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    for (i in 0 until s.count) {
        minX = min(minX, s.x[i] - cell); maxX = max(maxX, s.x[i] + cell)
        minY = min(minY, s.y[i] - cell); maxY = max(maxY, s.y[i] + cell)
    }
    val offsets = ArrayList<Offset>(4)
    if (board == null) offsets += Offset.Zero
    else for (ox in -1..1) for (oy in -1..1) {
        val dx = ox * board.width; val dy = oy * board.height
        if (maxX + dx >= 0f && minX + dx <= board.width && maxY + dy >= 0f && minY + dy <= board.height) offsets += Offset(dx, dy)
    }
    // Direzione della testa
    var hd = Offset(1f, 0f)
    for (i in 1 until s.count) {
        val v = Offset(s.x[0] - s.x[i], s.y[0] - s.y[i])
        val l = v.getDistance()
        if (l > cell * 0.3f) { hd = v / l; break }
    }
    for (o in offsets) translate(o.x, o.y) { drawSnakeOnce(s, cell, time, dead, hd) }
}

private fun DrawScope.drawSnakeOnce(s: Samples, cell: Float, time: Float, dead: Boolean, hd: Offset) {
    val head = if (dead) SnakeColors.DeadHead else SnakeColors.Head
    val tail = if (dead) SnakeColors.DeadTail else SnakeColors.Tail
    val n = s.count
    val q = cell / 8f
    fun snap(v: Float) = floor(v / q) * q
    fun half(i: Int) = max(q, (s.r[i] / q).roundToInt() * q)
    // Ombra netta sul campo
    for (i in n - 1 downTo 0) {
        val h = half(i)
        drawRect(Color.Black, Offset(snap(s.x[i] - h) + q, snap(s.y[i] - h) + q * 1.5f), Size(h * 2, h * 2), alpha = 0.35f)
    }
    // Contorno scuro
    for (i in n - 1 downTo 0) {
        val h = half(i) + q
        drawRect(SnakeColors.Outline, Offset(snap(s.x[i] - h), snap(s.y[i] - h)), Size(h * 2, h * 2))
    }
    // Corpo: lato in ombra, poi la faccia chiara spostata in alto a sinistra
    for (i in n - 1 downTo 0) {
        val h = half(i)
        val c = lerp(head, tail, s.f[i])
        drawRect(lerp(c, Color.Black, 0.35f), Offset(snap(s.x[i] - h), snap(s.y[i] - h)), Size(h * 2, h * 2))
    }
    for (i in n - 1 downTo 0) {
        val h = half(i)
        val c = lerp(head, tail, s.f[i])
        drawRect(c, Offset(snap(s.x[i] - h), snap(s.y[i] - h)), Size(h * 2 - q, h * 2 - q))
    }
    // Filo di luce sul dorso
    for (i in n - 1 downTo 0) {
        val h = half(i)
        if (h < q * 2) continue
        drawRect(Color.White, Offset(snap(s.x[i] - h) + q, snap(s.y[i] - h) + q), Size(q, q), alpha = 0.35f)
    }
    // Macchie a scacchi
    var nextSpot = cell * 0.9f
    var side = 1f
    for (i in 1 until n - 1) {
        if (s.d[i] < nextSpot) continue
        nextSpot += cell * 0.62f
        side = -side
        val tx = s.x[i + 1] - s.x[i - 1]; val ty = s.y[i + 1] - s.y[i - 1]
        val l = sqrt(tx * tx + ty * ty).coerceAtLeast(0.001f)
        val px = -ty / l; val py = tx / l
        val rr = s.r[i]
        drawRect(
            if (dead) Color(0xFF4A1020) else SnakeColors.Spot,
            Offset(snap(s.x[i] + px * rr * 0.32f * side - q), snap(s.y[i] + py * rr * 0.32f * side - q)), Size(q * 2, q * 2),
            alpha = 0.7f,
        )
    }
    drawSnakeHead(Offset(s.x[0], s.y[0]), cell, hd, time, dead, head)
}

/** Testa vista dall'alto, rivolta a destra; viene girata nelle quattro direzioni. */
private val HEAD = listOf(
    "..OOOOOO..",
    ".OLLWWHHO.",
    "OLHHWPHHHO",
    "OHHHHHHHNO",
    "OHHHHHHHHO",
    "OHHHHHHHHO",
    "OHHHHHHHNO",
    "OHHHWPHHHO",
    ".OHHWWHHO.",
    "..OOOOOO..",
)

private fun DrawScope.drawSnakeHead(c: Offset, cell: Float, dir: Offset, time: Float, dead: Boolean, color: Color) {
    val q = cell / 8f
    val px = q * 1.2f
    val size10 = px * 10f
    val center = c + dir * (cell * 0.08f)
    val tl = Offset(floor((center.x - size10 / 2) / q) * q, floor((center.y - size10 / 2) / q) * q)
    // Lingua biforcuta a pixel che guizza ogni tanto
    val tp = (time % 2.6f) / 0.32f
    val horizontal = abs(dir.x) >= abs(dir.y)
    val dx = if (horizontal) sign(dir.x) else 0f
    val dy = if (horizontal) 0f else sign(dir.y)
    if (!dead && tp < 1f) {
        val ext = (sin(tp * PI.toFloat()) * 4f).roundToInt()
        val mid = tl + Offset(size10 / 2 - q / 2, size10 / 2 - q / 2)
        for (k in 0..ext) {
            val o = mid + Offset(dx, dy) * (size10 / 2 + k * q)
            drawRect(Color(0xFFFF3D6E), o, Size(q, q))
        }
        if (ext >= 3) {
            val tip = mid + Offset(dx, dy) * (size10 / 2 + (ext + 1) * q)
            val perp = Offset(dy, dx) * q
            drawRect(Color(0xFFFF3D6E), tip + perp, Size(q, q))
            drawRect(Color(0xFFFF3D6E), tip - perp, Size(q, q))
        }
    }
    val blink = !dead && (time % 3.4f) < 0.13f
    val colors = mapOf(
        'O' to SnakeColors.Outline,
        'H' to color,
        'L' to lerp(color, Color.White, 0.45f),
        'N' to SnakeColors.Outline,
        'W' to when { dead -> Color.White; blink -> lerp(color, Color.Black, 0.35f); else -> Color.White },
        'P' to when { dead -> SnakeColors.Outline; blink -> lerp(color, Color.Black, 0.35f); else -> Color(0xFF101030) },
    )
    // Ombra della testa
    drawRect(Color.Black, tl + Offset(q, q * 1.5f), Size(size10, size10), alpha = 0.3f)
    for (y in 0 until 10) for (x in 0 until 10) {
        val ch = HEAD[y][x]
        val col = colors[ch] ?: continue
        // (x, y) nello sprite verso destra → posizione girata nella direzione di marcia
        val (ox, oy) = when {
            horizontal && dx > 0f -> x to y
            horizontal -> 9 - x to y
            dy > 0f -> y to x
            else -> y to 9 - x
        }
        drawRect(col, tl + Offset(ox * px, oy * px), Size(px, px))
    }
    if (dead) {
        // occhi a croce
        for (e in listOf(2, 7)) {
            val (ox, oy) = if (horizontal) (if (dx > 0f) 5 else 4) to e else e to (if (dy > 0f) 5 else 4)
            drawRect(SnakeColors.Outline, tl + Offset(ox * px, oy * px), Size(px, px))
        }
    }
}

private val APPLE = listOf(
    "....B.GG.",
    "....BGG..",
    ".RRRBRRR.",
    "RRWRRRRRR",
    "RWRRRRRRD",
    "RRRRRRRRD",
    "RRRRRRRDD",
    ".RRRRRDD.",
    "..RR.DD..",
)
private val APPLE_COLORS = mapOf(
    'R' to Color(0xFFFF2E5A), 'D' to Color(0xFFB3123F), 'W' to Color(0xFFFFD6E0),
    'B' to Color(0xFF8A5222), 'G' to Color(0xFF4BE36B),
)

/** Mela a pixel che saltella. [scale] serve per le animazioni di comparsa/ingestione. */
fun DrawScope.drawApple(center: Offset, cell: Float, time: Float, scale: Float = 1f) {
    if (Look.neon) return drawAppleNeon(center, cell, time, scale)
    if (Look.dueffe) return drawAppleSmooth(center, cell, time, scale)
    if (scale <= 0.01f) return
    val q = cell / 8f
    val bob = if (sin(time * 4f) > 0f) -q * 0.5f else 0f
    val px = cell * 0.1f * scale
    val tl = Offset(center.x - px * 4.5f, center.y - px * 4.5f + bob - cell * 0.04f)
    // Ombra a terra
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(center.x - px * 3.5f, center.y + px * 4.2f), Size(px * 7f, px * 1.2f))
    drawPixelArt(APPLE, tl, px, APPLE_COLORS)
}

private val STAR = listOf(
    "....O....",
    "...OYO...",
    "...OYO...",
    "OOOYWYOOO",
    "OYYYYYYYO",
    ".OYYYYYO.",
    ".OYYOYYO.",
    "OYYO.OYYO",
    "OOO...OOO",
)

/** Stella bonus a pixel con il tempo rimasto in quadratini attorno. */
fun DrawScope.drawStar(center: Offset, cell: Float, time: Float, timeLeft: Float = 1f) {
    if (Look.neon) return drawStarNeon(center, cell, time, timeLeft)
    if (Look.dueffe) return drawStarSmooth(center, cell, time, timeLeft)
    val pulse = if ((time * 6f).toInt() % 2 == 0) 1f else 1.08f
    val px = cell * 0.11f * pulse
    val c = center + Offset(0f, if (sin(time * 3.5f) > 0f) -cell * 0.05f else 0f)
    val colors = mapOf('O' to Color(0xFFB36200), 'Y' to Neon.Yellow, 'W' to Color.White)
    drawPixelArt(STAR, c - Offset(px * 4.5f, px * 4.5f), px, colors)
    if (timeLeft < 1f) {
        // 16 quadratini sul perimetro: si spengono man mano che il tempo passa
        val n = 16
        val lit = (n * timeLeft).roundToInt()
        val half = cell * 0.62f
        val sq = cell * 0.09f
        for (i in 0 until n) {
            val t = i / n.toFloat() * 4f
            val side = t.toInt()
            val f = t - side
            val pos = when (side) {
                0 -> Offset(-half + f * half * 2, -half)
                1 -> Offset(half, -half + f * half * 2)
                2 -> Offset(half - f * half * 2, half)
                else -> Offset(-half, half - f * half * 2)
            }
            drawRect(if (i < lit) Neon.Yellow else Neon.Yellow.copy(alpha = 0.15f), center + pos - Offset(sq / 2, sq / 2), Size(sq, sq))
        }
    }
}

/**
 * Campo di gioco: un monitor a fosfori verdi con cornice a pixel e bordi "portale"
 * tratteggiati che scorrono, per ricordare che si possono attraversare.
 */
fun DrawScope.drawSnakeBoard(w: Float, h: Float, cell: Float, time: Float, pulse: Float) {
    if (Look.neon) return drawSnakeBoardNeon(w, h, cell, time, pulse)
    if (Look.dueffe) return drawSnakeBoardSmooth(w, h, cell, time, pulse)
    val q = cell / 8f
    val frame = q * 3f
    // Cornice: ombra, plastica e filo di luce
    drawRect(Color.Black.copy(alpha = 0.5f), Offset(-frame + q, -frame + q * 2), Size(w + 2 * frame, h + 2 * frame))
    drawRect(Color(0xFF173A30), Offset(-frame, -frame), Size(w + 2 * frame, h + 2 * frame))
    drawRect(Color(0xFF2E6B58), Offset(-frame, -frame), Size(w + 2 * frame, q))
    drawRect(Neon.Bezel, Offset(-q, -q), Size(w + 2 * q, h + 2 * q))
    // Fondo scuro a scacchiera appena accennata
    drawRect(Color(0xFF081712), Offset.Zero, Size(w, h))
    for (yy in 0 until (h / cell).toInt()) for (xx in 0 until (w / cell).toInt()) {
        if ((xx + yy) % 2 == 0) drawRect(Color(0xFF0C2019), Offset(xx * cell, yy * cell), Size(cell, cell))
        // Puntino al centro di ogni casella, come una griglia di fosfori
        drawRect(Color(0xFF1A3D30), Offset(xx * cell + cell / 2 - q / 2, yy * cell + cell / 2 - q / 2), Size(q, q))
    }
    // Bordi portale: trattini quadrati che scorrono sul perimetro
    val dash = cell * 0.5f
    val per = 2 * (w + h)
    val off = (time * cell * 1.5f) % dash
    val a = 0.35f + 0.35f * pulse
    var d = -off
    while (d < per) {
        val len = dash * 0.55f
        for (k in 0 until 2) {
            val p = d + k * len / 2
            if (p < 0f || p > per) continue
            val pos = when {
                p < w -> Offset(p, 0f)
                p < w + h -> Offset(w - q, p - w)
                p < 2 * w + h -> Offset(2 * w + h - p, h - q)
                else -> Offset(0f, per - p)
            }
            drawRect(Neon.Cyan, pos, Size(q, q), alpha = a)
        }
        d += dash
    }
}

/** Animazione di comparsa per il cibo appena generato. */
fun popIn(age: Float): Float = if (age >= 0.35f) 1f else easeOutBack((age / 0.35f).coerceIn(0f, 1f))
