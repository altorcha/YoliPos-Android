package com.example.yolipos.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yolipos.data.local.preferences.GestorPreferencias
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
import java.util.TimeZone
import kotlinx.coroutines.flow.first

class CierreDeCajaViewModel(
    private val repositorioYoliPOS: RepositorioYoliPOS,
    private val gestorPreferencias: GestorPreferencias
) : ViewModel() {

    private val _listaDeComandasEnRango = MutableStateFlow<List<Comanda>>(emptyList())
    val listaDeComandasEnRango: StateFlow<List<Comanda>> = _listaDeComandasEnRango.asStateFlow()

    private val _fechaInicioMilisegundos = mutableStateOf(obtenerInicioDeDiaOffset(0))
    val fechaInicioMilisegundos: State<Long> = _fechaInicioMilisegundos

    private val _fechaFinMilisegundos = mutableStateOf(obtenerFinDeDiaOffset(0))
    val fechaFinMilisegundos: State<Long> = _fechaFinMilisegundos

    private val _filtroPeriodoSeleccionado = mutableStateOf("Hoy")
    val filtroPeriodoSeleccionado: State<String> = _filtroPeriodoSeleccionado

    private val _etiquetaFechaMostrada = mutableStateOf("Hoy")
    val etiquetaFechaMostrada: State<String> = _etiquetaFechaMostrada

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

    private val _efectivoDelTurno = mutableStateOf(0.0)
    val efectivoDelTurno: State<Double> = _efectivoDelTurno

    private val _transferenciaDelTurno = mutableStateOf(0.0)
    val transferenciaDelTurno: State<Double> = _transferenciaDelTurno

    private val _fondoInicial = mutableStateOf(0.0)
    val fondoInicial: State<Double> = _fondoInicial

    fun guardarFondoInicial(monto: Double) = gestorPreferencias.guardarFondoInicial(monto)
    fun calcularTotalesDelTurno(alTerminar: () -> Unit) {
        viewModelScope.launch {
            val inicio = gestorPreferencias.obtenerInicioTurno()
            val pagadas = repositorioYoliPOS.obtenerTodasLasComandas().first().filter {
                it.estadoComanda != "Cancelado" && it.fechaPago > 0 && it.fechaPago >= inicio
            }
            _efectivoDelTurno.value =
                pagadas.filter { it.metodoDePago == "Efectivo" }.sumOf { it.montoTotal }
            _transferenciaDelTurno.value =
                pagadas.filter { it.metodoDePago == "Transferencia" }.sumOf { it.montoTotal }
            _fondoInicial.value = gestorPreferencias.obtenerFondoInicial()
            alTerminar()
        }
    }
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
        gestorPreferencias.guardarInicioTurno(System.currentTimeMillis())
        gestorPreferencias.guardarConfiguracionTurno(
            nombreCajero = nombreDelCajero,
            cajaAbierta = true,
            temaOscuroActivado = gestorPreferencias.obtenerEstadoTemaOscuro(),
            horaApertura = horaActualTexto
        )
        cargarPreferenciasDelTurno()
    }
    val listaDeCortes = repositorioYoliPOS.obtenerCortes()
    val todasLasComandas = repositorioYoliPOS.obtenerTodasLasComandas()
    val productosDelMenu = repositorioYoliPOS.obtenerTodosLosProductos()
    fun cerrarTurnoDeCaja(contado: Double) {
        val corte = com.example.yolipos.data.local.entities.CorteEntidad(
            cajero = _nombreCajeroActual.value,
            apertura = _horaAperturaTurno.value,
            fechaCierre = System.currentTimeMillis(),
            fondo = _fondoInicial.value,
            efectivo = _efectivoDelTurno.value,
            transferencia = _transferenciaDelTurno.value,
            contado = contado
        )
        viewModelScope.launch { repositorioYoliPOS.insertarCorte(corte) }

        gestorPreferencias.guardarConfiguracionTurno(
            nombreCajero = _nombreCajeroActual.value,
            cajaAbierta = false,
            temaOscuroActivado = gestorPreferencias.obtenerEstadoTemaOscuro(),
            horaApertura = _horaAperturaTurno.value
        )
        cargarPreferenciasDelTurno()
    }

    fun consultarComandasDelDiaActual() {
        _filtroPeriodoSeleccionado.value = "Hoy"
        _etiquetaFechaMostrada.value = "Hoy"
        _fechaInicioMilisegundos.value = obtenerInicioDeDiaOffset(0)
        _fechaFinMilisegundos.value = obtenerFinDeDiaOffset(0)
        consultarComandasPorRangoDeFechas()
    }

    fun consultarComandasDeAyer() {
        _filtroPeriodoSeleccionado.value = "Ayer"
        _etiquetaFechaMostrada.value = "Ayer"
        _fechaInicioMilisegundos.value = obtenerInicioDeDiaOffset(-1)
        _fechaFinMilisegundos.value = obtenerFinDeDiaOffset(-1)
        consultarComandasPorRangoDeFechas()
    }


    fun seleccionarFechaDesdeCalendario(fechaUtcMilisegundos: Long) {
        val calendarioUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendarioUtc.timeInMillis = fechaUtcMilisegundos

        val calendarioLocalInicio = Calendar.getInstance().apply {
            set(Calendar.YEAR, calendarioUtc.get(Calendar.YEAR))
            set(Calendar.MONTH, calendarioUtc.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, calendarioUtc.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val calendarioLocalFin = Calendar.getInstance().apply {
            set(Calendar.YEAR, calendarioUtc.get(Calendar.YEAR))
            set(Calendar.MONTH, calendarioUtc.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, calendarioUtc.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        val formatoSoloFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val textoFechaSeleccionada = formatoSoloFecha.format(Date(calendarioLocalInicio.timeInMillis))

        _filtroPeriodoSeleccionado.value = "Calendario"
        _etiquetaFechaMostrada.value = textoFechaSeleccionada
        _fechaInicioMilisegundos.value = calendarioLocalInicio.timeInMillis
        _fechaFinMilisegundos.value = calendarioLocalFin.timeInMillis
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

        for (comandaActual in listaDeComandas.filter { it.estadoComanda != "Cancelado" && it.fechaPago > 0 }) {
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

    private fun obtenerInicioDeDiaOffset(diasDesplazamiento: Int): Long {
        val calendarioInicio = Calendar.getInstance()
        calendarioInicio.add(Calendar.DAY_OF_YEAR, diasDesplazamiento)
        calendarioInicio.set(Calendar.HOUR_OF_DAY, 0)
        calendarioInicio.set(Calendar.MINUTE, 0)
        calendarioInicio.set(Calendar.SECOND, 0)
        calendarioInicio.set(Calendar.MILLISECOND, 0)
        return calendarioInicio.timeInMillis
    }

    private fun obtenerFinDeDiaOffset(diasDesplazamiento: Int): Long {
        val calendarioFin = Calendar.getInstance()
        calendarioFin.add(Calendar.DAY_OF_YEAR, diasDesplazamiento)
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