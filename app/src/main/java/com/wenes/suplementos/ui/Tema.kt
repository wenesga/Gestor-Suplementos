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
enum class CorDestaque { AUTOMATICA, AZUL, VERDE, ROXO, TURQUESA, LARANJA, ROSA }

/** Fundos do tema escuro. */
enum class FundoEscuro(val cor: Color, val nome: String) {
    PRETO(Color(0xFF000000), "Preto"), PETROLEO(Color(0xFF22272B), "Petróleo"), MARINHO(Color(0xFF171A26), "Marinho"),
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

/** Tom forte (botões e seleções com texto branco), igual no claro e no escuro, exceto o Azul. */
private fun forte(c: CorDestaque, escuro: Boolean) = when (c) {
    CorDestaque.AZUL -> if (escuro) Color(0xFF2F6FEB) else Color(0xFF3D7FEF)
    CorDestaque.VERDE -> Color(0xFF0E9F6E)
    CorDestaque.ROXO -> Color(0xFF8E6BD6)
    CorDestaque.TURQUESA -> Color(0xFF1F8F85)
    CorDestaque.LARANJA -> Color(0xFFD9803A)
    CorDestaque.ROSA -> Color(0xFFD9638A)
    CorDestaque.AUTOMATICA -> Color(0xFF3D7FEF)
}

/** Tom claro (texto, links e ícones no escuro). */
private fun claroNoEscuro(c: CorDestaque) = when (c) {
    CorDestaque.AZUL, CorDestaque.AUTOMATICA -> Color(0xFF60A5FA)
    CorDestaque.VERDE -> Color(0xFF4ADE80)
    CorDestaque.ROXO -> Color(0xFFB794F6)
    CorDestaque.TURQUESA -> Color(0xFF4DB6AC)
    CorDestaque.LARANJA -> Color(0xFFF4A261)
    CorDestaque.ROSA -> Color(0xFFFB7185)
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

private fun baseEscura(f: Color) = darkColorScheme().copy(
    background = f, surface = f, surfaceDim = f,
    surfaceContainerLowest = f, surfaceContainerLow = clarear(f, .07f),
    surfaceContainer = clarear(f, .04f), surfaceContainerHigh = clarear(f, .11f),
    surfaceContainerHighest = clarear(f, .15f), surfaceBright = clarear(f, .20f),
    surfaceVariant = clarear(f, .15f), outlineVariant = clarear(f, .15f),
    onBackground = Color(0xFFF2F4F8), onSurface = Color(0xFFF2F4F8), onSurfaceVariant = Color(0xFFC5CAD6),
    outline = Color(0xFF8E9195),
    error = Color(0xFFFF8A80), errorContainer = Color(0xFF5C1F1B),
)

/** Esquema de cores do app (também usado pelo widget). Automática usa o papel de parede no Android 12+. */
fun esquemaDe(cor: CorDestaque, escuro: Boolean, fundo: FundoEscuro = Aparencia.fundo, ctx: Context? = null): ColorScheme {
    val base = if (escuro) baseEscura(fundo.cor) else BaseClara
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
    val f = forte(cor, escuro)
    val t = if (escuro) claroNoEscuro(cor) else f
    return base.copy(
        primary = f, onPrimary = Branco, primaryContainer = f, onPrimaryContainer = Branco,
        secondary = t, onSecondary = if (escuro) Color(0xFF101214) else Branco,
        secondaryContainer = f, onSecondaryContainer = Branco,
        tertiary = t, onTertiary = if (escuro) Color(0xFF101214) else Branco,
        tertiaryContainer = f, onTertiaryContainer = Branco,
        inversePrimary = t,
    )
}

/** Cor da bolinha na escolha do destaque, conforme o modo atual. */
fun amostraDe(cor: CorDestaque, escuro: Boolean): Color = if (escuro) claroNoEscuro(cor) else forte(cor, false)

fun nomeDaCor(cor: CorDestaque) = when (cor) {
    CorDestaque.AUTOMATICA -> "Automática"
    CorDestaque.AZUL -> "Azul"
    CorDestaque.VERDE -> "Verde"
    CorDestaque.ROXO -> "Roxo"
    CorDestaque.TURQUESA -> "Turquesa"
    CorDestaque.LARANJA -> "Laranja"
    CorDestaque.ROSA -> "Rosa"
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
