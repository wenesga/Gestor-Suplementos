package com.wenes.suplementos.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.wenes.suplementos.agenda.Config
import com.wenes.suplementos.pdf.RelatorioPdf
import kotlinx.coroutines.launch
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale.forLanguageTag("pt-BR")

// Cores do calendário: fixas, para a legenda não depender da cor de destaque escolhida.
private val CorCompleto = Color(0xFF2EA66B)
private val CorParcial = Color(0xFFF2B01E)
private val CorNenhuma = Color(0xFFD1453B)

@Composable
fun TelaHistorico(vm: AppViewModel) {
    val dias by vm.historico.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    var aberto by remember { mutableStateOf<DiaHistorico?>(null) }

    // Exportar: gera o PDF e abre a lista de apps do Android (leitor de PDF, Drive, WhatsApp...), como no Ciclo Treino.
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    val exportar: () -> Unit = {
        escopo.launch {
            val uri = runCatching { RelatorioPdf.gerar(ctx, vm.montarRelatorio(Config.nome(ctx))) }.getOrNull()
            if (uri == null) {
                Toast.makeText(ctx, "Não foi possível gerar o relatório", Toast.LENGTH_SHORT).show()
            } else {
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(envio, null))
            }
        }
    }

    // Sequência: dias seguidos com 100%. Hoje só conta se já estiver completo.
    val comDoses = dias.filter { it.esperado > 0 }
    var sequencia = 0
    for ((i, d) in comDoses.asReversed().withIndex()) {
        val completo = d.tomado >= d.esperado
        if (completo) sequencia++
        else if (i == 0 && d.data == dias.lastOrNull()?.data) continue
        else break
    }
    fun media(n: Int): Int {
        val u = dias.takeLast(n)
        val e = u.sumOf { it.esperado }
        return if (e == 0) 0 else (100 * u.sumOf { it.tomado } / e)
    }

    AbaScaffold("Histórico", acoes = { androidx.compose.material3.FilledTonalButton(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), modifier = Modifier.padding(end = 16.dp).height(40.dp), onClick = exportar) { Text("Exportar") } }) { p ->
    LazyColumn(
        contentPadding = PaddingValues(
            start = margemCentral(), end = margemCentral(),
            top = p.calculateTopPadding() + 8.dp, bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Subtitulo("Últimos $DIAS_HISTORICO dias") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Estatistica("Sequência", "$sequencia", if (sequencia == 1) "dia" else "dias", Modifier.weight(1f))
                Estatistica("7 dias", "${media(7)}%", "cumprido", Modifier.weight(1f))
                Estatistica("30 dias", "${media(30)}%", "cumprido", Modifier.weight(1f))
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                elevation = CardDefaults.cardElevation(3.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dias.isNotEmpty()) {
                        // Linhas começam na segunda-feira.
                        val primeiro = dias.first().data
                        val vazios = primeiro.dayOfWeek.value - 1
                        Row {
                            (1..7).forEach { n ->
                                val nome = java.time.DayOfWeek.of(n).getDisplayName(TextStyle.NARROW, PT)
                                Text(
                                    nome.uppercase(PT),
                                    Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        val celulas: List<DiaHistorico?> = List(vazios) { null } + dias
                        celulas.chunked(7).forEach { semana ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (0 until 7).forEach { i ->
                                    val d = semana.getOrNull(i)
                                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                                        if (d != null) Celula(d) { aberto = d }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Legenda(CorCompleto, "Completo")
                        Legenda(CorParcial, "Parcial")
                        Legenda(CorNenhuma, "Nenhuma")
                    }
                }
            }
        }
    }
    }
    aberto?.let { DetalheDia(it) { aberto = null } }
}

/** Folha que sobe de baixo: resumo do dia e as doses agrupadas por horário. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetalheDia(d: DiaHistorico, fechar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val titulo = d.data.format(java.time.format.DateTimeFormatter.ofPattern("d 'de' MMMM", PT))
    val semana = d.data.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", PT))
        .replaceFirstChar { it.uppercase(PT) }
    val passado = d.data.isBefore(java.time.LocalDate.now())
    val corDoDia = when {
        d.tomado >= d.esperado -> CorCompleto
        d.tomado > 0 -> CorParcial
        passado -> CorNenhuma
        else -> cs.outline
    }
    ModalBottomSheet(
        onDismissRequest = fechar,
        sheetState = rememberModalBottomSheetState(),
        containerColor = cs.surfaceContainerLow,
    ) {
        // A folha sobe só até pouco mais da metade da tela, e o resto rola por dentro dela.
        val alturaMax = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.65f
        Column(
            Modifier.fillMaxWidth().heightIn(max = alturaMax).verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text(semana, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                Text(titulo, style = MaterialTheme.typography.headlineMedium)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${d.tomado}", style = MaterialTheme.typography.headlineMedium, color = corDoDia)
                    Text(
                        " de ${d.esperado} doses",
                        style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
                LinearProgressIndicator(
                    progress = { d.fracao },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = corDoDia,
                    trackColor = cs.surfaceContainerHighest,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
            d.itens.groupBy { it.hora }.forEach { (hora, itens) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(hora, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    Column(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(cs.surfaceContainer),
                    ) {
                        itens.forEachIndexed { i, item ->
                            if (i > 0) HorizontalDivider(color = cs.outlineVariant, modifier = Modifier.padding(start = 42.dp))
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Bolinha(item.suplemento.cor.cor(), 10.dp)
                                Spacer(Modifier.width(16.dp))
                                Text(item.suplemento.nome, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                when {
                                    item.tomado -> Icon(Icons.Rounded.CheckCircle, "Tomado", tint = CorCompleto)
                                    passado -> Icon(Icons.Rounded.Cancel, "Não tomado", tint = CorNenhuma)
                                    else -> Icon(Icons.Rounded.RadioButtonUnchecked, "Pendente", tint = cs.outline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Celula(d: DiaHistorico, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    // Hoje, enquanto faltam doses, aparece só com contorno: o dia ainda não acabou.
    val emAndamento = d.data == java.time.LocalDate.now() && d.tomado < d.esperado
    val cor = when {
        d.esperado == 0 -> cs.surfaceContainer
        d.tomado >= d.esperado -> CorCompleto
        d.tomado > 0 -> CorParcial
        else -> CorNenhuma
    }
    val texto = if (d.esperado == 0 || d.tomado >= d.esperado || d.tomado > 0) Color.White else Color.White
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f)
            .background(if (emAndamento) cs.surfaceContainer else cor, MaterialTheme.shapes.small)
            .then(if (emAndamento) Modifier.border(2.dp, cs.onSurfaceVariant, MaterialTheme.shapes.small) else Modifier)
            .clickable(enabled = d.esperado > 0, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${d.data.dayOfMonth}",
            style = MaterialTheme.typography.labelMedium,
            color = if (emAndamento) cs.onSurface else if (d.esperado == 0) cs.onSurfaceVariant else texto,
        )
    }
}

@Composable
private fun Legenda(cor: Color, texto: String) {
    Box(Modifier.size(10.dp).background(cor, MaterialTheme.shapes.extraSmall))
    Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.width(8.dp))
}

@Composable
private fun Estatistica(titulo: String, valor: String, unidade: String, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(3.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.headlineMedium, color = cs.primary)
            Text(unidade, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
