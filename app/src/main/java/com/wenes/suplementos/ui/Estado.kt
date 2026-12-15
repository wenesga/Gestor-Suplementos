package com.wenes.suplementos.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wenes.suplementos.App
import com.wenes.suplementos.agenda.Alarmes
import com.wenes.suplementos.agenda.Notificacoes
import com.wenes.suplementos.dados.Fechamento
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.Previsto
import com.wenes.suplementos.dados.Registro
import com.wenes.suplementos.dados.Suplemento
import com.wenes.suplementos.dados.diasDeEstoque
import com.wenes.suplementos.dados.doseTexto
import com.wenes.suplementos.dados.hhmm
import com.wenes.suplementos.dados.mostrarDose
import com.wenes.suplementos.dados.ocorreEm
import com.wenes.suplementos.dados.qtdTexto
import com.wenes.suplementos.pdf.DadosRelatorio
import com.wenes.suplementos.pdf.DoseNaoTomada
import com.wenes.suplementos.pdf.LinhaSuplemento
import com.wenes.suplementos.dados.tomaEm
import com.wenes.suplementos.widget.Widgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class HorarioComItens(val horario: Horario, val itens: List<Suplemento>)
data class ItemDose(val suplemento: Suplemento, val tomado: Boolean)
data class DoseHoje(val horario: Horario, val itens: List<ItemDose>) {
    val completa get() = itens.all { it.tomado }
}
data class ItemDia(val hora: String, val suplemento: Suplemento, val tomado: Boolean)
data class DiaHistorico(val data: LocalDate, val itens: List<ItemDia>) {
    val esperado get() = itens.size
    val tomado get() = itens.count { it.tomado }
    val fracao get() = if (esperado == 0) 0f else tomado.toFloat() / esperado
}

const val DIAS_HISTORICO = 35

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    private val banco = (app as App).banco
    private val dao = banco.dao()
    private val pdao = banco.previstoDao()

    /** Guarda os dias passados como estavam, antes de qualquer mudança na agenda. */
    private suspend fun fecharDias() = runCatching { Fechamento.fecharAteOntem(banco) }
    // Os dados são pequenos: ficam sempre carregados, para nenhuma aba abrir vazia e "pular" ao receber a lista.
    private val espera = SharingStarted.Eagerly

    val agora: StateFlow<LocalDateTime> = flow {
        while (true) {
            emit(LocalDateTime.now().withSecond(0).withNano(0))
            delay(15_000)
        }
    }.distinctUntilChanged().stateIn(viewModelScope, espera, LocalDateTime.now())

    val suplementos: StateFlow<List<Suplemento>> =
        dao.suplementos().stateIn(viewModelScope, espera, emptyList())

    val agenda: StateFlow<List<HorarioComItens>> =
        combine(dao.horarios(), dao.vinculos(), dao.suplementos()) { hs, vs, ss ->
            hs.map { h ->
                HorarioComItens(
                    h,
                    vs.filter { it.horarioId == h.id }.mapNotNull { v -> ss.find { it.id == v.suplementoId } },
                )
            }
        }.stateIn(viewModelScope, espera, emptyList())

    val hoje: StateFlow<List<DoseHoje>> =
        combine(
            agenda,
            agora.map { it.toLocalDate() }.distinctUntilChanged().flatMapLatest { d ->
                dao.registros(d.toEpochDay(), d.toEpochDay()).map { d to it }
            },
        ) { ag, (d, regs) ->
            ag.filter { it.horario.ocorreEm(d) }.map { hc ->
                DoseHoje(
                    hc.horario,
                    hc.itens.filter { it.tomaEm(d) }.map { s ->
                        ItemDose(s, regs.any { it.horarioId == hc.horario.id && it.suplementoId == s.id })
                    },
                )
            }.filter { it.itens.isNotEmpty() }
        }.stateIn(viewModelScope, espera, emptyList())

    private class Periodo(val hoje: LocalDate, val regs: List<Registro>, val previstos: List<Previsto>, val fechados: Set<Long>)

    val historico: StateFlow<List<DiaHistorico>> =
        combine(
            agenda,
            agora.map { it.toLocalDate() }.distinctUntilChanged().flatMapLatest { d ->
                val de = d.minusDays(DIAS_HISTORICO - 1L).toEpochDay()
                combine(
                    dao.registros(de, d.toEpochDay()),
                    pdao.previstos(de, d.toEpochDay()),
                    pdao.fechados(de, d.toEpochDay()),
                ) { regs, prev, fech -> Periodo(d, regs, prev, fech.toSet()) }
            },
        ) { ag, per ->
            val hoje = per.hoje
            val regs = per.regs
            val porId = ag.flatMap { it.itens }.associateBy { it.id }
            (DIAS_HISTORICO - 1 downTo 0).map { atras ->
                val d = hoje.minusDays(atras.toLong())
                val dia = d.toEpochDay()
                if (dia in per.fechados) {
                    // Dia guardado: vale o que estava previsto nele, mesmo que o suplemento já tenha sido apagado.
                    val itens = per.previstos.filter { it.data == dia }
                        .sortedWith(compareBy({ it.hora }, { it.ordem }, { it.suplementoId }))
                        .map { p ->
                            ItemDia(
                                p.hora,
                                porId[p.suplementoId] ?: Suplemento(id = p.suplementoId, nome = p.nome, cor = p.cor, ativo = false),
                                regs.any { it.data == dia && it.horarioId == p.horarioId && it.suplementoId == p.suplementoId },
                            )
                        }
                    return@map DiaHistorico(d, itens)
                }
                val itens = ag.filter { it.horario.ocorreEm(d) }
                    .sortedWith(compareBy({ it.horario.hora }, { it.horario.minuto }))
                    .flatMap { hc ->
                        hc.itens.filter { it.tomaEm(d) }.map { s ->
                            ItemDia(
                                hc.horario.hhmm(), s,
                                regs.any { it.data == d.toEpochDay() && it.horarioId == hc.horario.id && it.suplementoId == s.id },
                            )
                        }
                    }
                DiaHistorico(d, itens)
            }
        }.stateIn(viewModelScope, espera, emptyList())

    /** Monta os dados do relatório dos últimos 30 dias a partir do que já está carregado. */
    fun montarRelatorio(nome: String): DadosRelatorio {
        val hoje = LocalDate.now()
        val dias = historico.value.takeLast(30)
        val horariosPorSuplemento = agenda.value
        // Hoje só entra nas contas se já estiver completo; dose de hoje ainda pendente não é "não tomada".
        val contaveis = dias.filter { it.esperado > 0 && (it.data < hoje || it.tomado >= it.esperado) }

        val contagem = LinkedHashMap<Long, Triple<Suplemento, IntArray, Unit>>()
        contaveis.forEach { dia ->
            dia.itens.forEach { item ->
                val e = contagem.getOrPut(item.suplemento.id) { Triple(item.suplemento, IntArray(2), Unit) }
                e.second[1]++
                if (item.tomado) e.second[0]++
            }
        }
        val linhas = contagem.values.map { (s, n, _) ->
            val estoque = s.estoque?.let { e ->
                val horarios = horariosPorSuplemento.filter { hc -> hc.itens.any { it.id == s.id } }.map { it.horario }
                val duracao = s.diasDeEstoque(horarios)
                s.qtdTexto(e) + (duracao?.let { " · $it dias" } ?: "")
            }
            LinhaSuplemento(s.nome, s.cor, if (s.mostrarDose()) s.doseTexto() else "", n[0], n[1], estoque)
        }

        var maior = 0
        var atual = 0
        dias.filter { it.esperado > 0 }.forEach { dia ->
            if (dia.tomado >= dia.esperado) {
                atual++
                maior = maxOf(maior, atual)
            } else if (dia.data < hoje) {
                atual = 0
            }
        }

        val naoTomadas = contaveis.filter { it.data < hoje }.flatMap { dia ->
            dia.itens.filter { !it.tomado }.groupBy { it.hora }.map { (hora, itens) ->
                DoseNaoTomada(dia.data, hora, itens.joinToString(", ") { it.suplemento.nome }, itens.size)
            }
        }

        return DadosRelatorio(
            nome = nome,
            inicio = dias.firstOrNull()?.data ?: hoje,
            fim = hoje,
            tomadas = contaveis.sumOf { it.tomado },
            previstas = contaveis.sumOf { it.esperado },
            maiorSequencia = maior,
            suplementos = linhas,
            dias = dias,
            naoTomadas = naoTomadas,
        )
    }

    init {
        // Guarda os dias passados ao abrir e a cada virada de dia.
        viewModelScope.launch(Dispatchers.IO) {
            agora.map { it.toLocalDate() }.distinctUntilChanged().collect { fecharDias() }
        }
        // Qualquer mudança nas doses de hoje (marcar, desmarcar, editar horários) atualiza os widgets.
        viewModelScope.launch(Dispatchers.IO) {
            hoje.collect { runCatching { Widgets.atualizar(ctx) } }
        }
    }

    /** Atualiza os widgets sem derrubar quem chamou, caso o launcher esteja ocupado. */
    private suspend fun atualizarWidgets() {
        runCatching { Widgets.atualizar(ctx) }
    }

    fun alternar(h: Horario, s: Suplemento, tomado: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val d = LocalDate.now().toEpochDay()
            if (tomado) dao.desmarcar(d, h.id, s.id) else dao.marcar(d, h.id, s.id)
            if (dao.tomadosDe(d, h.id).containsAll(dao.suplementosDoHorario(h.id).filter { it.tomaEm(LocalDate.now()) }.map { it.id })) {
                Notificacoes.cancelar(ctx, h.id)
            }
            atualizarWidgets()
        }
    }

    fun tomarTodos(dose: DoseHoje) {
        viewModelScope.launch(Dispatchers.IO) {
            val d = LocalDate.now().toEpochDay()
            dose.itens.filter { !it.tomado }.forEach { dao.marcar(d, dose.horario.id, it.suplemento.id) }
            Notificacoes.cancelar(ctx, dose.horario.id)
            atualizarWidgets()
        }
    }

    fun salvarSuplemento(s: Suplemento) {
        viewModelScope.launch(Dispatchers.IO) {
            fecharDias()
            if (s.id == 0L) dao.inserirSuplemento(s.copy(ordem = (suplementos.value.maxOfOrNull { it.ordem } ?: 0) + 1))
            else dao.atualizarSuplemento(s)
        }
    }

    fun apagarSuplemento(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { fecharDias(); dao.apagarSuplemento(id) }
    }

    fun salvarHorario(h: Horario, ids: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            fecharDias()
            val id = if (h.id == 0L) dao.inserirHorario(h) else h.also { dao.atualizarHorario(it) }.id
            dao.salvarVinculos(id, ids)
            Alarmes.agendar(ctx, h.copy(id = id))
        }
    }

    fun alternarHorario(h: Horario, ativo: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            fecharDias()
            val novo = h.copy(ativo = ativo)
            dao.atualizarHorario(novo)
            Alarmes.agendar(ctx, novo)
            if (!ativo) Notificacoes.cancelar(ctx, h.id)
        }
    }

    fun apagarHorario(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            fecharDias()
            Alarmes.cancelar(ctx, id)
            Notificacoes.cancelar(ctx, id)
            dao.apagarHorario(id)
        }
    }
}
