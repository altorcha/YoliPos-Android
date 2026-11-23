package com.example.yolipos.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yolipos.model.Comanda
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TarjetaComanda(
    comanda: Comanda,
    alCambiarEstadoComanda: (String) -> Unit,
    alEliminarComanda: (Comanda) -> Unit,
    modificadorVisual: Modifier = Modifier
) {
    val esOrdenEntregada = (comanda.estadoComanda == "Entregado")
    var estaExpandida by remember(comanda.identificadorComanda, comanda.estadoComanda) {
        mutableStateOf(!esOrdenEntregada)
    }
    var mostrarDialogoConfirmacionEliminar by remember { mutableStateOf(false) }

    val colorBotonEstado = when (comanda.estadoComanda) {
        "Pendiente" -> Color(0xFFE53935)      // Rojo intenso
        "En preparación" -> Color(0xFFFB8C00) // Naranja ámbar
        "Listo" -> Color(0xFF43A047)          // Verde esmeralda
        else -> Color(0xFF757575)             // Gris neutro para Entregado
    }

    val colorFondoEtiqueta = when (comanda.estadoComanda) {
        "Pendiente" -> Color(0xFFFFCDD2)
        "En preparación" -> Color(0xFFFFE0B2)
        "Listo" -> Color(0xFFC8E6C9)
        else -> Color(0xFFE0E0E0)
    }

    val colorTextoEtiqueta = when (comanda.estadoComanda) {
        "Pendiente" -> Color(0xFFB71C1C)
        "En preparación" -> Color(0xFFE65100)
        "Listo" -> Color(0xFF1B5E20)
        else -> Color(0xFF212121)
    }

    val textoSiguienteEstado = when (comanda.estadoComanda) {
        "Pendiente" -> "Iniciar preparación"
        "En preparación" -> "Marcar como listo"
        "Listo" -> "Entregar orden"
        else -> "Finalizado"
    }

    val formatoFechaHora = if (esOrdenEntregada) {
        SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
    } else {
        SimpleDateFormat("hh:mm a", Locale.getDefault())
    }
    val marcaTemporalTexto = formatoFechaHora.format(Date(comanda.fechaHoraRegistro))

    val listaDePlatillosSeparados = comanda.detallesEspecificos
        .split(";")
        .map { platilloTexto -> platilloTexto.trim() }
        .filter { platilloTexto -> platilloTexto.isNotBlank() }

    if (mostrarDialogoConfirmacionEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoConfirmacionEliminar = false },
            title = {
                Text(
                    text = "Eliminar comanda",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar la comanda de ${comanda.nombreCliente}? También se descontará del corte de caja."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarDialogoConfirmacionEliminar = false
                        alEliminarComanda(comanda)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        text = "Eliminar",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarDialogoConfirmacionEliminar = false }
                ) {
                    Text(text = "Cancelar")
                }
            }
        )
    }

    Card(
        modifier = modificadorVisual
            .fillMaxWidth()
            .animateContentSize()
            .clickable(enabled = esOrdenEntregada) {
                estaExpandida = !estaExpandida
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Encabezado: siempre visible (compacto si está entregado y colapsado)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comanda.nombreCliente,
                        fontSize = if (esOrdenEntregada && !estaExpandida) 18.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${comanda.origenPedido} • ${comanda.metodoDePago} • $marcaTemporalTexto",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (esOrdenEntregada && !estaExpandida) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = String.format(Locale.US, "$%.2f", comanda.montoTotal),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = "Ver detalles de comanda",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorFondoEtiqueta
                        ) {
                            Text(
                                text = comanda.estadoComanda.uppercase(Locale.getDefault()),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorTextoEtiqueta,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        IconButton(
                            onClick = { mostrarDialogoConfirmacionEliminar = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar comanda",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }

                        if (esOrdenEntregada) {
                            Icon(
                                imageVector = Icons.Default.ExpandLess,
                                contentDescription = "Ocultar detalles de comanda",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Contenido desplegable: visible siempre en activas, o al tocar en entregadas
            if (estaExpandida) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    text = "Platillos:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (listaDePlatillosSeparados.isEmpty()) {
                    Text(
                        text = "Sin detalles adicionales",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (platilloActual in listaDePlatillosSeparados) {
                            val indiceParentesis = platilloActual.indexOf("(")
                            val textoFormateadoPlatillo = buildAnnotatedString {
                                append("• ")
                                if (indiceParentesis != -1) {
                                    val nombrePlatillo = platilloActual.substring(0, indiceParentesis).trim()
                                    val textoModificadores = platilloActual.substring(indiceParentesis).trim()
                                    append("$nombrePlatillo ")
                                    withStyle(
                                        style = SpanStyle(
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append(textoModificadores)
                                    }
                                } else {
                                    append(platilloActual)
                                }
                            }

                            Text(
                                text = textoFormateadoPlatillo,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "Total: $%.2f", comanda.montoTotal),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (!esOrdenEntregada) {
                        Button(
                            onClick = {
                                val nuevoEstado = when (comanda.estadoComanda) {
                                    "Pendiente" -> "En preparación"
                                    "En preparación" -> "Listo"
                                    "Listo" -> "Entregado"
                                    else -> "Entregado"
                                }
                                alCambiarEstadoComanda(nuevoEstado)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorBotonEstado,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = textoSiguienteEstado,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PrevisualizacionTarjetaComanda() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaComanda(
            comanda = Comanda(
                identificadorComanda = 1,
                nombreCliente = "Edna",
                origenPedido = "WhatsApp",
                estadoComanda = "En preparación",
                metodoDePago = "Efectivo",
                montoTotal = 130.0,
                detallesEspecificos = "1x Torta Cubana (Sin cebolla); 1x Refresco de Cola 600ml;"
            ),
            alCambiarEstadoComanda = {},
            alEliminarComanda = {}
        )
        TarjetaComanda(
            comanda = Comanda(
                identificadorComanda = 2,
                nombreCliente = "José",
                origenPedido = "Mostrador",
                estadoComanda = "Entregado",
                metodoDePago = "Efectivo",
                montoTotal = 65.0,
                detallesEspecificos = "1x Torta de Milanesa;"
            ),
            alCambiarEstadoComanda = {},
            alEliminarComanda = {}
        )
    }
}