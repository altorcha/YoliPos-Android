package com.example.yolipos.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yolipos.data.local.GestorPreferencias
import com.example.yolipos.domain.RepositorioYoliPOS
import com.example.yolipos.model.Comanda
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CierreDeCajaViewModel(
    private val repositorioYoliPOS: RepositorioYoliPOS,
    private val gestorPreferencias: GestorPreferencias
) : ViewModel() {

    private val _listaDeComandasEnRango = MutableStateFlow<List<Comanda>>(emptyList())
    val listaDeComandasEnRango: StateFlow<List<Comanda>> = _listaDeComandasEnRango.asStateFlow()

    private val _fechaInicioMilisegundos = mutableStateOf(obtenerInicioDelDiaActual())
    val fechaInicioMilisegundos: State<Long> = _fechaInicioMilisegundos

    private val _fechaFinMilisegundos = mutableStateOf(obtenerFinDelDiaActual())
    val fechaFinMilisegundos: State<Long> = _fechaFinMilisegundos

    private val _totalEfectivoCalculado = mutableStateOf(0.0)
    val totalEfectivoCalculado: State<Double> = _totalEfectivoCalculado

    private val _totalTransferenciaCalculado = mutableStateOf(0.0)
    val totalTransferenciaCalculado: State<Double> = _totalTransferenciaCalculado

    private val _totalVentasGlobalCalculado = mutableStateOf(0.0)
    val totalVentasGlobalCalculado: State<Double> = _totalVentasGlobalCalculado

    private val _nombreCajeroActual = mutableStateOf("")
    val nombreCajeroActual: State<String> = _nombreCajeroActual

    private val _cajaAbiertaActualmente = mutableStateOf(false)
    val cajaAbiertaActualmente: State<Boolean> = _cajaAbiertaActualmente

    private val _horaAperturaTurno = mutableStateOf("")
    val horaAperturaTurno: State<String> = _horaAperturaTurno

    private var trabajoConsultaActiva: Job? = null

    init {
        cargarPreferenciasDelTurno()
        consultarComandasDelDiaActual()
    }

    fun cargarPreferenciasDelTurno() {
        _nombreCajeroActual.value = gestorPreferencias.obtenerNombreCajero()
        _cajaAbiertaActualmente.value = gestorPreferencias.obtenerEstadoCaja()
        _horaAperturaTurno.value = gestorPreferencias.obtenerHoraApertura()
    }

    fun abrirTurnoDeCaja(nombreDelCajero: String, horaActualTexto: String) {
        gestorPreferencias.guardarConfiguracionTurno(
            nombreCajero = nombreDelCajero,
            cajaAbierta = true,
            temaOscuroActivado = gestorPreferencias.obtenerEstadoTemaOscuro(),
            horaApertura = horaActualTexto
        )
        cargarPreferenciasDelTurno()
    }

    fun cerrarTurnoDeCaja() {
        gestorPreferencias.guardarConfiguracionTurno(
            nombreCajero = _nombreCajeroActual.value,
            cajaAbierta = false,
            temaOscuroActivado = gestorPreferencias.obtenerEstadoTemaOscuro(),
            horaApertura = _horaAperturaTurno.value
        )
        cargarPreferenciasDelTurno()
    }


    fun consultarComandasDelDiaActual() {
        _fechaInicioMilisegundos.value = obtenerInicioDelDiaActual()
        _fechaFinMilisegundos.value = obtenerFinDelDiaActual()
        consultarComandasPorRangoDeFechas()
    }

    fun actualizarRangoDeFechas(nuevaFechaInicio: Long, nuevaFechaFin: Long) {
        _fechaInicioMilisegundos.value = nuevaFechaInicio
        _fechaFinMilisegundos.value = nuevaFechaFin
        consultarComandasPorRangoDeFechas()
    }

    fun consultarComandasPorRangoDeFechas() {
        trabajoConsultaActiva?.cancel()
        trabajoConsultaActiva = viewModelScope.launch {
            repositorioYoliPOS.obtenerComandasPorRangoDeFechas(
                fechaInicio = _fechaInicioMilisegundos.value,
                fechaFin = _fechaFinMilisegundos.value
            ).collect { listaDeComandasObtenida ->
                _listaDeComandasEnRango.value = listaDeComandasObtenida
                calcularTotalesDeVenta(listaDeComandasObtenida)
            }
        }
    }

    private fun calcularTotalesDeVenta(listaDeComandas: List<Comanda>) {
        var acumuladoEfectivo = 0.0
        var acumuladoTransferencia = 0.0

        for (comandaActual in listaDeComandas) {
            if (comandaActual.metodoDePago == "Efectivo") {
                acumuladoEfectivo += comandaActual.montoTotal
            } else if (comandaActual.metodoDePago == "Transferencia") {
                acumuladoTransferencia += comandaActual.montoTotal
            }
        }

        _totalEfectivoCalculado.value = acumuladoEfectivo
        _totalTransferenciaCalculado.value = acumuladoTransferencia
        _totalVentasGlobalCalculado.value = acumuladoEfectivo + acumuladoTransferencia
    }

    private fun obtenerInicioDelDiaActual(): Long {
        val calendarioInicio = Calendar.getInstance()
        calendarioInicio.set(Calendar.HOUR_OF_DAY, 0)
        calendarioInicio.set(Calendar.MINUTE, 0)
        calendarioInicio.set(Calendar.SECOND, 0)
        calendarioInicio.set(Calendar.MILLISECOND, 0)
        return calendarioInicio.timeInMillis
    }

    private fun obtenerFinDelDiaActual(): Long {
        val calendarioFin = Calendar.getInstance()
        calendarioFin.set(Calendar.HOUR_OF_DAY, 23)
        calendarioFin.set(Calendar.MINUTE, 59)
        calendarioFin.set(Calendar.SECOND, 59)
        calendarioFin.set(Calendar.MILLISECOND, 999)
        return calendarioFin.timeInMillis
    }

    fun formatearMilisegundosAFechaTexto(milisegundos: Long): String {
        val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return formatoFecha.format(Date(milisegundos))
    }
}