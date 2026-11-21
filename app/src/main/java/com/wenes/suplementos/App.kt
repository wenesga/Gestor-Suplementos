package com.wenes.suplementos

import android.app.Application
import com.wenes.suplementos.agenda.Notificacoes
import com.wenes.suplementos.dados.Banco

class App : Application() {
    val banco by lazy { Banco.criar(this) }

    override fun onCreate() {
        super.onCreate()
        Notificacoes.criarCanal(this)
    }
}
