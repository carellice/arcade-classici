package com.giochiclassici.arcade.games.flipper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.TutorialPage
import com.giochiclassici.arcade.ui.rememberTime

fun flipperTutorial(): List<TutorialPage> = listOf(
    TutorialPage(
        "Lancia la pallina",
        "Tieni premuto lo schermo per caricare la molla e rilascia per lanciare: più a lungo tieni, più forte parte.",
    ) { Art(touch = 0) },
    TutorialPage(
        "Usa i flipper",
        "Tocca la metà sinistra per il flipper sinistro e la metà destra per quello destro. Puoi usarli insieme.",
    ) { Art(touch = 1) },
    TutorialPage(
        "Fai punti",
        "Bumper, fionde e bersagli verdi danno punti. Accendi le quattro luci in alto per alzare il moltiplicatore, fino a ×5.",
    ) { Art(touch = -1) },
    TutorialPage(
        "Livelli",
        "Abbatti tutti i bersagli verdi e accendi tutte le luci in alto, in qualsiasi ordine: passi di livello. Ricevi un bonus e una pallina in più, i bumper cambiano posto e il tavolo diventa un po' più veloce.",
    ) { Art(touch = -1) },
    TutorialPage(
        "Multiball",
        "Quando abbatti tutti i bersagli verdi partono due palline in più. Finché ne hai più di una in gioco ogni punto vale doppio, e perderne una non costa vite.",
    ) { Art(touch = -1) },
    TutorialPage(
        "Vite",
        "Parti con tre palline: il cuore in alto mostra quante te ne restano. Ne guadagni una ogni 25.000 punti, a ogni livello e accendendo le luci col moltiplicatore già a ×5. Ne perdi una solo quando sul tavolo non ne resta nessuna.",
    ) { Art(touch = -1) },
)

@Composable
private fun Art(touch: Int) {
    val t by rememberTime()
    Canvas(Modifier.fillMaxSize().padding(18.dp)) {
        drawFlipperPreview(t)
        val r = 14.dp.toPx()
        when (touch) {
            0 -> {
                val p = Offset(size.width * 0.5f, size.height * 0.94f)
                val hold = (t % 2f) < 1.4f
                drawCircle(Neon.Orange.copy(alpha = if (hold) 0.35f else 0.1f), r * (1f + (t % 2f).coerceAtMost(1.4f) * 0.6f), p)
                drawCircle(Color.White.copy(alpha = if (hold) 0.85f else 0.3f), r * 0.5f, p)
            }
            1 -> for ((x, phase) in listOf(0.25f to 0f, 0.75f to 1f)) {
                val on = ((t * 1.6f + phase) % 2f) < 0.25f
                val p = Offset(size.width * x, size.height * 0.95f)
                drawCircle(Neon.Cyan.copy(alpha = if (on) 0.4f else 0.12f), r, p)
                drawCircle(Color.White.copy(alpha = if (on) 0.9f else 0.3f), r * 0.45f, p)
            }
        }
    }
}
