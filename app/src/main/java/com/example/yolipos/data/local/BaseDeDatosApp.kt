package com.example.yolipos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.yolipos.data.local.dao.ComandaDao
import com.example.yolipos.data.local.dao.ProductoDao
import com.example.yolipos.data.local.entities.ComandaEntidad
import com.example.yolipos.data.local.entities.ProductoEntidad
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.yolipos.data.local.dao.CorteDao
import com.example.yolipos.data.local.entities.CorteEntidad
//BD principal de la app mediante la room

val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tabla_comandas ADD COLUMN rutaComprobante TEXT NOT NULL DEFAULT ''")
    }
}
val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS tabla_cortes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cajero TEXT NOT NULL, apertura TEXT NOT NULL, fechaCierre INTEGER NOT NULL, fondo REAL NOT NULL, efectivo REAL NOT NULL, transferencia REAL NOT NULL, contado REAL NOT NULL)")
    }
}

val MIGRACION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tabla_comandas ADD COLUMN fechaPago INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE tabla_comandas SET fechaPago = fechaHoraRegistro")
    }
}

val MIGRACION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tabla_comandas ADD COLUMN telefonoCliente TEXT NOT NULL DEFAULT ''")
    }
}
@Database(
    entities = [ComandaEntidad::class, ProductoEntidad::class, CorteEntidad::class],
    version = 5,
    exportSchema = false
)
abstract class BaseDeDatosApp : RoomDatabase() {

    abstract fun obtenerComandaDao(): ComandaDao
    abstract fun obtenerProductoDao(): ProductoDao

    abstract fun obtenerCorteDao(): CorteDao
    companion object {
        @Volatile
        private var INSTANCIA_BASE_DE_DATOS: BaseDeDatosApp? = null

        fun obtenerBaseDeDatos(contextoAplicacion: Context): BaseDeDatosApp {
            return INSTANCIA_BASE_DE_DATOS ?: synchronized(this) {
                val nuevaInstanciaCreada = Room.databaseBuilder(
                    contextoAplicacion.applicationContext,
                    BaseDeDatosApp::class.java,
                    "base_de_datos_yolipos.db"
                ).addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5).build()
                INSTANCIA_BASE_DE_DATOS = nuevaInstanciaCreada
                nuevaInstanciaCreada
            }
        }
    }
}