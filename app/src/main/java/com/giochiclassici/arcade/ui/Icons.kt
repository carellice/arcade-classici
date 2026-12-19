package com.giochiclassici.arcade.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Icone a pixel 11×11, scalate sulla dimensione del DrawScope. */
object NeonIcons {
    private fun DrawScope.icon(c: Color, vararg rows: String) {
        val px = size.minDimension / 11f
        val o = Offset((size.width - px * 11f) / 2f, (size.height - px * 11f) / 2f)
        drawPixelArt(rows.toList(), o, px, mapOf('#' to c))
    }

    /** Barra diagonale "spento": contorno scuro e linea del colore dell'icona. */
    private fun DrawScope.slash(c: Color) {
        val px = size.minDimension / 11f
        val o = Offset((size.width - px * 11f) / 2f, (size.height - px * 11f) / 2f)
        for (i in 0 until 11) drawRect(Neon.Bezel, o + Offset((i - 1) * px, i * px), androidx.compose.ui.geometry.Size(px * 3, px))
        for (i in 0 until 11) drawRect(c, o + Offset(i * px, i * px), androidx.compose.ui.geometry.Size(px, px))
    }

    fun DrawScope.back(c: Color) {
        if (Look.neon) { with(GlowIcons) { back(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { back(c) }; return }
        icon(
            c,
            "...........", "....#......", "...##......", "..###......", ".##########", "###########",
            ".##########", "..###......", "...##......", "....#......", "...........",
        )
    }

    fun DrawScope.next(c: Color) {
        if (Look.dueffe || Look.neon) { with(SmoothIcons) { next(c) }; return }
        icon(
            c,
            "...........", "...##......", "....##.....", ".....##....", "......##...", ".......##..",
            "......##...", ".....##....", "....##.....", "...##......", "...........",
        )
    }

    fun DrawScope.prev(c: Color) {
        if (Look.dueffe || Look.neon) { with(SmoothIcons) { prev(c) }; return }
        icon(
            c,
            "...........", "......##...", ".....##....", "....##.....", "...##......", "..##.......",
            "...##......", "....##.....", ".....##....", "......##...", "...........",
        )
    }

    fun DrawScope.play(c: Color) {
        if (Look.dueffe || Look.neon) { with(SmoothIcons) { play(c) }; return }
        icon(
            c,
            "..#........", "..##.......", "..###......", "..####.....", "..#####....", "..######...",
            "..#####....", "..####.....", "..###......", "..##.......", "..#........",
        )
    }

    fun DrawScope.pause(c: Color) {
        if (Look.neon) { with(GlowIcons) { pause(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { pause(c) }; return }
        icon(
            c,
            "...........", "..###.###..", "..###.###..", "..###.###..", "..###.###..", "..###.###..",
            "..###.###..", "..###.###..", "..###.###..", "..###.###..", "...........",
        )
    }

    fun DrawScope.help(c: Color) {
        if (Look.neon) { with(GlowIcons) { help(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { help(c) }; return }
        icon(
            c,
            "...#####...", "..##...##..", "..##...##..", ".......##..", "......##...", ".....##....",
            "....##.....", "....##.....", "...........", "....##.....", "....##.....",
        )
    }

    fun DrawScope.restart(c: Color) {
        if (Look.neon) { with(GlowIcons) { restart(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { restart(c) }; return }
        icon(
            c,
            "...#####.#.", "..##...###.", ".##....###.", ".#....####.", ".#.........", ".#.........",
            ".#.......#.", ".##.....##.", "..##...##..", "...#####...", "...........",
        )
    }

    fun DrawScope.trophy(c: Color) {
        if (Look.dueffe || Look.neon) { with(SmoothIcons) { trophy(c) }; return }
        icon(
            c,
            ".#########.", "##.#####.##", "#..#####..#", "##.#####.##", ".#.#####.#.", "...#####...",
            "....###....", ".....#.....", ".....#.....", "...#####...", "..#######..",
        )
    }

    fun DrawScope.music(c: Color, on: Boolean) {
        if (Look.neon) { with(GlowIcons) { music(c, on) }; return }
        if (Look.dueffe) { with(SmoothIcons) { music(c, on) }; return }
        icon(
            c,
            "....#######", "....#######", "....##...##", "....#.....#", "....#.....#", "....#.....#",
            "..###...###", ".####..####", ".####..####", "..##....##.", "...........",
        )
        if (!on) slash(c)
    }

    fun DrawScope.sound(c: Color, on: Boolean) {
        if (Look.neon) { with(GlowIcons) { sound(c, on) }; return }
        if (Look.dueffe) { with(SmoothIcons) { sound(c, on) }; return }
        if (on) icon(
            c,
            ".....#.....", "....##..#..", "...###...#.", "######.#..#", "######..#.#", "######..#.#",
            "######.#..#", "...###...#.", "....##..#..", ".....#.....", "...........",
        ) else icon(
            c,
            ".....#.....", "....##.....", "...###.....", "######.#..#", "######..##.", "######..##.",
            "######.#..#", "...###.....", "....##.....", ".....#.....", "...........",
        )
    }

    fun DrawScope.vibrate(c: Color, on: Boolean) {
        if (Look.neon) { with(GlowIcons) { vibrate(c, on) }; return }
        if (Look.dueffe) { with(SmoothIcons) { vibrate(c, on) }; return }
        icon(
            c,
            "...#####...", "...#...#...", ".#.#...#.#.", "#..#...#..#", ".#.#...#.#.", "#..#...#..#",
            ".#.#...#.#.", "...#...#...", "...#.#.#...", "...#####...", "...........",
        )
        if (!on) slash(c)
    }

    fun DrawScope.flag(c: Color) {
        if (Look.neon) { with(GlowIcons) { flag(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { flag(c) }; return }
        icon(
            c,
            "..##.......", "..####.....", "..######...", "..########.", "..######...", "..####.....",
            "..##.......", "..#........", "..#........", ".####......", "#######....",
        )
    }

    fun DrawScope.dig(c: Color) {
        if (Look.neon) { with(GlowIcons) { dig(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { dig(c) }; return }
        icon(
            c,
            "###########", "#.........#", "#.........#", "#...###...#", "#..#####..#", "#..#####..#",
            "#..#####..#", "#...###...#", "#.........#", "#.........#", "###########",
        )
    }

    fun DrawScope.gear(c: Color) {
        if (Look.neon) { with(GlowIcons) { gear(c) }; return }
        if (Look.dueffe) { with(SmoothIcons) { gear(c) }; return }
        icon(
            c,
            "....###....", ".##.###.##.", ".#########.", "..##...##..", "####...####", "####...####",
            "####...####", "..##...##..", ".#########.", ".##.###.##.", "....###....",
        )
    }

    fun DrawScope.crt(c: Color, on: Boolean) {
        if (Look.dueffe || Look.neon) { with(SmoothIcons) { crt(c, on) }; return }
        icon(
            c,
            "..#.....#..", "...#...#...", "....#.#....", "###########", "#.........#", "#.#######.#",
            "#.#######.#", "#.#######.#", "#.........#", "###########", ".#.......#.",
        )
        if (!on) slash(c)
    }
}

/** Icone vettoriali con tratti arrotondati: le usa lo stile Dueffe. */
internal object SmoothIcons {
    private fun DrawScope.sw() = size.minDimension * 0.12f

    private fun DrawScope.slash(c: Color) {
        val w = size.width; val h = size.height
        drawLine(Neon.Bg0, Offset(w * 0.1f, h * 0.1f), Offset(w * 0.9f, h * 0.9f), sw() * 2.2f, StrokeCap.Round)
        drawLine(c, Offset(w * 0.1f, h * 0.1f), Offset(w * 0.9f, h * 0.9f), sw(), StrokeCap.Round)
    }

    fun DrawScope.back(c: Color) {
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * 0.62f, h * 0.15f); lineTo(w * 0.28f, h * 0.5f); lineTo(w * 0.62f, h * 0.85f) }
        drawPath(p, c, style = Stroke(sw(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun DrawScope.pause(c: Color) {
        val w = size.width; val h = size.height
        drawRoundRect(c, Offset(w * 0.2f, h * 0.15f), Size(w * 0.2f, h * 0.7f), CornerRadius(w * 0.06f))
        drawRoundRect(c, Offset(w * 0.6f, h * 0.15f), Size(w * 0.2f, h * 0.7f), CornerRadius(w * 0.06f))
    }

    fun DrawScope.help(c: Color) {
        val w = size.width; val h = size.height
        val r = w * 0.24f
        drawArc(
            c, 200f, 250f, false, Offset(w * 0.5f - r, h * 0.3f - r), Size(r * 2, r * 2),
            style = Stroke(sw(), cap = StrokeCap.Round),
        )
        drawLine(c, Offset(w * 0.5f, h * 0.54f), Offset(w * 0.5f, h * 0.64f), sw(), StrokeCap.Round)
        drawCircle(c, sw() * 0.7f, Offset(w * 0.5f, h * 0.86f))
    }

    fun DrawScope.restart(c: Color) {
        val w = size.width; val h = size.height
        val r = w * 0.34f
        drawArc(
            c, -60f, 290f, false, Offset(w * 0.5f - r, h * 0.5f - r), Size(r * 2, r * 2),
            style = Stroke(sw(), cap = StrokeCap.Round),
        )
        val p = Path().apply {
            moveTo(w * 0.62f, h * 0.06f); lineTo(w * 0.86f, h * 0.2f); lineTo(w * 0.62f, h * 0.36f); close()
        }
        drawPath(p, c)
    }

    fun DrawScope.music(c: Color, on: Boolean) {
        val w = size.width; val h = size.height
        drawCircle(c, w * 0.15f, Offset(w * 0.32f, h * 0.76f))
        drawCircle(c, w * 0.15f, Offset(w * 0.74f, h * 0.66f))
        drawLine(c, Offset(w * 0.45f, h * 0.76f), Offset(w * 0.45f, h * 0.18f), sw() * 0.8f)
        drawLine(c, Offset(w * 0.87f, h * 0.66f), Offset(w * 0.87f, h * 0.08f), sw() * 0.8f)
        drawLine(c, Offset(w * 0.45f, h * 0.2f), Offset(w * 0.87f, h * 0.1f), sw() * 1.3f)
        if (!on) slash(c)
    }

    fun DrawScope.sound(c: Color, on: Boolean) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.08f, h * 0.36f); lineTo(w * 0.28f, h * 0.36f); lineTo(w * 0.52f, h * 0.14f)
            lineTo(w * 0.52f, h * 0.86f); lineTo(w * 0.28f, h * 0.64f); lineTo(w * 0.08f, h * 0.64f); close()
        }
        drawPath(p, c)
        if (on) {
            for ((i, r) in listOf(0.2f, 0.36f).withIndex()) {
                drawArc(
                    c.copy(alpha = 1f - i * 0.3f), -45f, 90f, false,
                    Offset(w * 0.5f - w * r, h * 0.5f - h * r), Size(w * r * 2, h * r * 2),
                    style = Stroke(sw() * 0.8f, cap = StrokeCap.Round),
                )
            }
        } else slash(c)
    }

    fun DrawScope.vibrate(c: Color, on: Boolean) {
        val w = size.width; val h = size.height
        drawRoundRect(
            c, Offset(w * 0.32f, h * 0.1f), Size(w * 0.36f, h * 0.8f), CornerRadius(w * 0.08f),
            style = Stroke(sw() * 0.9f),
        )
        for (side in listOf(-1f, 1f)) {
            val x = w * 0.5f + side * w * 0.36f
            val p = Path().apply {
                moveTo(x, h * 0.25f); lineTo(x + side * w * 0.08f, h * 0.38f)
                lineTo(x - side * w * 0.02f, h * 0.5f); lineTo(x + side * w * 0.08f, h * 0.62f); lineTo(x, h * 0.75f)
            }
            drawPath(p, c, style = Stroke(sw() * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (!on) slash(c)
    }

    fun DrawScope.flag(c: Color) {
        val w = size.width; val h = size.height
        drawLine(c, Offset(w * 0.3f, h * 0.1f), Offset(w * 0.3f, h * 0.9f), sw(), StrokeCap.Round)
        val p = Path().apply { moveTo(w * 0.3f, h * 0.1f); lineTo(w * 0.85f, h * 0.3f); lineTo(w * 0.3f, h * 0.52f); close() }
        drawPath(p, c)
        drawLine(c, Offset(w * 0.12f, h * 0.9f), Offset(w * 0.55f, h * 0.9f), sw(), StrokeCap.Round)
    }

    fun DrawScope.dig(c: Color) {
        val w = size.width; val h = size.height
        drawRoundRect(c, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), CornerRadius(w * 0.16f), style = Stroke(sw()))
        drawCircle(c, w * 0.14f, Offset(w * 0.5f, h * 0.5f))
    }

    fun DrawScope.gear(c: Color) {
        val w = size.width; val h = size.height
        val center = Offset(w / 2, h / 2)
        for (k in 0 until 8) {
            val a = k * Math.PI.toFloat() / 4f
            val dir = Offset(kotlin.math.cos(a), kotlin.math.sin(a))
            drawLine(c, center + dir * (w * 0.28f), center + dir * (w * 0.46f), w * 0.16f, StrokeCap.Round)
        }
        drawCircle(c, w * 0.33f, center)
        drawCircle(Neon.Bg0, w * 0.13f, center)
    }

    fun DrawScope.next(c: Color) {
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * 0.38f, h * 0.15f); lineTo(w * 0.72f, h * 0.5f); lineTo(w * 0.38f, h * 0.85f) }
        drawPath(p, c, style = Stroke(sw(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun DrawScope.prev(c: Color) {
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * 0.62f, h * 0.15f); lineTo(w * 0.28f, h * 0.5f); lineTo(w * 0.62f, h * 0.85f) }
        drawPath(p, c, style = Stroke(sw(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun DrawScope.play(c: Color) {
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * 0.24f, h * 0.12f); lineTo(w * 0.86f, h * 0.5f); lineTo(w * 0.24f, h * 0.88f); close() }
        drawPath(p, c, style = Stroke(sw() * 0.5f, join = StrokeJoin.Round))
        drawPath(p, c)
    }

    fun DrawScope.trophy(c: Color) {
        val w = size.width; val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.26f, h * 0.1f); lineTo(w * 0.74f, h * 0.1f); lineTo(w * 0.7f, h * 0.42f)
            quadraticTo(w * 0.5f, h * 0.66f, w * 0.3f, h * 0.42f); close()
        }
        drawPath(cup, c)
        drawArc(c, 90f, 180f, false, Offset(w * 0.08f, h * 0.14f), Size(w * 0.24f, h * 0.24f), style = Stroke(sw() * 0.7f))
        drawArc(c, -90f, 180f, false, Offset(w * 0.68f, h * 0.14f), Size(w * 0.24f, h * 0.24f), style = Stroke(sw() * 0.7f))
        drawLine(c, Offset(w * 0.5f, h * 0.6f), Offset(w * 0.5f, h * 0.8f), sw())
        drawRoundRect(c, Offset(w * 0.28f, h * 0.8f), Size(w * 0.44f, h * 0.12f), CornerRadius(w * 0.04f))
    }

    fun DrawScope.crt(c: Color, on: Boolean) {
        val w = size.width; val h = size.height
        drawRoundRect(c, Offset(w * 0.08f, h * 0.28f), Size(w * 0.84f, h * 0.6f), CornerRadius(w * 0.1f), style = Stroke(sw() * 0.8f))
        drawLine(c, Offset(w * 0.35f, h * 0.06f), Offset(w * 0.5f, h * 0.26f), sw() * 0.7f, StrokeCap.Round)
        drawLine(c, Offset(w * 0.65f, h * 0.06f), Offset(w * 0.5f, h * 0.26f), sw() * 0.7f, StrokeCap.Round)
        for (k in 0..2) drawLine(c, Offset(w * 0.24f, h * (0.44f + k * 0.12f)), Offset(w * 0.76f, h * (0.44f + k * 0.12f)), sw() * 0.35f, alpha = 0.6f)
        if (!on) slash(c)
    }
}

