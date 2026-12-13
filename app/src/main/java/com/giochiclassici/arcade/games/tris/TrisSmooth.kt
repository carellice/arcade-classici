package com.giochiclassici.arcade.games.tris

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.GameTopBar
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.NeonButton
import com.giochiclassici.arcade.ui.NeonText
import com.giochiclassici.arcade.ui.OverlayPanel
import com.giochiclassici.arcade.ui.Raised
import com.giochiclassici.arcade.ui.StatBox
import com.giochiclassici.arcade.ui.Surface3D
import com.giochiclassici.arcade.ui.TutorialOverlay
import com.giochiclassici.arcade.ui.TutorialPage
import com.giochiclassici.arcade.ui.rememberTime
import kotlin.math.min
import kotlin.math.sin

// Disegno vettoriale fluido dei giochi: lo usa lo stile Dueffe (quello a pixel è per lo stile retro).


internal fun DrawScope.drawGridSmooth(cell: Float, color: Color) {
    for (k in 1..2) {
        for ((w, a) in listOf(cell * 0.09f to 0.18f, cell * 0.03f to 0.9f)) {
            drawLine(color.copy(alpha = a), Offset(k * cell, cell * 0.08f), Offset(k * cell, cell * 2.92f), w, StrokeCap.Round)
            drawLine(color.copy(alpha = a), Offset(cell * 0.08f, k * cell), Offset(cell * 2.92f, k * cell), w, StrokeCap.Round)
        }
    }
}

/** Segni al neon: un alone largo e trasparente sotto un tratto pieno. */
internal fun DrawScope.drawXSmooth(c: Offset, r: Float, alpha: Float) {
    for ((w, a) in listOf(r * 0.5f to 0.25f, r * 0.2f to 1f)) {
        drawLine(Neon.Cyan.copy(alpha = a * alpha), c + Offset(-r, -r), c + Offset(r, r), w, StrokeCap.Round)
        drawLine(Neon.Cyan.copy(alpha = a * alpha), c + Offset(r, -r), c + Offset(-r, r), w, StrokeCap.Round)
    }
}


internal fun DrawScope.drawOSmooth(c: Offset, r: Float, alpha: Float) {
    drawCircle(Neon.Pink.copy(alpha = 0.25f * alpha), r, c, style = Stroke(r * 0.5f))
    drawCircle(Neon.Pink.copy(alpha = alpha), r, c, style = Stroke(r * 0.2f))
}
