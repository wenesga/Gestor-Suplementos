package com.wenes.suplementos.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.wenes.suplementos.App
import com.wenes.suplementos.MainActivity
import com.wenes.suplementos.R
import com.wenes.suplementos.agenda.Notificacoes
import com.wenes.suplementos.dados.tomaEm
import com.wenes.suplementos.ui.Aparencia
import com.wenes.suplementos.ui.esquemaDe
import java.time.LocalDate

/*
 * Dois widgets, cada um desenhado para um tamanho exato e sem redimensionamento (resizeMode="none"):
 *  - Pequeno 2×2: a próxima dose.
 *  - Médio 4×2: até três doses pendentes, com o botão de marcar.
 * O número de linhas e de textos depende da altura real recebida, para nunca cortar nem sobrar borda.
 */

object Widgets {
    suspend fun atualizar(c: Context) {
        WidgetPequeno().updateAll(c)
        WidgetMedio().updateAll(c)
    }
}

class WidgetPequenoReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetPequeno()
}

class WidgetMedioReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetMedio()
}

val ChaveHorario = ActionParameters.Key<Long>("horarioId")

/** Toque no botão redondo: marca como tomadas as doses pendentes daquele horário. */
class MarcarDoseCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ChaveHorario] ?: return
        val dao = (context.applicationContext as App).banco.dao()
        val hoje = LocalDate.now()
        dao.suplementosDoHorario(id).filter { it.tomaEm(hoje) }
            .forEach { dao.marcar(hoje.toEpochDay(), id, it.id) }
        Notificacoes.cancelar(context, id)
        Widgets.atualizar(context)
    }
}

/** Toque no fundo do widget: abre o app na Hoje. */
@Composable
private fun abrirApp() = actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))

@Composable
private fun TemaWidget(conteudo: @Composable () -> Unit) {
    GlanceTheme(
        colors = ColorProviders(
            light = esquemaDe(Aparencia.cor, false),
            dark = esquemaDe(Aparencia.cor, true),
        ),
        content = conteudo,
    )
}

class WidgetPequeno : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Aparencia.carregar(context)
        val dados = carregarDadosWidget(context)
        provideContent { TemaWidget { ConteudoPequeno(dados) } }
    }
}

class WidgetMedio : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Aparencia.carregar(context)
        val dados = carregarDadosWidget(context)
        provideContent { TemaWidget { ConteudoMedio(dados) } }
    }
}

@Composable
private fun ConteudoPequeno(d: DadosWidget) {
    val tam = LocalSize.current
    val cores = GlanceTheme.colors
    val primeira = d.linhas.firstOrNull()
    val rotulo = when {
        primeira == null -> "TUDO EM DIA"
        primeira.atrasada -> "ATRASADA"
        else -> "PRÓXIMA DOSE"
    }
    val alto = tam.height >= 130.dp
    Column(
        GlanceModifier.fillMaxSize().appWidgetBackground().background(cores.surface).cornerRadius(24.dp)
            .padding(14.dp).clickable(abrirApp()),
    ) {
        Text(
            rotulo,
            style = TextStyle(
                color = if (primeira?.atrasada == true) cores.error else cores.primary,
                fontSize = 11.sp, fontWeight = FontWeight.Medium,
            ),
        )
        if (primeira != null) {
            Spacer(GlanceModifier.height(4.dp))
            Text(primeira.hora, style = TextStyle(color = cores.onSurface, fontSize = 30.sp))
            Spacer(GlanceModifier.height(2.dp))
            // Um suplemento por linha, cada um cortado sozinho; se houver mais do que cabe, a lista rola.
            LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(primeira.lista) { nome ->
                    Text(
                        nome, maxLines = 1, modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp),
                        style = TextStyle(color = cores.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    )
                }
            }
        } else {
            Spacer(GlanceModifier.defaultWeight())
            Text("${d.feitas} de ${d.total}", style = TextStyle(color = cores.onSurface, fontSize = 28.sp))
            Text(
                if (d.total == 0) "Sem doses hoje" else "doses hoje",
                style = TextStyle(color = cores.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            )
            if (alto && d.proxima != null) {
                Text(d.proxima, maxLines = 1, style = TextStyle(color = cores.onSurfaceVariant, fontSize = 11.sp))
            }
        }
    }
}

@Composable
private fun ConteudoMedio(d: DadosWidget) {
    val tam = LocalSize.current
    val cores = GlanceTheme.colors
    // Altura útil = total − padding (28) − cabeçalho (28). Cabem até 3 linhas de, no mínimo, 30 dp;
    // a altura de cada linha se ajusta para preencher o espaço, sem sobra embaixo.
    val disponivel = tam.height - 56.dp
    val linhasMax = minOf(3, maxOf(d.linhas.size, 1), (disponivel / 34.dp).toInt()).coerceAtLeast(1)
    val alturaLinha = (disponivel / linhasMax - 4.dp).coerceIn(28.dp, 38.dp)
    Column(
        GlanceModifier.fillMaxSize().appWidgetBackground().background(cores.surface).cornerRadius(24.dp)
            .padding(14.dp).clickable(abrirApp()),
    ) {
        Row(GlanceModifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Suplementos", modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = cores.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            )
            Text("${d.feitas} de ${d.total}", style = TextStyle(color = cores.onSurfaceVariant, fontSize = 12.sp))
        }
        Spacer(GlanceModifier.height(4.dp))
        if (d.linhas.isEmpty()) {
            Spacer(GlanceModifier.defaultWeight())
            Text("Tudo em dia", style = TextStyle(color = cores.primary, fontSize = 16.sp, fontWeight = FontWeight.Medium))
            Text(
                d.proxima ?: "Sem doses hoje", maxLines = 1,
                style = TextStyle(color = cores.onSurfaceVariant, fontSize = 12.sp),
            )
            Spacer(GlanceModifier.defaultWeight())
        } else {
            d.linhas.take(linhasMax).forEach { l ->
                Row(
                    GlanceModifier.fillMaxWidth().height(alturaLinha).background(cores.secondaryContainer)
                        .cornerRadius(14.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        l.hora, modifier = GlanceModifier.width(46.dp),
                        style = TextStyle(
                            color = if (l.atrasada) cores.error else cores.onSecondaryContainer,
                            fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        l.nomes, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(color = cores.onSecondaryContainer, fontSize = 13.sp),
                    )
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_marcar),
                        contentDescription = "Marcar como tomada",
                        colorFilter = ColorFilter.tint(cores.onSecondaryContainer),
                        modifier = GlanceModifier.size(26.dp)
                            .clickable(actionRunCallback<MarcarDoseCallback>(actionParametersOf(ChaveHorario to l.horarioId))),
                    )
                }
                Spacer(GlanceModifier.height(4.dp))
            }
        }
    }
}
