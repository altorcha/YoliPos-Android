package com.example.yolipos.ui.cashclosing

import com.example.yolipos.model.Comanda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CajaLogicaTest {

    private fun comanda(detalles: String) = Comanda(
        nombreCliente = "Prueba",
        origenPedido = "Mostrador",
        estadoComanda = "Entregado",
        metodoDePago = "Efectivo",
        montoTotal = 0.0,
        detallesEspecificos = detalles
    )

    @Test
    fun ranking_suma_piezas_entre_comandas_y_ordena() {
        val comandas = listOf(
            comanda("2x Torta Cubana (Sin cebolla); 1x Refresco de Cola 600ml; "),
            comanda("1x Torta Cubana; 2x Papas a la Francesa; ")
        )
        assertEquals(
            listOf(
                "Torta Cubana" to 3,
                "Papas a la Francesa" to 2,
                "Refresco de Cola 600ml" to 1
            ),
            rankingProductos(comandas)
        )
    }

    @Test
    fun ranking_sin_comandas_esta_vacio() {
        assertTrue(rankingProductos(emptyList()).isEmpty())
    }

    @Test
    fun diferencia_cero_es_caja_cuadrada() {
        assertEquals("Caja cuadrada", textoDiferencia(0.0))
    }

    @Test
    fun diferencia_positiva_es_sobrante() {
        assertEquals("Sobrante: \$30.00", textoDiferencia(30.0))
    }

    @Test
    fun diferencia_negativa_es_faltante() {
        assertEquals("Faltante: \$15.50", textoDiferencia(-15.5))
    }

    @Test
    fun dinero_tiene_dos_decimales() {
        assertEquals("\$570.00", dinero(570.0))
    }
}