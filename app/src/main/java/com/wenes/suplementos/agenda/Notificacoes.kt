package com.wenes.suplementos.agenda

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import com.wenes.suplementos.MainActivity
import com.wenes.suplementos.R
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.Suplemento
import com.wenes.suplementos.dados.doseTexto
import com.wenes.suplementos.dados.hhmm
import com.wenes.suplementos.dados.mostrarDose

object Notificacoes {
    const val CANAL = "lembretes"
    const val TOMEI = "com.wenes.suplementos.TOMEI"
    const val ADIAR = "com.wenes.suplementos.ADIAR"

    fun criarCanal(c: Context) {
        val canal = NotificationChannel(CANAL, "Lembretes", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Aviso na hora de tomar cada suplemento"
            enableVibration(true)
        }
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    fun permitido(c: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun cancelar(c: Context, horarioId: Long) =
        c.getSystemService(NotificationManager::class.java).cancel(horarioId.toInt())

    private fun acao(c: Context, nome: String, h: Horario, codigo: Int): PendingIntent =
        PendingIntent.getBroadcast(
            c, h.id.toInt() * 10 + codigo,
            Intent(c, AcaoReceiver::class.java).setAction(nome).putExtra("horarioId", h.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun mostrar(c: Context, h: Horario, itens: List<Suplemento>) {
        if (!permitido(c) || itens.isEmpty()) return
        val abrir = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val resumo = itens.joinToString(", ") { it.nome }
        val detalhe = itens.joinToString("\n") {
            "• " + it.nome + if (it.mostrarDose()) " (${it.doseTexto()})" else ""
        }
        val n = Notification.Builder(c, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setColor(0xFF0B8F6A.toInt())
            .setContentTitle("Hora de tomar · ${h.hhmm()}")
            .setContentText(resumo)
            .setStyle(Notification.BigTextStyle().bigText(detalhe))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_notificacao), "Tomei", acao(c, TOMEI, h, 1)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_notificacao), "Adiar", acao(c, ADIAR, h, 2)).build())
            .build()
        c.getSystemService(NotificationManager::class.java).notify(h.id.toInt(), n)
    }
}
