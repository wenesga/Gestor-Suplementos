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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Tema do app: segue o sistema ou fica fixo. */
enum class TemaApp { SISTEMA, CLARO, ESCURO }

/** A ordem aqui é a ordem na tela de Ajustes (duas linhas de cinco). */
enum class CorDestaque { AZUL, TURQUESA, VERDE, LARANJA, VERMELHO, ROSA, ROXO, INDIGO, MARROM, CINZA }

/** Escolhas de aparência, guardadas em SharedPreferences e lidas pela tela como estado. */
object Aparencia {
    var tema by mutableStateOf(TemaApp.SISTEMA)
        private set
    var cor by mutableStateOf(CorDestaque.TURQUESA)
        private set

    private fun p(c: Context) = c.getSharedPreferences("config", Context.MODE_PRIVATE)

    fun carregar(c: Context) {
        tema = runCatching { TemaApp.valueOf(p(c).getString("tema", "") ?: "") }.getOrDefault(TemaApp.SISTEMA)
        cor = runCatching { CorDestaque.valueOf(p(c).getString("cor", "") ?: "") }.getOrDefault(CorDestaque.TURQUESA)
    }

    fun definirTema(c: Context, t: TemaApp) {
        tema = t
        p(c).edit().putString("tema", t.name).apply()
    }

    fun definirCor(c: Context, nova: CorDestaque) {
        cor = nova
        p(c).edit().putString("cor", nova.name).apply()
    }
}

// Mesmo visual do Lê Pra Mim: base neutra no claro, azul-marinho no escuro, destaque à escolha.
private val BaseClara = lightColorScheme().copy(
    background = Color(0xFFF1F3F4), onBackground = Color(0xFF1B1C1E),
    surface = Color(0xFFF1F3F4), onSurface = Color(0xFF1B1C1E),
    surfaceVariant = Color(0xFFE1E3E6), onSurfaceVariant = Color(0xFF44474A),
    outline = Color(0xFF75777B), outlineVariant = Color(0xFFC5C7CA),
    surfaceDim = Color(0xFFD9DADD), surfaceBright = Color(0xFFF8F9FA),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF7F8F9),
    surfaceContainer = Color(0xFFECEDEF), surfaceContainerHigh = Color(0xFFE6E7EA),
    surfaceContainerHighest = Color(0xFFE0E2E4),
    secondary = Color(0xFF5E6168), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E5E8), onSecondaryContainer = Color(0xFF1B1C1E),
    error = Color(0xFFC0463C), errorContainer = Color(0xFFFADAD6),
)

private val BaseEscura = darkColorScheme().copy(
    background = Color(0xFF171A26), surface = Color(0xFF171A26), surfaceDim = Color(0xFF171A26),
    surfaceContainerLowest = Color(0xFF12141D), surfaceContainerLow = Color(0xFF252A39),
    surfaceContainer = Color(0xFF1F2330), surfaceContainerHigh = Color(0xFF2E3447),
    surfaceContainerHighest = Color(0xFF3A4155), surfaceBright = Color(0xFF444C62),
    surfaceVariant = Color(0xFF3A4155), outlineVariant = Color(0xFF3A4155),
    secondary = Color(0xFFC4C6CA), onSecondary = Color(0xFF2D3033),
    secondaryContainer = Color(0xFF3A4155), onSecondaryContainer = Color(0xFFF2F4F8),
    onBackground = Color(0xFFF2F4F8), onSurface = Color(0xFFF2F4F8), onSurfaceVariant = Color(0xFFC5CAD6),
    outline = Color(0xFF8E9195),
    error = Color(0xFFFF8A80), errorContainer = Color(0xFF5C1F1B),
)

private class Destaque(
    val primaria: Color, val naPrimaria: Color,
    val conteiner: Color, val noConteiner: Color,
    val terciaria: Color, val naTerciaria: Color,
    val terciarioConteiner: Color, val noTerciarioConteiner: Color,
    val inversa: Color,
)

private fun ColorScheme.com(d: Destaque) = copy(
    primary = d.primaria, onPrimary = d.naPrimaria,
    primaryContainer = d.conteiner, onPrimaryContainer = d.noConteiner,
    tertiary = d.terciaria, onTertiary = d.naTerciaria,
    tertiaryContainer = d.terciarioConteiner, onTertiaryContainer = d.noTerciarioConteiner,
    inversePrimary = d.inversa,
)

private val Branco = Color.White

private val AzulClaro = BaseClara.com(Destaque(
    Color(0xFF4C7FD8), Branco, Color(0xFFD6E4FF), Color(0xFF0B2A5C),
    Color(0xFF0061A4), Branco, Color(0xFFCFE5FF), Color(0xFF001D36), Color(0xFF8AB4F8),
))
private val AzulEscuro = BaseEscura.com(Destaque(
    Color(0xFF3D7FEF), Branco, Color(0xFF1A5BC4), Color(0xFFE0EBFF),
    Color(0xFF9CCAFF), Color(0xFF003258), Color(0xFF1F5D96), Color(0xFFD5E8FF), Color(0xFF0B57D0),
))

private val TurquesaClaro = BaseClara.com(Destaque(
    Color(0xFF3A98B3), Branco, Color(0xFFCFEFF7), Color(0xFF062C38),
    Color(0xFF00687F), Branco, Color(0xFFBDEEFA), Color(0xFF001F28), Color(0xFF7FD0E6),
))
private val TurquesaEscuro = BaseEscura.com(Destaque(
    Color(0xFF2AA6C0), Branco, Color(0xFF0F6B80), Color(0xFFC4F1FF),
    Color(0xFF8EDCF0), Color(0xFF00343F), Color(0xFF0B5565), Color(0xFFC4F1FF), Color(0xFF00789A),
))

private val LaranjaClaro = BaseClara.com(Destaque(
    Color(0xFFC58A4F), Branco, Color(0xFFFBE2C6), Color(0xFF3A2005),
    Color(0xFF9A4A00), Branco, Color(0xFFFFDBC2), Color(0xFF311300), Color(0xFFFFA654),
))
private val LaranjaEscuro = BaseEscura.com(Destaque(
    Color(0xFFD08A45), Branco, Color(0xFF94601F), Color(0xFFFFE6CF),
    Color(0xFFFFC27A), Color(0xFF4A2800), Color(0xFF8A4F00), Color(0xFFFFE2C2), Color(0xFFB45309),
))

private val VermelhoClaro = BaseClara.com(Destaque(
    Color(0xFFC86A63), Branco, Color(0xFFFADAD6), Color(0xFF4A1511),
    Color(0xFF9C4336), Branco, Color(0xFFFFDAD4), Color(0xFF3B0906), Color(0xFFFFB4A8),
))
private val VermelhoEscuro = BaseEscura.com(Destaque(
    Color(0xFFD0645A), Branco, Color(0xFF9A3C34), Color(0xFFFFDAD4),
    Color(0xFFFFB4A8), Color(0xFF561E17), Color(0xFF8C3A2F), Color(0xFFFFDAD4), Color(0xFFC8372B),
))

private val VerdeClaro = BaseClara.com(Destaque(
    Color(0xFF6A9E4D), Branco, Color(0xFFDDF0CE), Color(0xFF14290A),
    Color(0xFF5E6B00), Branco, Color(0xFFE6F57A), Color(0xFF1B2100), Color(0xFF8FD36A),
))
private val VerdeEscuro = BaseEscura.com(Destaque(
    Color(0xFF6FAE4A), Branco, Color(0xFF3F7226), Color(0xFFE0FFCB),
    Color(0xFFD4E97A), Color(0xFF2A3800), Color(0xFF4A5F10), Color(0xFFEEFFB0), Color(0xFF4C8A2B),
))

private val RosaClaro = BaseClara.com(Destaque(
    Color(0xFFD0679A), Branco, Color(0xFFFFD9E6), Color(0xFF4A1130),
    Color(0xFFA1366B), Branco, Color(0xFFFFD8E8), Color(0xFF3A0B24), Color(0xFFFFB0CF),
))
private val RosaEscuro = BaseEscura.com(Destaque(
    Color(0xFFD6679A), Branco, Color(0xFF9A3A6B), Color(0xFFFFD9E6),
    Color(0xFFFFB0CF), Color(0xFF5B1138), Color(0xFF7B2A55), Color(0xFFFFD9E6), Color(0xFFC23A7A),
))

private val RoxoClaro = BaseClara.com(Destaque(
    Color(0xFF8E6BD6), Branco, Color(0xFFEADDFF), Color(0xFF2B0F63),
    Color(0xFF6D3FBF), Branco, Color(0xFFE6DAFF), Color(0xFF22005D), Color(0xFFCFB6FF),
))
private val RoxoEscuro = BaseEscura.com(Destaque(
    Color(0xFF8B63E0), Branco, Color(0xFF5B3BA8), Color(0xFFEADDFF),
    Color(0xFFD0BCFF), Color(0xFF381E72), Color(0xFF4F378B), Color(0xFFEADDFF), Color(0xFF6F43D0),
))

private val IndigoClaro = BaseClara.com(Destaque(
    Color(0xFF5C6BC0), Branco, Color(0xFFDDE1FF), Color(0xFF0F1B5C),
    Color(0xFF3F51B5), Branco, Color(0xFFDCE0FF), Color(0xFF0B1450), Color(0xFFB5BEFF),
))
private val IndigoEscuro = BaseEscura.com(Destaque(
    Color(0xFF6C7BD8), Branco, Color(0xFF3F4EA6), Color(0xFFDDE1FF),
    Color(0xFFB5BEFF), Color(0xFF1B2570), Color(0xFF343F8C), Color(0xFFDDE1FF), Color(0xFF4A5BC9),
))

private val MarromClaro = BaseClara.com(Destaque(
    Color(0xFF9A7458), Branco, Color(0xFFF3E0D2), Color(0xFF35200F),
    Color(0xFF7A5230), Branco, Color(0xFFF0DDCB), Color(0xFF2A1708), Color(0xFFD9B79A),
))
private val MarromEscuro = BaseEscura.com(Destaque(
    Color(0xFFB08463), Branco, Color(0xFF77523A), Color(0xFFF3E0D2),
    Color(0xFFE0BE9F), Color(0xFF3E2410), Color(0xFF5C3D28), Color(0xFFF3E0D2), Color(0xFF8C5E3C),
))

private val CinzaClaro = BaseClara.com(Destaque(
    Color(0xFF5F6368), Branco, Color(0xFFDADCE0), Color(0xFF1B1C1E),
    Color(0xFF5F6368), Branco, Color(0xFFE8EAED), Color(0xFF1B1C1E), Color(0xFFDADCE0),
))
private val CinzaEscuro = BaseEscura.com(Destaque(
    Color(0xFFE3E5E8), Color(0xFF2D3033), Color(0xFF5F6368), Color(0xFFF1F3F4),
    Color(0xFFBDC1C6), Color(0xFF2D3033), Color(0xFF4A4E52), Color(0xFFE8EAED), Color(0xFF3C4043),
))

/** Esquema de cores do app para a cor de destaque escolhida (também usado pelo widget). */
fun esquemaDe(cor: CorDestaque, escuro: Boolean): ColorScheme = when (cor) {
    CorDestaque.AZUL -> if (escuro) AzulEscuro else AzulClaro
    CorDestaque.TURQUESA -> if (escuro) TurquesaEscuro else TurquesaClaro
    CorDestaque.LARANJA -> if (escuro) LaranjaEscuro else LaranjaClaro
    CorDestaque.VERMELHO -> if (escuro) VermelhoEscuro else VermelhoClaro
    CorDestaque.VERDE -> if (escuro) VerdeEscuro else VerdeClaro
    CorDestaque.ROSA -> if (escuro) RosaEscuro else RosaClaro
    CorDestaque.ROXO -> if (escuro) RoxoEscuro else RoxoClaro
    CorDestaque.INDIGO -> if (escuro) IndigoEscuro else IndigoClaro
    CorDestaque.MARROM -> if (escuro) MarromEscuro else MarromClaro
    CorDestaque.CINZA -> if (escuro) CinzaEscuro else CinzaClaro
}

/** Cor da bolinha na escolha do destaque. */
fun amostraDe(cor: CorDestaque): Color = when (cor) {
    CorDestaque.AZUL -> Color(0xFF3D7FEF)
    CorDestaque.TURQUESA -> Color(0xFF2AA6C0)
    CorDestaque.LARANJA -> Color(0xFFD08A45)
    CorDestaque.VERMELHO -> Color(0xFFD0645A)
    CorDestaque.VERDE -> Color(0xFF6FAE4A)
    CorDestaque.ROSA -> Color(0xFFD6679A)
    CorDestaque.ROXO -> Color(0xFF8B63E0)
    CorDestaque.INDIGO -> Color(0xFF6C7BD8)
    CorDestaque.MARROM -> Color(0xFFB08463)
    CorDestaque.CINZA -> Color(0xFFBDC1C6)
}

fun nomeDaCor(cor: CorDestaque) = when (cor) {
    CorDestaque.AZUL -> "Azul"
    CorDestaque.TURQUESA -> "Turquesa"
    CorDestaque.LARANJA -> "Laranja"
    CorDestaque.VERMELHO -> "Vermelho"
    CorDestaque.VERDE -> "Verde"
    CorDestaque.ROSA -> "Rosa"
    CorDestaque.ROXO -> "Roxo"
    CorDestaque.INDIGO -> "Índigo"
    CorDestaque.MARROM -> "Marrom"
    CorDestaque.CINZA -> "Cinza"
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
    val escuro = when (Aparencia.tema) {
        TemaApp.SISTEMA -> isSystemInDarkTheme()
        TemaApp.CLARO -> false
        TemaApp.ESCURO -> true
    }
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
        colorScheme = esquemaDe(Aparencia.cor, escuro),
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
