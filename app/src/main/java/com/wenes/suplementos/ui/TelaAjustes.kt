package com.wenes.suplementos.ui

import com.wenes.tema.relevoBotao
import com.wenes.tema.CartaoPadrao
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import com.wenes.suplementos.backup.Backup
import kotlinx.coroutines.launch
import com.wenes.suplementos.agenda.Alarmes
import com.wenes.suplementos.agenda.Config
import com.wenes.suplementos.agenda.Notificacoes
import com.wenes.suplementos.agenda.Voz
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.Suplemento

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaAjustes(voltar: () -> Unit) {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var voz by remember { mutableStateOf(Config.voz(c)) }
    var nome by remember { mutableStateOf(Config.nome(c)) }
    var soneca by remember { mutableIntStateOf(Config.soneca(c)) }
    var notifOk by remember { mutableStateOf(Notificacoes.permitido(c)) }
    var exatoOk by remember { mutableStateOf(Alarmes.podeExato(c)) }

    // Reavalia as permissões ao voltar das telas do sistema.
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                notifOk = Notificacoes.permitido(c)
                exatoOk = Alarmes.podeExato(c)
            }
        }
        dono.lifecycle.addObserver(obs)
        onDispose { dono.lifecycle.removeObserver(obs) }
    }
    val pedirNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifOk = it }

    // Backup: dois arquivos, "Suplementos" (sem histórico) e "Completo" (com histórico).
    val escopo = rememberCoroutineScope()
    var pendente by remember { mutableStateOf<Pair<Boolean, Uri>?>(null) }   // (é o backup Completo?, arquivo escolhido)
    fun aviso(ok: Boolean, sucesso: String) =
        Toast.makeText(c, if (ok) sucesso else "Não foi possível concluir", Toast.LENGTH_SHORT).show()
    // Os quatro seletores abrem na pasta do último backup (ex.: Google Drive › Android Suplemento).
    val pasta = { Config.pastaBackup(c) }
    val criarSuplementos = rememberLauncherForActivityResult(SalvarBackup(pasta)) { uri ->
        if (uri != null) { Backup.lembrarPasta(c, uri); escopo.launch { aviso(Backup.exportarSuplementos(c, uri), "Backup salvo") } }
    }
    val criarCompleto = rememberLauncherForActivityResult(SalvarBackup(pasta)) { uri ->
        if (uri != null) { Backup.lembrarPasta(c, uri); escopo.launch { aviso(Backup.exportarCompleto(c, uri), "Backup salvo") } }
    }
    val abrirSuplementos = rememberLauncherForActivityResult(AbrirBackup(pasta)) { uri ->
        if (uri != null) {
            Backup.lembrarPasta(c, uri)
            escopo.launch {
                if (Backup.arquivoValido(c, uri, completo = false)) pendente = false to uri
                else Toast.makeText(c, "Arquivo inválido", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val abrirCompleto = rememberLauncherForActivityResult(AbrirBackup(pasta)) { uri ->
        if (uri != null) {
            Backup.lembrarPasta(c, uri)
            escopo.launch {
                if (Backup.arquivoValido(c, uri, completo = true)) pendente = true to uri
                else Toast.makeText(c, "Arquivo inválido", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text("Configurações", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
                },
            )
        },
    ) { p ->
        Column(
            Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState())
                .padding(horizontal = margemCentral(minimo = 16.dp), vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Secao("Aparência")
            Grupo {
                Bloco("Tema") {
                    Segmentado(
                        TemaApp.entries.map { it to it.rotulo },
                        Aparencia.tema,
                        { Aparencia.definirTema(c, it) },
                    )
                }
                HorizontalDivider(color = cs.outlineVariant)
                val escuroAgora = temaEscuro()
                if (escuroAgora) {
                    Bloco("Escuro · ${Aparencia.fundo.rotulo}") {
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val lado = minOf(40.dp, (maxWidth - 6.dp * (FundoEscuro.entries.size - 1)) / FundoEscuro.entries.size)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            FundoEscuro.entries.forEach { fd ->
                                val sel = Aparencia.fundo == fd
                                Box(
                                    Modifier.size(lado).clip(CircleShape).background(com.wenes.tema.amostraDoFundo(fd))
                                        .border(if (sel) 3.dp else 1.dp, if (sel) cs.onSurface else cs.outline, CircleShape)
                                        .clickable { Aparencia.definirFundo(c, fd) },
                                )
                            }
                        }
                        }
                    }
                    HorizontalDivider(color = cs.outlineVariant)
                }
                Bloco("Destaque · ${Aparencia.cor.rotulo}") {
                    val cores = CorDestaque.disponiveis()
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val lado = minOf(40.dp, (maxWidth - 6.dp * (cores.size - 1)) / cores.size)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        cores.forEach { cd ->
                            val sel = Aparencia.cor == cd
                            Box(
                                Modifier.size(lado).clip(CircleShape)
                                    .background(com.wenes.tema.amostraDe(cd, escuroAgora, c, Aparencia.cheia))
                                    .then(if (sel) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier)
                                    .clickable { Aparencia.definirCor(c, cd) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (cd == CorDestaque.AUTOMATICA) Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(20.dp),
                                    tint = if (escuroAgora) Color.White else Color(0xFF1A1A1A))
                            }
                        }
                    }
                    }
                    Spacer(Modifier.height(12.dp))
                    Segmentado(com.wenes.tema.EstilosDeCor, Aparencia.cheia, { Aparencia.definirCheia(c, it) })
                }
            }

            Secao("Lembretes")
            Grupo {
                Linha("Voz", "Fala o nome dos suplementos") {
                    Switch(voz, { voz = it; Config.definirVoz(c, it) })
                }
                HorizontalDivider(color = cs.outlineVariant)
                Bloco("Adiar", detalhe = "Minutos até o novo aviso") {
                    Segmentado(
                        listOf(5, 10, 15, 30).map { it to "$it" },
                        soneca,
                        { soneca = it; Config.definirSoneca(c, it) },
                    )
                }
            }

            Secao("Relatório")
            Grupo {
                Bloco("Nome", detalhe = "Aparece no PDF") {
                    CampoTexto(
                        nome, { nome = it; Config.definirNome(c, it) },
                        singleLine = true,
                        placeholder = { Text("Seu nome") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Secao("Backup")
            Grupo {
                Bloco("Suplementos", detalhe = "Sem o histórico") {
                    BotoesBackup(
                        exportar = { criarSuplementos.launch(Backup.nomeSugerido(c, completo = false)) },
                        importar = { abrirSuplementos.launch(arrayOf("*/*")) },
                    )
                }
                HorizontalDivider(color = cs.outlineVariant)
                Bloco("Completo", detalhe = "Com o histórico") {
                    BotoesBackup(
                        exportar = { criarCompleto.launch(Backup.nomeSugerido(c, completo = true)) },
                        importar = { abrirCompleto.launch(arrayOf("*/*")) },
                    )
                }
            }

            Secao("Permissões")
            Grupo {
                Linha(
                    "Notificações", if (notifOk) "Permitidas" else "Bloqueadas",
                    destaque = notifOk,
                ) {
                    if (!notifOk) TextButton(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), onClick = {
                        if (Build.VERSION.SDK_INT >= 33) pedirNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else c.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName))
                    }) { Text("Permitir") }
                }
                HorizontalDivider(color = cs.outlineVariant)
                Linha(
                    "Alarmes exatos", if (exatoOk) "Permitidos" else "Sem isso o aviso atrasa",
                    destaque = exatoOk,
                ) {
                    if (!exatoOk && Build.VERSION.SDK_INT >= 31) TextButton(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), onClick = {
                        c.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${c.packageName}")))
                    }) { Text("Permitir") }
                }
            }

            pendente?.let { (tudo, uri) ->
                CaixaDialogo(
                    "Substituir?", aoFechar = { pendente = null }, textoAcao = "Substituir", destrutivo = true,
                    aoConfirmar = {
                        pendente = null
                        escopo.launch {
                            val ok = if (tudo) Backup.importarCompleto(c, uri) else Backup.importarSuplementos(c, uri)
                            if (ok) { voz = Config.voz(c); soneca = Config.soneca(c); nome = Config.nome(c) }
                            Toast.makeText(c, if (ok) "Backup restaurado" else "Arquivo inválido", Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    TextoDaCaixa(
                        if (tudo) "Os dados atuais serão trocados pelos do arquivo."
                        else "Suplementos e horários serão trocados; o histórico será apagado.",
                    )
                }
            }

            BotaoSuave(
                onClick = {
                    val agora = java.time.LocalTime.now()
                    Notificacoes.mostrar(
                        c,
                        Horario(id = 9999, hora = agora.hour, minuto = agora.minute),
                        listOf(Suplemento(nome = "Teste de lembrete", cor = 0)),
                    )
                    if (voz) Voz.falar(c, "Hora de tomar: teste de lembrete.") {}
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp),
            ) { Text("Testar") }
        }
    }
}

/** Backup e Restaurar lado a lado, de largura igual. */
@Composable
private fun BotoesBackup(exportar: () -> Unit, importar: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.material3.Button(onClick = exportar, shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(48.dp).relevoBotao(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))) { Icon(Icons.Rounded.CloudUpload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Backup") }
        BotaoSuave(onClick = importar, modifier = Modifier.weight(1f).height(48.dp)) { Icon(Icons.Rounded.History, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Restaurar") }
    }
}

@Composable
private fun Secao(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 0.dp),
    )
}

@Composable
private fun Grupo(conteudo: @Composable () -> Unit) {
    CartaoPadrao(Modifier.fillMaxWidth()) { Column { conteudo() } }
}

/** Título + controle abaixo, em largura total. */
@Composable
private fun Bloco(titulo: String, detalhe: String? = null, controle: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (detalhe != null) {
                Text(detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        controle()
    }
}

/** Título e subtítulo à esquerda, controle à direita. */
@Composable
private fun Linha(titulo: String, subtitulo: String, destaque: Boolean = false, direita: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitulo, style = MaterialTheme.typography.bodySmall,
                color = if (destaque) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        direita()
    }
}
