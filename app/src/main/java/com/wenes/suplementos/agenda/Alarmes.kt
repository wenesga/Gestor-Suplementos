package com.wenes.suplementos.agenda

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wenes.suplementos.App
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.proxima
import java.time.LocalDateTime
import java.time.ZoneId

object Alarmes {
    private const val SONECA = 1_000_000

    private fun gerente(c: Context) = c.getSystemService(AlarmManager::class.java)

    private fun pendente(c: Context, codigo: Int, horarioId: Long, soneca: Boolean): PendingIntent =
        PendingIntent.getBroadcast(
            c, codigo,
            Intent(c, AlarmeReceiver::class.java)
                .putExtra("horarioId", horarioId)
                .putExtra("soneca", soneca),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun podeExato(c: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || gerente(c).canScheduleExactAlarms()

    private fun disparar(c: Context, em: Long, pi: PendingIntent) {
        val am = gerente(c)
        if (podeExato(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, em, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, em, pi)
    }

    /** Agenda a próxima ocorrência do horário; se estiver desativado, cancela. */
    fun agendar(c: Context, h: Horario) {
        val pi = pendente(c, h.id.toInt(), h.id, false)
        val proxima = if (h.ativo) h.proxima(LocalDateTime.now().plusSeconds(30)) else null
        if (proxima == null) {
            gerente(c).cancel(pi)
            return
        }
        val ms = proxima.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        disparar(c, ms, pi)
    }

    fun cancelar(c: Context, horarioId: Long) {
        gerente(c).cancel(pendente(c, horarioId.toInt(), horarioId, false))
        gerente(c).cancel(pendente(c, SONECA + horarioId.toInt(), horarioId, true))
    }

    fun adiar(c: Context, horarioId: Long, minutos: Int) {
        val ms = System.currentTimeMillis() + minutos * 60_000L
        disparar(c, ms, pendente(c, SONECA + horarioId.toInt(), horarioId, true))
    }

    suspend fun reagendarTudo(c: Context) {
        val dao = (c.applicationContext as App).banco.dao()
        dao.todosHorarios().forEach { agendar(c, it) }
    }
}
