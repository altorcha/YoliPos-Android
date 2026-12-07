package com.example.yolipos.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Posiciones en pantalla de los elementos que el recorrido puede iluminar. */
object TourObjetivos {
    val mapa: SnapshotStateMap<String, Rect> = mutableStateMapOf()
}

/** Marca un elemento como iluminable por el recorrido. */
fun Modifier.tourTarget(id: String): Modifier = composed {
    DisposableEffect(id) { onDispose { TourObjetivos.mapa.remove(id) } }
    onGloballyPositioned { TourObjetivos.mapa[id] = it.boundsInRoot() }
}

class PasoTour(
    val ruta: String,
    val objetivo: String?,
    val titulo: String,
    val texto: String
)

@Composable
fun TourGuiado(
    pasos: List<PasoTour>,
    paso: Int,
    alCambiarPaso: (Int) -> Unit,
    alTerminar: () -> Unit
) {
    val actual = pasos[paso]
    val ultimo = paso == pasos.lastIndex
    val rect = actual.objetivo?.let { TourObjetivos.mapa[it] }
    BackHandler { alTerminar() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Bloquea toques sobre la app mientras dura el recorrido
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
    ) {
        val altoPantalla = constraints.maxHeight

        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(Color.Black.copy(alpha = 0.78f))
            if (rect != null) {
                val margen = 8.dp.toPx()
                val origen = Offset(rect.left - margen, rect.top - margen)
                val tamano = Size(rect.width + margen * 2, rect.height + margen * 2)
                val esquina = CornerRadius(16.dp.toPx())
                drawRoundRect(Color.Transparent, origen, tamano, esquina, blendMode = BlendMode.Clear)
                drawRoundRect(Color.White, origen, tamano, esquina, style = Stroke(2.dp.toPx()))
            }
        }

        val alineacion = when {
            rect == null -> Alignment.Center
            rect.center.y < altoPantalla / 2f -> Alignment.BottomCenter
            else -> Alignment.TopCenter
        }

        Card(
            modifier = Modifier
                .align(alineacion)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Paso ${paso + 1} de ${pasos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        pasos.indices.forEach { i ->
                            Box(
                                Modifier
                                    .size(if (i == paso) 8.dp else 6.dp)
                                    .background(
                                        if (i == paso) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(actual.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(actual.texto, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!ultimo) TextButton(onClick = alTerminar) { Text("Saltar") }
                    Spacer(Modifier.weight(1f))
                    if (paso > 0) TextButton(onClick = { alCambiarPaso(paso - 1) }) { Text("Atrás") }
                    Button(onClick = { if (ultimo) alTerminar() else alCambiarPaso(paso + 1) }) {
                        Text(if (ultimo) "¡Listo!" else "Siguiente")
                    }
                }
            }
        }
    }
}