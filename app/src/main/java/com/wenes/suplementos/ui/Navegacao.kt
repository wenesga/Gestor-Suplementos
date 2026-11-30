package com.wenes.suplementos.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class Aba(val nome: String, val icone: ImageVector)

private val Abas = listOf(
    Aba("Hoje", Icons.Rounded.Today),
    Aba("Agenda", Icons.Rounded.CalendarMonth),
    Aba("Suplementos", Icons.Rounded.Medication),
    Aba("Histórico", Icons.Rounded.Insights),
)

@Composable
fun AppSuplementos() {
    val nav = rememberNavController()
    val vm: AppViewModel = viewModel()

    // Tela de segundo nível desliza pela direita; a de baixo recua um quinto. Ao voltar, o inverso. 320 ms.
    val desliza = tween<IntOffset>(320, easing = FastOutSlowInEasing)
    val some = tween<Float>(200)
    NavHost(
        nav, startDestination = "principal",
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = { slideInHorizontally(desliza) { it } + fadeIn(some) },
        exitTransition = { slideOutHorizontally(desliza) { -it / 5 } + fadeOut(some) },
        popEnterTransition = { slideInHorizontally(desliza) { -it / 5 } + fadeIn(some) },
        popExitTransition = { slideOutHorizontally(desliza) { it } + fadeOut(some) },
    ) {
        composable("principal") { Principal(vm, nav) }
        composable("ajustes") { TelaAjustes { nav.popBackStack() } }
        composable("suplemento/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
            EditorSuplemento(vm, it.arguments!!.getLong("id")) { nav.popBackStack() }
        }
        composable("horario/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
            EditorHorario(vm, it.arguments!!.getLong("id")) { nav.popBackStack() }
        }
    }
}

/** As quatro abas ficam num pager: dá para arrastar para o lado ou tocar na barra. */
@Composable
private fun Principal(vm: AppViewModel, nav: NavHostController) {
    val pager = rememberPagerState { Abas.size }
    val escopo = rememberCoroutineScope()
    val listaHoje = rememberLazyStaggeredGridState()
    val barraHoje = rememberTopAppBarState()

    // Volta a Hoje ao estado inicial: lista no topo e barra expandida.
    suspend fun topoHoje() {
        listaHoje.scrollToItem(0)
        barraHoje.heightOffset = 0f
        barraHoje.contentOffset = 0f
    }

    // Aba vizinha: desliza. Aba distante: troca direto, sem mostrar as abas do meio passando.
    fun irPara(i: Int) {
        escopo.launch {
            if (abs(pager.currentPage - i) <= 1) pager.animateScrollToPage(i) else pager.scrollToPage(i)
        }
    }

    // Voltar em outra aba leva à Hoje; só na Hoje sai do app.
    BackHandler(enabled = pager.currentPage != 0) { irPara(0) }

    // Ao sair da Hoje (outra aba, ajustes, editor ou segundo plano), a lista volta ao topo:
    // o cartão principal fica sempre visível quando a pessoa retorna.
    // settledPage: só depois que a troca de aba termina, com a Hoje já fora da tela, sem "pulo" visível.
    LaunchedEffect(pager.settledPage) { if (pager.settledPage != 0) topoHoje() }
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val obs = LifecycleEventObserver { _, e ->
            // Ao voltar (a tela ainda está transparente na animação), não ao sair, para não aparecer o salto.
            if (e == Lifecycle.Event.ON_START) escopo.launch { topoHoje() }
        }
        dono.lifecycle.addObserver(obs)
        onDispose { dono.lifecycle.removeObserver(obs) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Abas.forEachIndexed { i, a ->
                    NavigationBarItem(
                        selected = pager.currentPage == i,
                        onClick = { irPara(i) },
                        icon = { Icon(a.icone, contentDescription = null) },
                        label = { Text(a.nome, maxLines = 1, softWrap = false, fontSize = 11.sp) },
                    )
                }
            }
        },
    ) { p ->
        HorizontalPager(pager, Modifier.padding(p)) { pagina ->
            when (pagina) {
                0 -> TelaHoje(vm, listaHoje, barraHoje, onAjustes = { nav.navigate("ajustes") })
                1 -> TelaAgenda(vm) { nav.navigate("horario/$it") }
                2 -> TelaSuplementos(vm) { nav.navigate("suplemento/$it") }
                else -> TelaHistorico(vm)
            }
        }
    }
}
