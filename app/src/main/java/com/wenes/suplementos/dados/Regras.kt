package com.wenes.suplementos.dados

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale.forLanguageTag("pt-BR")

/** Regra de repetição, usada tanto pelo horário quanto pelo suplemento. */
interface Regra {
    val repeticao: Repeticao
    /** Bit 0 = segunda ... bit 6 = domingo. */
    val diasSemana: Int
    /** Dias do mês separados por vírgula, como "5,10,15". */
    val diasMes: String
    val intervalo: Int
    /** Primeiro dia em que a regra vale (epochDay). */
    val inicio: Long
}

fun Regra.dias(): List<Int> =
    diasMes.split(",").mapNotNull { it.trim().toIntOrNull() }.sorted()

fun Regra.vale(d: LocalDate): Boolean {
    if (d.toEpochDay() < inicio) return false
    return when (repeticao) {
        Repeticao.DIARIA -> true
        Repeticao.DIAS_SEMANA -> (diasSemana and (1 shl (d.dayOfWeek.value - 1))) != 0
        Repeticao.DIAS_MES -> d.dayOfMonth in dias()
        Repeticao.A_CADA -> (d.toEpochDay() - inicio) % intervalo.coerceAtLeast(1) == 0L
    }
}

fun Horario.ocorreEm(d: LocalDate): Boolean = ativo && vale(d)

/** O suplemento é tomado neste dia (em uso e dentro da frequência dele). */
fun Suplemento.tomaEm(d: LocalDate): Boolean = ativo && vale(d)

/** Próxima ocorrência estritamente depois de [depois]. */
fun Horario.proxima(depois: LocalDateTime): LocalDateTime? {
    val base = depois.toLocalDate()
    for (i in 0L..400L) {
        val d = base.plusDays(i)
        if (!ocorreEm(d)) continue
        val t = d.atTime(hora, minuto)
        if (t.isAfter(depois)) return t
    }
    return null
}

/** Fração dos dias em que a regra vale (para estimar quanto dura o estoque). */
fun Regra.porDia(): Double = when (repeticao) {
    Repeticao.DIARIA -> 1.0
    Repeticao.DIAS_SEMANA -> Integer.bitCount(diasSemana and 0x7F) / 7.0
    Repeticao.DIAS_MES -> dias().size / 30.4
    Repeticao.A_CADA -> 1.0 / intervalo.coerceAtLeast(1)
}

/** "5 g", "2 comprimidos", "1 cápsula". */
fun Suplemento.qtdTexto(n: Int): String = when (unidade) {
    "g", "ml", "gotas" -> "$n $unidade"
    else -> "$n " + unidade + if (n > 1) "s" else ""
}

fun Suplemento.doseTexto(): String = qtdTexto(doseQtd)

/** Pílula de 1 unidade é o comum; a dose só aparece quando traz informação. */
fun Suplemento.mostrarDose(): Boolean = !(doseQtd == 1 && (unidade == "comprimido" || unidade == "cápsula"))

/** Dias que o estoque dura no ritmo atual, ou null sem estoque ou sem horário. */
fun Suplemento.diasDeEstoque(horarios: List<Horario>): Int? {
    val e = estoque ?: return null
    val porDia = horarios.filter { it.ativo }.sumOf { it.porDia() } * porDia() * doseQtd
    return if (porDia <= 0.0) null else (e / porDia).toInt()
}

fun Horario.hhmm(): String = "%02d:%02d".format(hora, minuto)

fun Regra.descricao(): String = when (repeticao) {
    Repeticao.DIARIA -> "Todos os dias"
    Repeticao.DIAS_SEMANA -> {
        val nomes = DayOfWeek.values()
            .filter { (diasSemana and (1 shl (it.value - 1))) != 0 }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, PT).replace(".", "").replaceFirstChar(Char::uppercase) }
        nomes.ifEmpty { "Nenhum dia" }
    }
    Repeticao.DIAS_MES -> "Dias " + dias().joinToString(", ")
    Repeticao.A_CADA -> if (intervalo == 1) "Todos os dias" else "A cada $intervalo dias"
}
