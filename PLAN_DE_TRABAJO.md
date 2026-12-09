# GazoSmart – Plan de trabajo (Proyecto Integrador, Etapa 1)

Estado actual: Fases 1–7 completas. La app persiste en SQLite con Room (`GazoApplication` crea `GazoDatabase` y `RepositorioGazoRoom`); se retiraron `ArregloFijo` y el `GazoRepository` en memoria. **Siguiente paso: Fase 8** (pruebas y pulido). Kotlin + Compose + Material3, minSdk 24.

Planificadas (sin iniciar): Fase 10 (consulta en vivo a INEGI/DENUE e incorporación perezosa de gasolineras reales), Fase 11 (mapa con OpenStreetMap), Fase 12 (trazo de rutas con OpenRouteService) y Fase 13 (GPS como origen automático de la ruta). Estas cuatro fases **revierten dos decisiones ya fijadas**: se retira el sembrado ficticio de `DatosPrueba` y se levanta la regla "sin GPS en esta etapa" — ver el detalle en cada fase y en "Decisiones de arquitectura".

## Decisiones de arquitectura (fijadas)

- **Persistencia: SQLite con Room 3** (`androidx.room3`), procesado con KSP. Sustituye a `ArregloFijo`; los datos se conservan entre ejecuciones.
- **Dependencias:** solo las necesarias para la persistencia y su integración con la UI (Room, driver SQLite, KSP, Lifecycle ViewModel/Runtime Compose y, para pruebas, `kotlinx-coroutines-test`). La navegación sigue con `ModalNavigationDrawer` + `enum class Pantalla` (sin `navigation-compose`).
- **Entidades:** las clases de `model/` se anotan con `@Entity` (una tabla por clase), sin duplicarlas en clases espejo. Pasan a ser inmutables (`val` + `copy()`).
- **Estado:** un `GazoViewModel` expone los `Flow` del repositorio como `StateFlow`; la UI los recolecta con `collectAsStateWithLifecycle`. Las escrituras son funciones `suspend` lanzadas en `viewModelScope`.
- **Instancia única:** `GazoApplication` crea una sola `GazoDatabase` y un solo `GazoRepository` (sin librería de inyección de dependencias).
- **IDs:** `@PrimaryKey(autoGenerate = true)`; SQLite genera la clave con `AUTOINCREMENT` y no reutiliza IDs, ni siquiera tras reiniciar la app (regla de negocio 2).
- **Eliminación (RF-04):** llaves foráneas sobre `gasolineraId` con `onDelete = CASCADE` e índice en esa columna; la base de datos garantiza que no queden huérfanos (regla 6).
- **Capacidades:** se eliminan los topes fijos (30 / 300 / 150 / 50 / 300), que provenían de los arreglos.
- **Fechas:** `LocalDateTime` se guarda como `Long` (milisegundos, conversión fija en UTC) mediante un convertidor de columna. Los `enum` se guardan como texto.
- **Separación:** `model/` (entidades), `logic/` (funciones puras y testeables), `data/` (base de datos, DAOs, repositorio, datos de prueba), `ui/` (screens, components, theme, ViewModel). El filtrado, la búsqueda y las estadísticas permanecen en Kotlin.

### Revisiones a estas decisiones (Fases 10–13, planificadas)

- **Datos iniciales (revierte el punto de `DatosPrueba` de Fase 1/7.4):** se retira el sembrado ficticio de `GazoDatabase.Callback.onCreate`. Room arranca vacío de verdad; la única fuente de gasolineras al inicio es una consulta en vivo a INEGI/DENUE (Fase 10) más el registro manual (Formulario, ya existente). `DatosPrueba.sembrar` queda solo como fixture que invocan explícitamente los tests instrumentados que lo necesiten.
- **"Sin GPS en esta etapa" (revierte el comentario de `Gasolinera.kt`):** se levanta a partir de la Fase 13. El GPS del dispositivo se usa únicamente como origen automático para calcular una ruta real (Fase 12/13); `distanciaDesvioIdaKm` (el dato manual) no se toca ni se reemplaza, conviven ambos.
- **Nuevas coordenadas:** `Gasolinera` gana `idInegi: String?` (único, para no duplicar al incorporar una estación ya tocada) y `latitud`/`longitud` (`Double?`), vía migración Room 1→2 no destructiva.
- **Nuevas dependencias (amplía el punto de "Dependencias" de arriba):** Retrofit + conversor JSON + OkHttp (clientes de INEGI y OpenRouteService), osmdroid (mapa). Ubicación por `LocationManager` puro, sin dependencia nueva.

## Mejoras de innovación elegidas

Se descartaron el resto de opciones del catálogo (perfil de vehículo, favoritos, semáforo de precios, comparación ponderada, gráficas locales) para concentrar el esfuerzo en estas dos:

1. **Mis cargas** — el usuario registra abastecimientos ficticios (estación, combustible, litros, precio, fecha). La app calcula el costo total y muestra un historial personal con el gasto acumulado.
2. **Historial de precios** — cada alta de estación o cambio de precio genera un `RegistroPrecio` con fecha. La app muestra la tendencia (lista cronológica y variación simple sube/baja/sin cambio) de un combustible en una estación.

Ambas reutilizan lógica ya planeada (costo de carga, promedios) y siguen el mismo patrón de tabla + ID autogenerado + llave foránea que el resto de entidades.

## Estructura de paquetes

```
com.example.gazoapp
├── model/    Gasolinera, Evaluacion, ReporteSaturacion, TipoCombustible,
│             NivelSaturacion, CargaCombustible, RegistroPrecio
├── data/     RepositorioGazo, RepositorioGazoRoom, DatosPrueba
│   ├── local/     GazoDatabase, Convertidores, GasolineraDao, EvaluacionDao,
│   │              ReporteSaturacionDao, CargaCombustibleDao, RegistroPrecioDao
│   ├── remote/    (Fase 10/12) ClienteInegi, ClienteOrs, DTOs de ambas APIs
│   └── location/  (Fase 13) ProveedorUbicacion
├── logic/    Validaciones, Estadisticas (min/max/prom + empates), Costos,
│             Recomendador, HistorialPrecios
├── ui/
│   ├── theme/
│   ├── components/  TarjetaGasolinera, CampoNumerico, EstadoVacio, DialogoConfirmacion
│   ├── screens/     Inicio, Catalogo, Detalle, Formulario, Comparador, Servicio,
│   │                 Saturacion, Calculadora, Recomendaciones, MisCargas, HistorialPrecios,
│   │                 BuscarInegi (Fase 10), Mapa (Fase 11)
│   └── GazoViewModel
├── GazoApplication.kt
└── MainActivity.kt
```

## Fases

Las Fases 1–6 describen lo ya construido sobre arreglos; lo relativo al almacenamiento queda reemplazado por la Fase 7.

### Fase 0 – Preparación (0.5 día)
- [ ] Acordar equipo, reparto de módulos y rama/convención de commits.
- [x] Inicializar git; limpiar plantilla; crear paquetes (`model/`, `data/`, `logic/`, `ui/components/`, `ui/screens/`).
- [x] Elegir la mejora de innovación: **Mis cargas** + **Historial de precios**.

### Fase 1 – Modelo y datos (1 día)
- [x] `data class` Gasolinera, Evaluacion, ReporteSaturacion con los campos del README §7.
- [x] `enum` TipoCombustible (Regular/Premium/Diésel) y NivelSaturacion (Baja 0–2, Media 3–5, Alta 6+), con `desdeVehiculosEnEspera`.
- [x] `data class` CargaCombustible y RegistroPrecio (modelos de la mejora de innovación).
- [x] `ArregloFijo<T>` con capacidad, conteo observable y búsqueda/eliminación por predicado. *(Se retira en la Fase 7.)*
- [x] `GazoRepository`: CRUD de estaciones, alta de evaluaciones/reportes/cargas/registros de precio (validando que la estación exista, regla 6), eliminación en cascada, IDs no reutilizables. Debe generar un `RegistroPrecio` automáticamente al crear una estación o modificar uno de sus precios.
- [x] `DatosPrueba`: ~8–10 estaciones ficticias incluyendo A/B/C del README §1, un empate de mínimo, una inactiva, una sin evaluaciones, una con un solo combustible, más algunas cargas e historial de precio de ejemplo.

### Fase 2 – Lógica pura (1.5 días) — base de los casos de prueba
- [x] `Validaciones`: obligatorios, precios > 0, al menos un combustible, distancia ≥ 0, litros/rendimiento > 0, esperas ≥ 0.
- [x] `Estadisticas`: mín/máx/promedio por combustible (solo activas con precio), **lista de empates**, promedio de evaluación = media de (aten+limp+rap)/3 por evaluación, `null` si no hay evaluaciones (no cero).
- [x] `Costos`: costo de carga, distancia extra = ida×2, litros de desvío, costo extra, total.
- [x] `Recomendador`: 4 criterios (menor precio, menor costo estimado, mejor atención, menor espera) → resultado + texto explicativo, o "datos insuficientes".
- [x] `HistorialPrecios`: ordenar registros de un combustible/estación por fecha y clasificar la variación entre los dos últimos (sube/baja/sin cambio); costo total acumulado de "Mis cargas" por estación y global.
- [x] Clasificación de saturación y antigüedad del último reporte ("hace X min") — `Tiempo.descripcionAntiguedad`.
- [x] **Tests unitarios JUnit** de esta capa (cubren casos 2, 3, 7, 8, 9, 10, 12–14, 17 del README §11; 45 tests, 0 fallos).

### Fase 3 – Esqueleto de UI y navegación (1 día)
- [x] `Scaffold` + `TopAppBar` + `ModalNavigationDrawer` con las 10 pantallas (8 base + Mis cargas + Historial de precios).
- [x] Aviso visible: "Datos ficticios/en memoria; se pierden al cerrar la app". *(Verificar y sustituir en la Fase 7.)*
- [x] Componentes reutilizables (tarjeta, estado vacío, diálogo de confirmación, campo numérico con error).
- [x] Tema Material3 con foco en accesibilidad (contraste, tamaños táctiles, uso a una mano: FAB abajo). Pendiente menor para Fase 8: el ícono del menú usa `Text("☰")` en vez de `Icon` con `contentDescription`.

### Fase 4 – Pantallas CRUD (2 días)
- [x] **Catálogo** (RF-02, RF-05): `LazyColumn` + `Card`, búsqueda insensible a mayúsculas (nombre/municipio), filtros por combustible, estado y nivel de saturación; "Sin evaluaciones"/"Sin reporte reciente".
- [x] **Formulario reutilizable** (RF-01, RF-03): alta y edición con `OutlinedTextField`, validaciones con mensajes claros, FAB para agregar, bloqueo al llenarse la capacidad; al guardar, registra el `RegistroPrecio` correspondiente si hay precio nuevo o modificado.
- [x] **Detalle**: datos, precios, evaluaciones, últimos reportes, editar/eliminar, accesos a "Mis cargas" e "Historial de precios" de esa estación.
- [x] **Eliminar** (RF-04): `AlertDialog` de confirmación + cascada (incluye cargas y registros de precio).

### Fase 5 – Pantallas analíticas (2 días)
- [x] **Inicio / Panel** (RF-12): totales, activas, mín/máx/prom por combustible, mejor evaluada (solo con datos suficientes), accesos rápidos.
- [x] **Comparador de precios** (RF-06): tres combustibles, orden, extremos, empates mostrados, exclusión de inactivas/sin precio.
- [x] **Servicio** (RF-07): lista de estaciones con promedio, detalle con historial de evaluaciones, formulario 1–5.
- [x] **Saturación** (RF-08): lista/detalle con nivel por color + texto, antigüedad, leyenda "reporte manual, no en vivo", formulario de registro.
- [x] **Calculadora** (RF-09, RF-10): carga simple y comparador de desvíos ordenado por costo total; muestra supuestos y limitaciones (sin desgaste, peajes ni tiempo).
- [x] **Recomendaciones** (RF-11): selector de criterio + estación sugerida + explicación.

### Fase 6 – Reto de innovación: Mis cargas + Historial de precios (1 día)
- [x] **Mis cargas**: formulario (estación, combustible, litros, precio, fecha) con validaciones (litros y precio > 0); lista cronológica de cargas propias con costo total por registro y acumulado; bloqueo al llenarse la capacidad del arreglo.
- [x] **Historial de precios**: generación automática de `RegistroPrecio` desde el repositorio al crear/editar precios; pantalla con lista cronológica por estación y combustible, indicando subida/bajada respecto al registro anterior; estado vacío "Sin historial" cuando solo exista un registro.
- [x] Enlazar ambas pantallas desde el Detalle de la estación y desde el menú principal.

### Fase 7 – Persistencia con SQLite y Room (2.5 días)

**7.1 Configuración de Gradle**
- [x] En `gradle/libs.versions.toml` agregar: Room 3 `3.0.3` (`androidx.room3:room3-runtime`, `room3-compiler`), `androidx.sqlite:sqlite-framework` `2.7.1`, plugin KSP `com.google.devtools.ksp` `2.3.14`, `lifecycle-viewmodel-compose` y `lifecycle-runtime-compose` (misma versión de Lifecycle del proyecto) y `kotlinx-coroutines-test` `1.11.0`.
- [x] Declarar el plugin KSP en el `build.gradle.kts` raíz (`apply false`) y aplicarlo en `app/`; usar `ksp(...)` para el compilador de Room (no `kapt`).
- [x] Sincronizar y compilar antes de continuar, para confirmar la compatibilidad con AGP 9.4.1 y Kotlin 2.2.10 (ajustar versiones si falla).

**7.2 Entidades y convertidores**
- [x] Anotar `Gasolinera`, `Evaluacion`, `ReporteSaturacion`, `CargaCombustible` y `RegistroPrecio` con `@Entity`; `id` con `autoGenerate = true` y valor por defecto `0`.
- [x] En las cuatro entidades dependientes: `ForeignKey` hacia `Gasolinera` con `onDelete = CASCADE` e `Index("gasolineraId")`.
- [x] Cambiar las propiedades `var` de `Gasolinera` por `val`.
- [x] Comprobar que las propiedades calculadas (`costoTotal`, `calificacion`, `nivel`) no se persisten.
- [x] `Convertidores` (`@ColumnTypeConverter`) para `LocalDateTime` ↔ `Long` (falta registrarlo en `GazoDatabase`, 7.3).

**7.3 DAOs y base de datos**
- [x] Un DAO por entidad: lecturas como `Flow<List<T>>` (con `ORDER BY`), escrituras `suspend`.
- [x] `GazoDatabase` (versión 1, esquema exportado en `app/schemas/` y versionado en git), con `AndroidSQLiteDriver` y consultas en `Dispatchers.IO`.
- [x] Sin migración destructiva: todo cambio posterior del esquema incrementa la versión y define su migración.

**7.4 Repositorio y datos de prueba**
- [x] Contrato público en `data/RepositorioGazo.kt` (interfaz con lecturas `Flow` y escrituras `suspend`); `GazoRepository` lo implementa y el ViewModel depende de la interfaz.
- [x] Repositorio sobre Room (`data/RepositorioGazoRoom.kt`, implementa `RepositorioGazo`); conserva validaciones y valores de retorno (`null` / `false` ante datos inválidos o estación inexistente). `GazoApplication` ya lo usa como repositorio único.
- [x] Eliminar contadores `siguienteId`, constantes `CAPACIDAD_*`, `cargasLlenas()` y la cascada manual: se borraron `GazoRepository` (en memoria), `RepositorioGazoEnMemoria`, `ArregloFijo.kt` y `DatosPrueba.cargar`.
- [x] Alta y edición de estación junto con sus `RegistroPrecio` dentro de una misma transacción.
- [x] `DatosPrueba.sembrar` como función `suspend`, ejecutada **una sola vez** al crear la base de datos y en una transacción (no debe reaparecer si el usuario borra todas las estaciones). *(La Fase 10 retira esta llamada de `onCreate`: se decidió que Room no siembre datos ficticios y que la única fuente al inicio sea INEGI. `sembrar` queda solo como fixture de tests.)*

**7.5 ViewModel y UI**
- [x] `GazoApplication` (declarada en el manifiesto) y `GazoViewModel`; `MainActivity` deja de crear el repositorio y cargar datos en `onCreate`. `GazoApplication` ahora crea `GazoDatabase` y `RepositorioGazoRoom` (antes usaba un repositorio falso en memoria).
- [x] Adaptar las pantallas para observar el estado del ViewModel y delegarle altas, ediciones y bajas.
- [ ] Distinguir "cargando" de "sin datos" y mostrar un mensaje si falla una escritura. *(Los errores de escritura ya se muestran vía `viewModel.error`; falta el estado explícito de "cargando" en la primera emisión.)*
- [ ] Evitar registros duplicados por pulsaciones repetidas mientras se guarda. *(`GazoViewModel.guardando` ya existe y se usa en algunas pantallas; falta aplicarlo para deshabilitar el botón de Formulario y Mis cargas.)*
- [x] Quitar mensajes y bloqueos de capacidad agotada (Formulario y Mis cargas).
- [ ] Aviso visible: "Datos ficticios guardados solo en este dispositivo".
- [x] Eliminar `data/ArregloFijo.kt`.

**7.6 Pruebas de persistencia**
- [x] Pruebas instrumentadas con base de datos en memoria: CRUD, cascada, IDs no reutilizados, rechazo de estación inexistente, ida y vuelta de fechas y precios nulos, generación de `RegistroPrecio`.
- [x] Confirmar que los tests unitarios de `logic/` siguen pasando.

### Fase 8 – Pruebas y pulido (1.5 días)
- [ ] Ejecutar los 18 casos mínimos del README §11 y registrar entrada / esperado / obtenido (tabla para el entregable 5).
- [ ] Casos extremos: base de datos vacía, estación inactiva, combustible no disponible, campos inválidos, rotación de pantalla (conservar la navegación con `rememberSaveable`), cierre forzado y reapertura.
- [ ] Revisar que ninguna pantalla afirme datos oficiales o "en tiempo real" y que se distingan datos ficticios / observaciones / calculados (regla 10).
- [ ] Revisión de accesibilidad (contentDescription, contraste, tamaños).

### Fase 9 – Entregables (1.5 días)
- [ ] APK de depuración (`Build > Build APK(s)`) y prueba de instalación.
- [ ] Documento de diseño: problema social, clases, esquema de la base de datos (tablas y relaciones), reglas de negocio, navegación.
- [ ] Explicación de algoritmos (mín/máx/prom, costos, recomendaciones, tendencia de precios) con ejemplo numérico del README §1.
- [ ] Evidencia de pruebas + capturas de pantallas principales (incluye Mis cargas e Historial de precios).
- [ ] Ensayo de demo en emulador y preparación de la defensa técnica (por qué Room y SQLite, llaves foráneas y cascada, IDs autogenerados, `Flow` + ViewModel, por qué estas dos mejoras).

### Fase 10 – Consultar INEGI (DENUE) en vivo e incorporar gasolineras al operar (planificada, 2 días)

Las gasolineras reales de INEGI se consultan al vuelo y **no se guardan en Room solo por aparecer en una búsqueda**. Una estación pasa a vivir en la base local hasta que el usuario la selecciona para operar con ella (ver su Detalle, editarla, evaluarla, reportar su saturación o registrar una carga); desde ese momento se comporta como cualquier otra gasolinera local.

**Cambio de decisión previo (afecta Fases 1, 6, 7.4, 7.6 ya marcadas `[x]`)**
- [ ] Quitar la llamada a `DatosPrueba.sembrar` de `GazoDatabase.Callback.onCreate` (Fase 7.3): Room arranca vacío.
- [ ] Decidir si `DatosPrueba.sembrar`/`insertarDatos` se eliminan del todo o se conservan solo como fixture que invocan explícitamente los tests.
- [ ] Revisar/reescribir `RepositorioGazoRoomTest.kt` y `PersistenciaArchivoTest.kt` (Fase 7.6) para que ya no asuman que la base nace con 9 estaciones: cada test las inserta si las necesita.
- [ ] Dejar registrado para la Fase 8: los casos del README que usaban las estaciones ficticias A/B/C necesitan otro origen para la demo (una entidad real de INEGI con un escenario parecido, o registro manual antes de la demo).

**10.1 Credenciales y configuración**
- [ ] Token de INEGI en `local.properties` (ya en `.gitignore`) → `BuildConfig` vía `buildConfigField` (nunca literal en el código).
- [ ] Habilitar `buildFeatures.buildConfig = true` si no está activo.
- [ ] `<uses-permission android:name="android.permission.INTERNET" />` en el manifiesto (hoy no hay ningún `<uses-permission>`).

**10.2 Dependencias de red**
- [ ] Retrofit + conversor JSON (kotlinx-serialization u otro) + OkHttp (logging interceptor solo en debug) en `gradle/libs.versions.toml`.
- [ ] Compilar justo después de agregarlas, antes de escribir el cliente (mismo criterio que la Fase 7.1).

**10.3 Contrato del DENUE y DTOs**
- [ ] Confirmar el endpoint (búsqueda por clave de entidad + SCIAN `468411`, gasolineras) y revisar un ejemplo real de respuesta.
- [ ] DTO que mapea esa respuesta (id INEGI, nombre, razón social, vialidad/número/colonia/CP, municipio, entidad, latitud, longitud, teléfono).
- [ ] Mapeo `DtoInegi → Gasolinera` (precios en `null`; `distanciaDesvioIdaKm` pendiente de decidir qué valor usar al incorporarla).

**10.4 Esquema (comparte columnas con la Fase 11)**
- [ ] `idInegi: String?` con índice **único** en `Gasolinera` — llave para saber si una estación de INEGI ya se incorporó a Room.
- [ ] `latitud`/`longitud` (`Double?`).
- [ ] `GazoDatabase` versión 2 + `Migration(1, 2)` sin pérdida de datos.

**10.5 Cliente INEGI**
- [ ] Interfaz Retrofit del endpoint de búsqueda (condición, clave de entidad, SCIAN, token).
- [ ] Manejo de error: sin conexión, timeout, cuota agotada/token inválido, respuesta vacía.

**10.6 Repositorio: incorporación perezosa**
- [ ] `buscarEnInegi(entidad): List<ResultadoInegi>` — solo lectura, nunca escribe en Room.
- [ ] `obtenerOCrearDesdeInegi(resultado): Gasolinera` — busca por `idInegi`; si ya existe, regresa esa fila; si no, la inserta dentro de una transacción y regresa la fila con su `id` de Room. **Único punto donde una estación de INEGI "nace" en la base local.**

**10.7 ViewModel**
- [ ] Estado de búsqueda en vivo (cargando/resultados/error) que vive solo en memoria, sin pasar por Room.
- [ ] `seleccionarResultado(resultado)` → llama a `obtenerOCrearDesdeInegi` y expone el `id` de Room resultante para navegar.

**10.8 UI**
- [ ] Pantalla "Buscar en INEGI": selector de entidad, botón buscar, lista de resultados (sin checkboxes ni botón "importar"; tap directo).
- [ ] Al tocar un resultado: se resuelve el `id` de Room y se navega directo a `PantallaDetalleGasolinera(id)` — la puerta a editar, evaluar, reportar saturación y registrar cargas, igual que cualquier gasolinera local.
- [ ] Aviso: "Esta estación se agregó a tu base local al seleccionarla; completa los precios."
- [ ] Si se vuelve a buscar y la estación ya fue incorporada (mismo `idInegi`), el tap navega directo a su Detalle existente sin duplicar.
- [ ] Enlace desde el menú principal.

**10.9 Pruebas**
- [ ] Unit test del mapeo DTO → `Gasolinera`.
- [ ] Test con `MockWebServer` del cliente (parseo y errores, sin red real).
- [ ] Test clave: `obtenerOCrearDesdeInegi` — primera vez inserta, segunda vez con el mismo `idInegi` no duplica y regresa la misma fila.

**10.10 Documentación**
- [ ] Reflejar este flujo en el documento de diseño de la Fase 9.

### Fase 11 – Mapa con OpenStreetMap (planificada, 1.5 días)

**11.1 Dependencias**
- [ ] `osmdroid` en `libs.versions.toml`.
- [ ] `android.permission.ACCESS_NETWORK_STATE` (además del `INTERNET` de la Fase 10).
- [ ] Configurar el *user agent* de osmdroid hacia los tile servers públicos de OSM (si no se configura, su política de uso puede bloquear las peticiones).

**11.2 Pantalla**
- [ ] `PantallaMapa`: envuelve la `MapView` de osmdroid con `AndroidView` (no es nativo de Compose), manejando `onResume`/`onPause` del ciclo de vida.
- [ ] Un pin por cada `Gasolinera` con lat/long no nulos (`viewModel.gasolineras`); contador de "N estaciones sin ubicación" para las que no tienen coordenadas.
- [ ] Tocar un pin navega al Detalle (reutiliza el enum `Pantalla` existente).
- [ ] Enlazar desde el menú principal.

**11.3 Pruebas**
- [ ] Prueba instrumentada mínima: la pantalla no truena si ninguna gasolinera tiene coordenadas.

### Fase 12 – Trazo de rutas con OpenRouteService (planificada, 1.5 días)

**12.1 Credenciales**
- [ ] Token de ORS en `local.properties` → `BuildConfig`, mismo patrón que INEGI.
- [ ] Reutilizar Retrofit/OkHttp de la Fase 10.

**12.2 Cliente ORS**
- [ ] Interfaz Retrofit para `/v2/directions/driving-car` con coordenadas origen/destino.
- [ ] DTO de respuesta: distancia (m), duración (s), geometría (para una futura polilínea).
- [ ] Manejo de error: sin conexión, cuota agotada, coordenadas fuera de cobertura.

**12.3 Integración con la Calculadora (Fase 5)**
- [ ] Caso de uso que, dado origen y destino (lat/long), devuelva la distancia real vía ORS.
- [ ] En la Calculadora: opción "usar distancia declarada" (el campo manual de hoy) **o** "calcular distancia real" — sin romper el flujo que ya funciona sin internet.
- [ ] Aviso de que el cálculo real requiere conexión y puede no coincidir con lo declarado a mano.

**12.4 Pruebas**
- [ ] Unit test del DTO → modelo interno.
- [ ] Test con `MockWebServer`, igual que en INEGI.

### Fase 13 – GPS como origen automático de la ruta (planificada, 1 día)

Levanta formalmente la regla fijada "sin GPS en esta etapa" (ver "Decisiones de arquitectura"). El GPS solo da el punto de origen; el usuario sigue eligiendo a qué estación trazar la ruta.

**13.1 Permisos**
- [ ] `<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />`.
- [ ] Flujo de permiso en Compose con `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`.
- [ ] Cubrir los 3 estados: concedido, denegado, denegado permanentemente (mensaje + enlace a Ajustes).

**13.2 Obtención de la ubicación (`LocationManager` puro, sin dependencias nuevas)**
- [ ] Verificar que el proveedor esté habilitado (`LocationManager.isProviderEnabled`); avisar si el GPS está apagado.
- [ ] `ProveedorUbicacion` (nuevo, `data/location/`) que envuelva `requestLocationUpdates`/`getLastKnownLocation` y lo exponga como `Flow<Ubicacion>` vía `callbackFlow`.
- [ ] Manejar la primera lectura lenta y el timeout sin señal.

**13.3 Integración con la ruta**
- [ ] El ViewModel expone la ubicación actual como `StateFlow` y la usa como origen al llamar al cliente de ORS (Fase 12.3) cuando el usuario elige una estación destino.
- [ ] Botón "Trazar ruta desde mi ubicación" en el Detalle o el mapa: encadena permiso → ubicación → ORS → mostrar distancia/tiempo (y la polilínea, si ya existe el mapa).
- [ ] Mensaje específico por cada falla: permiso denegado, GPS apagado, sin señal todavía, sin internet para ORS.

**13.4 Pruebas**
- [ ] Unit test de la lógica que elige qué mensaje mostrar según el estado (permiso/GPS/red), sin depender de hardware real.
- [ ] Prueba manual en el emulador con Extended Controls → Location (ubicación GPS simulada).

**13.5 Documentación y trazabilidad**
- [ ] Actualizar el comentario de `Gasolinera.kt` y la sección "Decisiones de arquitectura" (ya hecho arriba) para que el documento de diseño de la Fase 9 no quede contradicho.

## Cronograma resumido (≈ 14.5 días-persona; paralelizable en equipo de 3)

| Fase | Duración | Dependencias |
|---|---|---|
| 0 Preparación | 0.5 d | — |
| 1 Modelo y datos | 1 d | 0 |
| 2 Lógica + tests | 1.5 d | 1 |
| 3 Esqueleto UI | 1 d | 0 (paralelo a 1–2) |
| 4 CRUD UI | 2 d | 1, 3 |
| 5 Pantallas analíticas | 2 d | 2, 3 |
| 6 Innovación (Mis cargas + Historial de precios) | 1 d | 4, 5 |
| 7 Persistencia con SQLite y Room | 2.5 d | 6 |
| 8 Pruebas y pulido | 1.5 d | 7 |
| 9 Entregables | 1.5 d | 8 (documentos pueden empezar desde Fase 2) |
| 10 INEGI (DENUE) en vivo | 2 d | 8 (requiere Room ya estable) |
| 11 Mapa con OpenStreetMap | 1.5 d | 10 (comparte columnas lat/long) |
| 12 Rutas con OpenRouteService | 1.5 d | 10 |
| 13 GPS como origen automático | 1 d | 12 |

Reparto sugerido para 3 personas: **A** = Fases 1–2 y 7.1–7.4 (datos, base de datos y lógica); **B** = Fases 3–4 y 7.5 (navegación, CRUD y ViewModel); **C** = Fases 5–6 y 7.6 (pantallas analíticas, mejoras de innovación y pruebas de persistencia); todos en 8–9. Las Fases 10–13 son una extensión posterior a la entrega (no forman parte del cronograma de 14.5 días-persona de Etapa 1); 10 y 11 pueden paralelizarse una vez decidido el esquema de la Fase 10.4, igual que 12 y 13 entre sí una vez que exista el cliente de ORS.

## Riesgos y cómo mitigarlos

| Riesgo | Mitigación |
|---|---|
| Incompatibilidad entre Room, KSP, Kotlin y AGP | Compilar justo después de configurar Gradle (7.1), antes de tocar código |
| Bloquear el hilo principal al acceder a la base de datos | DAOs `suspend`/`Flow`; consultas en `Dispatchers.IO` |
| UI desactualizada tras una escritura | Lecturas como `Flow` y recolección con `collectAsStateWithLifecycle` |
| IDs reutilizados o referencias huérfanas | `AUTOINCREMENT` + llaves foráneas con `CASCADE`, con pruebas |
| Datos de prueba duplicados | Sembrar solo al crear la base de datos y en una transacción |
| Estación guardada sin su historial de precios | Transacción única en el repositorio |
| Pérdida de datos al cambiar el esquema | Versionar el esquema y escribir migraciones; sin migración destructiva |
| Promedios incorrectos (ceros, división entre 0) | Devolver `null` y mostrar "Sin evaluaciones"; tests con valores conocidos |
| Empates mal mostrados | Estadísticas devuelven `List<Gasolinera>` de empatados, no una sola |
| Lógica metida en composables | Funciones puras en `logic/` y revisión de código por pares |
| Afirmar datos "en vivo" | Textos fijos de aviso y antigüedad del reporte en toda vista de saturación |
| Cuota de INEGI/ORS agotada o token inválido | Manejo explícito del código de error, mensaje claro en la UI, sin reintentos automáticos |
| App sin internet al usar INEGI/mapa/rutas/GPS | Cada pantalla distingue su propio estado de error de red; el resto de la app (Room) sigue funcionando sin conexión |
| Estación de INEGI duplicada al reincorporarla | `idInegi` único + `obtenerOCrearDesdeInegi` busca antes de insertar (Fase 10.6/10.9) |
| Permiso de ubicación denegado o GPS apagado | Mensaje específico por estado (Fase 13.3), nunca un crash; el resto de la app no depende del GPS |
| Tile server de OSM bloquea peticiones | *User agent* configurado en osmdroid (Fase 11.1); válido para uso académico, no para producción con muchos usuarios |

## Trazabilidad requisitos → fase

RF-01/03 → F4+F7 · RF-02/05 → F4+F7 · RF-04 → F1+F4+F7 · RF-06 → F2+F5 · RF-07 → F2+F5 · RF-08 → F2+F5 · RF-09/10 → F2+F5+F12 · RF-11 → F2+F5 · RF-12 → F5 · Reglas 1–12 → F1/F2/F7 · Persistencia → F7 · Casos de prueba 1–18 → F2 (unitarios), F7 (instrumentados) y F8 (manuales) · Mejoras "Mis cargas"/"Historial de precios" → F1 (modelo) + F2 (`HistorialPrecios`) + F6 (pantallas) + F7 (tablas) · Entregables 1–7 → F9 · Gasolineras reales (INEGI) → F10 · Mapa → F11 · Rutas reales → F12 · GPS → F13
