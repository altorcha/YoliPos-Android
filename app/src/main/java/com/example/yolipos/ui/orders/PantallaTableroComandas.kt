package com.example.yolipos.ui.orders

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.yolipos.ui.components.TarjetaComanda
import com.example.yolipos.util.notificarEstadoComanda
import com.example.yolipos.viewmodel.ComandasViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.yolipos.model.Comanda
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import com.example.yolipos.ui.components.tourTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaTableroComandas(
    comandasViewModel: ComandasViewModel,
    alNavegarANuevaComanda: () -> Unit = {},
    cajaAbierta: Boolean = true,
    alAbrirAyuda: () -> Unit = {},
    alEditarComanda: (Comanda) -> Unit = {},
    modificadorVisual: Modifier = Modifier
) {
    val comandas by comandasViewModel.listaDeComandas.collectAsState()
    val filtro by comandasViewModel.filtroEstadoSeleccionado
    val cargando by comandasViewModel.estaCargandoInformacion
    val contexto = LocalContext.current

    var dia by rememberSaveable { mutableStateOf("Hoy") }
    var mostrarCalendario by remember { mutableStateOf(false) }
    val estadoFecha = rememberDatePickerState()

    val pestanas = listOf("Activos", "Entregados", "Cancelados")
    val esHistorial = filtro == "Entregados" || filtro == "Cancelados"

    val formato = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    val diaBuscado = when (dia) {
        "Hoy" -> formato.format(Date())
        "Ayer" -> formato.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time)
        else -> dia
    }
    val visibles = if (!esHistorial) comandas.sortedBy { it.fechaHoraRegistro } else comandas
        .filter { dia == "Todas" || formato.format(Date(it.fechaHoraRegistro)) == diaBuscado }
        .sortedByDescending { it.fechaHoraRegistro }

    if (mostrarCalendario) {
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoFecha.selectedDateMillis?.let {
                        // El calendario entrega la fecha en UTC
                        val utc = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                        utc.timeZone = TimeZone.getTimeZone("UTC")
                        dia = utc.format(Date(it))
                    }
                    mostrarCalendario = false
                }) { Text("Consultar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = estadoFecha) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tablero de Cocina", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = alAbrirAyuda, modifier = Modifier.tourTarget("cocina_ayuda")) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Ver recorrido")
                    }
                },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            if (!esHistorial) {
                ExtendedFloatingActionButton(
                    modifier = Modifier.tourTarget("cocina_nueva"),
                    onClick = alNavegarANuevaComanda,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nueva comanda") }
                )
            }
        }
    ) { relleno ->
        Column(modificadorVisual.fillMaxSize().padding(relleno)) {
            val indice = if (esHistorial) pestanas.indexOf(filtro) else 0
            PrimaryTabRow(selectedTabIndex = indice, modifier = Modifier.tourTarget("cocina_pestanas")) {
                pestanas.forEachIndexed { i, nombre ->
                    Tab(
                        selected = i == indice,
                        onClick = { comandasViewModel.cambiarFiltroDeEstado(nombre) },
                        text = { Text(nombre) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .tourTarget("cocina_filtros")
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (esHistorial) {
                    val fechaElegida = dia !in listOf("Hoy", "Ayer", "Todas")
                    ChipFiltro("Hoy", dia == "Hoy") { dia = "Hoy" }
                    ChipFiltro("Ayer", dia == "Ayer") { dia = "Ayer" }
                    FilterChip(
                        selected = fechaElegida,
                        onClick = { mostrarCalendario = true },
                        label = { Text(if (fechaElegida) dia else "Fecha") },
                        leadingIcon = {
                            Icon(Icons.Default.DateRange, contentDescription = null, Modifier.size(16.dp))
                        }
                    )
                    ChipFiltro("Todas", dia == "Todas") { dia = "Todas" }
                } else {
                    listOf("Activos", "Pendiente", "En preparación", "Listo").forEach { estado ->
                        ChipFiltro(if (estado == "Activos") "Todos" else estado, filtro == estado) {
                            comandasViewModel.cambiarFiltroDeEstado(estado)
                        }
                    }
                }
            }

            if (cargando) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            } else if (visibles.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text("No hay comandas en este filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp)
                ) {
                    items(visibles, key = { it.identificadorComanda }) { comanda ->
                        TarjetaComanda(
                            modificadorVisual = if (comanda === visibles.first()) Modifier.tourTarget("cocina_tarjeta") else Modifier,
                            comanda = comanda,
                            alEditar = { alEditarComanda(comanda) },
                            cajaAbierta = cajaAbierta,
                            alCobrar = { metodo, ruta ->
                                comandasViewModel.cobrarComanda(comanda.identificadorComanda, metodo, ruta)
                            },
                            alCambiarEstadoComanda = { nuevo ->
                                comandasViewModel.cambiarEstadoDeComanda(comanda.identificadorComanda, nuevo)
                                notificarEstadoComanda(contexto, comanda.copy(estadoComanda = nuevo))
                            },
                            alEliminarComanda = {
                                comandasViewModel.cambiarEstadoDeComanda(it.identificadorComanda, "Cancelado")
                                notificarEstadoComanda(contexto, it.copy(estadoComanda = "Entregado"))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipFiltro(texto: String, seleccionado: Boolean, alPulsar: () -> Unit) {
    FilterChip(selected = seleccionado, onClick = alPulsar, label = { Text(texto) })
}