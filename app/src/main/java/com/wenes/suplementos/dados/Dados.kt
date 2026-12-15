package com.wenes.suplementos.dados

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Entity(tableName = "suplemento")
data class Suplemento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val dose: String = "",
    val cor: Int,
    val observacao: String = "",
    val estoque: Int? = null,
    val ativo: Boolean = true,
    val ordem: Int = 0,
    /** Frequência própria do suplemento (ex.: D3 + K2 só em alguns dias). */
    override val repeticao: Repeticao = Repeticao.DIARIA,
    override val diasSemana: Int = 0,
    override val diasMes: String = "",
    override val intervalo: Int = 1,
    override val inicio: Long = 0,
    /** Unidade do estoque e da dose: comprimido, cápsula, g, ml, gotas, dose. */
    val unidade: String = "comprimido",
    /** Quantidade consumida a cada dose tomada, na mesma unidade do estoque. */
    val doseQtd: Int = 1,
) : Regra

enum class Repeticao { DIARIA, DIAS_SEMANA, DIAS_MES, A_CADA }

@Entity(tableName = "horario")
data class Horario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hora: Int,
    val minuto: Int,
    override val repeticao: Repeticao = Repeticao.DIARIA,
    override val diasSemana: Int = 0,
    override val diasMes: String = "",
    override val intervalo: Int = 1,
    override val inicio: Long = LocalDate.now().toEpochDay(),
    val ativo: Boolean = true,
    val falar: Boolean = true,
) : Regra

@Entity(
    tableName = "horario_suplemento",
    primaryKeys = ["horarioId", "suplementoId"],
    foreignKeys = [
        ForeignKey(Horario::class, ["id"], ["horarioId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Suplemento::class, ["id"], ["suplementoId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("suplementoId")],
)
data class HorarioSuplemento(val horarioId: Long, val suplementoId: Long)

/** Cada linha é uma dose tomada. */
@Entity(
    tableName = "registro",
    indices = [Index(value = ["data", "horarioId", "suplementoId"], unique = true)],
)
data class Registro(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val data: Long,
    val horarioId: Long,
    val suplementoId: Long,
    val instante: Long,
)

@Dao
abstract class SuplementoDao {
    @Query("SELECT * FROM suplemento ORDER BY ordem, id")
    abstract fun suplementos(): Flow<List<Suplemento>>

    @Query("SELECT * FROM horario ORDER BY hora, minuto, id")
    abstract fun horarios(): Flow<List<Horario>>

    @Query("SELECT * FROM horario_suplemento")
    abstract fun vinculos(): Flow<List<HorarioSuplemento>>

    @Query("SELECT * FROM registro WHERE data >= :de AND data <= :ate")
    abstract fun registros(de: Long, ate: Long): Flow<List<Registro>>

    @Insert abstract suspend fun inserirSuplemento(s: Suplemento): Long
    @Update abstract suspend fun atualizarSuplemento(s: Suplemento)
    @Query("DELETE FROM suplemento WHERE id = :id") abstract suspend fun apagarSuplemento(id: Long)

    @Insert abstract suspend fun inserirHorario(h: Horario): Long
    @Update abstract suspend fun atualizarHorario(h: Horario)
    @Query("DELETE FROM horario WHERE id = :id") abstract suspend fun apagarHorario(id: Long)

    @Query("SELECT * FROM horario WHERE id = :id")
    abstract suspend fun horario(id: Long): Horario?

    @Query("SELECT * FROM horario")
    abstract suspend fun todosHorarios(): List<Horario>

    @Query(
        "SELECT s.* FROM suplemento s JOIN horario_suplemento v ON v.suplementoId = s.id " +
            "WHERE v.horarioId = :horarioId AND s.ativo = 1 ORDER BY s.ordem, s.id",
    )
    abstract suspend fun suplementosDoHorario(horarioId: Long): List<Suplemento>

    @Query("SELECT suplementoId FROM registro WHERE data = :data AND horarioId = :horarioId")
    abstract suspend fun tomadosDe(data: Long, horarioId: Long): List<Long>

    @Query("DELETE FROM horario_suplemento WHERE horarioId = :horarioId")
    abstract suspend fun apagarVinculos(horarioId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun inserirVinculos(v: List<HorarioSuplemento>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun inserirRegistro(r: Registro): Long

    @Query("DELETE FROM registro WHERE data = :data AND horarioId = :horarioId AND suplementoId = :suplementoId")
    abstract suspend fun apagarRegistro(data: Long, horarioId: Long, suplementoId: Long): Int

    @Query("UPDATE suplemento SET estoque = MAX(estoque - doseQtd, 0) WHERE id = :id AND estoque IS NOT NULL")
    abstract suspend fun gastar(id: Long)

    @Query("UPDATE suplemento SET estoque = estoque + doseQtd WHERE id = :id AND estoque IS NOT NULL")
    abstract suspend fun devolver(id: Long)

    // ---- Backup: leitura de tudo e troca completa dos dados ----
    @Query("SELECT * FROM suplemento ORDER BY id")
    abstract suspend fun listaSuplementos(): List<Suplemento>

    @Query("SELECT * FROM horario_suplemento")
    abstract suspend fun listaVinculos(): List<HorarioSuplemento>

    @Query("SELECT * FROM registro ORDER BY id")
    abstract suspend fun listaRegistros(): List<Registro>

    @Query("DELETE FROM registro") abstract suspend fun apagarTodosRegistros()

    @Query("DELETE FROM horario_suplemento") abstract suspend fun apagarTodosVinculos()
    @Query("DELETE FROM horario") abstract suspend fun apagarTodosHorarios()
    @Query("DELETE FROM suplemento") abstract suspend fun apagarTodosSuplementos()

    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun inserirSuplementos(l: List<Suplemento>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun inserirHorarios(l: List<Horario>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun inserirRegistros(l: List<Registro>)

    @Transaction
    open suspend fun salvarVinculos(horarioId: Long, ids: List<Long>) {
        apagarVinculos(horarioId)
        inserirVinculos(ids.map { HorarioSuplemento(horarioId, it) })
    }

    @Transaction
    open suspend fun marcar(data: Long, horarioId: Long, suplementoId: Long) {
        val r = Registro(
            data = data,
            horarioId = horarioId,
            suplementoId = suplementoId,
            instante = System.currentTimeMillis(),
        )
        if (inserirRegistro(r) != -1L) gastar(suplementoId)
    }

    @Transaction
    open suspend fun desmarcar(data: Long, horarioId: Long, suplementoId: Long) {
        if (apagarRegistro(data, horarioId, suplementoId) > 0) devolver(suplementoId)
    }
}

@Database(
    entities = [
        Suplemento::class, Horario::class, HorarioSuplemento::class, Registro::class,
        Previsto::class, DiaFechado::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class Banco : RoomDatabase() {
    abstract fun dao(): SuplementoDao
    abstract fun previstoDao(): PrevistoDao

    companion object {
        fun criar(c: Context): Banco =
            Room.databaseBuilder(c, Banco::class.java, "suplementos.db")
                .addMigrations(Migracao1a2, Migracao2a3, Migracao3a4, Migracao4a5)
                .addCallback(Semente)
                .build()
    }
}

/** A frequência passa a ser do suplemento; o horário das 12:01 (só D3 + K2) vira parte do das 12:00. */
private val Migracao1a2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE suplemento ADD COLUMN repeticao TEXT NOT NULL DEFAULT 'DIARIA'")
        db.execSQL("ALTER TABLE suplemento ADD COLUMN diasSemana INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE suplemento ADD COLUMN diasMes TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE suplemento ADD COLUMN intervalo INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE suplemento ADD COLUMN inicio INTEGER NOT NULL DEFAULT 0")
        val antigo = "SELECT id FROM horario WHERE hora = 12 AND minuto = 1 AND repeticao = 'DIAS_MES'"
        db.execSQL(
            "UPDATE suplemento SET repeticao = 'DIAS_MES', " +
                "diasMes = (SELECT diasMes FROM horario WHERE hora = 12 AND minuto = 1 AND repeticao = 'DIAS_MES' LIMIT 1) " +
                "WHERE id IN (SELECT suplementoId FROM horario_suplemento WHERE horarioId IN ($antigo))",
        )
        db.execSQL(
            "INSERT OR IGNORE INTO horario_suplemento (horarioId, suplementoId) " +
                "SELECT h.id, v.suplementoId FROM horario h, horario_suplemento v " +
                "WHERE h.hora = 12 AND h.minuto = 0 AND h.repeticao = 'DIARIA' AND v.horarioId IN ($antigo)",
        )
        db.execSQL("DELETE FROM horario_suplemento WHERE horarioId IN ($antigo)")
        db.execSQL("DELETE FROM horario WHERE hora = 12 AND minuto = 1 AND repeticao = 'DIAS_MES'")
        // O minuto a mais (6:01) era só do Tasker; aqui o horário fica redondo.
        db.execSQL("UPDATE horario SET minuto = 0 WHERE hora = 6 AND minuto = 1")
    }
}

/** Doses tomadas num horário que foi apagado passam para o horário atual do mesmo suplemento. */
private val Migracao2a3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE OR IGNORE registro SET horarioId = " +
                "(SELECT v.horarioId FROM horario_suplemento v WHERE v.suplementoId = registro.suplementoId LIMIT 1) " +
                "WHERE horarioId NOT IN (SELECT id FROM horario) " +
                "AND EXISTS (SELECT 1 FROM horario_suplemento v WHERE v.suplementoId = registro.suplementoId)",
        )
    }
}

/** Unidade e quantidade por dose: o estoque passa a descontar a dose, não só 1. */
private val Migracao3a4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE suplemento ADD COLUMN unidade TEXT NOT NULL DEFAULT 'comprimido'")
        db.execSQL("ALTER TABLE suplemento ADD COLUMN doseQtd INTEGER NOT NULL DEFAULT 1")
        // A creatina é em pó: 5 g por dose.
        db.execSQL("UPDATE suplemento SET unidade = 'g', doseQtd = 5 WHERE nome = 'Creatina'")
    }
}

/** Na primeira abertura, já deixa a rotina de exemplo pronta para editar. */
private object Semente : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val hoje = LocalDate.now().toEpochDay()
        val nomes = listOf(
            Triple("Vitamina C", 0xFF009B5B.toInt(), 1),
            Triple("Creatina", 0xFF004AE1.toInt(), 2),
            Triple("Complexo B", 0xFFF5C400.toInt(), 3),
            Triple("Koubo", 0xFFE85D3A.toInt(), 4),
            Triple("Magnésio Dimalato", 0xFFE19800.toInt(), 5),
            Triple("Ômega 3", 0xFF1FA8D6.toInt(), 6),
            Triple("Vitamina D3 + K2", 0xFF8E5CF2.toInt(), 7),
        )
        nomes.forEach { (nome, cor, ordem) ->
            db.insert(
                "suplemento", SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("nome", nome); put("dose", ""); put("cor", cor)
                    put("observacao", ""); put("ativo", 1); put("ordem", ordem)
                    put("repeticao", if (ordem == 7) "DIAS_MES" else "DIARIA")
                    put("diasSemana", 0)
                    put("diasMes", if (ordem == 7) "5,10,15,20,25,30" else "")
                    put("intervalo", 1); put("inicio", 0)
                    put("unidade", if (ordem == 2) "g" else "comprimido")
                    put("doseQtd", if (ordem == 2) 5 else 1)
                },
            )
        }
        // hora, minuto, repetição, diasMes, suplementos
        val horarios = listOf(
            listOf(6, 0, "DIARIA", "", "1,2,3"),
            listOf(11, 0, "DIARIA", "", "4"),
            listOf(12, 0, "DIARIA", "", "5,6,7"),
            listOf(18, 0, "DIARIA", "", "5,6"),
        )
        horarios.forEachIndexed { i, h ->
            val id = (i + 1).toLong()
            db.insert(
                "horario", SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", id)
                    put("hora", h[0] as Int); put("minuto", h[1] as Int)
                    put("repeticao", h[2] as String); put("diasSemana", 0)
                    put("diasMes", h[3] as String); put("intervalo", 1)
                    put("inicio", hoje); put("ativo", 1); put("falar", 1)
                },
            )
            (h[4] as String).split(",").forEach { s ->
                db.insert(
                    "horario_suplemento", SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply { put("horarioId", id); put("suplementoId", s.toLong()) },
                )
            }
        }
    }
}
