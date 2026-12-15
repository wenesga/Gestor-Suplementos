package com.wenes.suplementos.dados

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Histórico fixo: o que estava previsto em cada dia que já passou.
 * Sem isto, o histórico seria recalculado pela agenda atual, e apagar ou mudar um suplemento
 * reescreveria os dias antigos (as doses que faltaram sumiriam).
 */
@Entity(tableName = "previsto", primaryKeys = ["data", "horarioId", "suplementoId"])
data class Previsto(
    val data: Long,
    val horarioId: Long,
    val suplementoId: Long,
    val hora: String,
    /** Nome e cor guardados, para o dia continuar legível depois que o suplemento for apagado. */
    val nome: String,
    val cor: Int,
    val ordem: Int,
)

/** Dia já guardado, mesmo que nele não houvesse nada previsto. */
@Entity(tableName = "dia_fechado")
data class DiaFechado(@PrimaryKey val data: Long)

@Dao
abstract class PrevistoDao {
    @Query("SELECT * FROM previsto WHERE data >= :de AND data <= :ate")
    abstract fun previstos(de: Long, ate: Long): Flow<List<Previsto>>

    @Query("SELECT data FROM dia_fechado WHERE data >= :de AND data <= :ate")
    abstract fun fechados(de: Long, ate: Long): Flow<List<Long>>

    @Query("SELECT MAX(data) FROM dia_fechado")
    abstract suspend fun ultimoFechado(): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun inserirPrevistos(l: List<Previsto>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun inserirFechados(l: List<DiaFechado>)

    // ---- Backup ----
    @Query("SELECT * FROM previsto ORDER BY data") abstract suspend fun listaPrevistos(): List<Previsto>
    @Query("SELECT * FROM dia_fechado ORDER BY data") abstract suspend fun listaFechados(): List<DiaFechado>
    @Query("DELETE FROM previsto") abstract suspend fun apagarTodosPrevistos()
    @Query("DELETE FROM dia_fechado") abstract suspend fun apagarTodosFechados()

    @Transaction
    open suspend fun fechar(previstos: List<Previsto>, dias: List<DiaFechado>) {
        inserirPrevistos(previstos)
        inserirFechados(dias)
    }
}

/** Doses previstas num dia pela agenda atual: horário que ocorre no dia e suplemento tomado no dia. */
fun previstosDoDia(
    d: LocalDate,
    horarios: List<Horario>,
    vinculos: List<HorarioSuplemento>,
    suplementos: List<Suplemento>,
): List<Previsto> = horarios.filter { it.ocorreEm(d) }.flatMap { h ->
    vinculos.filter { it.horarioId == h.id }
        .mapNotNull { v -> suplementos.find { it.id == v.suplementoId } }
        .filter { it.tomaEm(d) }
        .map { s -> Previsto(d.toEpochDay(), h.id, s.id, h.hhmm(), s.nome, s.cor, s.ordem) }
}

/** Guarda os dias passados ainda não guardados. Chamar antes de qualquer mudança na agenda. */
object Fechamento {
    /** Até quantos dias para trás guarda, se o app ficou muito tempo sem abrir. */
    private const val LIMITE = 60L
    private val trava = Mutex()

    suspend fun fecharAteOntem(banco: Banco) = trava.withLock {
        val dao = banco.dao()
        val pdao = banco.previstoDao()
        val ontem = LocalDate.now().minusDays(1).toEpochDay()
        val de = maxOf((pdao.ultimoFechado() ?: Long.MIN_VALUE / 2) + 1, ontem - LIMITE + 1)
        if (de > ontem) return@withLock
        val horarios = dao.todosHorarios()
        val vinculos = dao.listaVinculos()
        val suplementos = dao.listaSuplementos()
        val dias = (de..ontem).toList()
        pdao.fechar(
            dias.flatMap { previstosDoDia(LocalDate.ofEpochDay(it), horarios, vinculos, suplementos) },
            dias.map { DiaFechado(it) },
        )
    }
}

/** Tabelas do histórico fixo. */
internal val Migracao4a5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `previsto` (`data` INTEGER NOT NULL, `horarioId` INTEGER NOT NULL, " +
                "`suplementoId` INTEGER NOT NULL, `hora` TEXT NOT NULL, `nome` TEXT NOT NULL, `cor` INTEGER NOT NULL, " +
                "`ordem` INTEGER NOT NULL, PRIMARY KEY(`data`, `horarioId`, `suplementoId`))",
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS `dia_fechado` (`data` INTEGER NOT NULL, PRIMARY KEY(`data`))")
    }
}
