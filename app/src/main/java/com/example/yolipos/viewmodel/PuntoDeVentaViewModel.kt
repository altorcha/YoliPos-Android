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

data class ElementoPedidoActual(
    val producto: Producto,
    val cantidadSolicitada: Int = 1,
    val modificadoresTexto: String = ""
)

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

    fun agregarProductoAPedido(productoSeleccionado: Producto) {
        val listaActual = _listaDeElementosEnPedido.value.toMutableList()
        val indiceExistente = listaActual.indexOfFirst { elementoActual ->
            elementoActual.producto.identificadorProducto == productoSeleccionado.identificadorProducto
        }

        if (indiceExistente != -1) {
            val elementoExistente = listaActual[indiceExistente]
            listaActual[indiceExistente] = elementoExistente.copy(
                cantidadSolicitada = elementoExistente.cantidadSolicitada + 1
            )
        } else {
            listaActual.add(ElementoPedidoActual(producto = productoSeleccionado, cantidadSolicitada = 1))
        }

        _listaDeElementosEnPedido.value = listaActual
    }

    fun decrementarProductoPorIdentificador(identificadorProducto: Long) {
        val listaActual = _listaDeElementosEnPedido.value.toMutableList()
        val indiceEncontrado = listaActual.indexOfFirst { elementoActual ->
            elementoActual.producto.identificadorProducto == identificadorProducto
        }

        if (indiceEncontrado != -1) {
            val elementoEncontrado = listaActual[indiceEncontrado]
            if (elementoEncontrado.cantidadSolicitada > 1) {
                listaActual[indiceEncontrado] = elementoEncontrado.copy(
                    cantidadSolicitada = elementoEncontrado.cantidadSolicitada - 1
                )
            } else {
                listaActual.removeAt(indiceEncontrado)
            }
            _listaDeElementosEnPedido.value = listaActual
        }
    }

    fun incrementarCantidadDeElemento(elementoAIncrementar: ElementoPedidoActual) {
        val listaActual = _listaDeElementosEnPedido.value.toMutableList()
        val indiceEncontrado = listaActual.indexOfFirst { elementoActual ->
            elementoActual.producto.identificadorProducto == elementoAIncrementar.producto.identificadorProducto
        }

        if (indiceEncontrado != -1) {
            val elementoEncontrado = listaActual[indiceEncontrado]
            listaActual[indiceEncontrado] = elementoEncontrado.copy(
                cantidadSolicitada = elementoEncontrado.cantidadSolicitada + 1
            )
            _listaDeElementosEnPedido.value = listaActual
        }
    }

    fun decrementarCantidadDeElemento(elementoADecrementar: ElementoPedidoActual) {
        decrementarProductoPorIdentificador(elementoADecrementar.producto.identificadorProducto)
    }

    fun eliminarElementoDePedido(elementoAEliminar: ElementoPedidoActual) {
        val listaActual = _listaDeElementosEnPedido.value.toMutableList()
        listaActual.removeAll { elementoActual ->
            elementoActual.producto.identificadorProducto == elementoAEliminar.producto.identificadorProducto
        }
        _listaDeElementosEnPedido.value = listaActual
    }

    fun actualizarModificadoresDeElemento(elementoAEditar: ElementoPedidoActual, nuevosModificadores: String) {
        val listaActual = _listaDeElementosEnPedido.value.toMutableList()
        val indiceEncontrado = listaActual.indexOfFirst { elementoActual ->
            elementoActual.producto.identificadorProducto == elementoAEditar.producto.identificadorProducto
        }

        if (indiceEncontrado != -1) {
            listaActual[indiceEncontrado] = listaActual[indiceEncontrado].copy(
                modificadoresTexto = nuevosModificadores
            )
            _listaDeElementosEnPedido.value = listaActual
        }
    }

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
            sumaAcumulada += (elementoActual.producto.precioProducto * elementoActual.cantidadSolicitada)
        }
        return sumaAcumulada
    }

    fun confirmarYGuardarComanda(alFinalizarExitosamente: (Comanda) -> Unit) {
        if (_listaDeElementosEnPedido.value.isEmpty()) return

        val resumenDetallesConstruido = StringBuilder()
        for (elementoActual in _listaDeElementosEnPedido.value) {
            resumenDetallesConstruido.append("${elementoActual.cantidadSolicitada}x ${elementoActual.producto.nombreProducto}")
            if (elementoActual.modificadoresTexto.isNotBlank()) {
                resumenDetallesConstruido.append(" (${elementoActual.modificadoresTexto})")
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
            detallesEspecificos = resumenDetallesConstruido.toString()
        )

        viewModelScope.launch {
            repositorioYoliPOS.insertarComanda(nuevaComanda)
            limpiarFormularioDePedido()
            alFinalizarExitosamente(nuevaComanda)
        }
    }

    fun limpiarFormularioDePedido() {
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
            if (listaCompletaCacheada.isEmpty()) {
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