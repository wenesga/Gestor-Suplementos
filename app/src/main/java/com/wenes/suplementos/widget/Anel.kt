package com.wenes.suplementos.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.wenes.suplementos.ui.esquemaDe

// Anel de progresso das doses do dia, igual ao da tela Hoje. O Glance não desenha arcos: o anel vai como imagem.

private fun desenharAnel(contexto: Context, lado: Dp, progresso: Float, corArco: Int, corTrilho: Int): Bitmap {
    val px = (lado.value * contexto.resources.displayMetrics.density).toInt().coerceAtLeast(8)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val traco = px * 0.11f
    val area = RectF(traco / 2, traco / 2, px - traco / 2, px - traco / 2)
    val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = traco; strokeCap = Paint.Cap.ROUND }
    tinta.color = corTrilho
    c.drawArc(area, 0f, 360f, false, tinta)
    if (progresso > 0f) {
        tinta.color = corArco
        c.drawArc(area, -90f, 360f * progresso.coerceAtMost(1f), false, tinta)
    }
    return bmp
}

/** O anel com "feitas/total" e a palavra "doses" no centro. */
@Composable
internal fun AnelDeDoses(d: DadosWidget, lado: Dp = 76.dp) {
    val contexto = LocalContext.current
    val escuro = (contexto.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val esquema = esquemaDe(contexto, escuro)
    val progresso = if (d.total == 0) 0f else d.feitas.toFloat() / d.total
    val cores = GlanceTheme.colors
    Box(GlanceModifier.size(lado), contentAlignment = Alignment.Center) {
        Image(
            ImageProvider(desenharAnel(contexto, lado, progresso, esquema.primary.toArgb(), esquema.onSurface.copy(alpha = 0.22f).toArgb())),
            contentDescription = "${d.feitas} de ${d.total} doses", modifier = GlanceModifier.fillMaxSize(),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${d.feitas}/${d.total}", style = TextStyle(color = cores.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold))
            Text("doses", style = TextStyle(color = cores.onSurfaceVariant, fontSize = 11.sp))
        }
    }
}
