package com.example.yolipos.ui.cashclosing

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yolipos.model.Comanda
import com.example.yolipos.viewmodel.CierreDeCajaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCierreDeCaja(
    cierreDeCajaViewModel: CierreDeCajaViewModel,
    modificadorVisual: Modifier = Modifier
) {
    val listaDeComandasEnRango by cierreDeCajaViewModel.listaDeComandasEnRango.collectAsState()
    val totalEfectivoCalculado by cierreDeCajaViewModel.totalEfectivoCalculado
    val totalTransferenciaCalculado by cierreDeCajaViewModel.totalTransferenciaCalculado
    val totalVentasGlobalCalculado by cierreDeCajaViewModel.totalVentasGlobalCalculado

    val filtroPeriodoSeleccionado by cierreDeCajaViewModel.filtroPeriodoSeleccionado
    val etiquetaFechaMostrada by cierreDeCajaViewModel.etiquetaFechaMostrada

    val nombreCajeroActual by cierreDeCajaViewModel.nombreCajeroActual
    val cajaAbiertaActualmente by cierreDeCajaViewModel.cajaAbiertaActualmente
    val horaAperturaTurno by cierreDeCajaViewModel.horaAperturaTurno

    var campoNombreCajeroInput by remember { mutableStateOf(nombreCajeroActual) }
    var mostrarDialogoArqueoCierre by remember { mutableStateOf(false) }
    var efectivoFisicoContadoInput by remember { mutableStateOf("") }
    var mostrarSelectorCalendario by remember { mutableStateOf(false) }

    val estadoSelectorFecha = rememberDatePickerState(
        initialSelectedDateMillis = System.currentTimeMillis()
    )

    LaunchedEffect(Unit) {
        if (filtroPeriodoSeleccionado == "Hoy") {
            cierreDeCajaViewModel.consultarComandasDelDiaActual()
        }
    }

    // Diálogo de confirmación y conteo físico de efectivo al cerrar turno
    if (mostrarDialogoArqueoCierre) {
        val montoFisicoNumerico = efectivoFisicoContadoInput.toDoubleOrNull() ?: 0.0
        val diferenciaArqueo = montoFisicoNumerico - totalEfectivoCalculado

        AlertDialog(
            onDismissRequest = { mostrarDialogoArqueoCierre = false },
            title = {
                Text(
                    text = "Arqueo y Cierre de Turno",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cajero: $nombreCajeroActual",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Efectivo esperado en sistema: $%.2f",
                            totalEfectivoCalculado
                        ),
                        fontSize = 14.sp
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Transferencias registradas: $%.2f",
                            totalTransferenciaCalculado
                        ),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = efectivoFisicoContadoInput,
                        onValueChange = { valorIngresado ->
                            efectivoFisicoContadoInput = valorIngresado
                        },
                        label = { Text("Efectivo contado en caja") },
                        prefix = { Text("$") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (efectivoFisicoContadoInput.isNotBlank()) {
                        when {
                            abs(diferenciaArqueo) < 0.01 -> {
                                Text(
                                    text = "¡Caja cuadrada! ($0.00 de diferencia)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF43A047)
                                )
                            }
                            diferenciaArqueo > 0 -> {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Sobrante en caja: +$%.2f",
                                        diferenciaArqueo
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            else -> {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Faltante en caja: -$%.2f",
                                        abs(diferenciaArqueo)
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        cierreDeCajaViewModel.cerrarTurnoDeCaja()
                        efectivoFisicoContadoInput = ""
                        mostrarDialogoArqueoCierre = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        text = "Confirmar Cierre",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarDialogoArqueoCierre = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Selector de calendario para consultar días anteriores
    if (mostrarSelectorCalendario) {
        DatePickerDialog(
            onDismissRequest = { mostrarSelectorCalendario = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val fechaSeleccionada = estadoSelectorFecha.selectedDateMillis
                        if (fechaSeleccionada != null) {
                            cierreDeCajaViewModel.seleccionarFechaDesdeCalendario(fechaSeleccionada)
                        }
                        mostrarSelectorCalendario = false
                    }
                ) {
                    Text(
                        text = "Consultar",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarSelectorCalendario = false }
                ) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = estadoSelectorFecha)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Cierre de Caja",
                        fontWeight = FontWeight.Bold
                    )
                },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(
                        onClick = { cierreDeCajaViewModel.consultarComandasPorRangoDeFechas() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar corte de caja"
                        )
                    }
                }
            )
        }
    ) { valoresDeRelleno ->
        LazyColumn(
            modifier = modificadorVisual
                .fillMaxSize()
                .padding(valoresDeRelleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bloque 1: Tarjeta compacta de estado de turno
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    if (cajaAbiertaActualmente) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Turno Activo",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF43A047)
                                )
                                Text(
                                    text = "Cajero: $nombreCajeroActual",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Apertura: $horaAperturaTurno",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                onClick = { mostrarDialogoArqueoCierre = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Cerrar Turno",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Caja Cerrada — Iniciar Nuevo Turno",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = campoNombreCajeroInput,
                                onValueChange = { textoNuevo -> campoNombreCajeroInput = textoNuevo },
                                label = { Text("Nombre del Cajero") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (campoNombreCajeroInput.isNotBlank()) {
                                        val horaActualFormateada = cierreDeCajaViewModel.formatearMilisegundosAFechaTexto(
                                            System.currentTimeMillis()
                                        )
                                        cierreDeCajaViewModel.abrirTurnoDeCaja(
                                            nombreDelCajero = campoNombreCajeroInput,
                                            horaActualTexto = horaActualFormateada
                                        )
                                    }
                                },
                                enabled = campoNombreCajeroInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Abrir Nuevo Turno",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Bloque 2: Filtros de fecha (Hoy / Ayer / Calendario)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = (filtroPeriodoSeleccionado == "Hoy"),
                        onClick = { cierreDeCajaViewModel.consultarComandasDelDiaActual() },
                        label = {
                            Text(
                                text = "Hoy",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )

                    FilterChip(
                        selected = (filtroPeriodoSeleccionado == "Ayer"),
                        onClick = { cierreDeCajaViewModel.consultarComandasDeAyer() },
                        label = {
                            Text(
                                text = "Ayer",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )

                    FilterChip(
                        selected = (filtroPeriodoSeleccionado == "Calendario"),
                        onClick = { mostrarSelectorCalendario = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Seleccionar fecha",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (filtroPeriodoSeleccionado == "Calendario") {
                                    etiquetaFechaMostrada
                                } else {
                                    "Elegir fecha"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
            }

            // Bloque 3: Resumen financiero
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Resumen ($etiquetaFechaMostrada)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TarjetaMetricaFinanciera(
                            tituloMetrica = "Efectivo",
                            montoMetrica = totalEfectivoCalculado,
                            colorFondo = Color(0xFFE8F5E9),
                            colorTexto = Color(0xFF1B5E20),
                            modificadorVisual = Modifier.weight(1f)
                        )

                        TarjetaMetricaFinanciera(
                            tituloMetrica = "Transferencia",
                            montoMetrica = totalTransferenciaCalculado,
                            colorFondo = Color(0xFFE3F2FD),
                            colorTexto = Color(0xFF0D47A1),
                            modificadorVisual = Modifier.weight(1f)
                        )
                    }

                    TarjetaMetricaFinanciera(
                        tituloMetrica = "Total Ventas Registradas",
                        montoMetrica = totalVentasGlobalCalculado,
                        colorFondo = MaterialTheme.colorScheme.primaryContainer,
                        colorTexto = MaterialTheme.colorScheme.onPrimaryContainer,
                        modificadorVisual = Modifier.fillMaxWidth()
                    )
                }
            }

            // Bloque 4: Encabezado del historial
            item {
                Text(
                    text = "Historial de Comandas (${listaDeComandasEnRango.size}):",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Bloque 5: Lista de comandas del periodo
            if (listaDeComandasEnRango.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se encontraron comandas registradas en este periodo.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = listaDeComandasEnRango,
                    key = { comandaActual -> comandaActual.identificadorComanda }
                ) { comandaActual ->
                    FilaResumenComandaAuditoria(comanda = comandaActual)
                }
            }
        }
    }
}

@Composable
fun TarjetaMetricaFinanciera(
    tituloMetrica: String,
    montoMetrica: Double,
    colorFondo: Color,
    colorTexto: Color,
    modificadorVisual: Modifier = Modifier
) {
    Card(
        modifier = modificadorVisual,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colorFondo)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = tituloMetrica,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colorTexto
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = String.format(Locale.US, "$%.2f", montoMetrica),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colorTexto
            )
        }
    }
}

@Composable
fun FilaResumenComandaAuditoria(
    comanda: Comanda,
    modificadorVisual: Modifier = Modifier
) {
    var estaExpandida by remember { mutableStateOf(false) }
    val formatoHora = SimpleDateFormat("hh:mm a", Locale.getDefault())
    val horaVentaTexto = formatoHora.format(Date(comanda.fechaHoraRegistro))

    val listaPlatillos = comanda.detallesEspecificos
        .split(";")
        .map { platilloTexto -> platilloTexto.trim() }
        .filter { platilloTexto -> platilloTexto.isNotBlank() }

    Card(
        modifier = modificadorVisual
            .fillMaxWidth()
            .animateContentSize()
            .clickable { estaExpandida = !estaExpandida },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "${comanda.nombreCliente} • ${comanda.origenPedido}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!estaExpandida) {
                        Text(
                            text = comanda.detallesEspecificos.ifBlank { "Sin detalles" },
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$horaVentaTexto • ${comanda.metodoDePago} • ${comanda.estadoComanda}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "$%.2f", comanda.montoTotal),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (estaExpandida) {
                            Icons.Default.ExpandLess
                        } else {
                            Icons.Default.ExpandMore
                        },
                        contentDescription = if (estaExpandida) "Ocultar detalle" else "Ver detalle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (estaExpandida) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (platilloActual in listaPlatillos) {
                        Text(
                            text = "• $platilloActual",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
