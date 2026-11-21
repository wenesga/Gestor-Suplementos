package com.wenes.suplementos.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Seletores do Android que abrem na pasta do último backup (por exemplo, Google Drive › Android Suplemento),
 * em vez de começar sempre em Downloads. Mesmo comportamento do Ciclo Treino.
 */
class SalvarBackup(private val pastaInicial: () -> Uri?) :
    ActivityResultContracts.CreateDocument("application/json") {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input).apply {
            pastaInicial()?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        }
}

class AbrirBackup(private val pastaInicial: () -> Uri?) : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).apply {
            pastaInicial()?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        }
}
