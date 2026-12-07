package com.example.yolipos.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SelectorComprobante(ruta: String, alCambiar: (String) -> Unit) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var rutaPendiente by rememberSaveable { mutableStateOf("") }

    fun nuevoArchivo() = File(contexto.filesDir, "comprobante_${System.currentTimeMillis()}.jpg")

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        if (exito) alCambiar(rutaPendiente) else File(rutaPendiente).delete()
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) alcance.launch {
            val copia = withContext(Dispatchers.IO) {
                runCatching {
                    val archivo = nuevoArchivo()
                    contexto.contentResolver.openInputStream(uri)!!.use { entrada ->
                        archivo.outputStream().use { entrada.copyTo(it) }
                    }
                    archivo.absolutePath
                }.getOrNull()
            }
            if (copia != null) alCambiar(copia)
        }
    }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val archivo = nuevoArchivo()
                    rutaPendiente = archivo.absolutePath
                    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
                    runCatching { camara.launch(uri) }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Tomar foto") }
            OutlinedButton(
                onClick = {
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) { Text("Galería") }
        }
        if (ruta.isNotBlank()) {
            Text("Comprobante adjunto ✓")
            BotonVerComprobante(ruta)
        }
    }
}

@Composable
fun BotonVerComprobante(ruta: String) {
    var visible by remember { mutableStateOf(false) }
    TextButton(onClick = { visible = true }) { Text("Ver comprobante") }
    if (visible) {
        AlertDialog(
            onDismissRequest = { visible = false },
            confirmButton = { TextButton(onClick = { visible = false }) { Text("Cerrar") } },
            text = {
                AsyncImage(
                    model = ruta,
                    contentDescription = "Comprobante de transferencia",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(450.dp)
                )
            }
        )
    }
}