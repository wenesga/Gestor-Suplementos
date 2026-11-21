package com.wenes.suplementos.widget

import android.content.Context
import com.wenes.suplementos.App
import com.wenes.suplementos.dados.hhmm
import com.wenes.suplementos.dados.ocorreEm
import com.wenes.suplementos.dados.proxima
import com.wenes.suplementos.dados.tomaEm
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Uma linha do widget: as doses ainda não tomadas de um horário. */
data class LinhaWidget(
    val horarioId: Long,
    val hora: String,
    val nomes: String,
    /** Os mesmos nomes, um por item, para o widget quadrado listar cada suplemento em uma linha. */
    val lista: List<String>,
    val qtd: Int,
    val atrasada: Boolean,
)

data class DadosWidget(
    /** Pendentes de hoje em ordem de horário: as atrasadas vêm primeiro, naturalmente. */
    val linhas: List<LinhaWidget>,
    val feitas: Int,
    val total: Int,
    /** Texto da próxima dose, quando não resta nada hoje. */
    val proxima: String?,
) {
    val pendentes: Int get() = linhas.sumOf { it.qtd }
}

suspend fun carregarDadosWidget(c: Context): DadosWidget {
    val dao = (c.applicationContext as App).banco.dao()
    val agora = LocalDateTime.now()
    val hoje = agora.toLocalDate()
    val minutos = agora.hour * 60 + agora.minute
    val horarios = dao.todosHorarios()

    var total = 0
    var feitas = 0
    val linhas = mutableListOf<LinhaWidget>()
    horarios.filter { it.ocorreEm(hoje) }.sortedWith(compareBy({ it.hora }, { it.minuto })).forEach { h ->
        val itens = dao.suplementosDoHorario(h.id).filter { it.tomaEm(hoje) }
        if (itens.isEmpty()) return@forEach
        val tomados = dao.tomadosDe(hoje.toEpochDay(), h.id).toSet()
        val pendentes = itens.filter { it.id !in tomados }
        total += itens.size
        feitas += itens.size - pendentes.size
        if (pendentes.isNotEmpty()) {
            linhas += LinhaWidget(
                horarioId = h.id,
                hora = h.hhmm(),
                nomes = pendentes.joinToString(", ") { it.nome },
                lista = pendentes.map { it.nome },
                qtd = pendentes.size,
                atrasada = h.hora * 60 + h.minuto < minutos,
            )
        }
    }

    val proxima = if (linhas.isEmpty()) {
        horarios.mapNotNull { it.proxima(agora) }.minOrNull()?.let { quando ->
            val hora = quando.format(DateTimeFormatter.ofPattern("HH:mm"))
            when (quando.toLocalDate()) {
                hoje -> "Próxima às $hora"
                hoje.plusDays(1) -> "Próxima amanhã, $hora"
                else -> "Próxima em " + quando.format(DateTimeFormatter.ofPattern("dd/MM")) + ", $hora"
            }
        }
    } else null

    return DadosWidget(linhas, feitas, total, proxima)
}
