package com.giochiclassici.arcade.menu

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giochiclassici.arcade.audio.Audio
import com.giochiclassici.arcade.audio.Sfx
import com.giochiclassici.arcade.core.AppState
import com.giochiclassici.arcade.core.Haptics
import com.giochiclassici.arcade.core.Services
import com.giochiclassici.arcade.ui.GameBackground
import com.giochiclassici.arcade.ui.IconBtn
import com.giochiclassici.arcade.ui.Neon
import com.giochiclassici.arcade.ui.NeonButton
import com.giochiclassici.arcade.ui.NeonIcons.back
import com.giochiclassici.arcade.ui.NeonIcons.crt
import com.giochiclassici.arcade.ui.PixelText
import com.giochiclassici.arcade.ui.BodyFont
import com.giochiclassici.arcade.ui.DF
import com.giochiclassici.arcade.ui.DfChip
import com.giochiclassici.arcade.ui.DfProgress
import com.giochiclassici.arcade.ui.DfSwitch
import com.giochiclassici.arcade.ui.DfType
import com.giochiclassici.arcade.ui.Look
import com.giochiclassici.arcade.ui.dfCard
import com.giochiclassici.arcade.ui.pressScale
import com.giochiclassici.arcade.ui.reveal
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.giochiclassici.arcade.ui.drawPixelText
import com.giochiclassici.arcade.ui.pixelRectPath
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import com.giochiclassici.arcade.ui.NeonIcons.music
import com.giochiclassici.arcade.ui.NeonIcons.sound
import com.giochiclassici.arcade.ui.NeonIcons.vibrate
import com.giochiclassici.arcade.ui.NeonText
import com.giochiclassici.arcade.ui.Raised
import com.giochiclassici.arcade.ui.Surface3D
import com.giochiclassici.arcade.ui.recessed
import com.giochiclassici.arcade.update.UpdateState
import com.giochiclassici.arcade.update.Updater
import java.util.Locale

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val prefs = Services.prefs
    val accent = Neon.Cyan
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize()) {
        GameBackground(accent)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(if (Look.dueffe) DF.Text else accent, description = "Indietro", onClick = onBack) { back(it) }
                if (Look.dueffe) {
                    Text("Opzioni", Modifier.weight(1f).padding(start = 14.dp), style = DfType.displayS, color = DF.Text)
                } else {
                    PixelText("OPZIONI", accent, 24.sp, Modifier.weight(1f), textAlign = TextAlign.Center, bloom = true)
                    Spacer(Modifier.width(46.dp))
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Section(0, "Stile grafico", Neon.Yellow) { StyleChoice() }
                Section(1, "Audio e vibrazione", Neon.Pink) {
                    ToggleRow("Musica", prefs.music, Neon.Pink, { music(it, prefs.music) }) { prefs.toggleMusic() }
                    ToggleRow("Effetti sonori", prefs.sfx, Neon.Pink, { sound(it, prefs.sfx) }) { prefs.toggleSfx() }
                    ToggleRow("Vibrazione", prefs.haptics, Neon.Pink, { vibrate(it, prefs.haptics) }) { prefs.toggleHaptics() }
                }
                // L'effetto CRT esiste solo nello stile retro.
                if (!Look.dueffe && !Look.neon) Section(2, "Schermo", Neon.Cyan) {
                    ToggleRow("Effetto CRT", prefs.crt, Neon.Cyan, { crt(it, prefs.crt) }) { prefs.toggleCrt() }
                    StatusText("Le righe di scansione dei vecchi monitor sopra a tutto il gioco.", Neon.TextDim)
                }
                Section(3, "Aggiornamenti", Neon.Green) { UpdatesSection() }
                Section(4, "Informazioni", Neon.Purple) { InfoSection() }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

/** Sezione: un pannello con l'etichetta su una targhetta colorata; entra a cascata. */
@Composable
private fun Section(index: Int, title: String, color: Color, content: @Composable ColumnScope.() -> Unit) {
    if (Look.dueffe) {
        // Dueffe: intestazione Headline S e una card con il contenuto, entrata a cascata
        Column(Modifier.fillMaxWidth().reveal(index), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = DfType.headlineS, color = DF.Text)
            Column(
                Modifier.fillMaxWidth().dfCard().padding(16.dp).animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
        return
    }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120L + index * 90L)
        enter.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Raised(
        Surface3D.panel(color),
        Modifier.fillMaxWidth().graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 30.dp.toPx() },
        corner = 18.dp, depth = 8.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (Look.neon) NeonText(title.uppercase(), color, 13.sp, glow = 10f)
            else Box(Modifier.background(color).padding(horizontal = 10.dp, vertical = 6.dp)) {
                PixelText(title.uppercase(), Neon.Bezel, 11.sp, shadow = Color.White.copy(alpha = 0.35f))
            }
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, color: Color, icon: DrawScope.(Color) -> Unit, onToggle: () -> Unit) {
    if (Look.dueffe) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).pressScale(0.97f) { onToggle() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(DF.SurfaceHigh).border(1.dp, DF.Line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(18.dp)) { icon(if (on) DF.Primary else DF.Muted) }
            }
            Spacer(Modifier.width(14.dp))
            Text(label, Modifier.weight(1f), style = DfType.bodyL, color = DF.Text)
            DfSwitch(on)
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().height(54.dp).recessed(14.dp)
            .clickable(remember { MutableInteractionSource() }, null) {
                Audio.play(Sfx.Click); Haptics.tick(); onToggle()
            }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(22.dp)) { icon(if (on) color else Neon.TextDim) }
        Spacer(Modifier.width(14.dp))
        PixelText(label.uppercase(), if (on) Neon.Text else Neon.TextDim, 12.sp, Modifier.weight(1f))
        if (Look.neon) NeonSwitch(on, color) else PixelSwitch(on, color)
    }
}

/** Interruttore a pixel: un blocco che scorre in un binario con scritto ON/OFF. */
@Composable
private fun PixelSwitch(on: Boolean, color: Color) {
    val t by animateFloatAsState(if (on) 1f else 0f, spring(stiffness = 700f, dampingRatio = 0.6f), label = "switch")
    Canvas(Modifier.size(64.dp, 30.dp)) {
        val st = 2.dp.toPx()
        val track = pixelRectPath(0f, 0f, size.width, size.height, st)
        drawPath(track, lerp(Color(0xFF07060B), color, 0.35f * t))
        drawPath(track, Neon.Bezel, style = Stroke(2.dp.toPx()))
        val u = 1.5.dp.toPx()
        drawPixelText("ON", Offset(size.width * 0.3f, size.height / 2f + u), u, color, null, alpha = t)
        drawPixelText("OFF", Offset(size.width * 0.68f, size.height / 2f + u), u, Neon.TextDim, null, alpha = 1f - t)
        val kw = size.width * 0.42f
        val kx = 3.dp.toPx() + (size.width - kw - 6.dp.toPx()) * t
        val knob = pixelRectPath(kx, 3.dp.toPx(), kw, size.height - 6.dp.toPx(), st)
        drawPath(knob, lerp(Color(0xFF6A6578), color, t))
        drawRect(Color.White.copy(alpha = 0.55f), Offset(kx + st * 2, 3.dp.toPx() + st), Size(kw - st * 4, 2.dp.toPx()))
        drawPath(knob, Neon.Bezel, style = Stroke(2.dp.toPx()))
    }
}

/** Scelta dello stile grafico dell'app; il cambio vale subito per tutte le schermate. */
@Composable
private fun StyleChoice() {
    val prefs = Services.prefs
    val options = listOf("retro" to "Retro", "neon" to "Neon", "dueffe" to "Dueffe")
    if (Look.dueffe) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, label) in options) DfChip(label, prefs.style == id, Modifier.weight(1f)) { prefs.chooseStyle(id) }
        }
        Text("Retro: cabinato a pixel. Neon: synthwave con colori accesi e aloni. Dueffe: superfici calde, avorio e oro.", style = DfType.bodyM, color = DF.Muted)
    } else {
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, label) in options) {
                val sel = prefs.style == id
                Raised(
                    if (sel) Surface3D.solid(Neon.Yellow) else Surface3D.dark(Neon.Yellow),
                    Modifier.weight(1f).fillMaxHeight(), corner = 14.dp, depth = 4.dp,
                    onClick = { prefs.chooseStyle(id) },
                ) {
                    PixelText(label.uppercase(), if (sel) Neon.Bezel else Neon.Yellow, 12.sp, shadow = null)
                }
            }
        }
        StatusText("Retro: cabinato a pixel. Neon: synthwave con colori accesi e aloni. Dueffe: superfici calde, avorio e oro.", Neon.TextDim)
    }
}

@Composable
private fun UpdatesSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = Updater.state
    val foreground by AppState.foreground // ricompone al ritorno dalle impostazioni di sistema
    foreground
    LaunchedEffect(Unit) { if (state is UpdateState.Idle) Updater.check(scope) }

    Row(Modifier.fillMaxWidth().recessed(16.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            PixelText("VERSIONE INSTALLATA", Neon.TextDim, 9.sp, shadow = null)
            Spacer(Modifier.height(6.dp))
            PixelText(Updater.currentVersion, Neon.Text, 20.sp)
        }
        val badge = when (state) {
            is UpdateState.UpToDate -> "AGGIORNATA" to Neon.Green
            is UpdateState.Available, is UpdateState.Downloading, is UpdateState.ReadyToInstall -> "NUOVA: ${Updater.availableVersion}" to Neon.Yellow
            else -> null
        }
        if (badge != null) PixelText(badge.first, badge.second, 10.sp)
    }

    when (state) {
        UpdateState.Idle, UpdateState.Checking -> {
            StatusText(if (state == UpdateState.Checking) "Controllo in corso su GitHub…" else "Controlla se è disponibile una nuova versione.")
            NeonButton(
                if (state == UpdateState.Checking) "Controllo…" else "Controlla aggiornamenti",
                btn(Neon.Green), Modifier.fillMaxWidth(), filled = true,
            ) { Updater.check(scope) }
        }
        UpdateState.UpToDate -> {
            StatusText("Hai già l'ultima versione disponibile. 🎉")
            NeonButton("Controlla di nuovo", btn(Neon.Green), Modifier.fillMaxWidth()) { Updater.check(scope) }
        }
        is UpdateState.Available -> {
            ReleaseNotes(state.info.version, state.info.notes)
            NeonButton(
                "Scarica e installa (${formatSize(state.info.size)})",
                btn(Neon.Green), Modifier.fillMaxWidth(), filled = true,
            ) { Updater.download(context.applicationContext, scope) }
        }
        is UpdateState.Downloading -> {
            StatusText("Download della versione ${state.info.version}… ${(state.progress * 100).toInt()}%")
            ProgressBar3D(state.progress, Neon.Green)
        }
        is UpdateState.ReadyToInstall -> {
            StatusText(
                if (Updater.needsInstallPermission(context))
                    "Download completato. Consenti a D Arcade di installare app, poi premi Installa."
                else "Download completato: conferma l'installazione nella finestra di Android."
            )
            NeonButton("Installa", btn(Neon.Green), Modifier.fillMaxWidth(), filled = true) {
                Updater.install(context.applicationContext, state.file)
            }
        }
        is UpdateState.Error -> {
            StatusText(state.message, Neon.Red)
            NeonButton("Riprova", btn(Neon.Green), Modifier.fillMaxWidth(), filled = true) { Updater.check(scope) }
        }
    }
}

@Composable
private fun StatusText(text: String, color: Color = Neon.Text) =
    Text(text, color = color, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = if (Look.dueffe) BodyFont else if (Look.neon) FontFamily.Default else FontFamily.Monospace)

@Composable
private fun ReleaseNotes(version: String, notes: String) {
    Column(Modifier.fillMaxWidth().recessed(16.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PixelText("NOVITÀ DELLA $version", Neon.Yellow, 12.sp)
        Text(
            notes.ifBlank { "Miglioramenti e correzioni." }.lines().take(12).joinToString("\n"),
            color = Neon.Text, fontSize = 13.sp, lineHeight = 19.sp, fontFamily = if (Look.dueffe) BodyFont else if (Look.neon) FontFamily.Default else FontFamily.Monospace,
        )
    }
}

/** Barra di caricamento a blocchi, come nei vecchi giochi su cassetta. */
@Composable
private fun ProgressBar3D(progress: Float, color: Color) {
    if (Look.dueffe) { DfProgress(progress, DF.Primary, Modifier.fillMaxWidth().height(12.dp)); return }
    if (Look.neon) { NeonProgressBar(progress, color); return }
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        val st = 2.dp.toPx()
        val track = pixelRectPath(0f, 0f, size.width, size.height, st)
        drawPath(track, Color(0xFF07060B))
        val pad = 4.dp.toPx()
        val bw = 8.dp.toPx()
        val gap = 3.dp.toPx()
        val n = ((size.width - pad * 2 + gap) / (bw + gap)).toInt()
        val lit = (n * progress).toInt()
        for (i in 0 until lit) drawRect(color, Offset(pad + i * (bw + gap), pad), Size(bw, size.height - pad * 2))
        drawPath(track, Neon.Bezel, style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun InfoSection() {
    val context = LocalContext.current
    Text(
        "D Arcade è open source (licenza MIT). Codice, segnalazioni e nuove versioni sono su GitHub.",
        color = Neon.Text, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = if (Look.dueffe) BodyFont else if (Look.neon) FontFamily.Default else FontFamily.Monospace,
    )
    NeonButton("Apri su GitHub", btn(Neon.Purple), Modifier.fillMaxWidth()) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.repoUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {}
    }
}

private fun formatSize(bytes: Long): String =
    if (bytes <= 0) "APK" else String.format(Locale.ITALY, "%.1f MB", bytes / 1_048_576f)

/** Nello stile Dueffe le azioni sono oro, come vuole il design system. */
private fun btn(c: Color) = if (Look.dueffe) DF.Primary else c

/** Stile Neon: binario incavato con pomello in rilievo che scorre. */
@Composable
private fun NeonSwitch(on: Boolean, color: Color) {
    val t by animateFloatAsState(if (on) 1f else 0f, spring(stiffness = 600f, dampingRatio = 0.7f), label = "switch")
    Canvas(Modifier.size(58.dp, 32.dp)) {
        val h = size.height
        val r = CornerRadius(h / 2)
        drawRoundRect(Color(0xFF08061A), cornerRadius = r)
        drawRoundRect(lerp(Color(0xFF08061A), color, 0.55f * t), cornerRadius = r, alpha = 0.9f)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent), 0f, h * 0.5f),
            cornerRadius = r,
        )
        drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = r, style = Stroke(1.dp.toPx()))
        val kr = h * 0.42f
        val cx = h / 2 + (size.width - h) * t
        val c = Offset(cx, h / 2)
        drawCircle(Color.Black.copy(alpha = 0.4f), kr, c + Offset(0f, 2.dp.toPx()))
        drawCircle(lerp(Color(0xFF6D66A8), color, t).let { lerp(it, Color.Black, 0.35f) }, kr, c + Offset(0f, 1.dp.toPx()))
        drawCircle(
            Brush.verticalGradient(listOf(Color.White, lerp(Color(0xFFB9B4E6), color, t)), c.y - kr, c.y + kr),
            kr * 0.92f, c,
        )
    }
}

/** Stile Neon: barra lucida arrotondata. */
@Composable
private fun NeonProgressBar(progress: Float, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(22.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Color(0xFF08061A), cornerRadius = r)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), 0f, size.height * 0.5f),
            cornerRadius = r,
        )
        val w = (size.width * progress).coerceAtLeast(size.height)
        drawRoundRect(lerp(color, Color.Black, 0.5f), Offset(0f, 2.dp.toPx()), Size(w, size.height - 2.dp.toPx()), r)
        drawRoundRect(
            Brush.verticalGradient(listOf(lerp(color, Color.White, 0.5f), color), 0f, size.height),
            Offset.Zero, Size(w, size.height - 3.dp.toPx()), r,
        )
    }
}
