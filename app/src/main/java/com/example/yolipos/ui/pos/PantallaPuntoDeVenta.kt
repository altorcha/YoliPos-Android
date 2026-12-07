package com.example.yolipos.ui.pos

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.yolipos.R
import com.example.yolipos.model.Producto
import com.example.yolipos.ui.components.GrupoChipsSeleccionMultiple
import com.example.yolipos.ui.components.GrupoChipsSeleccionUnica
import com.example.yolipos.ui.components.StepperCantidad
import com.example.yolipos.viewmodel.ElementoPedidoActual
import com.example.yolipos.viewmodel.PuntoDeVentaViewModel
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import com.example.yolipos.util.notificarEstadoComanda
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.draw.alpha
import com.example.yolipos.ui.components.SelectorComprobante
import com.example.yolipos.viewmodel.OPCIONES_MODIFICADORES
import com.example.yolipos.viewmodel.etiquetaModificador
import androidx.compose.material3.Switch
import com.example.yolipos.ui.components.tourTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPuntoDeVenta(
    puntoDeVentaViewModel: PuntoDeVentaViewModel,
    alConfirmarComandaExitosa: () -> Unit,
    modificadorVisual: Modifier = Modifier,
    alRegresarACocina: () -> Unit = {},
    cajaAbierta: Boolean = true
) {
    val listaDeProductosDisponibles by puntoDeVentaViewModel.listaDeProductosDisponibles.collectAsState()
    val categoriaSeleccionada by puntoDeVentaViewModel.categoriaSeleccionada
    val textoBusquedaProducto by puntoDeVentaViewModel.textoBusquedaProducto
    val listaDeElementosEnPedido by puntoDeVentaViewModel.listaDeElementosEnPedido.collectAsState()
    val nombreDelClienteInput by puntoDeVentaViewModel.nombreDelClienteInput
    val origenDelPedidoSeleccionado by puntoDeVentaViewModel.origenDelPedidoSeleccionado
    val metodoDePagoSeleccionado by puntoDeVentaViewModel.metodoDePagoSeleccionado
    val contextoActual = LocalContext.current
    val comandaEnEdicion by puntoDeVentaViewModel.comandaEnEdicion


    var mostrarAdminMenu by remember { mutableStateOf(false) }
    val todosLosProductos by puntoDeVentaViewModel.todosLosProductos.collectAsState(initial = emptyList())

    if (mostrarAdminMenu) {
        DialogoAdministrarMenu(
            productos = todosLosProductos,
            alGuardar = { puntoDeVentaViewModel.guardarProducto(it) },
            alEliminar = { puntoDeVentaViewModel.eliminarProducto(it) },
            alCerrar = { mostrarAdminMenu = false }
        )
    }

    var mostrarHojaDePedido by remember { mutableStateOf(false) }
    var montoPagadoClienteInput by remember { mutableStateOf("") }
    val estadoHojaInferior = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val listaDeCategorias = (listOf("Todas", "Tortas", "Acompañamientos", "Bebidas") +
            todosLosProductos.map { it.categoriaProducto }).distinct()
    val listaDeOrigenes = listOf("Mostrador", "WhatsApp")
    val listaDeMetodosDePago = listOf("Efectivo", "Transferencia")
    val opcionesModificadoresDisponibles = OPCIONES_MODIFICADORES.keys.toList()
    val denominacionesBilletes = listOf(50, 100, 200, 500)

    val cantidadTotalArticulos = listaDeElementosEnPedido.sumOf { it.cantidadSolicitada }

    val montoTotalOrden = puntoDeVentaViewModel.calcularMontoTotalDelPedido()
    val montoPagadoNumerico = montoPagadoClienteInput.toDoubleOrNull() ?: 0.0
    val diferenciaCambio = montoPagadoNumerico - montoTotalOrden

    LaunchedEffect(Unit) {
        puntoDeVentaViewModel.precargarMenuInicialSiEstaVacio()
    }

    LaunchedEffect(listaDeElementosEnPedido.isEmpty()) {
        if (listaDeElementosEnPedido.isEmpty()) {
            mostrarHojaDePedido = false
            montoPagadoClienteInput = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mostrador - YoliPOS",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { alRegresarACocina() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar al tablero de cocina"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { mostrarAdminMenu = true },
                        modifier = Modifier.tourTarget("pos_menu")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Administrar menú")
                    }
                },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { valoresDeRelleno ->
        Column(
            modifier = modificadorVisual
                .fillMaxSize()
                .padding(valoresDeRelleno)
        ) {
            if (comandaEnEdicion != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Editando pedido de ${comandaEnEdicion?.nombreCliente}",
                            Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = {
                            puntoDeVentaViewModel.limpiarFormularioDePedido()
                            montoPagadoClienteInput = ""
                        }) { Text("Cancelar") }
                    }
                }
            }

            // Barra de búsqueda rápida de platillos
            OutlinedTextField(
                value = textoBusquedaProducto,
                onValueChange = { textoIngresado ->
                    puntoDeVentaViewModel.actualizarTextoBusquedaProducto(textoIngresado)
                },
                placeholder = { Text("Buscar platillo o bebida...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar platillo"
                    )
                },
                trailingIcon = {
                    if (textoBusquedaProducto.isNotEmpty()) {
                        IconButton(
                            onClick = { puntoDeVentaViewModel.actualizarTextoBusquedaProducto("") }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Limpiar búsqueda"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp)
                    .tourTarget("pos_busqueda")
            )

            // Barra horizontal desplazable de categorías
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth().tourTarget("pos_categorias")
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = listaDeCategorias,
                    key = { categoriaActual -> categoriaActual }
                ) { categoriaActual ->
                    FilterChip(
                        selected = (categoriaActual == categoriaSeleccionada),
                        onClick = { puntoDeVentaViewModel.cambiarCategoriaSeleccionada(categoriaActual) },
                        label = {
                            Text(
                                text = categoriaActual,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
            }

            // Cuadrícula principal de productos
            if (listaDeProductosDisponibles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron productos con ese filtro.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = listaDeProductosDisponibles,
                        key = { productoActual -> productoActual.identificadorProducto }
                    ) { productoActual ->
                        val cantidadEnCarrito = listaDeElementosEnPedido
                            .filter { it.producto.identificadorProducto == productoActual.identificadorProducto }
                            .sumOf { it.cantidadSolicitada }

                        TarjetaProductoCatalogo(
                            modificadorVisual = if (productoActual == listaDeProductosDisponibles.first()) {
                                Modifier.tourTarget("pos_producto")
                            } else Modifier,
                            producto = productoActual,
                            cantidadSeleccionada = cantidadEnCarrito,
                            alSeleccionarProducto = {
                                puntoDeVentaViewModel.agregarProductoAPedido(productoActual)
                            },
                            alDecrementarProducto = {
                                puntoDeVentaViewModel.decrementarProductoPorIdentificador(
                                    productoActual.identificadorProducto
                                )
                            }
                        )
                    }
                }
            }

            // Barra inferior de resumen, vaciado rápido y acceso al cobro
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (cantidadTotalArticulos == 1) {
                                "1 artículo en la orden"
                            } else {
                                "$cantidadTotalArticulos artículos en la orden"
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "Total: $%.2f", montoTotalOrden),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (listaDeElementosEnPedido.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                puntoDeVentaViewModel.limpiarFormularioDePedido()
                                montoPagadoClienteInput = ""
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Vaciar toda la orden",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Button(
                        modifier = Modifier.tourTarget("pos_orden"),
                        onClick = { mostrarHojaDePedido = true },
                        enabled = listaDeElementosEnPedido.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Revisar orden actual",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Revisar Orden",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Hoja inferior desplegable con cabecera y botón de confirmación fijos
        if (mostrarHojaDePedido) {
            ModalBottomSheet(
                onDismissRequest = { mostrarHojaDePedido = false },
                sheetState = estadoHojaInferior
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Cabecera fija
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detalle y Cobro",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        TextButton(
                            onClick = {
                                puntoDeVentaViewModel.limpiarFormularioDePedido()
                                montoPagadoClienteInput = ""
                                mostrarHojaDePedido = false
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Vaciar todo",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Vaciar todo",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Área central desplazable
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        // Lista compacta de productos en la orden
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (elementoActual in listaDeElementosEnPedido) {
                                key(elementoActual.idLinea) {
                                    FilaElementoPedidoConModificadores(
                                        elementoPedido = elementoActual,
                                        opcionesModificadores = opcionesModificadoresDisponibles,
                                        alIncrementar = {
                                            puntoDeVentaViewModel.incrementarCantidadDeElemento(elementoActual)
                                        },
                                        alDecrementar = {
                                            puntoDeVentaViewModel.decrementarCantidadDeElemento(elementoActual)
                                        },
                                        alEliminarElementoCompleto = {
                                            puntoDeVentaViewModel.eliminarElementoDePedido(elementoActual)
                                        },
                                        alSepararUnidad = { puntoDeVentaViewModel.separarUnidad(elementoActual) },
                                        alActualizarNota = { nota ->
                                            puntoDeVentaViewModel.actualizarNotaDeElemento(
                                                elementoActual.idLinea, nota
                                            )
                                        },
                                        alActualizarModificadores = { textoModificadores ->
                                            puntoDeVentaViewModel.actualizarModificadoresDeElemento(
                                                elementoAEditar = elementoActual,
                                                nuevosModificadores = textoModificadores
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                        // Nombre del cliente
                        OutlinedTextField(
                            value = nombreDelClienteInput,
                            onValueChange = { textoIngresado ->
                                puntoDeVentaViewModel.actualizarNombreDelCliente(textoIngresado)
                            },
                            label = { Text("Nombre del cliente") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (origenDelPedidoSeleccionado == "WhatsApp") {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = puntoDeVentaViewModel.telefonoCliente.value,
                                onValueChange = {
                                    puntoDeVentaViewModel.actualizarTelefono(it.filter { c -> c.isDigit() }.take(13))
                                },
                                label = { Text("Teléfono (10 dígitos)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Origen:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                GrupoChipsSeleccionUnica(
                                    listaDeOpcionesDisponibles = listaDeOrigenes,
                                    opcionSeleccionadaActual = origenDelPedidoSeleccionado,
                                    alSeleccionarNuevaOpcion = { nuevoOrigen ->
                                        puntoDeVentaViewModel.actualizarOrigenDelPedido(nuevoOrigen)
                                    }
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pago:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                GrupoChipsSeleccionUnica(
                                    listaDeOpcionesDisponibles = listaDeMetodosDePago,
                                    opcionSeleccionadaActual = metodoDePagoSeleccionado,
                                    alSeleccionarNuevaOpcion = { nuevoMetodo ->
                                        puntoDeVentaViewModel.actualizarMetodoDePago(nuevoMetodo)
                                        if (nuevoMetodo != "Efectivo") {
                                            montoPagadoClienteInput = ""
                                        }
                                    }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (puntoDeVentaViewModel.yaPagado.value) "Pagado ahora" else "Por cobrar (se cobra después)",
                                Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                enabled = comandaEnEdicion == null,
                                checked = puntoDeVentaViewModel.yaPagado.value,
                                onCheckedChange = { puntoDeVentaViewModel.actualizarYaPagado(it) }
                            )
                        }
                        if (metodoDePagoSeleccionado == "Transferencia" && puntoDeVentaViewModel.yaPagado.value) {
                            SelectorComprobante(
                                ruta = puntoDeVentaViewModel.rutaComprobante.value,
                                alCambiar = { puntoDeVentaViewModel.actualizarRutaComprobante(it) }
                            )
                        }

                        // Calculadora de cambio cuando se cobra en Efectivo
                        if (metodoDePagoSeleccionado == "Efectivo" && puntoDeVentaViewModel.yaPagado.value) {
                            Spacer(modifier = Modifier.height(8.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Calculadora de Cambio (Efectivo)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    OutlinedTextField(
                                        value = montoPagadoClienteInput,
                                        onValueChange = { valorIngresado ->
                                            montoPagadoClienteInput = valorIngresado
                                        },
                                        label = { Text("¿Con cuánto paga el cliente?") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        item {
                                            OutlinedButton(
                                                onClick = {
                                                    montoPagadoClienteInput = String.format(
                                                        Locale.US,
                                                        "%.2f",
                                                        montoTotalOrden
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                            ) {
                                                Text("Exacto", fontSize = 12.sp)
                                            }
                                        }
                                        items(
                                            items = denominacionesBilletes,
                                            key = { billeteActual -> billeteActual }
                                        ) { billeteActual ->
                                            OutlinedButton(
                                                onClick = {
                                                    montoPagadoClienteInput = billeteActual.toString()
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                            ) {
                                                Text("$$billeteActual", fontSize = 12.sp)
                                            }
                                        }
                                    }

                                    if (montoPagadoClienteInput.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        if (diferenciaCambio >= 0.0) {
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "Cambio a entregar: $%.2f",
                                                    diferenciaCambio
                                                ),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF43A047)
                                            )
                                        } else {
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "Faltan: $%.2f",
                                                    -diferenciaCambio
                                                ),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Pie fijo con botón de confirmación siempre visible
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                puntoDeVentaViewModel.confirmarYGuardarComanda(
                                    alFinalizarExitosamente = { comandaCreada ->
                                        notificarEstadoComanda(contextoActual, comandaCreada)
                                        mostrarHojaDePedido = false
                                        montoPagadoClienteInput = ""
                                        alConfirmarComandaExitosa()
                                    }
                                )
                            },
                            enabled = listaDeElementosEnPedido.isNotEmpty() && cajaAbierta,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = if (cajaAbierta) String.format(
                                    Locale.US,
                                    when {
                                        comandaEnEdicion != null -> "Guardar cambios • $%.2f"
                                        puntoDeVentaViewModel.yaPagado.value -> "Confirmar Comanda • $%.2f"
                                        else -> "Guardar por cobrar • $%.2f"
                                    },
                                    montoTotalOrden
                                ) else "Caja cerrada: abre un turno",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaProductoCatalogo(
    producto: Producto,
    cantidadSeleccionada: Int,
    alSeleccionarProducto: () -> Unit,
    alDecrementarProducto: () -> Unit,
    modificadorVisual: Modifier = Modifier
) {
    val recursoImagenLocal: Any = when (producto.rutaImagenProducto) {
        "torta_jamon" -> R.drawable.torta_jamon
        "torta_cubana" -> R.drawable.torta_cubana
        "torta_milanesa" -> R.drawable.torta_milanesa
        "refresco_cola" -> R.drawable.refresco_cola
        "agua_horchata" -> R.drawable.agua_horchata
        "papas_francesa" -> R.drawable.papas_francesa
        else -> producto.rutaImagenProducto
    }

    val escalaImagen = if (producto.rutaImagenProducto == "refresco_cola") {
        ContentScale.Fit
    } else {
        ContentScale.Crop
    }

    Card(
        modifier = modificadorVisual
            .fillMaxWidth()
            .alpha(if (producto.estaDisponible) 1f else 0.4f)
            .clickable { alSeleccionarProducto() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Fastfood,
                    contentDescription = null,
                    tint = Color.Gray.copy(alpha = 0.4f),
                    modifier = Modifier.size(40.dp)
                )

                AsyncImage(
                    model = recursoImagenLocal,
                    contentDescription = producto.nombreProducto,
                    contentScale = escalaImagen,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                )

                if (cantidadSeleccionada > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = cantidadSeleccionada.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (producto.estaDisponible) producto.categoriaProducto else "AGOTADO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = producto.nombreProducto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "$%.2f", producto.precioProducto),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (cantidadSeleccionada > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { alDecrementarProducto() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Quitar una unidad",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { alSeleccionarProducto() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Agregar producto",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilaElementoPedidoConModificadores(
    elementoPedido: ElementoPedidoActual,
    opcionesModificadores: List<String>,
    alIncrementar: () -> Unit,
    alDecrementar: () -> Unit,
    alEliminarElementoCompleto: () -> Unit,
    alSepararUnidad: () -> Unit,
    alActualizarNota: (String) -> Unit,
    alActualizarModificadores: (String) -> Unit,
    modificadorVisual: Modifier = Modifier
) {
    var mostrarPanelModificadores by remember { mutableStateOf(false) }

    val listaModificadoresActivos = if (elementoPedido.modificadoresTexto.isBlank()) {
        emptyList()
    } else {
        elementoPedido.modificadoresTexto.split(", ")
    }

    Card(
        modifier = modificadorVisual
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = elementoPedido.producto.nombreProducto,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "$%.2f c/u",
                            elementoPedido.precioUnitario
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Resumen discreto de ingredientes modificados cuando el panel está cerrado
                    if (!mostrarPanelModificadores && elementoPedido.modificadoresTexto.isNotBlank()) {
                        Text(
                            text = elementoPedido.modificadoresTexto,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                StepperCantidad(
                    cantidadActual = elementoPedido.cantidadSolicitada,
                    alIncrementarCantidad = alIncrementar,
                    alDecrementarCantidad = alDecrementar
                )

                IconButton(
                    onClick = { alEliminarElementoCompleto() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar platillo de la orden",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (elementoPedido.cantidadSolicitada > 1) {
                TextButton(onClick = alSepararUnidad) {
                    Text("Separar 1 con otras indicaciones")
                }
            }

            OutlinedTextField(
                value = elementoPedido.nota,
                onValueChange = alActualizarNota,
                label = { Text("Nota (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            // Botón compacto para desplegar u ocultar los modificadores en Tortas
            if (elementoPedido.producto.categoriaProducto == "Tortas") {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { mostrarPanelModificadores = !mostrarPanelModificadores }
                        .padding(vertical = 2.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (mostrarPanelModificadores) {
                            "Ocultar ingredientes"
                        } else if (listaModificadoresActivos.isEmpty()) {
                            "Personalizar ingredientes"
                        } else {
                            "Editar ingredientes (${listaModificadoresActivos.size})"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (mostrarPanelModificadores) {
                            Icons.Default.ExpandLess
                        } else {
                            Icons.Default.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (mostrarPanelModificadores) {
                    Spacer(modifier = Modifier.height(4.dp))
                    GrupoChipsSeleccionMultiple(
                        listaDeOpcionesDisponibles = opcionesModificadores,
                        listaDeOpcionesSeleccionadas = listaModificadoresActivos,
                        etiquetaDeOpcion = { etiquetaModificador(it) },
                        alCambiarSeleccionDeOpcion = { opcionPulsada ->
                            val listaActualizada = listaModificadoresActivos.toMutableList()
                            if (listaActualizada.contains(opcionPulsada)) {
                                listaActualizada.remove(opcionPulsada)
                            } else {
                                val ingrediente = opcionPulsada.substringAfter(" ")
                                listaActualizada.removeAll { it.substringAfter(" ") == ingrediente }
                                listaActualizada.add(opcionPulsada)
                            }
                            alActualizarModificadores(listaActualizada.joinToString(", "))
                        }
                    )
                }
            }
        }
    }
}