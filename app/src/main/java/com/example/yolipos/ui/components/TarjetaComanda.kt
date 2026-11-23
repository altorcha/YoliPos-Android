package com.example.yolipos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yolipos.model.Comanda
import java.util.Locale

@Composable
fun TarjetaComanda(
    comanda: Comanda,
    alCambiarEstadoComanda: (String) -> Unit,
    alEliminarComanda: (Comanda) -> Unit,
    modificadorVisual: Modifier = Modifier
) {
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

    Card(
        modifier = modificadorVisual.fillMaxWidth(),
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
            // Encabezado: Cliente, Etiqueta de Estado y Botón Eliminar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comanda.nombreCliente,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${comanda.origenPedido} • ${comanda.metodoDePago}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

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
                    onClick = { alEliminarComanda(comanda) }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar comanda",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Detalle de platillos
            Text(
                text = "Platillos:",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = comanda.detallesEspecificos.ifBlank { "Sin detalles adicionales" },
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Pie de tarjeta: Total y Acción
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

                if (comanda.estadoComanda != "Entregado") {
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

@Preview(showBackground = true)
@Composable
fun PrevisualizacionTarjetaComanda() {
    val comandaDePrueba = Comanda(
        identificadorComanda = 1,
        nombreCliente = "Alberto Torres",
        origenPedido = "WhatsApp",
        estadoComanda = "En preparación",
        metodoDePago = "Efectivo",
        montoTotal = 135.0,
        detallesEspecificos = "1x Torta Cubana (Sin cebolla); 1x Refresco de Cola 600ml;"
    )
    TarjetaComanda(
        comanda = comandaDePrueba,
        alCambiarEstadoComanda = {},
        alEliminarComanda = {}
    )
}