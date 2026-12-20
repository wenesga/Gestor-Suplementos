package com.wenes.suplementos.ui

import com.wenes.tema.relevoBotao
import com.wenes.tema.CartaoPadrao
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Int.cor() = Color(this)

@Composable
fun Bolinha(cor: Color, tamanho: Dp = 12.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(tamanho).clip(CircleShape).background(cor))
}

/** Botão redondo de marcar dose: vazio quando pendente, preenchido com a cor do suplemento quando tomado. */
@Composable
fun Marca(tomado: Boolean, cor: Color, onClick: () -> Unit) {
    val fundo by animateColorAsState(if (tomado) cor else Color.Transparent, label = "marca")
    val borda by animateColorAsState(if (tomado) cor else MaterialTheme.colorScheme.outline, label = "borda")
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(fundo)
            .border(BorderStroke(2.dp, borda), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (tomado) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

/** Seletor de uma opção: faixa neutra, e a escolhida preenchida com a cor de destaque. */
@Composable
fun <T> Segmentado(
    opcoes: List<Pair<T, String>>,
    selecionado: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    emCartao: Boolean = false,
) {
    if (emCartao) {
        // Fora de um cartão a faixa some contra o fundo da tela: vai num cartão próprio, com 16 dp em volta.
        CartaoPadrao(modifier.fillMaxWidth()) { Segmentado(opcoes, selecionado, onSelect, Modifier.padding(16.dp)) }
        return
    }
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(cs.surfaceContainerLowest)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        opcoes.forEach { (valor, nome) ->
            val sel = valor == selecionado
            val fundo by animateColorAsState(if (sel) cs.primary else Color.Transparent, label = "segmento")
            Box(
                Modifier.weight(1f)
                    .relevoBotao(MaterialTheme.shapes.small, sel)
                    .clip(MaterialTheme.shapes.small)
                    .background(fundo)
                    .clickable { onSelect(valor) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    nome, maxLines = 1, softWrap = false,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (sel) cs.onPrimary else cs.onSurfaceVariant,
                )
            }
        }
    }
}

/** Cores dos botões de opção marcados: cor de destaque, como o selo "Concluído". */
@Composable
fun corChip() = androidx.compose.material3.FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
)

/**
 * Estrutura de cada aba: barra com o título grande que encolhe ao rolar e fica fixa no topo
 * (como no Ciclo Treino), botão de ação opcional e conteúdo abaixo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbaScaffold(
    titulo: String,
    icone: Boolean = false,
    estadoBarra: TopAppBarState = rememberTopAppBarState(),
    acoes: @Composable RowScope.() -> Unit = {},
    fab: @Composable () -> Unit = {},
    conteudo: @Composable (PaddingValues) -> Unit,
) {
    val fundo = MaterialTheme.colorScheme.background
    val rolagem = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(estadoBarra)
    Scaffold(
        modifier = Modifier.nestedScroll(rolagem.nestedScrollConnection),
        containerColor = fundo,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeTopAppBar(
                title = {
                    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icone) {
                            Box(
                                Modifier.size(32.dp)
                                    .shadow(3.dp, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                    .background(androidx.compose.ui.res.colorResource(com.wenes.suplementos.R.color.icone_fundo)),
                            ) {
                                androidx.compose.foundation.Image(
                                    androidx.compose.ui.res.painterResource(com.wenes.suplementos.R.drawable.ic_launcher_foreground),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().padding(3.dp),
                                )
                            }
                            androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
                        }
                        Text(titulo)
                    }
                },
                actions = acoes,
                expandedHeight = 112.dp,
                scrollBehavior = rolagem,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = fundo,
                    scrolledContainerColor = fundo,
                ),
            )
        },
        floatingActionButton = fab,
        content = conteudo,
    )
}

/**
 * Lista de cartões que se adapta à largura: uma coluna no celular e mais colunas no tablet, cada cartão com
 * pelo menos 280 dp. Itens que devem ocupar a linha toda usam span = StaggeredGridItemSpan.FullLine.
 */
@Composable
fun GradeAdaptativa(
    estado: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues,
    espaco: Dp,
    conteudo: LazyStaggeredGridScope.() -> Unit,
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(280.dp),
        state = estado,
        contentPadding = contentPadding,
        verticalItemSpacing = espaco,
        horizontalArrangement = Arrangement.spacedBy(espaco),
        content = conteudo,
    )
}

/**
 * Margem lateral que mantém o conteúdo com no máximo [maximo] de largura, centralizado, em tela larga.
 * No celular é a própria margem mínima.
 */
@Composable
fun margemCentral(minimo: Dp = 16.dp, maximo: Dp = 640.dp): Dp {
    val largura = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    return maxOf(minimo, (largura - maximo) / 2)
}

/** Texto pequeno logo abaixo da barra, no lugar do antigo subtítulo. */
@Composable
fun Subtitulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
fun Titulo(texto: String, subtitulo: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp)) {
        Text(texto, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        if (subtitulo != null) {
            Spacer(Modifier.height(2.dp))
            Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Selo(texto: String, fundo: Color, conteudo: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(MaterialTheme.shapes.small).background(fundo).padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.labelMedium, color = conteudo, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun Vazio(titulo: String, texto: String) {
    Column(
        Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(titulo, style = MaterialTheme.typography.titleLarge)
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Botão secundário (tom suave); com [principal], a cor cheia do botão principal (Exportar, Salvar). Secundário: cantos de 8 dp e, no escuro, borda fina para não sumir no cartão. */
@Composable
fun BotaoSuave(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    principal: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    // Sem a folga de toque do Material o botão ocupa só o que desenha, e o relevo coincide com ele.
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp,
    ) {
        androidx.compose.material3.FilledTonalButton(
            onClick = onClick, enabled = enabled,
            modifier = modifier.relevoBotao(androidx.compose.foundation.shape.RoundedCornerShape(8.dp), enabled),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            border = if (!principal && temaEscuro()) BorderStroke(1.dp, cs.onPrimaryContainer.copy(alpha = .35f)) else null,
            // Tom suave do destaque: é o que muda entre Clássico e Material You (o secondaryContainer não muda).
            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                containerColor = if (principal) cs.primary else cs.primaryContainer,
                contentColor = if (principal) cs.onPrimary else cs.onPrimaryContainer,
            ),
            content = content,
        )
    }
}
