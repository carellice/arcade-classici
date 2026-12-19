package com.giochiclassici.arcade.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Font a pixel 5×7 disegnato in codice: niente file di font, stessa resa su ogni telefono.
// Ogni riga di testo è alta 10 unità: 2 per gli accenti, 7 per la lettera, 1 di interlinea.
// ---------------------------------------------------------------------------

private class Glyph(val w: Int, val runs: List<IntArray>) // runs: [riga, colonna, lunghezza]

private fun glyph(vararg rows: String): Glyph {
    val runs = ArrayList<IntArray>()
    rows.forEachIndexed { r, s ->
        var c = 0
        while (c < s.length) {
            if (s[c] == '#') {
                var e = c
                while (e < s.length && s[e] == '#') e++
                runs += intArrayOf(r, c, e - c)
                c = e
            } else c++
        }
    }
    return Glyph(rows.maxOf { it.length }, runs)
}

private val GLYPHS: Map<Char, Glyph> = mapOf(
    'A' to glyph(".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'B' to glyph("####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."),
    'C' to glyph(".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."),
    'D' to glyph("####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."),
    'E' to glyph("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
    'F' to glyph("#####", "#....", "#....", "####.", "#....", "#....", "#...."),
    'G' to glyph(".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".####"),
    'H' to glyph("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'I' to glyph("###", ".#.", ".#.", ".#.", ".#.", ".#.", "###"),
    'J' to glyph("..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."),
    'K' to glyph("#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"),
    'L' to glyph("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
    'M' to glyph("#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"),
    'N' to glyph("#...#", "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#"),
    'O' to glyph(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'P' to glyph("####.", "#...#", "#...#", "####.", "#....", "#....", "#...."),
    'Q' to glyph(".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"),
    'R' to glyph("####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"),
    'S' to glyph(".####", "#....", "#....", ".###.", "....#", "....#", "####."),
    'T' to glyph("#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."),
    'U' to glyph("#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'V' to glyph("#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."),
    'W' to glyph("#...#", "#...#", "#...#", "#.#.#", "#.#.#", "#.#.#", ".#.#."),
    'X' to glyph("#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"),
    'Y' to glyph("#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."),
    'Z' to glyph("#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"),
    '0' to glyph(".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
    '1' to glyph("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    '2' to glyph(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    '3' to glyph("#####", "...#.", "..#..", "...#.", "....#", "#...#", ".###."),
    '4' to glyph("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    '5' to glyph("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    '6' to glyph("..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."),
    '7' to glyph("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    '8' to glyph(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    '9' to glyph(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."),
    ' ' to glyph("...", "...", "...", "...", "...", "...", "..."),
    '.' to glyph(".", ".", ".", ".", ".", ".", "#"),
    ',' to glyph("..", "..", "..", "..", "..", ".#", "#."),
    ':' to glyph(".", "#", ".", ".", ".", "#", "."),
    ';' to glyph("..", ".#", "..", "..", "..", ".#", "#."),
    '!' to glyph("#", "#", "#", "#", "#", ".", "#"),
    '?' to glyph(".###.", "#...#", "....#", "...#.", "..#..", ".....", "..#.."),
    '-' to glyph("....", "....", "....", "####", "....", "....", "...."),
    '_' to glyph(".....", ".....", ".....", ".....", ".....", ".....", "#####"),
    '+' to glyph(".....", "..#..", "..#..", "#####", "..#..", "..#..", "....."),
    '=' to glyph(".....", ".....", "#####", ".....", "#####", ".....", "....."),
    '/' to glyph("....#", "....#", "...#.", "..#..", ".#...", "#....", "#...."),
    '\'' to glyph("#", "#", ".", ".", ".", ".", "."),
    '"' to glyph("#.#", "#.#", "...", "...", "...", "...", "..."),
    '(' to glyph("..#", ".#.", "#..", "#..", "#..", ".#.", "..#"),
    ')' to glyph("#..", ".#.", "..#", "..#", "..#", ".#.", "#.."),
    '<' to glyph("...#", "..#.", ".#..", "#...", ".#..", "..#.", "...#"),
    '>' to glyph("#...", ".#..", "..#.", "...#", "..#.", ".#..", "#..."),
    '%' to glyph("##..#", "##..#", "...#.", "..#..", ".#...", "#..##", "#..##"),
    '#' to glyph(".#.#.", ".#.#.", "#####", ".#.#.", "#####", ".#.#.", ".#.#."),
    '*' to glyph(".....", "#.#.#", ".###.", "#####", ".###.", "#.#.#", "....."),
    '★' to glyph("..#..", "..#..", "#####", ".###.", ".###.", "##.##", "#...#"),
    '♥' to glyph(".....", ".#.#.", "#####", "#####", ".###.", "..#..", "....."),
    '✕' to glyph(".....", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "....."),
    '◯' to glyph(".....", ".###.", "#...#", "#...#", "#...#", ".###.", "....."),
    '×' to glyph(".....", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "....."),
    '·' to glyph(".", ".", ".", "#", ".", ".", "."),
    '→' to glyph(".....", "...#.", "....#", "#####", "....#", "...#.", "....."),
    '←' to glyph(".....", ".#...", "#....", "#####", "#....", ".#...", "....."),
    '↑' to glyph("..#..", ".###.", "#.#.#", "..#..", "..#..", "..#..", "..#.."),
    '↓' to glyph("..#..", "..#..", "..#..", "..#..", "#.#.#", ".###.", "..#.."),
    '▶' to glyph("#...", "##..", "###.", "####", "###.", "##..", "#..."),
)

/** Lettere accentate: lettera base più l'accento disegnato nelle 2 righe sopra. */
private val ACCENTS: Map<Char, Pair<Char, Boolean>> = mapOf( // true = accento acuto
    'À' to ('A' to false), 'Á' to ('A' to true), 'È' to ('E' to false), 'É' to ('E' to true),
    'Ì' to ('I' to false), 'Í' to ('I' to true), 'Ò' to ('O' to false), 'Ó' to ('O' to true),
    'Ù' to ('U' to false), 'Ú' to ('U' to true),
)

private fun normalize(c: Char): Char = when (c) {
    '…' -> '.'
    '–', '—' -> '-'
    '’', '‘' -> '\''
    '“', '”' -> '"'
    else -> c.uppercaseChar()
}

private fun glyphOf(c: Char): Glyph = GLYPHS[ACCENTS[c]?.first ?: c] ?: GLYPHS.getValue('?')

/** Larghezza in unità di una riga (lettera + 1 di spaziatura, senza l'ultima). */
private fun lineUnits(line: String): Int =
    if (line.isEmpty()) 0 else line.sumOf { glyphOf(it).w + 1 } - 1

/** Divide il testo in righe che stanno in [maxUnits] (a capo sulle parole e sui \n). */
private fun wrap(text: String, maxUnits: Int): List<String> {
    val out = ArrayList<String>()
    for (para in text.split('\n')) {
        var cur = ""
        for (word in para.split(' ')) {
            val cand = if (cur.isEmpty()) word else "$cur $word"
            if (cur.isNotEmpty() && lineUnits(cand) > maxUnits) { out += cur; cur = word } else cur = cand
        }
        out += cur
    }
    return out
}

private fun prepare(text: String) = buildString { for (c in text) append(normalize(c)) }

/** Disegna una riga di testo pixel con l'angolo in alto a sinistra in [origin] (unità [u] in px). */
fun DrawScope.drawPixelLine(line: String, origin: Offset, u: Float, color: Color, alpha: Float = 1f) {
    var x = origin.x
    for (c in line) {
        val g = glyphOf(c)
        for (r in g.runs) {
            drawRect(color, Offset(x + r[1] * u, origin.y + (r[0] + 2) * u), Size(r[2] * u, u), alpha)
        }
        ACCENTS[c]?.let { (_, acute) ->
            val mid = g.w / 2
            val top = if (acute) mid + 1 else mid - 1
            drawRect(color, Offset(x + top * u, origin.y), Size(u, u), alpha)
            drawRect(color, Offset(x + mid * u, origin.y + u), Size(u, u), alpha)
        }
        x += (g.w + 1) * u
    }
}

/** Misura una riga di testo pixel in px con unità [u]. */
fun pixelTextWidth(text: String, u: Float): Float = lineUnits(prepare(text)) * u

/** Disegna testo pixel centrato su [center] dentro un Canvas. */
fun DrawScope.drawPixelText(text: String, center: Offset, u: Float, color: Color, shadow: Color? = Color.Black.copy(alpha = 0.6f), alpha: Float = 1f) {
    val m = Look.measurer
    if (Look.neon && m != null) return drawNeonText(text, center, u, color, shadow, alpha)
    if (Look.dueffe && m != null) {
        // Stile Dueffe: lo stesso testo in Bricolage, centrato nello stesso punto.
        val l = m.measure(dfCase(text), dfStyle((u * 10f).toSp()).copy(color = color))
        drawText(l, topLeft = center - Offset(l.size.width / 2f, l.size.height / 2f), alpha = alpha)
        return
    }
    val line = prepare(text)
    val o = Offset(center.x - lineUnits(line) * u / 2f, center.y - 5.5f * u)
    if (shadow != null) drawPixelLine(line, o + Offset(u, u), u, shadow, alpha)
    drawPixelLine(line, o, u, color, alpha)
}

/**
 * Testo nel font a pixel dell'app.
 * [fontSize] fissa l'altezza della riga; con [autoFit] una riga che non entra si rimpicciolisce invece di andare a capo.
 * [bloom] aggiunge un leggero alone da fosfori CRT (solo per i titoli grandi).
 */
@Composable
fun PixelText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    shadow: Color? = Color.Black.copy(alpha = 0.65f),
    bloom: Boolean = false,
    autoFit: Boolean = false,
    alpha: Float = 1f,
) {
    if (Look.neon) {
        // Stile Neon: lettere piene con l'alone del loro colore (i titoli) o un'ombra scura sotto.
        NeonGlowText(text, color, fontSize, modifier, glow = if (bloom) 22f else if (shadow != null && fontSize.value >= 13f) 10f else 0f, shadow = shadow, textAlign = textAlign, autoFit = autoFit, alpha = alpha)
        return
    }
    if (Look.dueffe) {
        // Stile Dueffe: testo vero in Bricolage / Inter, in frase normale invece che tutto maiuscolo.
        val style = dfStyle(fontSize)
        val t = dfCase(text)
        val m = modifier.then(if (alpha < 1f) Modifier.graphicsLayer { this.alpha = alpha } else Modifier)
        if (autoFit) FitText(t, style, color, m, textAlign)
        else Text(t, m, color = color, style = style, textAlign = textAlign)
        return
    }
    val density = LocalDensity.current
    // Unità intera in px: i pixel restano nitidi.
    val base = with(density) { max(1f, (fontSize.toPx() / 10f).roundToInt().toFloat()) }
    val src = prepare(text)
    val sh = if (shadow != null) 1 else 0
    Spacer(
        modifier
            // Il testo è disegnato a mano: lo dichiariamo ai lettori di schermo.
            .semantics { this.text = AnnotatedString(text) }
            .layout { m, c ->
                val maxU = if (c.hasBoundedWidth) ((c.maxWidth / base).toInt() - sh).coerceAtLeast(1) else Int.MAX_VALUE
                val lines = if (autoFit) listOf(src) else wrap(src, maxU)
                val wU = (lines.maxOf { lineUnits(it) } + sh)
                var u = base
                if (autoFit && c.hasBoundedWidth && wU * u > c.maxWidth) u = c.maxWidth / wU.toFloat()
                val w = (wU * u).roundToInt().coerceIn(c.minWidth, c.maxWidth)
                val h = ((lines.size * 10 - 1 + sh) * u).roundToInt().coerceIn(c.minHeight, c.maxHeight)
                val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                layout(w, h) { p.place(0, 0) }
            }
            .drawBehind {
                val natural = lineUnits(src) + sh
                val u = if (autoFit) min(base, size.width / natural.coerceAtLeast(1)) else base
                val lines = if (autoFit) listOf(src) else wrap(src, ((size.width / u).toInt() - sh).coerceAtLeast(1))
                val totalH = (lines.size * 10 - 1) * u
                var y = (size.height - totalH - sh * u) / 2f
                for (line in lines) {
                    val lw = lineUnits(line) * u
                    val x = when (textAlign) {
                        TextAlign.Center -> (size.width - lw - sh * u) / 2f
                        TextAlign.End, TextAlign.Right -> size.width - lw - sh * u
                        else -> 0f
                    }
                    val o = Offset(x, y)
                    if (bloom) {
                        // Alone: la stessa riga ingrandita di mezza unità, molto trasparente.
                        for ((dx, dy) in listOf(-0.5f to 0f, 0.5f to 0f, 0f to -0.5f, 0f to 0.5f)) {
                            drawPixelLine(line, o + Offset(dx * u, dy * u), u, color, 0.16f * alpha)
                        }
                    }
                    if (shadow != null) drawPixelLine(line, o + Offset(u, u), u, shadow, alpha)
                    drawPixelLine(line, o, u, color, alpha)
                    y += 10 * u
                }
            },
    )
}

// ---------------------------------------------------------------------------
// Forme a pixel
// ---------------------------------------------------------------------------

/** Rettangolo con gli angoli "arrotondati" a scalini, come nei giochi a 8 bit. [s] = lato di uno scalino. */
fun pixelRectPath(left: Float, top: Float, w: Float, h: Float, s: Float): Path {
    val st = min(s, min(w, h) / 4f)
    val r = left + w
    val b = top + h
    return Path().apply {
        moveTo(left + 2 * st, top)
        lineTo(r - 2 * st, top); lineTo(r - 2 * st, top + st); lineTo(r - st, top + st); lineTo(r - st, top + 2 * st); lineTo(r, top + 2 * st)
        lineTo(r, b - 2 * st); lineTo(r - st, b - 2 * st); lineTo(r - st, b - st); lineTo(r - 2 * st, b - st); lineTo(r - 2 * st, b)
        lineTo(left + 2 * st, b); lineTo(left + 2 * st, b - st); lineTo(left + st, b - st); lineTo(left + st, b - 2 * st); lineTo(left, b - 2 * st)
        lineTo(left, top + 2 * st); lineTo(left + st, top + 2 * st); lineTo(left + st, top + st); lineTo(left + 2 * st, top + st)
        close()
    }
}

/** Disegna una piccola immagine a pixel (righe di caratteri; ogni carattere diverso da '.' è un colore della mappa). */
fun DrawScope.drawPixelArt(rows: List<String>, topLeft: Offset, px: Float, colors: Map<Char, Color>, alpha: Float = 1f) {
    rows.forEachIndexed { y, row ->
        var x = 0
        while (x < row.length) {
            val ch = row[x]
            val col = colors[ch]
            if (col == null) { x++; continue }
            var e = x
            while (e < row.length && row[e] == ch) e++
            drawRect(col, Offset(topLeft.x + x * px, topLeft.y + y * px), Size((e - x) * px, px), alpha)
            x = e
        }
    }
}
