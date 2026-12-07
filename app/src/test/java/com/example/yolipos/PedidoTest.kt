package com.example.yolipos

import com.example.yolipos.model.Producto
import com.example.yolipos.viewmodel.ElementoPedidoActual
import com.example.yolipos.viewmodel.etiquetaModificador
import org.junit.Assert.assertEquals
import org.junit.Test

class PedidoTest {

    private val cubana = Producto(
        nombreProducto = "Torta Cubana",
        precioProducto = 70.0,
        categoriaProducto = "Tortas"
    )

    @Test
    fun precio_sin_modificadores_es_el_del_producto() {
        assertEquals(70.0, ElementoPedidoActual(cubana).precioUnitario, 0.001)
    }

    @Test
    fun extra_queso_suma_diez_pesos() {
        val elemento = ElementoPedidoActual(cubana, modificadoresTexto = "Extra queso")
        assertEquals(80.0, elemento.precioUnitario, 0.001)
    }

    @Test
    fun modificador_gratis_no_cambia_el_precio() {
        val elemento = ElementoPedidoActual(cubana, modificadoresTexto = "Sin cebolla")
        assertEquals(70.0, elemento.precioUnitario, 0.001)
    }

    @Test
    fun varios_modificadores_se_acumulan() {
        val elemento = ElementoPedidoActual(
            cubana,
            modificadoresTexto = "Sin cebolla, Extra queso, Extra jamón"
        )
        assertEquals(92.0, elemento.precioUnitario, 0.001)
    }

    @Test
    fun etiqueta_muestra_el_precio_solo_si_cuesta() {
        assertEquals("Extra queso +\$10", etiquetaModificador("Extra queso"))
        assertEquals("Sin cebolla", etiquetaModificador("Sin cebolla"))
    }
}