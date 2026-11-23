package com.example.yolipos.ui.pos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.yolipos.model.Producto
import com.example.yolipos.ui.components.GrupoChipsSeleccionMultiple
import com.example.yolipos.ui.components.GrupoChipsSeleccionUnica
import com.example.yolipos.ui.components.StepperCantidad
import com.example.yolipos.viewmodel.ElementoPedidoActual
import com.example.yolipos.viewmodel.PuntoDeVentaViewModel
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPuntoDeVenta(
    puntoDeVentaViewModel: PuntoDeVentaViewModel,
    alConfirmarComandaExitosa: () -> Unit,
    alRegresarACocina: () -> Unit = {},
    modificadorVisual: Modifier = Modifier
) {
    val listaDeProductosDisponibles by puntoDeVentaViewModel.listaDeProductosDisponibles.collectAsState()
    val categoriaSeleccionada by puntoDeVentaViewModel.categoriaSeleccionada
    val listaDeElementosEnPedido by puntoDeVentaViewModel.listaDeElementosEnPedido.collectAsState()
    val nombreDelClienteInput by puntoDeVentaViewModel.nombreDelClienteInput
    val origenDelPedidoSeleccionado by puntoDeVentaViewModel.origenDelPedidoSeleccionado
    val metodoDePagoSeleccionado by puntoDeVentaViewModel.metodoDePagoSeleccionado

    var mostrarHojaDePedido by remember { mutableStateOf(false) }
    val estadoHojaInferior = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val listaDeCategorias = listOf("Todas", "Tortas", "Bebidas", "Acompañamientos")
    val listaDeOrigenes = listOf("Mostrador", "WhatsApp")
    val listaDeMetodosDePago = listOf("Efectivo", "Transferencia")
    val opcionesModificadoresDisponibles = listOf("Sin cebolla", "Sin mayonesa", "Sin aguacate", "Extra queso")

    var cantidadTotalArticulos = 0
    for (elementoActual in listaDeElementosEnPedido) {
        cantidadTotalArticulos += elementoActual.cantidadSolicitada
    }

    LaunchedEffect(Unit) {
        puntoDeVentaViewModel.precargarMenuInicialSiEstaVacio()
    }

    // Cierra automáticamente el resumen si se eliminan todos los productos
    LaunchedEffect(listaDeElementosEnPedido.isEmpty()) {
        if (listaDeElementosEnPedido.isEmpty()) {
            mostrarHojaDePedido = false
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
            // Barra horizontal desplazable de categorías
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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
                        text = "No hay productos disponibles en esta categoría.",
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
                        val elementoEnCarrito = listaDeElementosEnPedido.find { elementoBuscado ->
                            elementoBuscado.producto.identificadorProducto == productoActual.identificadorProducto
                        }
                        val cantidadEnCarrito = elementoEnCarrito?.cantidadSolicitada ?: 0

                        TarjetaProductoCatalogo(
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
                            text = String.format(
                                Locale.US,
                                "Total: $%.2f",
                                puntoDeVentaViewModel.calcularMontoTotalDelPedido()
                            ),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (listaDeElementosEnPedido.isNotEmpty()) {
                        IconButton(
                            onClick = { puntoDeVentaViewModel.limpiarFormularioDePedido() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Vaciar toda la orden",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Button(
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

        // Hoja inferior desplegable para revisar carrito, quitar ítems y confirmar comanda
        if (mostrarHojaDePedido) {
            ModalBottomSheet(
                onDismissRequest = { mostrarHojaDePedido = false },
                sheetState = estadoHojaInferior
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detalle y Cobro de Comanda",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        TextButton(
                            onClick = {
                                puntoDeVentaViewModel.limpiarFormularioDePedido()
                                mostrarHojaDePedido = false
                            }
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

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = listaDeElementosEnPedido,
                            key = { elementoActual -> elementoActual.producto.identificadorProducto }
                        ) { elementoActual ->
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
                                alActualizarModificadores = { textoModificadores ->
                                    puntoDeVentaViewModel.actualizarModificadoresDeElemento(
                                        elementoAEditar = elementoActual,
                                        nuevosModificadores = textoModificadores
                                    )
                                }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    OutlinedTextField(
                        value = nombreDelClienteInput,
                        onValueChange = { textoIngresado ->
                            puntoDeVentaViewModel.actualizarNombreDelCliente(textoIngresado)
                        },
                        label = { Text("Nombre del cliente") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Origen del pedido:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    GrupoChipsSeleccionUnica(
                        listaDeOpcionesDisponibles = listaDeOrigenes,
                        opcionSeleccionadaActual = origenDelPedidoSeleccionado,
                        alSeleccionarNuevaOpcion = { nuevoOrigen ->
                            puntoDeVentaViewModel.actualizarOrigenDelPedido(nuevoOrigen)
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Método de pago:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    GrupoChipsSeleccionUnica(
                        listaDeOpcionesDisponibles = listaDeMetodosDePago,
                        opcionSeleccionadaActual = metodoDePagoSeleccionado,
                        alSeleccionarNuevaOpcion = { nuevoMetodo ->
                            puntoDeVentaViewModel.actualizarMetodoDePago(nuevoMetodo)
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            puntoDeVentaViewModel.confirmarYGuardarComanda(
                                alFinalizarExitosamente = {
                                    mostrarHojaDePedido = false
                                    alConfirmarComandaExitosa()
                                }
                            )
                        },
                        enabled = listaDeElementosEnPedido.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "Confirmar Comanda • $%.2f",
                                puntoDeVentaViewModel.calcularMontoTotalDelPedido()
                            ),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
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
    Card(
        modifier = modificadorVisual
            .fillMaxWidth()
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
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Fastfood,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(40.dp)
                )

                AsyncImage(
                    model = producto.rutaImagenProducto,
                    contentDescription = producto.nombreProducto,
                    contentScale = ContentScale.Crop,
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
                    text = producto.categoriaProducto,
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

/**
 * Fila del carrito que integra el Stepper, botón de eliminación directa y chips de modificadores.
 */
@Composable
fun FilaElementoPedidoConModificadores(
    elementoPedido: ElementoPedidoActual,
    opcionesModificadores: List<String>,
    alIncrementar: () -> Unit,
    alDecrementar: () -> Unit,
    alEliminarElementoCompleto: () -> Unit,
    alActualizarModificadores: (String) -> Unit,
    modificadorVisual: Modifier = Modifier
) {
    val listaModificadoresActivos = if (elementoPedido.modificadoresTexto.isBlank()) {
        emptyList()
    } else {
        elementoPedido.modificadoresTexto.split(", ")
    }

    Card(
        modifier = modificadorVisual.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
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
                            elementoPedido.producto.precioProducto
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                StepperCantidad(
                    cantidadActual = elementoPedido.cantidadSolicitada,
                    alIncrementarCantidad = alIncrementar,
                    alDecrementarCantidad = alDecrementar
                )

                IconButton(
                    onClick = { alEliminarElementoCompleto() }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar platillo de la orden",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (elementoPedido.producto.categoriaProducto == "Tortas") {
                Spacer(modifier = Modifier.height(6.dp))
                GrupoChipsSeleccionMultiple(
                    listaDeOpcionesDisponibles = opcionesModificadores,
                    listaDeOpcionesSeleccionadas = listaModificadoresActivos,
                    alCambiarSeleccionDeOpcion = { opcionPulsada ->
                        val listaActualizada = listaModificadoresActivos.toMutableList()
                        if (listaActualizada.contains(opcionPulsada)) {
                            listaActualizada.remove(opcionPulsada)
                        } else {
                            listaActualizada.add(opcionPulsada)
                        }
                        alActualizarModificadores(listaActualizada.joinToString(", "))
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PrevisualizacionTarjetaProductoCatalogo() {
    val productoEjemplo = Producto(
        identificadorProducto = 1,
        nombreProducto = "Torta Cubana",
        precioProducto = 70.0,
        categoriaProducto = "Tortas",
        rutaImagenProducto = ""
    )
    TarjetaProductoCatalogo(
        producto = productoEjemplo,
        cantidadSeleccionada = 2,
        alSeleccionarProducto = {},
        alDecrementarProducto = {}
    )
}