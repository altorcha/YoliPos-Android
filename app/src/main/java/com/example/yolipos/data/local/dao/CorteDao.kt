package com.example.yolipos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.yolipos.data.local.entities.CorteEntidad
import kotlinx.coroutines.flow.Flow

@Dao
interface CorteDao {
    @Insert
    suspend fun insertar(corte: CorteEntidad)

    @Query("SELECT * FROM tabla_cortes ORDER BY fechaCierre DESC")
    fun obtenerTodos(): Flow<List<CorteEntidad>>
}