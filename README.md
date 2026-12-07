# YoliPOS
**Control ágil para la cocina tradicional.**

Aplicación móvil nativa para Android desarrollada para el negocio "Tortas Yoli". Centraliza la toma de pedidos (mostrador y WhatsApp), el seguimiento en cocina y el corte de caja por turno. Funciona sin conexión a internet (offline-first).

**Equipo: La 4T**
Integrantes: Alberto Torres Chaparro (Líder), Erik Ortiz Leal, Luis Mario Baldenebro Quiroz, Angel Gustavo Pacheco Meza

---

## Problema que resuelve
"Tortas Yoli" carecía de un sistema centralizado para registrar comandas y transacciones, lo que generaba desorganización en cocina, demoras en el servicio y pérdidas por falta de controles de caja. YoliPOS ofrece pedidos con seguimiento por estado, punto de venta rápido y corte de caja con arqueo.

## Funcionalidades

**Mostrador (punto de venta)**
- Catálogo con búsqueda en tiempo real y filtros por categoría.
- Personalización de ingredientes (algunos con costo extra), notas por platillo y separación de unidades con indicaciones distintas.
- Pago en efectivo con calculadora de cambio, transferencia con foto de comprobante, o "por cobrar" para cobrar después.
- Administración del menú: precios, fotos (cámara o galería), categorías nuevas y productos agotados.
- Datos de WhatsApp del cliente y aviso de "pedido listo".

**Cocina (tablero de comandas)**
- Pestañas Activos, Entregados y Cancelados, con filtros por estado y por fecha.
- Pedidos ordenados por llegada con tiempo de espera.
- Cambio de estado (Pendiente, En preparación, Listo, Entregado), edición y cancelación (la comanda se conserva y no suma en caja).
- Notificaciones locales que se actualizan con cada cambio de estado.

**Caja**
- Apertura de turno con fondo inicial y arqueo al cierre (cuadra, sobra o falta).
- Historial de cortes que se pueden compartir por WhatsApp.
- Ventas por fecha, comprobantes y ranking de productos más vendidos.

**Otros**
- Recorrido guiado de primer uso con resaltado de elementos.
- Tema claro y oscuro con identidad propia.

## Ficha técnica
| Elemento | Detalle |
|---|---|
| Lenguaje | Kotlin |
| IDE | Android Studio Quail 2026.1.3 |
| minSdk / targetSdk / compileSdk | 24 (Android 7.0) / 37 / 37 |
| Java | 11 |
| Gestor de dependencias | Gradle Kotlin DSL + catálogo `gradle/libs.versions.toml` |
| Interfaz | Jetpack Compose + Material 3 |
| Arquitectura | MVVM en capas |
| Application ID | `com.example.yolipos` |

## Arquitectura
```
app/src/main/java/com/example/yolipos/
├── ui/
│   ├── orders/        # Tablero de cocina
│   ├── pos/           # Mostrador y administración del menú
│   ├── cashclosing/   # Caja, cortes y más vendidos
│   ├── components/    # Componentes reutilizables y tour guiado
│   ├── navigation/    # NavHost y barra inferior
│   └── theme/         # Colores, tipografía y tema
├── viewmodel/         # PuntoDeVenta, Comandas y CierreDeCaja
├── domain/            # RepositorioYoliPOS (fuente única de verdad)
├── data/local/        # Room (DAOs, entidades, migraciones) y SharedPreferences
├── model/             # Modelos de dominio: Comanda y Producto
└── util/              # Notificaciones
```
- **Flujo:** la UI observa `StateFlow`/`State` de los ViewModel; estos llaman al repositorio, que convierte entre entidades de Room y modelos de dominio.
- **Inyección de dependencias:** manual, mediante `ViewModelProvider.Factory` en `MainActivity`.
- **Persistencia:** Room (versión 5, con migraciones que conservan los datos) y SharedPreferences para el turno activo.
- **Concurrencia:** corrutinas y `Flow` (`viewModelScope`, `Dispatchers.IO`).

## Dependencias
- Jetpack Compose (BoM), Material 3, Activity Compose, Navigation Compose
- Room (runtime, ktx, compiler con KSP)
- Coil (carga de imágenes)
- Material Icons Extended
- Lifecycle Runtime KTX, Core KTX
- Pruebas: JUnit, Espresso, Compose UI Test

## Cómo ejecutar el proyecto
1. Clonar: `git clone https://github.com/altorcha/YoliPos-Android.git`
2. Abrir en Android Studio Quail 2026.1.3 o superior.
3. Sincronizar Gradle (Sync Now).
4. Ejecutar en un emulador o dispositivo con Android 7.0 (API 24) o superior.

Al abrir la app por primera vez se muestra un recorrido guiado. Para usarla, abre un turno desde la pestaña **Caja**.

## Pruebas
Pruebas unitarias en `app/src/test` (cálculo de precios con modificadores, ranking de productos y lógica del arqueo).

En Android Studio: clic derecho en `app/src/test` → *Run Tests*. En terminal:
```
.\gradlew test
```

## Compilación firmada (release)
El APK de release se firma con un keystore que **no** forma parte del repositorio. Las credenciales se leen de `local.properties` (ignorado por Git) o de variables de entorno:
```
KEYSTORE_FILE=ruta/al/archivo.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=...
KEY_PASSWORD=...
```
Generar el APK:
```
.\gradlew assembleRelease
```
Resultado: `app/build/outputs/apk/release/app-release.apk`

## Trabajo futuro
- Backend propio en Node.js con Retrofit.
- Notificaciones push con Firebase Cloud Messaging y sincronización entre dispositivos.
- Acceso por PIN, gastos de caja, respaldo de datos e impresión de tickets.
- Mayor cobertura de pruebas automatizadas.