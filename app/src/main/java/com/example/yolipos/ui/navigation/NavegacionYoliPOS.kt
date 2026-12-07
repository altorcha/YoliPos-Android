package com.example.yolipos.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.yolipos.ui.cashclosing.PantallaCierreDeCaja
import com.example.yolipos.ui.orders.PantallaTableroComandas
import com.example.yolipos.ui.pos.PantallaPuntoDeVenta
import com.example.yolipos.viewmodel.CierreDeCajaViewModel
import com.example.yolipos.viewmodel.ComandasViewModel
import com.example.yolipos.viewmodel.PuntoDeVentaViewModel
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.yolipos.ui.components.PasoTour
import com.example.yolipos.ui.components.TourGuiado
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.example.yolipos.ui.components.tourTarget


sealed class DestinoNavegacion(
    val rutaNavegacion: String,
    val tituloEtiqueta: String,
    val iconoVectorial: ImageVector
) {
    object TableroCocina : DestinoNavegacion(
        rutaNavegacion = "pantalla_tablero_cocina",
        tituloEtiqueta = "Cocina",
        iconoVectorial = Icons.Default.RestaurantMenu
    )

    object PuntoDeVenta : DestinoNavegacion(
        rutaNavegacion = "pantalla_punto_de_venta",
        tituloEtiqueta = "Mostrador",
        iconoVectorial = Icons.Default.PointOfSale
    )

    object CierreDeCaja : DestinoNavegacion(
        rutaNavegacion = "pantalla_cierre_de_caja",
        tituloEtiqueta = "Caja",
        iconoVectorial = Icons.Default.AccountBalanceWallet
    )
}

@Composable
fun NavegacionYoliPOS(
    comandasViewModel: ComandasViewModel,
    puntoDeVentaViewModel: PuntoDeVentaViewModel,
    cierreDeCajaViewModel: CierreDeCajaViewModel,
    controladorNavegacion: NavHostController = rememberNavController(),
    modificadorVisual: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val listaDeDestinos = listOf(
        DestinoNavegacion.TableroCocina,
        DestinoNavegacion.PuntoDeVenta,
        DestinoNavegacion.CierreDeCaja
    )

    val entradaNavegacionActual by controladorNavegacion.currentBackStackEntryAsState()
    val rutaSeleccionadaActual = entradaNavegacionActual?.destination?.route

    // Función centralizada para cambiar entre pestañas sin apilar pantallas bloqueadas
    val navegarAPestanaPrincipal: (String) -> Unit = { rutaDestino ->
        controladorNavegacion.navigate(rutaDestino) {
            popUpTo(controladorNavegacion.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // ---- Recorrido guiado ----
    val prefsTour = remember {
        contexto.getSharedPreferences("tour_yolipos", android.content.Context.MODE_PRIVATE)
    }
    var pasoTour by rememberSaveable {
        mutableIntStateOf(if (prefsTour.getBoolean("visto", false)) -1 else 0)
    }
    val terminarTour = {
        prefsTour.edit().putBoolean("visto", true).apply()
        pasoTour = -1
        navegarAPestanaPrincipal(DestinoNavegacion.TableroCocina.rutaNavegacion)
    }
    val rutaCocina = DestinoNavegacion.TableroCocina.rutaNavegacion
    val rutaMostrador = DestinoNavegacion.PuntoDeVenta.rutaNavegacion
    val rutaCaja = DestinoNavegacion.CierreDeCaja.rutaNavegacion
    val pasosTour = listOf(
        PasoTour(rutaCocina, null, "¡Bienvenido a YoliPOS!",
            "Te mostraré todo en 1 minuto: cómo abrir tu turno, tomar pedidos, seguirlos en cocina y cerrar la caja. Puedes saltar el recorrido y repetirlo cuando quieras."),
        PasoTour(rutaCocina, "barra", "Tres secciones",
            "Cocina: los pedidos en preparación. Mostrador: donde se toman los pedidos. Caja: turno, ventas y cortes. Usa esta barra para moverte entre ellas."),
        PasoTour(rutaCaja, "caja_turno", "Primero, abre tu turno",
            "Toca aquí, escribe tu nombre y el fondo inicial (el efectivo con el que empiezas). Sin turno abierto no se pueden registrar ventas."),
        PasoTour(rutaMostrador, "pos_busqueda", "Encuentra platillos",
            "Escribe el nombre de un platillo para buscarlo al instante."),
        PasoTour(rutaMostrador, "pos_categorias", "Filtra por categoría",
            "Muestra solo Tortas, Acompañamientos, Bebidas o las categorías que tú agregues."),
        PasoTour(rutaMostrador, "pos_producto", "Agrega al pedido",
            "Toca la tarjeta o el + para agregar. Con − quitas una unidad. El número azul indica cuántos llevas."),
        PasoTour(rutaMostrador, "pos_menu", "Administra tu menú",
            "Con el lápiz cambias precios, fotos y categorías, agregas productos nuevos o marcas uno como agotado."),
        PasoTour(rutaMostrador, "pos_orden", "Revisa y cobra",
            "Aquí personalizas ingredientes (algunos cuestan extra), agregas notas, separas unidades con indicaciones distintas y eliges origen y forma de pago. En efectivo hay calculadora de cambio. Si el cliente paga después, apaga «Pagado ahora»."),
        PasoTour(rutaCocina, "cocina_pestanas", "Sigue los pedidos",
            "Activos: lo que se está preparando. Entregados y Cancelados: el historial, que puedes filtrar por fecha."),
        PasoTour(rutaCocina, "cocina_filtros", "Filtra por estado",
            "Ve todos los pedidos activos o solo los Pendientes, En preparación o Listos."),
        PasoTour(rutaCocina, "cocina_tarjeta", "Cada pedido, una tarjeta",
            "Las más antiguas van arriba, con su tiempo de espera. El botón de color avanza el estado. El lápiz edita el pedido, el bote lo cancela, y si es de WhatsApp puedes avisar al cliente. Un pedido «POR COBRAR» se cobra desde aquí."),
        PasoTour(rutaCocina, "cocina_nueva", "Nueva comanda",
            "Un acceso rápido para ir a Mostrador y capturar otro pedido."),
        PasoTour(rutaCaja, "caja_pestanas", "Ventas, cortes y más vendidos",
            "Ventas: lo vendido por día, con efectivo, transferencias y comprobantes. Cortes: tus cierres anteriores, que puedes compartir por WhatsApp. Más vendidos: el ranking de productos."),
        PasoTour(rutaCaja, "caja_turno", "Cierra tu turno",
            "Al terminar, toca «Cerrar turno» y cuenta el efectivo. La app te dice si cuadra, sobra o falta, y guarda el corte."),
        PasoTour(rutaCocina, "cocina_ayuda", "¡Todo listo!",
            "Si quieres repasar algo, toca este botón de ayuda cuando quieras.")
    )
    LaunchedEffect(pasoTour) {
        if (pasoTour >= 0) navegarAPestanaPrincipal(pasosTour[pasoTour].ruta)
    }
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        bottomBar = {
            NavigationBar(modifier = Modifier.tourTarget("barra")) {
                for (destinoActual in listaDeDestinos) {
                    val estaSeleccionadoElDestino = (rutaSeleccionadaActual == destinoActual.rutaNavegacion)
                    NavigationBarItem(
                        selected = estaSeleccionadoElDestino,
                        onClick = {
                            navegarAPestanaPrincipal(destinoActual.rutaNavegacion)
                        },
                        icon = {
                            Icon(
                                imageVector = destinoActual.iconoVectorial,
                                contentDescription = destinoActual.tituloEtiqueta
                            )
                        },
                        label = {
                            Text(text = destinoActual.tituloEtiqueta)
                        }
                    )
                }
            }
        }
    ) { valoresDeRelleno ->
        NavHost(
            navController = controladorNavegacion,
            startDestination = DestinoNavegacion.TableroCocina.rutaNavegacion,
            modifier = modificadorVisual.padding(valoresDeRelleno)
        ) {
            composable(route = DestinoNavegacion.TableroCocina.rutaNavegacion) {
                PantallaTableroComandas(
                    cajaAbierta = cierreDeCajaViewModel.cajaAbiertaActualmente.value,
                    alAbrirAyuda = { pasoTour = 0 },
                    alEditarComanda = { comanda ->
                        val error = puntoDeVentaViewModel.cargarComandaParaEditar(comanda)
                        if (error == null) {
                            navegarAPestanaPrincipal(DestinoNavegacion.PuntoDeVenta.rutaNavegacion)
                        } else {
                            Toast.makeText(contexto, error, Toast.LENGTH_LONG).show()
                        }
                    },
                    comandasViewModel = comandasViewModel,
                    alNavegarANuevaComanda = {
                        navegarAPestanaPrincipal(DestinoNavegacion.PuntoDeVenta.rutaNavegacion)
                    }
                )
            }

            composable(route = DestinoNavegacion.PuntoDeVenta.rutaNavegacion) {
                PantallaPuntoDeVenta(
                    puntoDeVentaViewModel = puntoDeVentaViewModel,
                    cajaAbierta = cierreDeCajaViewModel.cajaAbiertaActualmente.value,
                    alConfirmarComandaExitosa = {
                        navegarAPestanaPrincipal(DestinoNavegacion.TableroCocina.rutaNavegacion)
                    },
                    alRegresarACocina = {
                        navegarAPestanaPrincipal(DestinoNavegacion.TableroCocina.rutaNavegacion)
                    }
                )
            }

            composable(route = DestinoNavegacion.CierreDeCaja.rutaNavegacion) {
                PantallaCierreDeCaja(
                    cierreDeCajaViewModel = cierreDeCajaViewModel
                )
            }
        }
    }
        if (pasoTour >= 0) {
            TourGuiado(
                pasos = pasosTour,
                paso = pasoTour,
                alCambiarPaso = { pasoTour = it },
                alTerminar = terminarTour
            )
        }
    }
}