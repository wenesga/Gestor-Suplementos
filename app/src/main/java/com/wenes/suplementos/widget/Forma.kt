package com.wenes.suplementos.widget

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.ContentScale
import androidx.glance.unit.ColorProvider as GlanceColor
import com.wenes.suplementos.R

// Padrão dos widgets (igual ao Ciclo Treino): cartão de 16 dp e peças de 12 dp, tamanho fixo.

/** As formas de fundo dos widgets: cantos arredondados. */
internal enum class Forma(@param:DrawableRes val desenho: Int, val raio: Dp) {
    CANTO_12(R.drawable.widget_forma_12, 12.dp),
    CARTAO(R.drawable.widget_forma_16, 16.dp),
    /** Cartão de fora das camadas: o raio da peça de dentro (12 dp) mais a folga de 8 dp. */
    CAMADA(R.drawable.widget_forma_20, 20.dp),
}

/**
 * Fundo já desenhado com a forma. Só o cornerRadius não basta: ele recorta um fundo quadrado, e alguns
 * launchers (Red Magic) perdem o recorte na animação de soltar o widget. Ele continua para recortar a ondinha.
 */
internal fun GlanceModifier.fundo(forma: Forma, cor: GlanceColor): GlanceModifier =
    background(ImageProvider(forma.desenho), ContentScale.FillBounds, androidx.glance.ColorFilter.tint(cor)).cornerRadius(forma.raio)

/** Na Xiaomi a área do widget começa acima da linha dos ícones; os nativos descem o mesmo tanto. */
internal val FOLGA_DO_TOPO: Dp = if (Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)) 14.dp else 0.dp
