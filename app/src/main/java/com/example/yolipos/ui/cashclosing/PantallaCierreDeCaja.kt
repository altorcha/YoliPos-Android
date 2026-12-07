package com.example.yolipos.ui.cashclosing

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yolipos.model.Comanda
import com.example.yolipos.ui.components.BotonVerComprobante
import com.example.yolipos.viewmodel.CierreDeCajaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import androidx.compose.foundation.lazy.itemsIndexed
import java.util.Calendar
import com.example.yolipos.ui.components.tourTarget

internal fun rankingProductos(comandas: List<Comanda>): List<Pair<String, Int>> {
    val conteo = mutableMapOf<String, Int>()
    for (comanda in comandas) {
        for (parte in comanda.detallesEspecificos.split(";")) {
            val texto = parte.trim()
            val cantidad = texto.substringBefore("x ", "").toIntOrNull() ?: continue
            val nombre = texto.substringAfter("x ").substringBefore(" (").trim()
            conteo[nombre] = (conteo[nombre] ?: 0) + cantidad
        }
    }
    return conteo.entries.sortedByDescending { it.value }.map { it.key to it.value }
}
internal fun dinero(monto: Double) = String.format(Locale.US, "$%.2f", monto)

internal fun textoDiferencia(d: Double) = when {
    abs(d) < 0.01 -> "Caja cuadrada"
    d > 0 -> "Sobrante: ${dinero(d)}"
    else -> "Faltante: ${dinero(-d)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCierreDeCaja(
    cierreDeCajaViewModel: CierreDeCajaViewModel,
    modificadorVisual: Modifier = Modifier
) {
    val vm = cierreDeCajaViewModel
    val comandas by vm.listaDeComandasEnRango.collectAsState()
    val cortes by vm.listaDeCortes.collectAsState(initial = emptyList())
    val efectivo by vm.totalEfectivoCalculado
    val transferencia by vm.totalTransferenciaCalculado
    val total by vm.totalVentasGlobalCalculado
    val filtro by vm.filtroPeriodoSeleccionado
    val etiqueta by vm.etiquetaFechaMostrada
    val cajero by vm.nombreCajeroActual
    val abierta by vm.cajaAbiertaActualmente
    val apertura by vm.horaAperturaTurno
    val efectivoTurno by vm.efectivoDelTurno
    val fondo by vm.fondoInicial
    val contexto = LocalContext.current

    var pestana by remember { mutableIntStateOf(0) }
    var dialogoAbrir by remember { mutableStateOf(false) }
    var dialogoCerrar by remember { mutableStateOf(false) }
    var calendario by remember { mutableStateOf(false) }
    var nombreInput by remember { mutableStateOf("") }
    var montoInput by remember { mutableStateOf("") }
    val estadoFecha = rememberDatePickerState()
    val vendidas = comandas.count { it.estadoComanda != "Cancelado" && it.fechaPago > 0 }
    val porCobrar = comandas.filter { it.estadoComanda != "Cancelado" && it.fechaPago == 0L }
        .sumOf { it.montoTotal }

    val todas by vm.todasLasComandas.collectAsState(initial = emptyList())
    val menu by vm.productosDelMenu.collectAsState(initial = emptyList())
    var periodoTop by remember { mutableStateOf("Hoy") }
    val ranking = remember(todas, periodoTop) {
        val atras = when (periodoTop) { "7 días" -> 6; "30 días" -> 29; else -> 0 }
        val inicio = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -atras)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        rankingProductos(todas.filter { it.estadoComanda != "Cancelado" && it.fechaHoraRegistro >= inicio })
    }

    LaunchedEffect(Unit) {
        if (filtro == "Hoy") vm.consultarComandasDelDiaActual()
    }

    if (dialogoAbrir) {
        AlertDialog(
            onDismissRequest = { dialogoAbrir = false },
            title = { Text("Abrir turno") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nombreInput, { nombreInput = it }, label = { Text("Nombre del cajero") }, singleLine = true)
                    CampoMonto("Fondo inicial", montoInput) { montoInput = it }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nombreInput.isNotBlank(),
                    onClick = {
                        vm.guardarFondoInicial(montoInput.toDoubleOrNull() ?: 0.0)
                        vm.abrirTurnoDeCaja(nombreInput.trim(), vm.formatearMilisegundosAFechaTexto(System.currentTimeMillis()))
                        dialogoAbrir = false
                    }
                ) { Text("Abrir") }
            },
            dismissButton = { TextButton(onClick = { dialogoAbrir = false }) { Text("Cancelar") } }
        )
    }

    if (dialogoCerrar) {
        val contado = montoInput.toDoubleOrNull()
        val esperado = fondo + efectivoTurno
        AlertDialog(
            onDismissRequest = { dialogoCerrar = false },
            title = { Text("Cerrar turno") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fondo ${dinero(fondo)} + ventas ${dinero(efectivoTurno)}")
                    Text("Esperado: ${dinero(esperado)}", fontWeight = FontWeight.Bold)
                    CampoMonto("Efectivo contado", montoInput) { montoInput = it }
                    if (contado != null) Text(textoDiferencia(contado - esperado))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = contado != null,
                    onClick = {
                        vm.cerrarTurnoDeCaja(contado ?: 0.0)
                        dialogoCerrar = false
                    }
                ) { Text("Confirmar cierre") }
            },
            dismissButton = { TextButton(onClick = { dialogoCerrar = false }) { Text("Cancelar") } }
        )
    }

    if (calendario) {
        DatePickerDialog(
            onDismissRequest = { calendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoFecha.selectedDateMillis?.let { vm.seleccionarFechaDesdeCalendario(it) }
                    calendario = false
                }) { Text("Consultar") }
            },
            dismissButton = { TextButton(onClick = { calendario = false }) { Text("Cancelar") } }
        ) { DatePicker(state = estadoFecha) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Caja", fontWeight = FontWeight.Bold) },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { relleno ->
        Column(modificadorVisual.fillMaxSize().padding(relleno)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (abierta) "Turno de $cajero" else "Caja cerrada", fontWeight = FontWeight.Bold)
                    Text(
                        if (abierta) "Desde $apertura" else "Abre un turno para vender",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(modifier = Modifier.tourTarget("caja_turno"), onClick = {
                    montoInput = ""
                    if (abierta) vm.calcularTotalesDelTurno { dialogoCerrar = true }
                    else dialogoAbrir = true
                }) { Text(if (abierta) "Cerrar turno" else "Abrir turno") }
            }

            PrimaryTabRow(selectedTabIndex = pestana, modifier = Modifier.tourTarget("caja_pestanas")) {
                listOf("Ventas", "Cortes", "Más vendidos").forEachIndexed { i, nombre ->
                    Tab(selected = pestana == i, onClick = { pestana = i }, text = { Text(nombre) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (pestana == 0) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(filtro == "Hoy", { vm.consultarComandasDelDiaActual() }, { Text("Hoy") })
                            FilterChip(filtro == "Ayer", { vm.consultarComandasDeAyer() }, { Text("Ayer") })
                            FilterChip(
                                selected = filtro == "Calendario",
                                onClick = { calendario = true },
                                label = { Text(if (filtro == "Calendario") etiqueta else "Fecha") },
                                leadingIcon = { Icon(Icons.Default.DateRange, null, Modifier.size(16.dp)) }
                            )
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("$vendidas ventas", style = MaterialTheme.typography.bodySmall)
                                Text(dinero(total), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                Text("Efectivo: ${dinero(efectivo)}")
                                Text("Transferencia: ${dinero(transferencia)}")
                                Text("Por cobrar: ${dinero(porCobrar)}", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (comandas.isEmpty()) item { Text("Sin comandas en este periodo.") }
                    items(comandas, key = { it.identificadorComanda }) { FilaResumenComandaAuditoria(it) }
                } else if (pestana == 2) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Hoy", "7 días", "30 días").forEach { p ->
                                FilterChip(periodoTop == p, { periodoTop = p }, { Text(p) })
                            }
                        }
                    }
                    if (ranking.isEmpty()) item { Text("Sin ventas en este periodo.") }
                    itemsIndexed(ranking, key = { _, r -> r.first }) { i, r ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${i + 1}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp))
                                Text(r.first, Modifier.weight(1f))
                                Text("${r.second} pzas", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val sinVentas = menu.map { it.nombreProducto }.filter { n -> ranking.none { it.first == n } }
                    if (sinVentas.isNotEmpty()) {
                        item { Text("Sin ventas en el periodo", fontWeight = FontWeight.Bold) }
                        item { Text(sinVentas.joinToString(", "), style = MaterialTheme.typography.bodySmall) }
                    }
                } else {
                    if (cortes.isEmpty()) item { Text("Aún no hay cortes guardados.") }
                    items(cortes, key = { it.id }) { corte ->
                        val diferencia = corte.contado - (corte.fondo + corte.efectivo)
                        val fecha = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
                            .format(Date(corte.fechaCierre))
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("$fecha • ${corte.cajero}", fontWeight = FontWeight.Bold)
                                    Text("Contado: ${dinero(corte.contado)}")
                                    Text(
                                        textoDiferencia(diferencia),
                                        color = if (diferencia < -0.01) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    val resumen = "*Corte Tortas Yoli*\n" +
                                            "Cajero: ${corte.cajero}\n" +
                                            "Apertura: ${corte.apertura}\n" +
                                            "Cierre: $fecha\n" +
                                            "Fondo: ${dinero(corte.fondo)}\n" +
                                            "Ventas en efectivo: ${dinero(corte.efectivo)}\n" +
                                            "Transferencias: ${dinero(corte.transferencia)}\n" +
                                            "*Total vendido: ${dinero(corte.efectivo + corte.transferencia)}*\n" +
                                            "Efectivo esperado: ${dinero(corte.fondo + corte.efectivo)}\n" +
                                            "Efectivo contado: ${dinero(corte.contado)}\n" +
                                            textoDiferencia(diferencia)
                                    val intent = Intent(Intent.ACTION_SEND)
                                        .setType("text/plain")
                                        .putExtra(Intent.EXTRA_TEXT, resumen)
                                    contexto.startActivity(Intent.createChooser(intent, "Compartir corte"))
                                }) {
                                    Icon(Icons.Default.Share, contentDescription = "Compartir corte")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoMonto(etiqueta: String, valor: String, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        prefix = { Text("$") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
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
                        text = "$horaVentaTexto • ${if (comanda.fechaPago == 0L) "POR COBRAR" else comanda.metodoDePago} • ${comanda.estadoComanda}",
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
                if (comanda.rutaComprobante.isNotBlank()) {
                    BotonVerComprobante(comanda.rutaComprobante)
                }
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
