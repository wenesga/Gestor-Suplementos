package com.wenes.suplementos.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wenes.suplementos.App
import com.wenes.suplementos.agenda.Alarmes
import com.wenes.suplementos.agenda.Notificacoes
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.Suplemento
import com.wenes.suplementos.dados.hhmm
import com.wenes.suplementos.dados.ocorreEm
import com.wenes.suplementos.dados.tomaEm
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
    private val dao = (app as App).banco.dao()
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

    val historico: StateFlow<List<DiaHistorico>> =
        combine(
            agenda,
            agora.map { it.toLocalDate() }.distinctUntilChanged().flatMapLatest { d ->
                dao.registros(d.minusDays(DIAS_HISTORICO - 1L).toEpochDay(), d.toEpochDay()).map { d to it }
            },
        ) { ag, (hoje, regs) ->
            (DIAS_HISTORICO - 1 downTo 0).map { atras ->
                val d = hoje.minusDays(atras.toLong())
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

    fun alternar(h: Horario, s: Suplemento, tomado: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val d = LocalDate.now().toEpochDay()
            if (tomado) dao.desmarcar(d, h.id, s.id) else dao.marcar(d, h.id, s.id)
            if (dao.tomadosDe(d, h.id).containsAll(dao.suplementosDoHorario(h.id).filter { it.tomaEm(LocalDate.now()) }.map { it.id })) {
                Notificacoes.cancelar(ctx, h.id)
            }
        }
    }

    fun tomarTodos(dose: DoseHoje) {
        viewModelScope.launch(Dispatchers.IO) {
            val d = LocalDate.now().toEpochDay()
            dose.itens.filter { !it.tomado }.forEach { dao.marcar(d, dose.horario.id, it.suplemento.id) }
            Notificacoes.cancelar(ctx, dose.horario.id)
        }
    }

    fun salvarSuplemento(s: Suplemento) {
        viewModelScope.launch(Dispatchers.IO) {
            if (s.id == 0L) dao.inserirSuplemento(s.copy(ordem = (suplementos.value.maxOfOrNull { it.ordem } ?: 0) + 1))
            else dao.atualizarSuplemento(s)
        }
    }

    fun apagarSuplemento(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { dao.apagarSuplemento(id) }
    }

    fun salvarHorario(h: Horario, ids: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = if (h.id == 0L) dao.inserirHorario(h) else h.also { dao.atualizarHorario(it) }.id
            dao.salvarVinculos(id, ids)
            Alarmes.agendar(ctx, h.copy(id = id))
        }
    }

    fun alternarHorario(h: Horario, ativo: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val novo = h.copy(ativo = ativo)
            dao.atualizarHorario(novo)
            Alarmes.agendar(ctx, novo)
            if (!ativo) Notificacoes.cancelar(ctx, h.id)
        }
    }

    fun apagarHorario(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            Alarmes.cancelar(ctx, id)
            Notificacoes.cancelar(ctx, id)
            dao.apagarHorario(id)
        }
    }
}
