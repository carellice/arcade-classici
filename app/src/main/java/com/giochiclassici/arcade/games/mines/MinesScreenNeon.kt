package com.giochiclassici.arcade.games.mines

// Stile Neon: la grafica di prima del cabinato retro (fino alla v1.11), ripresa così com'era.

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.core.AppState
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.GameLoop
import com.giochiclassici.arcade.ui.GameTopBar
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.NeonIcons.dig
import com.giochiclassici.arcade.ui.NeonIcons.flag
import com.giochiclassici.arcade.ui.Raised
import com.giochiclassici.arcade.ui.ResultPanel
import com.giochiclassici.arcade.ui.StatBox
import com.giochiclassici.arcade.ui.Surface3D
import com.giochiclassici.arcade.ui.TutorialOverlay
import com.giochiclassici.arcade.ui.formatTime
import com.giochiclassici.arcade.ui.pressable
import com.giochiclassici.arcade.ui.recessed
import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

internal fun DrawScope.drawFaceNeon(face: Face) {
    val w = size.width
    val c = Offset(w / 2, w / 2)
    val col = Color(0xFF3A2A00)
    val eyeY = w * 0.4f
    when (face) {
        Face.DEAD -> for (ex in listOf(0.34f, 0.66f)) {
            val e = Offset(w * ex, eyeY); val r = w * 0.07f
            drawLine(col, e - Offset(r, r), e + Offset(r, r), w * 0.06f, StrokeCap.Round)
            drawLine(col, e + Offset(r, -r), e + Offset(-r, r), w * 0.06f, StrokeCap.Round)
        }
        Face.COOL -> {
            drawRoundRect(col, Offset(w * 0.2f, eyeY - w * 0.08f), Size(w * 0.26f, w * 0.14f), androidx.compose.ui.geometry.CornerRadius(w * 0.05f))
            drawRoundRect(col, Offset(w * 0.54f, eyeY - w * 0.08f), Size(w * 0.26f, w * 0.14f), androidx.compose.ui.geometry.CornerRadius(w * 0.05f))
            drawLine(col, Offset(w * 0.46f, eyeY - w * 0.03f), Offset(w * 0.54f, eyeY - w * 0.03f), w * 0.05f)
        }
        else -> for (ex in listOf(0.34f, 0.66f)) drawCircle(col, w * 0.06f, Offset(w * ex, eyeY))
    }
    when (face) {
        Face.HAPPY, Face.COOL -> drawArc(
            col, 20f, 140f, false, Offset(w * 0.27f, w * 0.38f), Size(w * 0.46f, w * 0.3f),
            style = Stroke(w * 0.07f, cap = StrokeCap.Round),
        )
        Face.WOW -> drawCircle(col, w * 0.09f, Offset(w / 2, w * 0.68f), style = Stroke(w * 0.06f))
        Face.DEAD -> drawArc(
            col, 200f, 140f, false, Offset(w * 0.3f, w * 0.62f), Size(w * 0.4f, w * 0.24f),
            style = Stroke(w * 0.07f, cap = StrokeCap.Round),
        )
    }
}
