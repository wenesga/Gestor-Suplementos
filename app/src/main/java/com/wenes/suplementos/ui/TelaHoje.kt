package com.wenes.suplementos.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.TopAppBarState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenes.suplementos.dados.doseTexto
import com.wenes.suplementos.dados.hhmm
import com.wenes.suplementos.dados.mostrarDose
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT = Locale.forLanguageTag("pt-BR")

@Composable
fun TelaHoje(vm: AppViewModel, lista: LazyStaggeredGridState, barra: TopAppBarState, onAjustes: () -> Unit) {
    val doses by vm.hoje.collectAsStateWithLifecycle()
    val agora by vm.agora.collectAsStateWithLifecycle()
    val total = doses.sumOf { it.itens.size }
    val feitos = doses.sumOf { d -> d.itens.count { it.tomado } }

    AbaScaffold(
        titulo = "Suplementos",
        icone = true,
        estadoBarra = barra,
        acoes = {
            IconButton(onClick = onAjustes) {
                Icon(Icons.Rounded.Settings, contentDescription = "Configurações", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    ) { p ->
        // O cartão principal acompanha o título (sobe junto quando a barra encolhe) e só a lista abaixo rola.
        Column(Modifier.fillMaxSize().padding(top = p.calculateTopPadding())) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)) {
                Cabecalho(agora, doses, feitos, total)
            }
            // No celular é uma coluna; em tela larga, os cartões de dose ficam menores, em colunas.
            GradeAdaptativa(
                estado = lista,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                espaco = 14.dp,
            ) {
                if (doses.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) { Vazio("Nada para hoje", "Crie um horário na aba Agenda.") }
                }
                items(doses, key = { it.horario.id }) { dose ->
                    CartaoDose(dose, agora, vm)
                }
            }
        }
    }
}

@Composable
private fun Cabecalho(agora: LocalDateTime, doses: List<DoseHoje>, feitos: Int, total: Int) {
    val saudacao = when {
        agora.hour < 12 -> "Bom dia"
        agora.hour < 18 -> "Boa tarde"
        else -> "Boa noite"
    }
    val data = agora.format(DateTimeFormatter.ofPattern("EEE, d 'de' MMM", PT))
        .replace(".", "").replaceFirstChar { it.uppercase(PT) }
    val hhmmAgora = agora.toLocalTime()
    val atrasada = doses.firstOrNull { !it.completa && it.horario.let { h -> h.hora * 60 + h.minuto < hhmmAgora.hour * 60 + hhmmAgora.minute } }
    val proxima = doses.firstOrNull { !it.completa && it.horario.let { h -> h.hora * 60 + h.minuto >= hhmmAgora.hour * 60 + hhmmAgora.minute } }
    val situacao = when {
        total == 0 -> "Sem doses hoje"
        feitos == total -> "Tudo em dia hoje"
        proxima != null -> "Próxima às ${proxima.horario.hhmm()}"
        atrasada != null -> "Atrasada: ${atrasada.horario.hhmm()}"
        else -> ""
    }
    val progresso by animateFloatAsState(
        if (total == 0) 0f else feitos.toFloat() / total, tween(700), label = "anel",
    )
    // No escuro, um degradê fundo que combina com o azul-marinho; no claro, o vivo de sempre.
    val cs = MaterialTheme.colorScheme
    val escuro = cs.background.luminance() < 0.5f
    val primaria = cs.primary
    val escura = if (escuro) cs.surfaceContainerHigh else cs.tertiary

    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(primaria, escura)), MaterialTheme.shapes.extraLarge)
            .padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(104.dp)) {
                    val traco = 11.dp.toPx()
                    val lado = size.minDimension - traco
                    val topo = Offset(traco / 2, traco / 2)
                    drawArc(Color.White.copy(alpha = .25f), 0f, 360f, false, topo, Size(lado, lado), style = Stroke(traco))
                    drawArc(Color.White, -90f, 360f * progresso, false, topo, Size(lado, lado), style = Stroke(traco, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$feitos/$total", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Medium)
                    Text("doses", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .8f))
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(saudacao, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(data, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .85f))
                Spacer(Modifier.height(10.dp))
                Text(situacao, style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
private fun CartaoDose(dose: DoseHoje, agora: LocalDateTime, vm: AppViewModel) {
    val h = dose.horario
    val atrasada = !dose.completa && (h.hora * 60 + h.minuto) < (agora.hour * 60 + agora.minute)
    val cs = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(vertical = 14.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(h.hhmm(), style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                Spacer(Modifier.width(10.dp))
                when {
                    dose.completa -> Selo("Concluído", cs.primaryContainer, cs.onPrimaryContainer)
                    atrasada -> Selo("Atrasado", cs.errorContainer, cs.error)
                    else -> Selo("Pendente", cs.secondaryContainer, cs.onSecondaryContainer)
                }
                Spacer(Modifier.weight(1f))
                if (!dose.completa && dose.itens.size > 1) {
                    TextButton(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), onClick = { vm.tomarTodos(dose) }) { Text("Todos") }
                }
            }
            Spacer(Modifier.height(4.dp))
            dose.itens.forEach { item ->
                val s = item.suplemento
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.alternar(h, s, item.tomado) }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Bolinha(s.cor.cor(), 12.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            s.nome,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (item.tomado) cs.onSurfaceVariant else cs.onSurface,
                            textDecoration = if (item.tomado) TextDecoration.LineThrough else null,
                        )
                        if (s.mostrarDose()) {
                            Text(s.doseTexto(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    Marca(item.tomado, s.cor.cor()) { vm.alternar(h, s, item.tomado) }
                }
            }
        }
    }
}
