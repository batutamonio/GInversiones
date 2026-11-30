package io.github.batutamonio.ginversiones.databases

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import io.github.batutamonio.ginversiones.models.Entidad
import io.github.batutamonio.ginversiones.models.Inversion
import io.github.batutamonio.ginversiones.models.Operacion

@Dao
interface DatosDao {
    @Query("SELECT * FROM entidades WHERE borrado = 0 ORDER BY nombre COLLATE NOCASE")
    fun entidades(): List<Entidad>

    @Query("SELECT * FROM inversiones WHERE borrado = 0 ORDER BY nombre COLLATE NOCASE")
    fun inversiones(): List<Inversion>

    @Query("SELECT * FROM operaciones WHERE borrado = 0")
    fun operaciones(): List<Operacion>

    @Insert
    fun insertarEntidad(entidad: Entidad)

    @Insert
    fun insertarInversion(inversion: Inversion)

    @Update
    fun actualizarInversion(inversion: Inversion)

    @Insert
    fun insertarOperacion(operacion: Operacion)

    @Update
    fun actualizarOperacion(operacion: Operacion)

    @Query("UPDATE operaciones SET borrado = 1, modificado = :momento WHERE uuid = :uuid")
    fun borrarOperacion(uuid: String, momento: Long)

    /** Borra una inversión con sus operaciones y los traspasos que le llegan de otros fondos. */
    @Query(
        "UPDATE operaciones SET borrado = 1, modificado = :momento WHERE borrado = 0 AND " +
            "(inversionUuid = :uuid OR destinoUuid = :uuid)"
    )
    fun borrarOperacionesDe(uuid: String, momento: Long)

    @Query("UPDATE inversiones SET borrado = 1, modificado = :momento WHERE uuid = :uuid")
    fun borrarInversion(uuid: String, momento: Long)
}

@Database(
    entities = [Entidad::class, Inversion::class, Operacion::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): DatosDao

    companion object {
        /** Cada cambio en las tablas sube la versión y añade aquí su Migration. Nunca migraciones destructivas. */
        private val MIGRACIONES = arrayOf<Migration>()

        @Volatile
        private var instancia: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "ginversiones.db")
                    .addMigrations(*MIGRACIONES)
                    .build()
                    .also { instancia = it }
            }
        }
    }
}
