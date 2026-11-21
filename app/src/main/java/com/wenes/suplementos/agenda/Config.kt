package com.wenes.suplementos.agenda

import android.content.Context

/** Ajustes simples, lidos também pelos receivers (por isso SharedPreferences). */
object Config {
    private fun p(c: Context) = c.getSharedPreferences("config", Context.MODE_PRIVATE)

    fun voz(c: Context) = p(c).getBoolean("voz", true)
    fun definirVoz(c: Context, v: Boolean) = p(c).edit().putBoolean("voz", v).apply()

    fun soneca(c: Context) = p(c).getInt("soneca", 10)
    fun definirSoneca(c: Context, minutos: Int) = p(c).edit().putInt("soneca", minutos).apply()
}
