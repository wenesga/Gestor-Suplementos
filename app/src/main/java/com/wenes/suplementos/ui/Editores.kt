package com.wenes.suplementos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.Repeticao
import com.wenes.suplementos.dados.Suplemento
import com.wenes.suplementos.dados.dias

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Moldura(
    titulo: String,
    voltar: () -> Unit,
    acoes: @Composable RowScope.() -> Unit,
    conteudo: @Composable () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(titulo, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = voltar) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = acoes,
            )
        },
    ) { p ->
        Column(
            Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState())
                .padding(horizontal = margemCentral(minimo = 20.dp), vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            conteudo()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Rotulo(texto: String) =
    Text(texto, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Saída com alterações não salvas: pergunta antes de perder o que foi digitado. */
@Composable
private fun ConfirmarSaida(ficar: () -> Unit, sair: () -> Unit) {
    CaixaDialogo("Descartar?", aoFechar = ficar, textoAcao = "Descartar", aoConfirmar = sair, destrutivo = true, textoCancelar = "Continuar") {
        TextoDaCaixa("As alterações ainda não foram salvas.")
    }
}

@Composable
private fun ConfirmarApagar(texto: String, ok: () -> Unit, cancelar: () -> Unit) {
    CaixaDialogo("Apagar?", aoFechar = cancelar, textoAcao = "Apagar", aoConfirmar = ok, destrutivo = true) {
        TextoDaCaixa(texto)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSuplemento(vm: AppViewModel, id: Long, voltar: () -> Unit) {
    val lista by vm.suplementos.collectAsStateWithLifecycle()
    val existente = lista.find { it.id == id }
    if (id != 0L && existente == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    var nome by rememberSaveable { mutableStateOf(existente?.nome ?: "") }
    var doseQtd by rememberSaveable { mutableStateOf((existente?.doseQtd ?: 1).toString()) }
    var unidade by rememberSaveable { mutableStateOf(existente?.unidade ?: "comprimido") }
    var obs by rememberSaveable { mutableStateOf(existente?.observacao ?: "") }
    var estoque by rememberSaveable { mutableStateOf(existente?.estoque?.toString() ?: "") }
    var cor by rememberSaveable { mutableIntStateOf(existente?.cor ?: Paleta[0]) }
    var ativo by rememberSaveable { mutableStateOf(existente?.ativo ?: true) }
    var rep by rememberSaveable { mutableStateOf(existente?.repeticao ?: Repeticao.DIARIA) }
    var semana by rememberSaveable { mutableIntStateOf(existente?.diasSemana?.takeIf { it != 0 } ?: 0b1111111) }
    var mes by rememberSaveable { mutableStateOf((existente?.dias() ?: listOf(1)).joinToString(",")) }
    var intervalo by rememberSaveable { mutableIntStateOf(existente?.intervalo ?: 2) }
    val freqValida = (rep != Repeticao.DIAS_SEMANA || semana != 0) &&
        (rep != Repeticao.DIAS_MES || mes.isNotBlank())
    var confirmar by remember { mutableStateOf(false) }
    val duplicado = lista.any { it.id != id && it.nome.trim().equals(nome.trim(), ignoreCase = true) }
    val podeSalvar = nome.isNotBlank() && !duplicado && freqValida && (doseQtd.toIntOrNull() ?: 0) >= 1

    // Alterações não salvas: voltar pergunta antes de descartar.
    val estadoAtual = listOf(nome, doseQtd, unidade, obs, estoque, cor, ativo, rep, semana, mes, intervalo)
    val estadoInicial = remember { estadoAtual }
    val alterado = estadoAtual != estadoInicial
    var confirmarSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = alterado) { confirmarSaida = true }

    val salvar = {
        vm.salvarSuplemento(
            (existente ?: Suplemento(nome = "", cor = cor, inicio = java.time.LocalDate.now().toEpochDay())).copy(
                nome = nome.trim(), observacao = obs.trim(),
                unidade = unidade, doseQtd = doseQtd.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                estoque = estoque.toIntOrNull(), cor = cor, ativo = ativo,
                repeticao = rep, diasSemana = semana,
                diasMes = mes.split(",").mapNotNull { it.toIntOrNull() }.sorted().joinToString(","),
                intervalo = intervalo,
            ),
        )
        voltar()
    }

    Moldura(
        if (id == 0L) "Novo suplemento" else "Suplemento",
        voltar = { if (alterado) confirmarSaida = true else voltar() },
        acoes = { androidx.compose.material3.FilledTonalButton(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), modifier = Modifier.padding(end = 16.dp).height(40.dp), onClick = salvar, enabled = podeSalvar) { Text("Salvar") } },
    ) {
        CartaoEditor(Modifier, 12) {
            CampoTexto(
                nome, { nome = it }, label = { Text("Nome") }, singleLine = true,
                isError = duplicado,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                supportingText = { if (duplicado) Text("Esse suplemento já existe") },
                modifier = Modifier.fillMaxWidth(),
            )
            var menuUnidade by remember { mutableStateOf(false) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    doseQtd, { doseQtd = it.filter(Char::isDigit).take(4) },
                    label = { Text("Dose") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                ExposedDropdownMenuBox(
                    expanded = menuUnidade, onExpandedChange = { menuUnidade = it },
                    modifier = Modifier.weight(1.4f),
                ) {
                    CampoTexto(
                        unidade, {}, readOnly = true, singleLine = true,
                        label = { Text("Unidade") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuUnidade) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = menuUnidade, onDismissRequest = { menuUnidade = false }) {
                        listOf("comprimido", "cápsula", "g", "ml", "gotas", "dose").forEach { u ->
                            DropdownMenuItem(text = { Text(u) }, onClick = { unidade = u; menuUnidade = false })
                        }
                    }
                }
            }
            CampoTexto(
                estoque, { estoque = it.filter(Char::isDigit).take(6) },
                label = { Text("Estoque") }, singleLine = true,
                suffix = { Text(unidade) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            CampoTexto(
                obs, { obs = it }, label = { Text("Observação") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        Rotulo("Cor")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Paleta.forEach { c ->
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(c.cor()).clickable { cor = c },
                    contentAlignment = Alignment.Center,
                ) {
                    if (c == cor) Icon(Icons.Rounded.Check, null, tint = Color.White)
                }
            }
        }
        Rotulo("Frequência")
        SeletorRepeticao(
            rep, { rep = it }, semana, { semana = it }, mes, { mes = it }, intervalo, { intervalo = it },
        )
        CartaoEditor {
            LinhaInterruptor("Em uso", ativo) { ativo = it }
        }
        if (existente != null) {
            TextButton(onClick = { confirmar = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Apagar", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmarSaida) ConfirmarSaida(ficar = { confirmarSaida = false }, sair = voltar)
    if (confirmar) ConfirmarApagar(
        "O suplemento sai de todos os horários e o histórico dele também é apagado.",
        ok = { vm.apagarSuplemento(id); confirmar = false; voltar() },
        cancelar = { confirmar = false },
    )
}

private val NOMES_DIAS = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

/** Dia / Semana / Mês / Ciclo, com o detalhe de cada um logo abaixo. Usado no horário e no suplemento. */
@Composable
private fun SeletorRepeticao(
    rep: Repeticao, onRep: (Repeticao) -> Unit,
    semana: Int, onSemana: (Int) -> Unit,
    mes: String, onMes: (String) -> Unit,
    intervalo: Int, onIntervalo: (Int) -> Unit,
) {
    val diasMes = mes.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    val opcoes = listOf(Repeticao.DIARIA to "Dia", Repeticao.DIAS_SEMANA to "Semana", Repeticao.DIAS_MES to "Mês", Repeticao.A_CADA to "Ciclo")
    Segmentado(opcoes.map { it.first to it.second }, rep, onRep, emCartao = true)
    when (rep) {
        Repeticao.DIAS_SEMANA -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NOMES_DIAS.forEachIndexed { i, nome ->
                val bit = 1 shl i
                FilterChip(selected = (semana and bit) != 0, onClick = { onSemana(semana xor bit) }, label = { Text(nome) }, colors = corChip())
            }
        }
        Repeticao.DIAS_MES -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..31).forEach { d ->
                val sel = d in diasMes
                Box(
                    Modifier.size(42.dp).clip(CircleShape)
                        .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { onMes((if (sel) diasMes - d else diasMes + d).sorted().joinToString(",")) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$d", style = MaterialTheme.typography.labelLarge, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Repeticao.A_CADA -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A cada", style = MaterialTheme.typography.bodyLarge)
            IconButton(onClick = { onIntervalo((intervalo - 1).coerceAtLeast(2)) }) { Icon(Icons.Rounded.Remove, "Menos") }
            Text("$intervalo", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { onIntervalo((intervalo + 1).coerceAtMost(60)) }) { Icon(Icons.Rounded.Add, "Mais") }
            Text("dias", style = MaterialTheme.typography.bodyLarge)
        }
        Repeticao.DIARIA -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorHorario(vm: AppViewModel, id: Long, voltar: () -> Unit) {
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val todos by vm.suplementos.collectAsStateWithLifecycle()
    val existente = agenda.find { it.horario.id == id }
    if (id != 0L && existente == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val h0 = existente?.horario
    var hora by rememberSaveable { mutableIntStateOf(h0?.hora ?: 8) }
    var minuto by rememberSaveable { mutableIntStateOf(h0?.minuto ?: 0) }
    var rep by rememberSaveable { mutableStateOf(h0?.repeticao ?: Repeticao.DIARIA) }
    var semana by rememberSaveable { mutableIntStateOf(h0?.diasSemana?.takeIf { it != 0 } ?: 0b1111111) }
    var mes by rememberSaveable { mutableStateOf((h0?.dias() ?: listOf(1)).joinToString(",")) }
    var intervalo by rememberSaveable { mutableIntStateOf(h0?.intervalo ?: 2) }
    var falar by rememberSaveable { mutableStateOf(h0?.falar ?: true) }
    var ativo by rememberSaveable { mutableStateOf(h0?.ativo ?: true) }
    var escolhidos by rememberSaveable { mutableStateOf(existente?.itens?.joinToString(",") { it.id.toString() } ?: "") }
    var relogio by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }

    val ids = escolhidos.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    val diasMes = mes.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    val valido = ids.isNotEmpty() &&
        (rep != Repeticao.DIAS_SEMANA || semana != 0) &&
        (rep != Repeticao.DIAS_MES || diasMes.isNotEmpty())

    // Alterações não salvas: voltar pergunta antes de descartar.
    val estadoAtual = listOf(hora, minuto, rep, semana, mes, intervalo, falar, ativo, escolhidos)
    val estadoInicial = remember { estadoAtual }
    val alterado = estadoAtual != estadoInicial
    var confirmarSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = alterado) { confirmarSaida = true }

    val salvar = {
        val base = h0 ?: Horario(hora = hora, minuto = minuto)
        vm.salvarHorario(
            base.copy(
                hora = hora, minuto = minuto, repeticao = rep,
                diasSemana = semana, diasMes = diasMes.sorted().joinToString(","),
                intervalo = intervalo, falar = falar, ativo = ativo,
            ),
            ids.toList(),
        )
        voltar()
    }

    Moldura(
        if (id == 0L) "Novo horário" else "Horário",
        voltar = { if (alterado) confirmarSaida = true else voltar() },
        acoes = { androidx.compose.material3.FilledTonalButton(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), modifier = Modifier.padding(end = 16.dp).height(40.dp), onClick = salvar, enabled = valido) { Text("Salvar") } },
    ) {
        Box(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable { relogio = true }.padding(vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "%02d:%02d".format(hora, minuto),
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 52.sp),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        Rotulo("Repetir")
        SeletorRepeticao(
            rep, { rep = it }, semana, { semana = it }, mes, { mes = it }, intervalo, { intervalo = it },
        )

        Rotulo("Suplementos")
        if (todos.isEmpty()) Text("Cadastre suplementos primeiro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            todos.filter { it.ativo || it.id in ids }.forEach { s ->
                FilterChip(
                    selected = s.id in ids,
                    onClick = { escolhidos = (if (s.id in ids) ids - s.id else ids + s.id).joinToString(",") },
                    label = { Text(s.nome) },
                    colors = corChip(),
                    leadingIcon = { Bolinha(s.cor.cor(), 10.dp) },
                )
            }
        }

        CartaoEditor {
            LinhaInterruptor("Falar em voz alta", falar) { falar = it }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaInterruptor("Ativo", ativo) { ativo = it }
        }

        if (existente != null) {
            TextButton(onClick = { confirmar = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Apagar", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (relogio) {
        val estado = rememberTimePickerState(hora, minuto, is24Hour = true)
        CaixaDialogo(
            "Horário", aoFechar = { relogio = false }, textoAcao = "OK",
            aoConfirmar = { hora = estado.hour; minuto = estado.minute; relogio = false },
        ) {
            // Rolável: em tela deitada o seletor é mais alto que a janela.
            Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(estado) }
        }
    }
    if (confirmarSaida) ConfirmarSaida(ficar = { confirmarSaida = false }, sair = voltar)
    if (confirmar) ConfirmarApagar(
        "O horário e o lembrete dele serão removidos.",
        ok = { vm.apagarHorario(id); confirmar = false; voltar() },
        cancelar = { confirmar = false },
    )
}


/** Cartão dos editores: mesmo padrão dos outros (fundo surfaceContainerHigh, cantos 16 dp, sombra 3 dp). */
@Composable
private fun CartaoEditor(modifier: Modifier = Modifier, espaco: Int = 0, conteudo: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(3.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(if (espaco > 0) 16.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(espaco.dp),
            content = conteudo,
        )
    }
}

@Composable
private fun LinhaInterruptor(titulo: String, marcado: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(marcado, aoMudar)
    }
}

/** Campo de texto: cantos de 12 dp, fundo mais escuro que o cartão. */
@Composable
fun CampoTexto(
    valor: String, aoMudar: (String) -> Unit, modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null, singleLine: Boolean = false, minLines: Int = 1,
    readOnly: Boolean = false, isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    supportingText: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    OutlinedTextField(
        valor, aoMudar,
        modifier = modifier, label = label, singleLine = singleLine, minLines = minLines,
        readOnly = readOnly, isError = isError, keyboardOptions = keyboardOptions,
        supportingText = supportingText, suffix = suffix, trailingIcon = trailingIcon, placeholder = placeholder,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedContainerColor = cs.surfaceContainerLowest, unfocusedContainerColor = cs.surfaceContainerLowest,
            unfocusedBorderColor = cs.outlineVariant,
        ),
    )
}
