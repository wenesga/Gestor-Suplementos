package com.wenes.suplementos.agenda

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wenes.suplementos.App
import com.wenes.suplementos.dados.ocorreEm
import com.wenes.suplementos.dados.tomaEm
import com.wenes.suplementos.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

private fun BroadcastReceiver.emSegundoPlano(bloco: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            bloco()
        } finally {
            pending.finish()
        }
    }
}

/** Dispara na hora do lembrete: mostra a notificação, fala e agenda a próxima. */
class AlarmeReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        val id = intent.getLongExtra("horarioId", -1)
        val soneca = intent.getBooleanExtra("soneca", false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            var esperaVoz = false
            try {
                val dao = (c.applicationContext as App).banco.dao()
                val h = dao.horario(id) ?: return@launch
                if (!soneca) Alarmes.agendar(c, h)
                Widgets.atualizar(c)
                val hoje = LocalDate.now()
                if (!h.ativo || (!soneca && !h.ocorreEm(hoje))) return@launch
                val tomados = dao.tomadosDe(hoje.toEpochDay(), id).toSet()
                val pendentes = dao.suplementosDoHorario(id).filter { it.tomaEm(hoje) && it.id !in tomados }
                if (pendentes.isEmpty()) return@launch
                Notificacoes.mostrar(c, h, pendentes)
                // Horários na mesma hora (ex.: diário + dias do mês): só o de menor id fala, citando todos.
                val grupo = dao.todosHorarios().filter {
                    it.ativo && it.hora == h.hora && it.minuto == h.minuto && it.ocorreEm(hoje)
                }
                val principal = grupo.minOf { it.id } == h.id || grupo.none { it.id == h.id }
                if (h.falar && Config.voz(c) && principal) {
                    esperaVoz = true
                    val nomes = grupo.flatMap { g ->
                        val feitos = dao.tomadosDe(hoje.toEpochDay(), g.id).toSet()
                        dao.suplementosDoHorario(g.id).filter { it.tomaEm(hoje) && it.id !in feitos }
                    }.map { it.nome }.distinct().ifEmpty { pendentes.map { it.nome } }
                    val lista = if (nomes.size == 1) nomes[0]
                    else nomes.dropLast(1).joinToString(", ") + " e " + nomes.last()
                    Voz.falar(c, "Hora de tomar: $lista.") { pending.finish() }
                }
            } finally {
                if (!esperaVoz) pending.finish()
            }
        }
    }
}

/** Botões da notificação: Tomei e Adiar. */
class AcaoReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        val id = intent.getLongExtra("horarioId", -1)
        val acao = intent.action
        emSegundoPlano {
            val dao = (c.applicationContext as App).banco.dao()
            Notificacoes.cancelar(c, id)
            when (acao) {
                Notificacoes.TOMEI -> {
                    val hoje = LocalDate.now().toEpochDay()
                    dao.suplementosDoHorario(id).filter { it.tomaEm(LocalDate.now()) }.forEach { dao.marcar(hoje, id, it.id) }
                }
                Notificacoes.ADIAR -> Alarmes.adiar(c, id, Config.soneca(c))
            }
            Widgets.atualizar(c)
        }
    }
}

/** Reagenda tudo depois de reiniciar, atualizar o app ou mudar hora/fuso. */
class InicioReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        emSegundoPlano {
            Alarmes.reagendarTudo(c)
            Widgets.atualizar(c)
        }
    }
}
