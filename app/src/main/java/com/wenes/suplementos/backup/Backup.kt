package com.wenes.suplementos.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.room.withTransaction
import com.wenes.suplementos.App
import com.wenes.suplementos.agenda.Alarmes
import com.wenes.suplementos.agenda.Config
import com.wenes.suplementos.dados.Horario
import com.wenes.suplementos.dados.HorarioSuplemento
import com.wenes.suplementos.dados.DiaFechado
import com.wenes.suplementos.dados.Previsto
import com.wenes.suplementos.dados.Registro
import com.wenes.suplementos.dados.Repeticao
import com.wenes.suplementos.dados.Suplemento
import com.wenes.suplementos.ui.Aparencia
import com.wenes.suplementos.ui.CorDestaque
import com.wenes.suplementos.ui.TemaApp
import com.wenes.suplementos.widget.Widgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Dois backups, cada um em um arquivo JSON legível:
 *  - Suplementos: suplementos, horários e ajustes. Ao importar, o histórico atual é apagado (recomeça do zero).
 *  - Completo: o mesmo, mais as doses tomadas e o que estava previsto em cada dia passado. Ao importar, tudo é trocado pelo conteúdo do arquivo.
 * O backup Completo também pode ser importado como "Suplementos": a parte do histórico é ignorada.
 * Toda importação lê e confere o arquivo inteiro antes de tocar no banco, e troca os dados numa transação só.
 * Exportar e restaurar não são cancelados se a pessoa sair da tela no meio: terminam mesmo assim.
 */
object Backup {
    private const val TIPO_SUPLEMENTOS = "suplementos-backup"
    private const val TIPO_COMPLETO = "completo-backup"
    /** Nome que o backup completo tinha em versões anteriores do app; continua sendo aceito ao restaurar. */
    private const val TIPO_COMPLETO_ANTIGO = "tudo-backup"
    private const val VERSAO = 1

    /** Confere o arquivo antes de perguntar "Substituir?": tipo certo, versão aceita e as listas presentes. */
    suspend fun arquivoValido(ctx: Context, uri: Uri, completo: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val raiz = if (completo) conferir(ctx, uri, TIPO_COMPLETO, TIPO_COMPLETO_ANTIGO)
            else conferir(ctx, uri, TIPO_SUPLEMENTOS, TIPO_COMPLETO, TIPO_COMPLETO_ANTIGO)
            raiz.getJSONArray("suplementos"); raiz.getJSONArray("horarios"); raiz.getJSONArray("vinculos")
            if (completo) raiz.getJSONArray("registros")
            true
        }.getOrDefault(false)
    }

    /** Guarda o arquivo escolhido para o próximo seletor abrir na mesma pasta. */
    fun lembrarPasta(ctx: Context, uri: Uri) {
        Config.definirPastaBackup(ctx, uri)
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    /**
     * "Nome do dispositivo" das configurações do Android (ex.: POCO F4GT), para saber de qual aparelho é o
     * backup, como no Ciclo Treino. Sem ele, usa marca e modelo.
     */
    private fun nomeDispositivo(ctx: Context): String {
        val nome = Settings.Global.getString(ctx.contentResolver, Settings.Global.DEVICE_NAME)
            ?.takeIf { it.isNotBlank() } ?: "${Build.MANUFACTURER} ${Build.MODEL}"
        return nome.replace(Regex("""[\\/:*?"<>|]"""), "").trim()
    }

    /** Nome sugerido no seletor: backup-suplementos-POCO F4GT-2026-11-21.json ou backup-completo-POCO F4GT-2026-11-21.json. */
    fun nomeSugerido(ctx: Context, completo: Boolean): String =
        "backup-" + (if (completo) "completo" else "suplementos") + "-" + nomeDispositivo(ctx) + "-" + LocalDate.now() + ".json"

    private fun <T> JSONArray.mapear(f: (JSONObject) -> T) = (0 until length()).map { f(getJSONObject(it)) }

    private fun conferir(ctx: Context, uri: Uri, vararg tipos: String): JSONObject {
        val texto = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        val raiz = JSONObject(texto)
        require(raiz.getString("tipo") in tipos) { "Arquivo de outro tipo" }
        require(raiz.getInt("versao") <= VERSAO) { "Backup de uma versão mais nova do app" }
        return raiz
    }

    private fun gravar(ctx: Context, uri: Uri, raiz: JSONObject) {
        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(raiz.toString(2).toByteArray(Charsets.UTF_8)) }
    }

    /** Parte comum aos dois arquivos: ajustes, suplementos, horários e vínculos. */
    private suspend fun montarBase(ctx: Context, tipo: String): JSONObject {
        val dao = (ctx.applicationContext as App).banco.dao()
        return JSONObject()
            .put("tipo", tipo).put("versao", VERSAO).put("exportadoEm", LocalDateTime.now().toString())
            .put("config", JSONObject()
                .put("tema", Aparencia.tema.name).put("cor", Aparencia.cor.name).put("fundo", Aparencia.fundo.name).put("cheia", Aparencia.cheia)
                .put("voz", Config.voz(ctx)).put("soneca", Config.soneca(ctx)).put("nome", Config.nome(ctx)))
            .put("suplementos", JSONArray().also { a ->
                dao.listaSuplementos().forEach { s ->
                    a.put(JSONObject()
                        .put("id", s.id).put("nome", s.nome).put("dose", s.dose).put("cor", s.cor)
                        .put("observacao", s.observacao).put("estoque", s.estoque ?: JSONObject.NULL)
                        .put("ativo", s.ativo).put("ordem", s.ordem)
                        .put("repeticao", s.repeticao.name).put("diasSemana", s.diasSemana)
                        .put("diasMes", s.diasMes).put("intervalo", s.intervalo).put("inicio", s.inicio)
                        .put("unidade", s.unidade).put("doseQtd", s.doseQtd))
                }
            })
            .put("horarios", JSONArray().also { a ->
                dao.todosHorarios().forEach { h ->
                    a.put(JSONObject()
                        .put("id", h.id).put("hora", h.hora).put("minuto", h.minuto)
                        .put("repeticao", h.repeticao.name).put("diasSemana", h.diasSemana)
                        .put("diasMes", h.diasMes).put("intervalo", h.intervalo).put("inicio", h.inicio)
                        .put("ativo", h.ativo).put("falar", h.falar))
                }
            })
            .put("vinculos", JSONArray().also { a ->
                dao.listaVinculos().forEach { v ->
                    a.put(JSONObject().put("horarioId", v.horarioId).put("suplementoId", v.suplementoId))
                }
            })
    }

    suspend fun exportarSuplementos(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO + NonCancellable) {
        runCatching { gravar(ctx, uri, montarBase(ctx, TIPO_SUPLEMENTOS)); true }.getOrDefault(false)
    }

    suspend fun exportarCompleto(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO + NonCancellable) {
        runCatching {
            val dao = (ctx.applicationContext as App).banco.dao()
            val raiz = montarBase(ctx, TIPO_COMPLETO).put("registros", JSONArray().also { a ->
                dao.listaRegistros().forEach { r ->
                    a.put(JSONObject()
                        .put("id", r.id).put("data", r.data).put("horarioId", r.horarioId)
                        .put("suplementoId", r.suplementoId).put("instante", r.instante))
                }
            })
            val pdao = (ctx.applicationContext as App).banco.previstoDao()
            raiz.put("previstos", JSONArray().also { a ->
                pdao.listaPrevistos().forEach { p ->
                    a.put(JSONObject()
                        .put("data", p.data).put("horarioId", p.horarioId).put("suplementoId", p.suplementoId)
                        .put("hora", p.hora).put("nome", p.nome).put("cor", p.cor).put("ordem", p.ordem))
                }
            })
            raiz.put("fechados", JSONArray().also { a -> pdao.listaFechados().forEach { a.put(it.data) } })
            gravar(ctx, uri, raiz)
            true
        }.getOrDefault(false)
    }

    /** Troca suplementos, horários e ajustes pelos do arquivo e apaga o histórico atual: recomeça do zero. */
    suspend fun importarSuplementos(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO + NonCancellable) {
        runCatching {
            val raiz = conferir(ctx, uri, TIPO_SUPLEMENTOS, TIPO_COMPLETO, TIPO_COMPLETO_ANTIGO)
            trocar(ctx, raiz, comHistorico = false)
            true
        }.getOrDefault(false)
    }

    /** Troca tudo (suplementos, horários, ajustes e histórico) pelo conteúdo do arquivo. */
    suspend fun importarCompleto(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO + NonCancellable) {
        runCatching {
            val raiz = conferir(ctx, uri, TIPO_COMPLETO, TIPO_COMPLETO_ANTIGO)
            trocar(ctx, raiz, comHistorico = true)
            true
        }.getOrDefault(false)
    }

    private suspend fun trocar(ctx: Context, raiz: JSONObject, comHistorico: Boolean) {
        // Lê e confere tudo antes de mexer no banco.
        val suplementos = raiz.getJSONArray("suplementos").mapear { o ->
            Suplemento(
                id = o.getLong("id"), nome = o.getString("nome"), dose = o.optString("dose", ""),
                cor = o.getInt("cor"), observacao = o.optString("observacao", ""),
                estoque = if (o.isNull("estoque")) null else o.getInt("estoque"),
                ativo = o.getBoolean("ativo"), ordem = o.optInt("ordem", 0),
                repeticao = Repeticao.valueOf(o.getString("repeticao")),
                diasSemana = o.optInt("diasSemana", 0), diasMes = o.optString("diasMes", ""),
                intervalo = o.optInt("intervalo", 1), inicio = o.optLong("inicio", 0),
                unidade = o.optString("unidade", "comprimido"), doseQtd = o.optInt("doseQtd", 1),
            )
        }
        val horarios = raiz.getJSONArray("horarios").mapear { o ->
            Horario(
                id = o.getLong("id"), hora = o.getInt("hora"), minuto = o.getInt("minuto"),
                repeticao = Repeticao.valueOf(o.getString("repeticao")),
                diasSemana = o.optInt("diasSemana", 0), diasMes = o.optString("diasMes", ""),
                intervalo = o.optInt("intervalo", 1), inicio = o.getLong("inicio"),
                ativo = o.getBoolean("ativo"), falar = o.optBoolean("falar", true),
            )
        }
        val ids = suplementos.map { it.id }.toSet()
        val idsH = horarios.map { it.id }.toSet()
        val vinculos = raiz.getJSONArray("vinculos").mapear { o ->
            HorarioSuplemento(o.getLong("horarioId"), o.getLong("suplementoId"))
        }.filter { it.suplementoId in ids && it.horarioId in idsH }
        // Dias guardados do histórico (backups antigos não têm: esses dias voltam a ser calculados pela agenda).
        val previstos = if (comHistorico) raiz.optJSONArray("previstos")?.mapear { o ->
            Previsto(
                o.getLong("data"), o.getLong("horarioId"), o.getLong("suplementoId"),
                o.getString("hora"), o.getString("nome"), o.getInt("cor"), o.optInt("ordem", 0),
            )
        }.orEmpty() else emptyList()
        val fechados = if (comHistorico) raiz.optJSONArray("fechados")?.let { a -> (0 until a.length()).map { DiaFechado(a.getLong(it)) } }.orEmpty() else emptyList()
        val chaves = previstos.map { Triple(it.data, it.horarioId, it.suplementoId) }.toSet()
        val registros = if (comHistorico) {
            raiz.getJSONArray("registros").mapear { o ->
                Registro(
                    id = o.getLong("id"), data = o.getLong("data"), horarioId = o.getLong("horarioId"),
                    suplementoId = o.getLong("suplementoId"), instante = o.optLong("instante", 0),
                )
            }.filter { (it.suplementoId in ids && it.horarioId in idsH) || Triple(it.data, it.horarioId, it.suplementoId) in chaves }
        } else emptyList()

        val banco = (ctx.applicationContext as App).banco
        val dao = banco.dao()
        val pdao = banco.previstoDao()
        dao.todosHorarios().forEach { Alarmes.cancelar(ctx, it.id) }   // os alarmes do arquivo entram depois
        banco.withTransaction {
            dao.apagarTodosRegistros()
            dao.apagarTodosVinculos()
            dao.apagarTodosHorarios()
            dao.apagarTodosSuplementos()
            dao.inserirSuplementos(suplementos)
            dao.inserirHorarios(horarios)
            dao.inserirVinculos(vinculos)
            dao.inserirRegistros(registros)
            pdao.apagarTodosPrevistos()
            pdao.apagarTodosFechados()
            pdao.fechar(previstos, fechados)
        }
        raiz.optJSONObject("config")?.let { c ->
            runCatching { Aparencia.definirTema(ctx, TemaApp.valueOf(c.getString("tema"))) }
            runCatching { Aparencia.definirCor(ctx, com.wenes.suplementos.ui.corDeNome(c.getString("cor"))) }
            runCatching { Aparencia.definirFundo(ctx, com.wenes.suplementos.ui.FundoEscuro.valueOf(c.getString("fundo"))) }
            if (c.has("cheia")) Aparencia.definirCheia(ctx, c.getBoolean("cheia"))
            if (c.has("voz")) Config.definirVoz(ctx, c.getBoolean("voz"))
            if (c.has("soneca")) Config.definirSoneca(ctx, c.getInt("soneca"))
            if (c.has("nome")) Config.definirNome(ctx, c.getString("nome"))
        }
        Alarmes.reagendarTudo(ctx)
        Widgets.atualizar(ctx)
    }
}
