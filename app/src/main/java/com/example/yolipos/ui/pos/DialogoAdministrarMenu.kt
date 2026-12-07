package com.example.yolipos.ui.pos

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.yolipos.model.Producto
import com.example.yolipos.ui.components.GrupoChipsSeleccionUnica
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.FileProvider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit

@Composable
fun DialogoAdministrarMenu(
    productos: List<Producto>,
    alGuardar: (Producto) -> Unit,
    alEliminar: (Producto) -> Unit,
    alCerrar: () -> Unit
) {
    var enEdicion by remember { mutableStateOf<Producto?>(null) }
    var nombre by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Tortas") }
    var categoriaNueva by remember { mutableStateOf("") }
    var rutaImagen by remember { mutableStateOf("") }
    var confirmarBorrado by remember { mutableStateOf(false) }

    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val categorias = (listOf("Tortas", "Acompañamientos", "Bebidas") +
            productos.map { it.categoriaProducto }).distinct()

    // Copia la foto elegida al almacenamiento de la app para no perderla
    val selectorFoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) alcance.launch {
            val copia = withContext(Dispatchers.IO) {
                runCatching {
                    val archivo = File(contexto.filesDir, "producto_${System.currentTimeMillis()}.jpg")
                    contexto.contentResolver.openInputStream(uri)!!.use { entrada ->
                        archivo.outputStream().use { salida -> entrada.copyTo(salida) }
                    }
                    archivo.absolutePath
                }.getOrNull()
            }
            if (copia != null) rutaImagen = copia
        }
    }

    var rutaPendiente by remember { mutableStateOf("") }
    val camara = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { exito ->
        if (exito) rutaImagen = rutaPendiente else File(rutaPendiente).delete()
    }

    fun tomarFoto() {
        val archivo = File(contexto.filesDir, "producto_${System.currentTimeMillis()}.jpg")
        rutaPendiente = archivo.absolutePath
        val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
        runCatching { camara.launch(uri) }
    }

    fun editar(p: Producto) {
        enEdicion = p
        nombre = p.nombreProducto
        precio = if (p.precioProducto > 0) p.precioProducto.toString() else ""
        categoria = p.categoriaProducto
        categoriaNueva = ""
        rutaImagen = p.rutaImagenProducto
        confirmarBorrado = false
    }

    val precioNumero = precio.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = alCerrar,
        title = {
            Text(
                when {
                    enEdicion == null -> "Administrar menú"
                    enEdicion?.identificadorProducto == 0L -> "Nuevo producto"
                    else -> "Editar producto"
                }
            )
        },
        text = {
            val actual = enEdicion
            if (actual == null) {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(productos, key = { it.identificadorProducto }) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editar(p) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(p.nombreProducto)
                                Text(
                                    "$${p.precioProducto} • ${p.categoriaProducto}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    if (p.estaDisponible) "Disponible" else "Agotado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (p.estaDisponible) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = { editar(p) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar ${p.nombreProducto}")
                            }
                            Switch(
                                checked = p.estaDisponible,
                                onCheckedChange = { alGuardar(p.copy(estaDisponible = it)) }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rutaImagen.startsWith("/")) {
                        AsyncImage(
                            model = rutaImagen,
                            contentDescription = "Foto del producto",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(120.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { tomarFoto() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Tomar foto") }
                        OutlinedButton(
                            onClick = {
                                selectorFoto.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Galería") }
                    }

                    OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                    OutlinedTextField(
                        precio, { precio = it }, label = { Text("Precio") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    GrupoChipsSeleccionUnica(
                        listaDeOpcionesDisponibles = categorias,
                        opcionSeleccionadaActual = if (categoriaNueva.isBlank()) categoria else "",
                        alSeleccionarNuevaOpcion = { categoria = it; categoriaNueva = "" }
                    )
                    OutlinedTextField(
                        categoriaNueva, { categoriaNueva = it },
                        label = { Text("O escribe una categoría nueva") }, singleLine = true
                    )
                    if (actual.identificadorProducto != 0L) {
                        TextButton(onClick = {
                            if (confirmarBorrado) {
                                alEliminar(actual)
                                enEdicion = null
                            } else confirmarBorrado = true
                        }) {
                            Text(
                                if (confirmarBorrado) "Toca otra vez para eliminar" else "Eliminar producto",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = enEdicion == null || (nombre.isNotBlank() && precioNumero > 0),
                onClick = {
                    val actual = enEdicion
                    if (actual == null) {
                        editar(Producto(nombreProducto = "", precioProducto = 0.0, categoriaProducto = "Tortas"))
                    } else {
                        val escrita = categoriaNueva.trim()
                        val categoriaFinal = when {
                            escrita.isEmpty() -> categoria
                            escrita.equals("Todas", ignoreCase = true) -> categoria
                            else -> categorias.find { it.equals(escrita, ignoreCase = true) } ?: escrita
                        }
                        alGuardar(
                            actual.copy(
                                nombreProducto = nombre.trim(),
                                precioProducto = precioNumero,
                                categoriaProducto = categoriaFinal,
                                rutaImagenProducto = rutaImagen
                            )
                        )
                        enEdicion = null
                    }
                }
            ) { Text(if (enEdicion == null) "Nuevo producto" else "Guardar") }
        },
        dismissButton = {
            TextButton(onClick = { if (enEdicion == null) alCerrar() else enEdicion = null }) {
                Text(if (enEdicion == null) "Cerrar" else "Volver")
            }
        }
    )
}