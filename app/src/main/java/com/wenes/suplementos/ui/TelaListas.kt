package com.wenes.suplementos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenes.suplementos.dados.descricao
import com.wenes.suplementos.dados.diasDeEstoque
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import com.wenes.suplementos.dados.doseTexto
import com.wenes.suplementos.dados.mostrarDose
import com.wenes.suplementos.dados.qtdTexto
import com.wenes.suplementos.dados.hhmm

@Composable
fun TelaAgenda(vm: AppViewModel, abrir: (Long) -> Unit) {
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    AbaScaffold("Agenda", fab = { BotaoNovo { abrir(0) } }) { p ->
        GradeAdaptativa(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = p.calculateTopPadding() + 8.dp, bottom = 96.dp),
            espaco = 12.dp,
        ) {
            item(span = StaggeredGridItemSpan.FullLine) { Subtitulo("Horários dos lembretes") }
            if (agenda.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) { Vazio("Sem horários", "Toque em Novo para criar o primeiro.") }
            items(agenda, key = { it.horario.id }) { hc ->
                val h = hc.horario
                Card(
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    elevation = CardDefaults.cardElevation(3.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    modifier = Modifier.clickable { abrir(h.id) },
                ) {
                    Column(Modifier.padding(18.dp).alpha(if (h.ativo) 1f else .5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(h.hhmm(), style = MaterialTheme.typography.headlineMedium)
                                Text(h.descricao(), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            }
                            Switch(checked = h.ativo, onCheckedChange = { vm.alternarHorario(h, it) })
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            hc.itens.forEach { s ->
                                Row(
                                    Modifier.background(s.cor.cor().copy(alpha = .16f), MaterialTheme.shapes.small)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Bolinha(s.cor.cor(), 8.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.nome, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (hc.itens.isEmpty()) {
                                Text("Sem suplementos", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TelaSuplementos(vm: AppViewModel, abrir: (Long) -> Unit) {
    val lista by vm.suplementos.collectAsStateWithLifecycle()
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    AbaScaffold("Suplementos", fab = { BotaoNovo { abrir(0) } }) { p ->
        GradeAdaptativa(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = p.calculateTopPadding() + 8.dp, bottom = 96.dp),
            espaco = 12.dp,
        ) {
            item(span = StaggeredGridItemSpan.FullLine) { Subtitulo("${lista.count { it.ativo }} em uso") }
            if (lista.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) { Vazio("Lista vazia", "Toque em Novo para cadastrar.") }
            items(lista, key = { it.id }) { s ->
                val dosHorarios = agenda.filter { hc -> hc.itens.any { it.id == s.id } }.map { it.horario }
                val horas = dosHorarios.map { it.hhmm() }
                val dias = s.diasDeEstoque(dosHorarios)
                // Acabando: menos de uma semana de estoque (ou, sem horário, 5 unidades ou menos).
                val baixo = if (dias != null) dias <= 7 else (s.estoque ?: Int.MAX_VALUE) <= 5
                Card(
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    elevation = CardDefaults.cardElevation(3.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    modifier = Modifier.clickable { abrir(s.id) },
                ) {
                    Row(Modifier.alpha(if (s.ativo) 1f else .5f).height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                        Box(Modifier.width(8.dp).fillMaxHeight().background(s.cor.cor()))
                        Column(Modifier.padding(16.dp).weight(1f)) {
                            Text(s.nome, style = MaterialTheme.typography.titleMedium)
                            val freq = if (s.repeticao == com.wenes.suplementos.dados.Repeticao.DIARIA) "" else s.descricao()
                            val dose = if (s.mostrarDose()) s.doseTexto() else ""
                            val sub = listOf(dose, freq, horas.joinToString(" · ")).filter { it.isNotBlank() }.joinToString("  |  ")
                            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            val e = s.estoque
                            if (dias != null || e != null) {
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    if (dias != null) {
                                        Text(
                                            "Dura $dias " + if (dias == 1) "dia" else "dias",
                                            style = MaterialTheme.typography.bodySmall, color = if (baixo) cs.error else cs.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else Spacer(Modifier.weight(1f))
                                    if (e != null) {
                                        if (baixo) Selo(s.qtdTexto(e), cs.errorContainer, cs.error)
                                        else Selo(s.qtdTexto(e), cs.secondaryContainer, cs.onSecondaryContainer)
                                    }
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
private fun BotaoNovo(onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = Modifier.height(48.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("Novo") },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}
