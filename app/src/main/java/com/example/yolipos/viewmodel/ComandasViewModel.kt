package com.example.yolipos.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yolipos.domain.RepositorioYoliPOS
import com.example.yolipos.model.Comanda
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
class ComandasViewModel(
    private val repositorioYoliPOS: RepositorioYoliPOS
) : ViewModel() {

    private val _listaDeComandas = MutableStateFlow<List<Comanda>>(emptyList())
    val listaDeComandas: StateFlow<List<Comanda>> = _listaDeComandas.asStateFlow()

    private val _filtroEstadoSeleccionado = mutableStateOf("Activos")
    val filtroEstadoSeleccionado: State<String> = _filtroEstadoSeleccionado

    private val _estaCargandoInformacion = mutableStateOf(false)
    val estaCargandoInformacion: State<Boolean> = _estaCargandoInformacion

    private var trabajoConsultaActiva: Job? = null

    init {
        cargarComandasSegunFiltro()
    }

    fun cargarComandasSegunFiltro() {
        trabajoConsultaActiva?.cancel()
        trabajoConsultaActiva = viewModelScope.launch {
            _estaCargandoInformacion.value = true
            val filtroActual = _filtroEstadoSeleccionado.value

            val flujoComandas = when (filtroActual) {
                "Activos" -> repositorioYoliPOS.obtenerTodasLasComandas()
                "Entregados" -> repositorioYoliPOS.obtenerComandasPorEstado("Entregado")
                "Cancelados" -> repositorioYoliPOS.obtenerComandasPorEstado("Cancelado")
                else -> repositorioYoliPOS.obtenerComandasPorEstado(filtroActual)
            }

            flujoComandas.collect { listaObtenida ->
                val listaFiltrada = if (filtroActual == "Activos") {
                    listaObtenida.filter { comandaActual ->
                        comandaActual.estadoComanda !in listOf("Entregado", "Cancelado")
                    }
                } else {
                    listaObtenida
                }
                _listaDeComandas.value = listaFiltrada
                _estaCargandoInformacion.value = false
            }
        }
    }

    fun cambiarFiltroDeEstado(nuevoFiltro: String) {
        _filtroEstadoSeleccionado.value = nuevoFiltro
        cargarComandasSegunFiltro()
    }

    fun cambiarEstadoDeComanda(identificadorComanda: Long, nuevoEstadoOperativo: String) {
        viewModelScope.launch {
            repositorioYoliPOS.actualizarEstadoComanda(
                identificadorComanda,
                nuevoEstadoOperativo
            )
        }
    }

    fun cobrarComanda(id: Long, metodo: String, ruta: String) {
        viewModelScope.launch { repositorioYoliPOS.registrarPago(id, metodo, ruta) }
    }

    fun eliminarComandaExistente(comandaAEliminar: Comanda) {
        viewModelScope.launch {
            repositorioYoliPOS.eliminarComanda(comandaAEliminar)
        }
    }
}