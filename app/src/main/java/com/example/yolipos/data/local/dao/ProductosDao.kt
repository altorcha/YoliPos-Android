package com.example.yolipos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.yolipos.data.local.entities.ProductoEntidad
import kotlinx.coroutines.flow.Flow

//DAO para administrar el catalogo de productos
@Dao
interface ProductoDao {

    @Query("SELECT * FROM tabla_productos ORDER BY nombreProducto ASC")
    fun obtenerTodosLosProductos(): Flow<List<ProductoEntidad>>

    @Query("SELECT * FROM tabla_productos WHERE categoriaProducto = :categoriaBuscada AND estaDisponible = 1 ORDER BY nombreProducto ASC")
    fun obtenerProductosPorCategoria(categoriaBuscada: String): Flow<List<ProductoEntidad>>

    @Query("SELECT COUNT(*) FROM tabla_productos")
    suspend fun contarProductos(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProducto(productoEntidad: ProductoEntidad): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarListaDeProductos(listaDeProductos: List<ProductoEntidad>)

    @Update
    suspend fun actualizarProducto(productoEntidad: ProductoEntidad)

    @Delete
    suspend fun eliminarProducto(productoEntidad: ProductoEntidad)
}