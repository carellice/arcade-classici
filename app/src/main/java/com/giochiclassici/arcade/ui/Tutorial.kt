package com.giochiclassici.arcade.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class TutorialPage(val title: String, val text: String, val art: @Composable () -> Unit)

/** Guida a pagine con illustrazioni animate. */
@Composable
fun TutorialOverlay(
    visible: Boolean,
    accent: Color,
    gameTitle: String,
    pages: List<TutorialPage>,
    onDone: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    LaunchedEffect(visible) { if (visible) page = 0 }
    OverlayPanel(visible, accent) {
        // In Dueffe il nome del gioco resta con l'iniziale maiuscola ("Come si gioca · Campo minato")
        val title = if (Look.dueffe) "Come si gioca · " + gameTitle.lowercase().replaceFirstChar { it.uppercase() } else "COME SI GIOCA · $gameTitle"
        PixelText(title, Neon.TextDim, 10.sp, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, shadow = null, autoFit = true)
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(260)) { it * dir / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(200)) { -it * dir / 3 } + fadeOut(tween(200)))
            },
            label = "tutorial",
        ) { i ->
            val p = pages[i]
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Il disegno animato sta in un piccolo monitor incassato.
                Box(
                    Modifier
                        .size(176.dp)
                        .recessed(18.dp)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Neon.Bg0),
                    contentAlignment = Alignment.Center,
                ) { p.art() }
                PixelText(p.title, accent, 20.sp, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(
                    p.text,
                    color = Neon.Text, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center,
                    fontFamily = if (Look.dueffe) BodyFont else if (Look.neon) FontFamily.Default else FontFamily.Monospace,
                    modifier = Modifier.height(90.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            pages.indices.forEach { i ->
                val w by animateDpAsState(if (i == page) 24.dp else 8.dp, label = "dot")
                Box(
                    Modifier.height(8.dp).width(w)
                        .then(if (Look.dueffe || Look.neon) Modifier.clip(CircleShape) else Modifier)
                        .background(if (i == page) accent else Neon.TextDim.copy(alpha = 0.4f)),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (page > 0) {
                NeonButton("Indietro", Neon.TextDim, Modifier.weight(1f)) { page-- }
            } else {
                NeonButton("Salta", Neon.TextDim, Modifier.weight(1f)) { onDone() }
            }
            val last = page == pages.lastIndex
            NeonButton(if (last) "Gioca!" else "Avanti", accent, Modifier.weight(1f), filled = true) {
                if (last) onDone() else page++
            }
        }
    }
}
