package com.wenes.suplementos.pdf

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import com.wenes.suplementos.R
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.wenes.suplementos.ui.DiaHistorico
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class LinhaSuplemento(
    val nome: String,
    val cor: Int,
    /** Texto da dose quando traz informação, como "5 g". */
    val dose: String,
    val tomadas: Int,
    val previstas: Int,
    /** Estoque e duração, como "960 g · 192 dias", ou null sem estoque. */
    val estoque: String?,
) {
    val fracao get() = if (previstas == 0) 0f else tomadas.toFloat() / previstas
}

data class DoseNaoTomada(val data: LocalDate, val hora: String, val nomes: String, val qtd: Int)

data class DadosRelatorio(
    val nome: String,
    val inicio: LocalDate,
    val fim: LocalDate,
    val tomadas: Int,
    val previstas: Int,
    val maiorSequencia: Int,
    val suplementos: List<LinhaSuplemento>,
    val dias: List<DiaHistorico>,
    val naoTomadas: List<DoseNaoTomada>,
)

/**
 * Relatório de uma página A4, desenhado à mão com PdfDocument (texto vetorial, sem imagem colada),
 * no mesmo caminho do Ciclo Treino: gera o arquivo no cache e entrega por FileProvider.
 */
object RelatorioPdf {
    private const val W = 595
    private const val H = 842
    private const val M = 46f

    private const val TINTA = 0xFF1B1C1E.toInt()
    private const val FRACO = 0xFF5E6168.toInt()
    private const val LINHA = 0xFFC5C7CA.toInt()
    private const val LINHA_SUAVE = 0xFFE3E5E8.toInt()
    private const val SUAVE = 0xFFF1F3F4.toInt()
    private const val ACENTO = 0xFF2B7F96.toInt()
    private const val OK = 0xFF2EA66B.toInt()
    private const val PARCIAL = 0xFFF2B01E.toInt()
    private const val NENHUMA = 0xFFD1453B.toInt()

    suspend fun gerar(ctx: Context, d: DadosRelatorio): Uri = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val pagina = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 1).create())
            Desenho(pagina.canvas, d, ctx).desenhar()
            doc.finishPage(pagina)
            val pasta = File(ctx.cacheDir, "compartilhar").apply { mkdirs() }
            val arquivo = File(pasta, "relatorio-suplementos-${d.fim}.pdf")
            arquivo.outputStream().use { doc.writeTo(it) }
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.arquivos", arquivo)
        } finally {
            doc.close()
        }
    }

    private class Desenho(val c: Canvas, val d: DadosRelatorio, val ctxIcone: Context) {
        val pt: Locale = Locale.forLanguageTag("pt-BR")
        val t = TextPaint(Paint.ANTI_ALIAS_FLAG)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val normal: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        val medio: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

        fun txt(
            s: String, x: Float, y: Float, tam: Float, cor: Int,
            fonte: Typeface = normal, alinha: Paint.Align = Paint.Align.LEFT, espaco: Float = 0f,
        ) {
            t.typeface = fonte; t.textSize = tam; t.color = cor; t.textAlign = alinha; t.letterSpacing = espaco
            c.drawText(s, x, y, t)
        }

        fun cabe(s: String, tam: Float, largura: Float, fonte: Typeface = normal): String {
            t.typeface = fonte; t.textSize = tam; t.letterSpacing = 0f
            return TextUtils.ellipsize(s, t, largura, TextUtils.TruncateAt.END).toString()
        }

        fun caixa(l: Float, top: Float, r: Float, b: Float, raio: Float, cor: Int) {
            p.style = Paint.Style.FILL; p.color = cor
            c.drawRoundRect(RectF(l, top, r, b), raio, raio, p)
        }

        fun linha(x1: Float, x2: Float, y: Float, cor: Int, esp: Float = 0.8f) {
            p.style = Paint.Style.STROKE; p.color = cor; p.strokeWidth = esp
            c.drawLine(x1, y, x2, y, p)
            p.style = Paint.Style.FILL
        }

        fun secao(s: String, x: Float, y: Float) =
            txt(s.uppercase(pt), x, y, 10.5f, ACENTO, medio, espaco = 0.06f)

        /** Ícone do app: fundo grafite e o desenho do ícone adaptativo. */
        fun logo(x: Float, y: Float, s: Float) {
            val bmp = BitmapFactory.decodeResource(ctxIcone.resources, R.drawable.ic_launcher_monocromo) ?: return
            val lado = s * 1.695f
            val cx = x + s / 2
            val cy = y + s / 2
            val dest = RectF(cx - lado / 2, cy - lado / 2, cx + lado / 2, cy + lado / 2)
            val b = lado
            fun metade(cor: Int, verde: Boolean) {
                val path = android.graphics.Path().apply {
                    moveTo(cx + b, cy - b); lineTo(cx - b, cy + b)
                    if (verde) lineTo(cx + b, cy + b) else lineTo(cx - b, cy - b)
                    close()
                }
                c.save()
                c.clipPath(path)
                val pb = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                pb.colorFilter = android.graphics.PorterDuffColorFilter(cor, android.graphics.PorterDuff.Mode.SRC_IN)
                c.drawBitmap(bmp, null, dest, pb)
                c.restore()
            }
            metade(0xFF44484F.toInt(), false)
            metade(0xFF33C48F.toInt(), true)
        }

        fun corAdesao(f: Float) = when {
            f >= 0.92f -> OK
            f >= 0.80f -> PARCIAL
            else -> NENHUMA
        }

        fun desenhar() {
            val fmtLongo = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", pt)
            val fmtCurto = DateTimeFormatter.ofPattern("d 'de' MMMM", pt)

            // ---- Cabeçalho ----
            var y = M
            txt("Relatório de suplementos", M, y + 20f, 22f, TINTA)
            if (d.nome.isNotBlank()) txt(cabe(d.nome, 15f, 380f), M, y + 42f, 15f, TINTA)
            val periodo = "Últimos 30 dias · ${d.inicio.format(fmtCurto)} a ${d.fim.format(fmtLongo)}"
            txt(periodo, M, y + (if (d.nome.isNotBlank()) 60f else 42f), 11.5f, FRACO)
            logo(W - M - 56f, y - 2f, 56f)
            y += 82f
            linha(M, M + 48f, y, ACENTO, 2f)

            // ---- Resumo ----
            y += 16f
            val larg = (W - 2 * M - 20f) / 3f
            val pct = if (d.previstas == 0) 0 else Math.round(100f * d.tomadas / d.previstas)
            val kpis = listOf(
                "Doses tomadas" to "${d.tomadas} de ${d.previstas}",
                "Cumprido" to "$pct%",
                "Maior sequência" to if (d.maiorSequencia == 1) "1 dia" else "${d.maiorSequencia} dias",
            )
            kpis.forEachIndexed { i, (rotulo, valor) ->
                val x = M + i * (larg + 10f)
                caixa(x, y, x + larg, y + 52f, 10f, SUAVE)
                txt(rotulo, x + 13f, y + 19f, 10f, FRACO)
                txt(valor, x + 13f, y + 42f, 20f, ACENTO)
            }
            y += 52f + 28f

            // ---- Por suplemento ----
            secao("Por suplemento", M, y)
            y += 24f
            val xDose = M + 210f
            val xBarra = M + 226f
            val larBarra = 78f
            val xPct = M + 312f
            val xDir = W - M - 6f
            txt("Suplemento", M + 6f, y, 10f, FRACO, medio)
            txt("Doses", xDose, y, 10f, FRACO, medio, Paint.Align.RIGHT)
            txt("Adesão", xBarra, y, 10f, FRACO, medio)
            txt("Estoque", xDir, y, 10f, FRACO, medio, Paint.Align.RIGHT)
            linha(M, W - M, y + 6f, LINHA)
            y += 6f
            // Linhas mais baixas quando há muitos suplementos, para a página nunca estourar.
            val reservaFim = 215f
            val disponivel = H - M - 20f - reservaFim - y
            val alturaLinha = (disponivel / d.suplementos.size.coerceAtLeast(1)).coerceIn(17f, 27f)
            d.suplementos.forEach { s ->
                val meio = y + alturaLinha / 2f
                p.style = Paint.Style.FILL; p.color = s.cor
                c.drawCircle(M + 12f, meio, 4.5f, p)
                val nome = if (s.dose.isNotBlank()) "${s.nome} · ${s.dose}" else s.nome
                txt(cabe(nome, 11f, 150f), M + 24f, meio + 4f, 11f, TINTA)
                txt("${s.tomadas}/${s.previstas}", xDose, meio + 4f, 11f, TINTA, medio, Paint.Align.RIGHT)
                caixa(xBarra, meio - 3.5f, xBarra + larBarra, meio + 3.5f, 3.5f, LINHA_SUAVE)
                if (s.fracao > 0f) caixa(xBarra, meio - 3.5f, xBarra + larBarra * s.fracao, meio + 3.5f, 3.5f, corAdesao(s.fracao))
                txt("${Math.round(s.fracao * 100)}%", xPct, meio + 4f, 10.5f, TINTA)
                txt(s.estoque?.let { cabe(it, 10.5f, 130f) } ?: "—", xDir, meio + 4f, 10.5f, TINTA, normal, Paint.Align.RIGHT)
                y += alturaLinha
                linha(M, W - M, y, LINHA_SUAVE, 0.6f)
            }
            y += 26f

            // ---- Calendário (esquerda) e doses não tomadas (direita) ----
            val xCal = M
            val larCal = 232f
            val xLista = M + 254f
            val larLista = W - M - xLista
            secao("Calendário", xCal, y)
            secao("Doses não tomadas", xLista, y)
            var yc = y + 16f
            val gap = 3f
            val cw = (larCal - 6 * gap) / 7f
            val ch = 21f
            listOf("S", "T", "Q", "Q", "S", "S", "D").forEachIndexed { i, l ->
                txt(l, xCal + i * (cw + gap) + cw / 2f, yc + 8f, 9f, FRACO, normal, Paint.Align.CENTER)
            }
            yc += 13f
            val hoje = LocalDate.now()
            val vazios = (d.dias.firstOrNull()?.data?.dayOfWeek?.value ?: 1) - 1
            var col = vazios
            var lin = 0
            d.dias.forEach { dia ->
                val x = xCal + col * (cw + gap)
                val top = yc + lin * (ch + gap)
                val aberto = dia.data == hoje && dia.tomado < dia.esperado
                val fundo = when {
                    dia.esperado == 0 || aberto -> LINHA_SUAVE
                    dia.tomado >= dia.esperado -> OK
                    dia.tomado > 0 -> PARCIAL
                    else -> NENHUMA
                }
                caixa(x, top, x + cw, top + ch, 3f, fundo)
                val corTexto = if (fundo == LINHA_SUAVE) FRACO else 0xFFFFFFFF.toInt()
                txt("${dia.data.dayOfMonth}", x + cw / 2f, top + 14f, 9f, corTexto, medio, Paint.Align.CENTER)
                col++
                if (col == 7) { col = 0; lin++ }
            }
            val linhasCal = if (col == 0) lin else lin + 1
            var yl = yc + linhasCal * (ch + gap) + 10f
            var xl = xCal
            listOf(OK to "Completo", PARCIAL to "Parcial", NENHUMA to "Nenhuma").forEach { (cor, nome) ->
                caixa(xl, yl - 8f, xl + 9f, yl + 1f, 2f, cor)
                txt(nome, xl + 14f, yl, 9.5f, FRACO)
                xl += 14f + 9.5f * nome.length * 0.5f + 16f
            }

            // Lista da direita: as três mais recentes e o resto resumido.
            var yr = y + 16f
            if (d.naoTomadas.isEmpty()) {
                txt("Nenhuma dose esquecida no período.", xLista, yr + 12f, 11f, OK, medio)
            } else {
                val fmt = DateTimeFormatter.ofPattern("dd/MM", pt)
                val ultimas = d.naoTomadas.takeLast(3)
                ultimas.forEach { f ->
                    txt("${f.data.format(fmt)} · ${f.hora}", xLista + 4f, yr + 14f, 10.5f, TINTA, medio)
                    txt(cabe(f.nomes, 10.5f, larLista - 92f), xLista + 88f, yr + 14f, 10.5f, TINTA)
                    yr += 24f
                    linha(xLista, W - M, yr, LINHA_SUAVE, 0.6f)
                }
                val resto = d.naoTomadas.sumOf { it.qtd } - ultimas.sumOf { it.qtd }
                if (resto > 0) {
                    txt(
                        "…e mais $resto " + (if (resto == 1) "dose" else "doses") + " em outros dias.",
                        xLista + 4f, yr + 15f, 10f, FRACO,
                    )
                }
            }

            // ---- Rodapé ----
            val yRodape = H - M
            linha(M, W - M, yRodape - 14f, LINHA)
            val dono = d.nome.ifBlank { "Suplementos" }
            txt("$dono · gerado em ${hoje.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}", M, yRodape, 9.5f, 0xFF75777B.toInt())
            txt("Página 1 de 1", W - M, yRodape, 9.5f, 0xFF75777B.toInt(), normal, Paint.Align.RIGHT)
        }
    }
}
