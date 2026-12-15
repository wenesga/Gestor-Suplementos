package com.wenes.suplementos.ui

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wenes.tema.TemaPadrao
import com.wenes.tema.escuro

// Tema do app: cores, fundos escuros, modo e formas vêm do módulo compartilhado Tema-Padrao (com.wenes.tema).
// Aqui ficam só as escolhas guardadas (Aparencia), o atalho para o widget e a paleta dos suplementos.

typealias TemaApp = com.wenes.tema.ModoTema
typealias CorDestaque = com.wenes.tema.CorDestaque
typealias FundoEscuro = com.wenes.tema.FundoEscuro

/** Lê a cor guardada, aceitando os nomes de antes do módulo do tema. */
fun corDeNome(nome: String?) = CorDestaque.deNome(
    when (nome) { "AZUL", "ACO" -> "AZUL_ACO"; "VERDE" -> "SALVIA"; "LARANJA" -> "MARROM"; null, "" -> "TURQUESA"; else -> nome },
)

/** Escolhas de aparência, guardadas em SharedPreferences e lidas pela tela como estado. */
object Aparencia {
    var tema by mutableStateOf(TemaApp.SISTEMA)
        private set
    var cor by mutableStateOf(CorDestaque.TURQUESA)
        private set
    var fundo by mutableStateOf(FundoEscuro.MARINHO)
        private set
    /** Estilo da cor: Clássico (cheia) ou Material You. */
    var cheia by mutableStateOf(true)
        private set

    private fun p(c: Context) = c.getSharedPreferences("config", Context.MODE_PRIVATE)

    fun carregar(c: Context) {
        tema = TemaApp.entries.firstOrNull { it.name == p(c).getString("tema", "") } ?: TemaApp.SISTEMA
        cor = corDeNome(p(c).getString("cor", ""))
        fundo = FundoEscuro.deNome(p(c).getString("fundo", ""))
        cheia = p(c).getBoolean("cheia", true)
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

    fun definirCheia(c: Context, v: Boolean) {
        cheia = v
        p(c).edit().putBoolean("cheia", v).apply()
    }
}

/** Esquema de cores do app fora da tela (widget). */
fun esquemaDe(ctx: Context, escuro: Boolean): ColorScheme =
    com.wenes.tema.esquemaPadrao(ctx, escuro, Aparencia.cor, Aparencia.cheia, Aparencia.fundo)

/** O tema está escuro agora? (Escuro, ou Sistema com o sistema escuro.) */
@Composable
fun temaEscuro(): Boolean = Aparencia.tema.escuro()

@Composable
fun TemaSuplementos(content: @Composable () -> Unit) {
    TemaPadrao(modo = Aparencia.tema, cor = Aparencia.cor, cheia = Aparencia.cheia, fundo = Aparencia.fundo, content = content)
}

/** Cores disponíveis para identificar cada suplemento. */
val Paleta: List<Int> = listOf(
    0xFF009B5B, 0xFF1FA8D6, 0xFF004AE1, 0xFF8E5CF2,
    0xFFD24FB0, 0xFFE85D3A, 0xFFE19800, 0xFFF5C400,
    0xFF7BA428, 0xFF14B8A6, 0xFF64748B, 0xFFB45F3C,
).map { it.toInt() }
