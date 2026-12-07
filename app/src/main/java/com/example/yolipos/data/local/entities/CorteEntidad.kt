package com.example.yolipos.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tabla_cortes")
data class CorteEntidad(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cajero: String,
    val apertura: String,
    val fechaCierre: Long,
    val fondo: Double,
    val efectivo: Double,
    val transferencia: Double,
    val contado: Double
)