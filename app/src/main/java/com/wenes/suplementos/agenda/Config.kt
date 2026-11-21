package com.wenes.suplementos.agenda

import android.content.Context

/** Ajustes simples, lidos também pelos receivers (por isso SharedPreferences). */
object Config {
    private fun p(c: Context) = c.getSharedPreferences("config", Context.MODE_PRIVATE)

    fun voz(c: Context) = p(c).getBoolean("voz", true)
    fun definirVoz(c: Context, v: Boolean) = p(c).edit().putBoolean("voz", v).apply()

    /** Nome da pessoa, só para o relatório em PDF. */
    fun nome(c: Context): String = p(c).getString("nome", "") ?: ""
    fun definirNome(c: Context, v: String) = p(c).edit().putString("nome", v.trim()).apply()

    /** Último arquivo de backup salvo ou aberto: o seletor do Android abre na pasta dele. */
    fun pastaBackup(c: Context): android.net.Uri? = p(c).getString("pasta_backup", null)?.let(android.net.Uri::parse)
    fun definirPastaBackup(c: Context, uri: android.net.Uri) = p(c).edit().putString("pasta_backup", uri.toString()).apply()

    fun soneca(c: Context) = p(c).getInt("soneca", 10)
    fun definirSoneca(c: Context, minutos: Int) = p(c).edit().putInt("soneca", minutos).apply()
}
