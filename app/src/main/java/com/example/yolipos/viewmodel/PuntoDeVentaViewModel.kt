package com.example.yolipos.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yolipos.domain.RepositorioYoliPOS
import com.example.yolipos.model.Comanda
import com.example.yolipos.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Cada modificador con su precio (0.0 = gratis)
val OPCIONES_MODIFICADORES = linkedMapOf(
    "Sin cebolla" to 0.0,
    "Sin mayonesa" to 0.0,
    "Sin aguacate" to 0.0,
    "Sin jitomate" to 0.0,
    "Sin chile" to 0.0,
    "Extra queso" to 10.0,
    "Extra aguacate" to 10.0,
    "Extra jamón" to 12.0,
    "Extra salchicha" to 12.0,
    "Extra milanesa" to 25.0
)

fun etiquetaModificador(opcion: String): String {
    val precio = OPCIONES_MODIFICADORES[opcion] ?: 0.0
    return if (precio > 0) "$opcion +$${precio.toInt()}" else opcion
}
data class ElementoPedidoActual(
    val producto: Producto,
    val cantidadSolicitada: Int = 1,
    val modificadoresTexto: String = "",
    val nota: String = "",
    val idLinea: Long = System.nanoTime()
) {
    val precioUnitario: Double
        get() = producto.precioProducto +
                modificadoresTexto.split(", ").sumOf { OPCIONES_MODIFICADORES[it] ?: 0.0 }
}

class PuntoDeVentaViewModel(
    private val repositorioYoliPOS: RepositorioYoliPOS
) : ViewModel() {

    private var listaCompletaCacheada: List<Producto> = emptyList()

    private val _listaDeProductosDisponibles = MutableStateFlow<List<Producto>>(emptyList())
    val listaDeProductosDisponibles: StateFlow<List<Producto>> = _listaDeProductosDisponibles.asStateFlow()

    private val _categoriaSeleccionada = mutableStateOf("Todas")
    val categoriaSeleccionada: State<String> = _categoriaSeleccionada

    private val _textoBusquedaProducto = mutableStateOf("")
    val textoBusquedaProducto: State<String> = _textoBusquedaProducto

    private val _listaDeElementosEnPedido = MutableStateFlow<List<ElementoPedidoActual>>(emptyList())
    val listaDeElementosEnPedido: StateFlow<List<ElementoPedidoActual>> = _listaDeElementosEnPedido.asStateFlow()

    private val _nombreDelClienteInput = mutableStateOf("")
    val nombreDelClienteInput: State<String> = _nombreDelClienteInput

    private val _origenDelPedidoSeleccionado = mutableStateOf("Mostrador")
    val origenDelPedidoSeleccionado: State<String> = _origenDelPedidoSeleccionado

    private val _metodoDePagoSeleccionado = mutableStateOf("Efectivo")
    val metodoDePagoSeleccionado: State<String> = _metodoDePagoSeleccionado

    private val _rutaComprobante = mutableStateOf("")
    val rutaComprobante: State<String> = _rutaComprobante

    fun actualizarRutaComprobante(ruta: String) { _rutaComprobante.value = ruta }


    private val _yaPagado = mutableStateOf(true)
    val yaPagado: State<Boolean> = _yaPagado
    fun actualizarYaPagado(valor: Boolean) { _yaPagado.value = valor }
    private val _telefonoCliente = mutableStateOf("")
    val telefonoCliente: State<String> = _telefonoCliente
    fun actualizarTelefono(valor: String) { _telefonoCliente.value = valor }

    private val _comandaEnEdicion = mutableStateOf<Comanda?>(null)
    val comandaEnEdicion: State<Comanda?> = _comandaEnEdicion

    // Devuelve null si cargó bien, o el mensaje de error
    fun cargarComandaParaEditar(c: Comanda): String? {
        if (_listaDeElementosEnPedido.value.isNotEmpty() && _comandaEnEdicion.value == null)
            return "Termina o vacía la orden que estás armando"
        val elementos = mutableListOf<ElementoPedidoActual>()
        for (parte in c.detallesEspecificos.split(";")) {
            val texto = parte.trim()
            if (texto.isEmpty()) continue
            val cantidad = texto.substringBefore("x ", "").toIntOrNull()
                ?: return "No se pudo leer el pedido"
            val resto = texto.substringAfter("x ")
            val nombre = resto.substringBefore(" (").trim()
            val extras = if (resto.contains(" (")) resto.substringAfter(" (").removeSuffix(")") else ""
            val producto = listaCompletaCacheada.find { it.nombreProducto == nombre }
                ?: return "\"$nombre\" ya no está en el menú"
            val partes = if (extras.isBlank()) emptyList() else extras.split(", ")
            elementos.add(
                ElementoPedidoActual(
                    producto = producto,
                    cantidadSolicitada = cantidad,
                    modificadoresTexto = partes.filter { it in OPCIONES_MODIFICADORES }.joinToString(", "),
                    nota = partes.filter { it !in OPCIONES_MODIFICADORES }.joinToString(", "),
                    idLinea = System.nanoTime() + elementos.size
                )
            )
        }
        _comandaEnEdicion.value = c
        _listaDeElementosEnPedido.value = elementos
        _nombreDelClienteInput.value = c.nombreCliente
        _origenDelPedidoSeleccionado.value = c.origenPedido
        _metodoDePagoSeleccionado.value = c.metodoDePago
        _telefonoCliente.value = c.telefonoCliente
        _yaPagado.value = c.fechaPago > 0
        _rutaComprobante.value = c.rutaComprobante
        return null
    }
    init {
        cargarCatalogoDeProductos()
    }

    fun cargarCatalogoDeProductos() {
        viewModelScope.launch {
            repositorioYoliPOS.obtenerTodosLosProductos().collect { listaObtenida ->
                listaCompletaCacheada = listaObtenida
                aplicarFiltrosYOrdenamiento()
            }
        }
    }

    /**
     * Filtra por categoría y término de búsqueda, ordenando Tortas -> Acompañamientos -> Bebidas.
     */
    private fun aplicarFiltrosYOrdenamiento() {
        val categoriaActual = _categoriaSeleccionada.value
        val consultaBusqueda = _textoBusquedaProducto.value.trim().lowercase()

        val productosFiltrados = listaCompletaCacheada
            .filter { productoActual ->
                val coincideCategoria = (categoriaActual == "Todas") ||
                        productoActual.categoriaProducto.equals(categoriaActual, ignoreCase = true)
                val coincideBusqueda = consultaBusqueda.isEmpty() ||
                        productoActual.nombreProducto.lowercase().contains(consultaBusqueda)
                coincideCategoria && coincideBusqueda
            }
            .sortedWith(
                compareBy(
                    { productoActual -> obtenerPrioridadCategoria(productoActual.categoriaProducto) },
                    { productoActual -> productoActual.categoriaProducto },
                    { productoActual -> productoActual.nombreProducto }
                )
            )

        _listaDeProductosDisponibles.value = productosFiltrados
    }

    private fun obtenerPrioridadCategoria(categoriaProducto: String): Int {
        return when (categoriaProducto) {
            "Tortas" -> 1
            "Acompañamientos" -> 2
            "Bebidas" -> 3
            else -> 4
        }
    }

    fun cambiarCategoriaSeleccionada(nuevaCategoria: String) {
        _categoriaSeleccionada.value = nuevaCategoria
        aplicarFiltrosYOrdenamiento()
    }

    fun actualizarTextoBusquedaProducto(nuevoTextoBusqueda: String) {
        _textoBusquedaProducto.value = nuevoTextoBusqueda
        aplicarFiltrosYOrdenamiento()
    }

    val todosLosProductos = repositorioYoliPOS.obtenerTodosLosProductos()

    fun eliminarProducto(producto: Producto) {
        viewModelScope.launch { repositorioYoliPOS.eliminarProducto(producto) }
        _listaDeElementosEnPedido.value = _listaDeElementosEnPedido.value
            .filter { it.producto.identificadorProducto != producto.identificadorProducto }
    }

    fun guardarProducto(producto: Producto) {
        viewModelScope.launch { repositorioYoliPOS.guardarProducto(producto) }
        _listaDeElementosEnPedido.value = _listaDeElementosEnPedido.value.mapNotNull {
            when {
                it.producto.identificadorProducto != producto.identificadorProducto -> it
                producto.estaDisponible -> it.copy(producto = producto)
                else -> null
            }
        }
    }

    fun agregarProductoAPedido(productoSeleccionado: Producto) {
        if (!productoSeleccionado.estaDisponible) return
        val lista = _listaDeElementosEnPedido.value
        val simple = lista.find {
            it.producto.identificadorProducto == productoSeleccionado.identificadorProducto &&
                    it.modificadoresTexto.isBlank() && it.nota.isBlank()
        }
        if (simple != null) incrementarCantidadDeElemento(simple)
        else _listaDeElementosEnPedido.value = lista + ElementoPedidoActual(productoSeleccionado)
    }

    private fun modificarLinea(idLinea: Long, cambio: (ElementoPedidoActual) -> ElementoPedidoActual) {
        _listaDeElementosEnPedido.value = _listaDeElementosEnPedido.value.map {
            if (it.idLinea == idLinea) cambio(it) else it
        }
    }

    fun decrementarProductoPorIdentificador(identificadorProducto: Long) {
        _listaDeElementosEnPedido.value
            .lastOrNull { it.producto.identificadorProducto == identificadorProducto }
            ?.let { decrementarCantidadDeElemento(it) }
    }

    fun incrementarCantidadDeElemento(elemento: ElementoPedidoActual) =
        modificarLinea(elemento.idLinea) { it.copy(cantidadSolicitada = it.cantidadSolicitada + 1) }

    fun decrementarCantidadDeElemento(elemento: ElementoPedidoActual) {
        if (elemento.cantidadSolicitada > 1) {
            modificarLinea(elemento.idLinea) { it.copy(cantidadSolicitada = it.cantidadSolicitada - 1) }
        } else eliminarElementoDePedido(elemento)
    }

    fun eliminarElementoDePedido(elemento: ElementoPedidoActual) {
        _listaDeElementosEnPedido.value =
            _listaDeElementosEnPedido.value.filter { it.idLinea != elemento.idLinea }
    }

    fun separarUnidad(elemento: ElementoPedidoActual) {
        if (elemento.cantidadSolicitada < 2) return
        _listaDeElementosEnPedido.value = _listaDeElementosEnPedido.value.flatMap {
            if (it.idLinea == elemento.idLinea) listOf(
                it.copy(cantidadSolicitada = it.cantidadSolicitada - 1),
                ElementoPedidoActual(it.producto)
            ) else listOf(it)
        }
    }

    fun actualizarModificadoresDeElemento(elementoAEditar: ElementoPedidoActual, nuevosModificadores: String) =
        modificarLinea(elementoAEditar.idLinea) { it.copy(modificadoresTexto = nuevosModificadores) }

    fun actualizarNotaDeElemento(idLinea: Long, nota: String) =
        modificarLinea(idLinea) { it.copy(nota = nota) }
    fun actualizarNombreDelCliente(nuevoNombre: String) {
        _nombreDelClienteInput.value = nuevoNombre
    }

    fun actualizarOrigenDelPedido(nuevoOrigen: String) {
        _origenDelPedidoSeleccionado.value = nuevoOrigen
    }

    fun actualizarMetodoDePago(nuevoMetodo: String) {
        _metodoDePagoSeleccionado.value = nuevoMetodo
    }

    fun calcularMontoTotalDelPedido(): Double {
        var sumaAcumulada = 0.0
        for (elementoActual in _listaDeElementosEnPedido.value) {
            sumaAcumulada += (elementoActual.precioUnitario * elementoActual.cantidadSolicitada)
        }
        return sumaAcumulada
    }

    fun confirmarYGuardarComanda(alFinalizarExitosamente: (Comanda) -> Unit) {
        if (_listaDeElementosEnPedido.value.isEmpty()) return

        val resumenDetallesConstruido = StringBuilder()
        for (elementoActual in _listaDeElementosEnPedido.value) {
            resumenDetallesConstruido.append("${elementoActual.cantidadSolicitada}x ${elementoActual.producto.nombreProducto}")
            val extras = listOf(
                elementoActual.modificadoresTexto,
                elementoActual.nota.replace(";", ",").trim()
            ).filter { it.isNotBlank() }.joinToString(", ")
            if (extras.isNotBlank()) {
                resumenDetallesConstruido.append(" ($extras)")
            }
            resumenDetallesConstruido.append("; ")
        }

        val nombreFinalCliente = if (_nombreDelClienteInput.value.isNotBlank()) {
            _nombreDelClienteInput.value
        } else {
            "Cliente General"
        }

        val nuevaComanda = Comanda(
            nombreCliente = nombreFinalCliente,
            origenPedido = _origenDelPedidoSeleccionado.value,
            estadoComanda = "Pendiente",
            metodoDePago = _metodoDePagoSeleccionado.value,
            montoTotal = calcularMontoTotalDelPedido(),
            rutaComprobante = if (_metodoDePagoSeleccionado.value == "Transferencia") _rutaComprobante.value else "",
            fechaPago = if (_yaPagado.value) System.currentTimeMillis() else 0L,
            telefonoCliente = if (_origenDelPedidoSeleccionado.value == "WhatsApp") _telefonoCliente.value else "",
            detallesEspecificos = resumenDetallesConstruido.toString()
        )

        val original = _comandaEnEdicion.value
        viewModelScope.launch {
            if (original != null) {
                val editada = nuevaComanda.copy(
                    identificadorComanda = original.identificadorComanda,
                    estadoComanda = original.estadoComanda,
                    fechaHoraRegistro = original.fechaHoraRegistro,
                    fechaPago = original.fechaPago
                )
                repositorioYoliPOS.actualizarComanda(editada)
                limpiarFormularioDePedido()
                alFinalizarExitosamente(editada)
            } else {
                val idGenerado = repositorioYoliPOS.insertarComanda(nuevaComanda)
                limpiarFormularioDePedido()
                alFinalizarExitosamente(nuevaComanda.copy(identificadorComanda = idGenerado))
            }
        }
    }

    fun limpiarFormularioDePedido() {
        _comandaEnEdicion.value = null
        _telefonoCliente.value = ""
        _yaPagado.value = true
        _rutaComprobante.value = ""
        _listaDeElementosEnPedido.value = emptyList()
        _nombreDelClienteInput.value = ""
        _origenDelPedidoSeleccionado.value = "Mostrador"
        _metodoDePagoSeleccionado.value = "Efectivo"
    }

    /**
     * Precarga el menú inicial con los recursos locales de drawable si la tabla está vacía.
     */
    fun precargarMenuInicialSiEstaVacio() {
        viewModelScope.launch {
            if (repositorioYoliPOS.contarProductos() == 0) {
                val menuInicial = listOf(
                    Producto(
                        nombreProducto = "Torta de Jamón",
                        precioProducto = 45.0,
                        categoriaProducto = "Tortas",
                        rutaImagenProducto = "torta_jamon"
                    ),
                    Producto(
                        nombreProducto = "Torta Cubana",
                        precioProducto = 70.0,
                        categoriaProducto = "Tortas",
                        rutaImagenProducto = "torta_cubana"
                    ),
                    Producto(
                        nombreProducto = "Torta de Milanesa",
                        precioProducto = 65.0,
                        categoriaProducto = "Tortas",
                        rutaImagenProducto = "torta_milanesa"
                    ),
                    Producto(
                        nombreProducto = "Papas a la Francesa",
                        precioProducto = 35.0,
                        categoriaProducto = "Acompañamientos",
                        rutaImagenProducto = "papas_francesa"
                    ),
                    Producto(
                        nombreProducto = "Refresco de Cola 600ml",
                        precioProducto = 25.0,
                        categoriaProducto = "Bebidas",
                        rutaImagenProducto = "refresco_cola"
                    ),
                    Producto(
                        nombreProducto = "Agua Horchata Natural",
                        precioProducto = 30.0,
                        categoriaProducto = "Bebidas",
                        rutaImagenProducto = "agua_horchata"
                    )
                )
                repositorioYoliPOS.insertarListaDeProductos(menuInicial)
            }
        }
    }
}