package com.giochiclassici.arcade.games.blocks

// Stile Neon: la grafica di prima del cabinato retro (fino alla v1.11), ripresa così com'era.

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

/** Doppia freccia verso il basso che termina su una barra, in un quadrato di lato [s]. */
internal fun DrawScope.drawDropIconNeon(color: Color, s: Float) {
    val w = s
    val h = s
    val st = w * 0.13f
    for (k in 0..1) {
        val y = h * (0.12f + k * 0.3f)
        drawLine(color, Offset(w * 0.2f, y), Offset(w * 0.5f, y + h * 0.26f), st, StrokeCap.Round)
        drawLine(color, Offset(w * 0.8f, y), Offset(w * 0.5f, y + h * 0.26f), st, StrokeCap.Round)
    }
    drawLine(color, Offset(w * 0.15f, h * 0.9f), Offset(w * 0.85f, h * 0.9f), st, StrokeCap.Round)
}

/** Blocco in rilievo: faccia illuminata, bordo scuro e riflesso. */
internal fun DrawScope.drawBlockNeon(tl: Offset, s: Float, color: Color, alpha: Float = 1f, flash: Float = 0f) {
    val g = s * 0.06f
    val o = tl + Offset(g, g)
    val sz = Size(s - 2 * g, s - 2 * g)
    val r = CornerRadius(s * 0.16f)
    drawRoundRect(color, o - Offset(g, g), Size(sz.width + 2 * g, sz.height + 2 * g), CornerRadius(s * 0.22f), alpha = 0.18f * alpha)
    drawRoundRect(lerp(color, Color.Black, 0.5f), o, sz, r, alpha = alpha)
    val face = Size(sz.width, sz.height * 0.86f)
    drawRoundRect(
        Brush.verticalGradient(listOf(lerp(color, Color.White, 0.35f), color, lerp(color, Color.Black, 0.2f)), o.y, o.y + face.height),
        o, face, r, alpha = alpha,
    )
    drawRoundRect(Color.White, o + Offset(sz.width * 0.14f, sz.height * 0.1f), Size(sz.width * 0.5f, sz.height * 0.12f), r, alpha = 0.4f * alpha)
    if (flash > 0f) drawRoundRect(Color.White, o, sz, r, alpha = flash * 0.7f * alpha)
}
