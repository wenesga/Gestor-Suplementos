package com.wenes.suplementos

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.lifecycleScope
import com.wenes.suplementos.agenda.Alarmes
import com.wenes.suplementos.agenda.Notificacoes
import com.wenes.suplementos.ui.AppSuplementos
import com.wenes.suplementos.ui.Aparencia
import com.wenes.suplementos.ui.TemaSuplementos
import com.wenes.suplementos.widget.Widgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Ao sair do app (ir para a tela inicial), os widgets passam a mostrar o estado mais recente. */
    override fun onStop() {
        super.onStop()
        val app = applicationContext
        // Escopo próprio: a Activity pode ser destruída logo depois do onStop.
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { runCatching { Widgets.atualizar(app) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Aparencia.carregar(this)
        // Garante os alarmes a cada abertura (inclui o primeiro uso, com a rotina de exemplo).
        lifecycleScope.launch(Dispatchers.IO) { Alarmes.reagendarTudo(applicationContext) }
        setContent {
            val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33 && !Notificacoes.permitido(this@MainActivity)) {
                    pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            TemaSuplementos { AppSuplementos() }
        }
    }
}
