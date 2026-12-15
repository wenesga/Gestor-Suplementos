package com.wenes.suplementos.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.currentState
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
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
 *  - Médio 5×2: até três doses pendentes, com o botão de marcar.
 * O número de linhas e de textos depende da altura real recebida, para nunca cortar nem sobrar borda.
 */

object Widgets {
    suspend fun atualizar(c: Context) {
        atualizarTipo(c, WidgetPequeno())
        atualizarTipo(c, WidgetMedio())
    }

    /**
     * Com o widget já exibido, o Glance reaproveita a composição e não chama provideGlance de novo,
     * então dados lidos fora dela ficam velhos. Mudar o estado do widget força a releitura do banco.
     */
    private suspend fun atualizarTipo(c: Context, w: GlanceAppWidget) {
        GlanceAppWidgetManager(c).getGlanceIds(w.javaClass).forEach { id ->
            updateAppWidgetState(c, id) { it[ChaveVersao] = System.nanoTime() }
            w.update(c, id)
        }
    }
}

private val ChaveVersao = longPreferencesKey("versao")

@Composable
private fun dadosAtuais(c: Context, inicial: DadosWidget): DadosWidget {
    val versao = currentState<Preferences>()[ChaveVersao]
    val d by produceState(inicial, versao) { value = carregarDadosWidget(c) }
    return d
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
            light = esquemaDe(LocalContext.current, false),
            dark = esquemaDe(LocalContext.current, true),
        ),
        content = {
            // Na Xiaomi a área do widget começa acima da linha dos ícones: o desenho desce e mede a altura que sobra.
            val tam = LocalSize.current
            androidx.compose.runtime.CompositionLocalProvider(LocalSize provides androidx.compose.ui.unit.DpSize(tam.width, tam.height - FOLGA_DO_TOPO)) {
                androidx.glance.layout.Box(GlanceModifier.fillMaxSize().padding(top = FOLGA_DO_TOPO)) { conteudo() }
            }
        },
    )
}

class WidgetPequeno : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Aparencia.carregar(context)
        val dados = carregarDadosWidget(context)
        provideContent { TemaWidget { if (ehTablet()) ConteudoMini(dadosAtuais(context, dados)) else ConteudoPequeno(dadosAtuais(context, dados)) } }
    }
}

class WidgetMedio : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Aparencia.carregar(context)
        val dados = carregarDadosWidget(context)
        provideContent { TemaWidget { if (ehTablet()) ConteudoCompacto(dadosAtuais(context, dados)) else ConteudoMedio(dadosAtuais(context, dados)) } }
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
    // Camadas: cartão de fora (20 dp) e, dentro dele, a peça de 12 dp com 8 dp de folga.
    Box(
        GlanceModifier.fillMaxSize().appWidgetBackground().fundo(Forma.CAMADA, cores.surface)
            .padding(8.dp).clickable(abrirApp()),
    ) {
    Column(
        GlanceModifier.fillMaxSize().fundo(Forma.CANTO_12, cores.surfaceVariant).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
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
            // Um suplemento por linha, cada um cortado sozinho. Com poucos, ficam no grupo centralizado;
            // com mais do que cabe, a lista rola.
            if (primeira.lista.size <= 2) {
                primeira.lista.forEach { nome ->
                    Text(
                        nome, maxLines = 1, modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp),
                        style = TextStyle(color = cores.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    )
                }
            } else {
                LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    items(primeira.lista) { nome ->
                        Text(
                            nome, maxLines = 1, modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp),
                            style = TextStyle(color = cores.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        )
                    }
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
}

@Composable
private fun ConteudoMedio(d: DadosWidget) {
    val tam = LocalSize.current
    val cores = GlanceTheme.colors
    // Altura útil = total − padding (28) − cabeçalho (28). Cabem até 3 linhas de, no mínimo, 30 dp;
    // a altura de cada linha se ajusta para preencher o espaço, sem sobra embaixo.
    val disponivel = tam.height - 44.dp
    val linhasMax = minOf(3, maxOf(d.linhas.size, 1), (disponivel / 34.dp).toInt()).coerceAtLeast(1)
    val alturaLinha = (disponivel / linhasMax - 4.dp).coerceIn(28.dp, 38.dp)
    // Camadas: à esquerda o anel das doses numa peça de 12 dp; à direita o cabeçalho e as linhas.
    Row(
        GlanceModifier.fillMaxSize().appWidgetBackground().fundo(Forma.CAMADA, cores.surface)
            .padding(8.dp).clickable(abrirApp()),
    ) {
        Box(
            GlanceModifier.width(92.dp).fillMaxHeight().fundo(Forma.CANTO_12, cores.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) { AnelDeDoses(d) }
        Spacer(GlanceModifier.width(8.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
        Row(GlanceModifier.fillMaxWidth().height(24.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    GlanceModifier.fillMaxWidth().height(alturaLinha).fundo(Forma.CANTO_12, cores.surfaceVariant)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        l.hora, modifier = GlanceModifier.width(46.dp),
                        style = TextStyle(
                            color = if (l.atrasada) cores.error else cores.onSurface,
                            fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        l.nomes, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(color = cores.onSurface, fontSize = 13.sp),
                    )
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_marcar),
                        contentDescription = "Marcar como tomada",
                        colorFilter = ColorFilter.tint(cores.onSurface),
                        modifier = GlanceModifier.size(26.dp)
                            .clickable(actionRunCallback<MarcarDoseCallback>(actionParametersOf(ChaveHorario to l.horarioId))),
                    )
                }
                Spacer(GlanceModifier.height(4.dp))
            }
        }
        }
    }
}

/** No tablet os widgets são menores (1×1 e 2×2, em xml-sw600dp) e usam desenhos próprios. */
@Composable
private fun ehTablet() = LocalContext.current.resources.configuration.smallestScreenWidthDp >= 600

/** Tablet 1×1: só a hora da próxima dose e quantas faltam. */
@Composable
private fun ConteudoMini(d: DadosWidget) {
    val cores = GlanceTheme.colors
    val primeira = d.linhas.firstOrNull()
    Column(
        GlanceModifier.fillMaxSize().appWidgetBackground().fundo(Forma.CAMADA, cores.surface)
            .padding(6.dp).clickable(abrirApp()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (primeira != null) {
            Text(
                primeira.hora,
                style = TextStyle(
                    color = if (primeira.atrasada) cores.error else cores.onSurface,
                    fontSize = 30.sp, fontWeight = FontWeight.Medium,
                ),
            )
            Text(if (d.pendentes == 1) "falta" else "faltam", style = TextStyle(color = cores.onSurfaceVariant, fontSize = 12.sp))
            Text(
                if (d.pendentes == 1) "1 dose" else "${d.pendentes} doses",
                style = TextStyle(color = cores.onSurfaceVariant, fontSize = 14.sp),
            )
        } else {
            Text("Em dia", style = TextStyle(color = cores.primary, fontSize = 22.sp, fontWeight = FontWeight.Medium))
            Text("${d.feitas} de ${d.total}", style = TextStyle(color = cores.onSurfaceVariant, fontSize = 14.sp))
        }
    }
}

/** Tablet 2×2: as pendentes com o botão de marcar, em linhas de duas camadas (hora e nomes). */
@Composable
private fun ConteudoCompacto(d: DadosWidget) {
    val tam = LocalSize.current
    val cores = GlanceTheme.colors
    val disponivel = tam.height - 48.dp
    val linhasMax = minOf(maxOf(d.linhas.size, 1), (disponivel / 48.dp).toInt()).coerceAtLeast(1)
    Column(
        GlanceModifier.fillMaxSize().appWidgetBackground().fundo(Forma.CAMADA, cores.surface)
            .padding(8.dp).clickable(abrirApp()),
    ) {
        Row(GlanceModifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Suplementos", maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = cores.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            )
            Text("${d.feitas}/${d.total}", style = TextStyle(color = cores.onSurfaceVariant, fontSize = 14.sp))
        }
        Spacer(GlanceModifier.height(4.dp))
        if (d.linhas.isEmpty()) {
            Spacer(GlanceModifier.defaultWeight())
            Text("Tudo em dia", style = TextStyle(color = cores.primary, fontSize = 16.sp, fontWeight = FontWeight.Medium))
            Text(
                d.proxima ?: "Sem doses hoje", maxLines = 2,
                style = TextStyle(color = cores.onSurfaceVariant, fontSize = 12.sp),
            )
            Spacer(GlanceModifier.defaultWeight())
        } else {
            d.linhas.take(linhasMax).forEach { l ->
                Row(
                    GlanceModifier.fillMaxWidth().defaultWeight().fundo(Forma.CANTO_12, cores.surfaceVariant)
                        .padding(start = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(
                            l.hora,
                            style = TextStyle(
                                color = if (l.atrasada) cores.error else cores.onSurface,
                                fontSize = 20.sp, fontWeight = FontWeight.Medium,
                            ),
                        )
                        Text(
                            l.nomes, maxLines = 1,
                            style = TextStyle(color = cores.onSurface, fontSize = 15.sp),
                        )
                    }
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_marcar),
                        contentDescription = "Marcar como tomada",
                        colorFilter = ColorFilter.tint(cores.onSurface),
                        modifier = GlanceModifier.size(36.dp)
                            .clickable(actionRunCallback<MarcarDoseCallback>(actionParametersOf(ChaveHorario to l.horarioId))),
                    )
                }
                Spacer(GlanceModifier.height(4.dp))
            }
            // Poucas pendentes: reserva o lugar das linhas que faltam, para cada uma ter altura de 1/3.
            repeat(3 - minOf(d.linhas.size, linhasMax)) { Spacer(GlanceModifier.defaultWeight()) }
        }
    }
}
