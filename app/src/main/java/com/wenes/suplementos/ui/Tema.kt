package com.wenes.suplementos.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Tema do app: segue o sistema ou fica fixo. */
enum class TemaApp { SISTEMA, CLARO, ESCURO }

/** Ordem igual ao Organizador Pro: Automática (Android 12+) primeiro. */
enum class CorDestaque { AUTOMATICA, AZUL, ACO, VERDE, TURQUESA, LARANJA, CINZA }

/** Fundos do tema escuro. */
enum class FundoEscuro(val cor: Color, val nome: String, val cartao: Color? = null) {
    PRETO(Color(0xFF000000), "Preto"), ARDOSIA(Color(0xFF303642), "Ardósia", Color(0xFF3D4552)),
    MARINHO(Color(0xFF171A26), "Marinho"),
    VINHO(Color(0xFF1A1113), "Vinho"), GRAFITE(Color(0xFF121416), "Grafite"), VERDE(Color(0xFF0B1512), "Verde"),
    ROXO(Color(0xFF14101D), "Roxo"),
}

/** Escolhas de aparência, guardadas em SharedPreferences e lidas pela tela como estado. */
object Aparencia {
    var tema by mutableStateOf(TemaApp.SISTEMA)
        private set
    var cor by mutableStateOf(CorDestaque.TURQUESA)
        private set
    var fundo by mutableStateOf(FundoEscuro.MARINHO)
        private set

    private fun p(c: Context) = c.getSharedPreferences("config", Context.MODE_PRIVATE)

    fun carregar(c: Context) {
        tema = runCatching { TemaApp.valueOf(p(c).getString("tema", "") ?: "") }.getOrDefault(TemaApp.SISTEMA)
        cor = runCatching { CorDestaque.valueOf(p(c).getString("cor", "") ?: "") }.getOrDefault(CorDestaque.TURQUESA)
        fundo = runCatching { FundoEscuro.valueOf(p(c).getString("fundo", "") ?: "") }.getOrDefault(FundoEscuro.MARINHO)
    }

    fun definirTema(c: Context, t: TemaApp) {
        tema = t
        p(c).edit().putString("tema", t.name).apply()
    }

    fun definirCor(c: Context, nova: CorDestaque) {
        cor = nova
        p(c).edit().putString("cor", nova.name).apply()
    }

    fun definirFundo(c: Context, novo: FundoEscuro) {
        fundo = novo
        p(c).edit().putString("fundo", novo.name).apply()
    }
}

private val Branco = Color.White

/** Par de cada destaque por tema: botão (primary), suave (primaryContainer) e o texto de cada um. */
private class Par(val botao: Long, val suave: Long, val textoBotao: Long, val textoSuave: Long)

private fun par(c: CorDestaque, escuro: Boolean): Par = when (c) {
    CorDestaque.AZUL, CorDestaque.AUTOMATICA ->
        if (escuro) Par(0xFF9DC0F1, 0xFF243D60, 0xFF0C1C31, 0xFFD6E3F5) else Par(0xFF1D56A5, 0xFFD1E2FA, 0xFFFFFFFF, 0xFF0B203D)
    CorDestaque.ACO ->
        if (escuro) Par(0xFFB0C8DD, 0xFF344351, 0xFF0C2031, 0xFFD6E7F5) else Par(0xFF3F6383, 0xFFDEE6ED, 0xFFFFFFFF, 0xFF0B253D)
    CorDestaque.VERDE ->
        if (escuro) Par(0xFF80C6B1, 0xFF283E37, 0xFF0C3126, 0xFFD6F5EC) else Par(0xFF257E5E, 0xFFE0F0EA, 0xFFFFFFFF, 0xFF0B3D2A)
    CorDestaque.TURQUESA ->
        if (escuro) Par(0xFF81CFC9, 0xFF2A4644, 0xFF0C312E, 0xFFD6F5F2) else Par(0xFF2D7670, 0xFFDCEAE9, 0xFFFFFFFF, 0xFF0B3D39)
    CorDestaque.LARANJA ->
        if (escuro) Par(0xFFF1C09D, 0xFF603D24, 0xFF311C0C, 0xFFF5E3D6) else Par(0xFF946E4C, 0xFFF0EAE5, 0xFFFFFFFF, 0xFF3D220B)
    CorDestaque.CINZA ->
        if (escuro) Par(0xFFC2C5CB, 0xFF3D4148, 0xFF0C1831, 0xFFD6E0F5) else Par(0xFF50545E, 0xFFE3E5E8, 0xFFFFFFFF, 0xFF0B1B3D)
}

private fun clarear(base: Color, f: Float) = androidx.compose.ui.graphics.lerp(base, Color.White, f)

private val BaseClara = lightColorScheme().copy(
    background = Color(0xFFF1F3F4), onBackground = Color(0xFF1B1C1E),
    surface = Color(0xFFF1F3F4), onSurface = Color(0xFF1B1C1E),
    surfaceVariant = Color(0xFFE1E3E6), onSurfaceVariant = Color(0xFF44474A),
    outline = Color(0xFF75777B), outlineVariant = Color(0xFFC5C7CA),
    surfaceDim = Color(0xFFD9DADD), surfaceBright = Color(0xFFF8F9FA),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF7F8F9),
    surfaceContainer = Color(0xFFECEDEF), surfaceContainerHigh = Color(0xFFE6E7EA),
    surfaceContainerHighest = Color(0xFFE0E2E4),
    error = Color(0xFFC0463C), errorContainer = Color(0xFFFADAD6),
)

private fun baseEscura(f: Color, cartao: Color? = null): ColorScheme {
    // Com cor de cartão própria (Ardósia), os níveis seguem a mesma escala, mas em direção a ela.
    fun nivel(x: Float) = if (cartao != null) androidx.compose.ui.graphics.lerp(f, cartao, x / .11f) else clarear(f, x)
    return darkColorScheme().copy(
        background = f, surface = f, surfaceDim = f,
        surfaceContainerLowest = f, surfaceContainerLow = nivel(.07f),
        surfaceContainer = nivel(.04f), surfaceContainerHigh = nivel(.11f),
        surfaceContainerHighest = nivel(.15f), surfaceBright = nivel(.20f),
        surfaceVariant = nivel(.15f), outlineVariant = nivel(.15f),
        onBackground = Color(0xFFF2F4F8), onSurface = Color(0xFFF2F4F8), onSurfaceVariant = Color(0xFFC5CAD6),
        outline = Color(0xFF8E9195),
        error = Color(0xFFFF8A80), errorContainer = Color(0xFF5C1F1B),
    )
}

/** Esquema de cores do app (também usado pelo widget). Automática usa o papel de parede no Android 12+. */
fun esquemaDe(cor: CorDestaque, escuro: Boolean, fundo: FundoEscuro = Aparencia.fundo, ctx: Context? = null): ColorScheme {
    val base = if (escuro) baseEscura(fundo.cor, fundo.cartao) else BaseClara
    if (cor == CorDestaque.AUTOMATICA && ctx != null && Build.VERSION.SDK_INT >= 31) {
        val d = if (escuro) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        return if (escuro) d.copy(
            background = base.background, surface = base.surface, surfaceDim = base.surfaceDim,
            surfaceContainerLowest = base.surfaceContainerLowest, surfaceContainerLow = base.surfaceContainerLow,
            surfaceContainer = base.surfaceContainer, surfaceContainerHigh = base.surfaceContainerHigh,
            surfaceContainerHighest = base.surfaceContainerHighest, surfaceBright = base.surfaceBright,
            surfaceVariant = base.surfaceVariant, outlineVariant = base.outlineVariant,
        ) else d
    }
    val q = par(cor, escuro)
    val botao = Color(q.botao); val suave = Color(q.suave)
    val txBotao = Color(q.textoBotao); val txSuave = Color(q.textoSuave)
    return base.copy(
        primary = botao, onPrimary = txBotao, primaryContainer = suave, onPrimaryContainer = txSuave,
        secondary = botao, onSecondary = txBotao, secondaryContainer = suave, onSecondaryContainer = txSuave,
        tertiary = botao, onTertiary = txBotao, tertiaryContainer = suave, onTertiaryContainer = txSuave,
        inversePrimary = botao,
    )
}

/** Cor da bolinha na escolha do destaque, conforme o modo atual. */
fun amostraDe(cor: CorDestaque, escuro: Boolean): Color = Color(par(cor, escuro).botao)

fun nomeDaCor(cor: CorDestaque) = when (cor) {
    CorDestaque.AUTOMATICA -> "Automática"
    CorDestaque.AZUL -> "Azul"
    CorDestaque.VERDE -> "Verde"
    CorDestaque.ACO -> "Azul-aço"
    CorDestaque.TURQUESA -> "Turquesa"
    CorDestaque.LARANJA -> "Laranja"
    CorDestaque.CINZA -> "Cinza"
}

/** O tema está escuro agora? (Escuro, ou Sistema com o sistema escuro.) */
@Composable
fun temaEscuro(): Boolean = when (Aparencia.tema) {
    TemaApp.SISTEMA -> isSystemInDarkTheme()
    TemaApp.CLARO -> false
    TemaApp.ESCURO -> true
}

private val base = Typography()

// Fonte padrão do Material, em peso normal, como no Organizador Pro: mais leve, só Medium nos destaques.
private val Tipografia = base

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TemaSuplementos(content: @Composable () -> Unit) {
    val escuro = temaEscuro()
    val ctx = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        (view.context as? Activity)?.window?.let { janela ->
            WindowCompat.getInsetsController(janela, view).apply {
                isAppearanceLightStatusBars = !escuro
                isAppearanceLightNavigationBars = !escuro
            }
        }
    }
    MaterialTheme(
        colorScheme = esquemaDe(Aparencia.cor, escuro, Aparencia.fundo, ctx),
        typography = Tipografia,
        shapes = Formas,
        content = content,
    )
}

/** Cores disponíveis para identificar cada suplemento. */
val Paleta: List<Int> = listOf(
    0xFF009B5B, 0xFF1FA8D6, 0xFF004AE1, 0xFF8E5CF2,
    0xFFD24FB0, 0xFFE85D3A, 0xFFE19800, 0xFFF5C400,
    0xFF7BA428, 0xFF14B8A6, 0xFF64748B, 0xFFB45F3C,
).map { it.toInt() }
