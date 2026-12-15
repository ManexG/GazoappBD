# GazoSmart – Plan de trabajo (Proyecto Integrador)

**Estado actual:** Etapa 1 completa (persistencia con Room sobre SQLite; ver resumen abajo). **Nuevo enfoque (Etapa 2):** se deja en segundo plano la mayoría de las actividades de la versión original sin base de datos, y el esfuerzo se concentra en **mapa interactivo, trazado de ruta en tiempo real con GPS, registro de gasolineras visitadas, favoritos e historial de cargas**, todo sobre APIs reales (INEGI/DENUE y OpenRouteService) y Room. Kotlin + Compose + Material3, minSdk 24.

Fases activas: **10** (INEGI en vivo), **11** (mapa OSM), **12** (rutas ORS), **13** (GPS + seguimiento en vivo, ampliada), **14** (favoritos, nueva), **15** (gasolineras visitadas, nueva) y **16** (detección de carga de gasolina, nueva). La Fase 13 incluye además el recálculo dinámico de ruta. Estas fases **revierten dos decisiones de la Etapa 1**: se retira el sembrado ficticio de `DatosPrueba` y se levanta la regla "sin GPS en esta etapa" (ver "Decisiones de arquitectura").

## Decisiones de arquitectura (fijadas en Etapa 1, vigentes)

- **Persistencia: SQLite con Room 3** (`androidx.room3`), procesado con KSP. Los datos se conservan entre ejecuciones.
- **Entidades:** las clases de `model/` se anotan con `@Entity` (una tabla por clase), inmutables (`val` + `copy()`).
- **Estado:** `GazoViewModel` expone `Flow` del repositorio como `StateFlow`; la UI usa `collectAsStateWithLifecycle`; escrituras `suspend` en `viewModelScope`.
- **Instancia única:** `GazoApplication` crea una sola `GazoDatabase` y un solo repositorio (sin librería de inyección de dependencias).
- **IDs:** `@PrimaryKey(autoGenerate = true)`, no se reutilizan.
- **Eliminación:** llaves foráneas con `onDelete = CASCADE` e índice en `gasolineraId`.
- **Fechas:** `LocalDateTime` ↔ `Long` vía convertidor; los `enum` como texto.
- **Separación:** `model/` (entidades), `logic/` (funciones puras), `data/` (BD, DAOs, repositorio, clientes de red, ubicación), `ui/` (screens, components, theme, ViewModel).

### Revisiones vigentes (Fases 10–16)

- **Datos iniciales:** se retira el sembrado ficticio de `GazoDatabase.Callback.onCreate`. Room arranca vacío; la fuente de gasolineras es la consulta en vivo a INEGI/DENUE (Fase 10) más el registro manual. `DatosPrueba.sembrar` queda solo como fixture de tests.
- **GPS:** se levanta la regla "sin GPS en esta etapa". El GPS se usa como origen de ruta (Fase 12/13) **y** para el seguimiento en vivo del trayecto (Fase 13 ampliada) y para marcar automáticamente una estación como visitada al llegar (Fase 15).
- **Esquema de `Gasolinera` (migración Room 1→2, no destructiva):**
  - `idInegi: String?` (único) — Fase 10.
  - `latitud` / `longitud: Double?` — Fases 10/11.
  - `esFavorita: Boolean = false` — Fase 14.
  - `visitada: Boolean = false`, `fechaUltimaVisita: Long? = null` — Fase 15.
- **Nuevas dependencias:** Retrofit + conversor JSON + OkHttp (INEGI y OpenRouteService), osmdroid (mapa). Ubicación por `LocationManager` puro, sin dependencia nueva.

## Resumen Etapa 1 (completada) — ya no es el foco de trabajo

Construida sobre arreglos en memoria y migrada después a Room. Se deja como base estable; el detalle día a día queda archivado en el historial de git. Entrega por fase:

| Fase | Entrega | Estado |
|---|---|---|
| 0 | Paquetes, elección de mejoras de innovación (Mis cargas, Historial de precios) | ✅ |
| 1 | Modelos (`Gasolinera`, `Evaluacion`, `ReporteSaturacion`, `CargaCombustible`, `RegistroPrecio`) y datos de prueba | ✅ |
| 2 | Lógica pura: validaciones, estadísticas, costos, recomendador, historial de precios + 45 tests unitarios | ✅ |
| 3 | Navegación (`ModalNavigationDrawer`, 10 pantallas) y componentes reutilizables | ✅ |
| 4 | CRUD: Catálogo, Formulario, Detalle, Eliminar en cascada | ✅ |
| 5 | Pantallas analíticas: Inicio, Comparador, Servicio, Saturación, Calculadora, Recomendaciones | ✅ |
| 6 | Mis cargas + Historial de precios (reto de innovación Etapa 1) | ✅ |
| 7 | Migración completa a Room/SQLite (entidades, DAOs, repositorio, pruebas instrumentadas) | ✅ |
| 8 | Pruebas y pulido (18 casos del README, accesibilidad) | ⬜ pendiente de cerrar, baja prioridad frente a Fases 10–16 |
| 9 | Entregables de Etapa 1 (APK, documento de diseño) | ⬜ pendiente de cerrar, baja prioridad frente a Fases 10–16 |

Pendientes menores heredados (no bloquean Etapa 2): distinguir "cargando" de "sin datos", deshabilitar botones mientras se guarda, aviso de datos ficticios en pantalla.

## Mejoras de innovación

**Etapa 1 (ya entregadas):** Mis cargas, Historial de precios — ver Fase 6.

**Etapa 2 (foco actual):** Mapa interactivo con seguimiento GPS en tiempo real, Favoritos, Gasolineras visitadas, ruta alterna dinámica y detección de carga. Reutilizan el mismo patrón de columnas sobre `Gasolinera` (sin tablas nuevas) y las pantallas/componentes ya existentes (Catálogo, Detalle, Mapa).

## Estructura de paquetes

```
com.example.gazoapp
├── model/    Gasolinera (+idInegi, latitud, longitud, esFavorita, visitada,
│             fechaUltimaVisita), Evaluacion, ReporteSaturacion, TipoCombustible,
│             NivelSaturacion, CargaCombustible, RegistroPrecio
├── data/     RepositorioGazo, RepositorioGazoRoom, DatosPrueba (fixture de tests)
│   ├── local/     GazoDatabase (v2), Convertidores, GasolineraDao, EvaluacionDao,
│   │              ReporteSaturacionDao, CargaCombustibleDao, RegistroPrecioDao
│   ├── remote/    (F10/F12) ClienteInegi, ClienteOrs, DTOs de ambas APIs
│   └── location/  (F13) ProveedorUbicacion
├── logic/    Validaciones, Estadisticas, Costos, Recomendador, HistorialPrecios,
│             SeguimientoRuta (F13: progreso, desvío y llegada),
│             DeteccionCarga (F16: permanencia junto a una estación)
├── ui/
│   ├── theme/
│   ├── components/  TarjetaGasolinera (+estrella favorita, insignia "visitada"),
│   │                 CampoNumerico, EstadoVacio, DialogoConfirmacion
│   ├── screens/     Inicio, Catalogo (+filtros Favoritas/Visitadas), Detalle,
│   │                 Formulario, Comparador, Servicio, Saturacion, Calculadora,
│   │                 Recomendaciones, MisCargas, HistorialPrecios,
│   │                 BuscarInegi (F10), Mapa (F11, pines + ruta en vivo F13)
│   └── GazoViewModel
├── GazoApplication.kt
└── MainActivity.kt
```

No se crean pantallas dedicadas para Favoritos ni Visitadas: se resuelven como **filtros** sobre el Catálogo/Mapa y un ícono de estrella/insignia en Detalle, reutilizando los componentes existentes (menor cambio que agregar pantallas y tablas nuevas).

## Fases activas

### Fase 10 – Consultar INEGI (DENUE) en vivo e incorporar gasolineras al operar (2 días)

Las gasolineras reales de INEGI se consultan al vuelo y **no se guardan en Room solo por aparecer en una búsqueda**. Una estación pasa a vivir en la base local hasta que el usuario la selecciona para operar con ella (Detalle, editar, evaluar, reportar saturación, registrar carga); desde ese momento se comporta como cualquier otra gasolinera local.

- [ ] Quitar `DatosPrueba.sembrar` de `GazoDatabase.Callback.onCreate`; Room arranca vacío.
- [ ] Revisar `RepositorioGazoRoomTest.kt` y `PersistenciaArchivoTest.kt` para que cada test inserte sus propios datos.
- [ ] Token de INEGI en `local.properties` → `BuildConfig`; `INTERNET` en el manifiesto.
- [ ] Retrofit + conversor JSON + OkHttp (logging interceptor solo en debug).
- [ ] DTO del DENUE (búsqueda por entidad + SCIAN `468411`) y mapeo `DtoInegi → Gasolinera` (precios en `null`).
- [ ] `idInegi: String?` único, `latitud`/`longitud: Double?` en `Gasolinera`; `GazoDatabase` v2 + `Migration(1, 2)`.
- [ ] `buscarEnInegi(entidad)` (solo lectura) y `obtenerOCrearDesdeInegi(resultado)` (inserta una sola vez por `idInegi`, dentro de una transacción).
- [ ] Pantalla "Buscar en INEGI": selector de entidad, resultados, tap → navega al Detalle (crea la fila si no existía).
- [ ] Tests: mapeo DTO, cliente con `MockWebServer`, `obtenerOCrearDesdeInegi` no duplica.
- [x] **Anexo – búsqueda por cercanía:** `ClienteInegi.cercanas(lat, lon, metros)` sobre `Buscar/gasolina/{lat},{lon}/{metros}/{token}` (máx. 5000 m). Palabra clave elegida tras comparar 9 candidatas contra la clase SCIAN en CDMX y Monterrey: `gasolina` recupera el 100 % (`gasolinera` solo 1/15 y 7/26); se descartan los resultados cuya `Clase_actividad` no contiene "gasolina" (campo nuevo en `DtoInegi`). Se reutiliza el mismo parseo y manejo de errores que la búsqueda por entidad.
- [x] **Anexo – `RepositorioGazo.guardarCercanas(lat, lon, metros)`:** consulta y guarda con `obtenerOCrearDesdeInegi` (sin duplicar). **Excepción consciente a la regla de esta fase** ("no se guardan por aparecer en una búsqueda"): las cercanas sí se persisten para que el mapa, el seguimiento y el Detalle funcionen sin un segundo camino de datos. Contrapartida: la base crece con cada zona consultada.
- [ ] Test pendiente del anexo: `cercanas` con `MockWebServer` (filtro por clase, rango de coordenadas y radio).

### Fase 11 – Mapa con OpenStreetMap (1.5 días)

- [ ] `osmdroid` + permiso `ACCESS_NETWORK_STATE`; configurar *user agent* para los tile servers públicos.
- [ ] `PantallaMapa`: `MapView` envuelta en `AndroidView`, maneja `onResume`/`onPause`.
- [ ] Un pin por `Gasolinera` con lat/long no nulos; estilo distinto para favoritas (★) y visitadas; contador de "sin ubicación".
- [ ] Filtros Favoritas/Visitadas (mismos del Catálogo, Fase 14/15).
- [ ] Tocar un pin navega al Detalle.
- [ ] Prueba instrumentada: la pantalla no truena sin gasolineras con coordenadas.
- [x] **Anexo – estaciones cercanas en el mapa:** `GazoViewModel.buscarCercanas(ubicacion)` (+ `errorCercanas`) se dispara con la primera lectura GPS válida y con el botón "🔎 Buscar cercanas"; los resultados se pintan con los marcadores existentes y los errores se muestran junto a los botones del mapa.
- [x] **Anexo – corrección visual del encabezado:** el mapa se desplazaba y tapaba el texto superior porque el encabezado cambiaba de altura con cada lectura GPS. La línea de estado ahora siempre existe ("Esperando lectura…" antes de la primera), va en una sola línea (`maxLines = 1`) y el contenedor del mapa usa `clipToBounds()`.

### Fase 12 – Trazo de rutas con OpenRouteService (1.5 días)

- [ ] Token de ORS en `local.properties` → `BuildConfig`; reutiliza Retrofit/OkHttp de la Fase 10.
- [ ] Cliente para `/v2/directions/driving-car` (origen/destino) → distancia, duración, geometría (polilínea).
- [ ] Manejo de error: sin conexión, cuota agotada, fuera de cobertura.
- [ ] Integración con la Calculadora: "usar distancia declarada" o "calcular distancia real", sin romper el flujo sin internet.
- [ ] Tests: DTO → modelo interno, cliente con `MockWebServer`.

### Fase 13 – GPS: origen de ruta y seguimiento en vivo (1.5 días, ampliada)

Levanta la regla "sin GPS en esta etapa". El GPS da el origen de la ruta **y** actualiza la posición mientras dura el trayecto; al acercarse al destino, marca la estación como visitada (Fase 15).

- [ ] Permiso `ACCESS_FINE_LOCATION`; flujo con `rememberLauncherForActivityResult`; cubrir concedido/denegado/denegado permanentemente.
- [ ] `ProveedorUbicacion` (`data/location/`) sobre `LocationManager`, expuesto como `Flow<Ubicacion>` vía `callbackFlow`; maneja primera lectura lenta y timeout sin señal.
- [ ] El ViewModel usa la ubicación actual como origen al llamar a ORS (Fase 12) cuando el usuario elige una estación destino.
- [ ] **Seguimiento en vivo:** mientras la ruta está activa, `ProveedorUbicacion` sigue emitiendo; el Mapa mueve el marcador de posición y recorta el tramo ya recorrido de la polilínea sin pedir una ruta nueva a ORS en cada emisión (para eso ver el recálculo dinámico).
- [ ] **Recálculo dinámico (ruta alterna):** si la posición queda a más de 75 m de la polilínea en 2 lecturas consecutivas (con `accuracy` ≤ 50 m), pedir a ORS una ruta nueva desde la posición actual al mismo destino y reemplazar la anterior, actualizando distancia y tiempo. Mínimo 30 s entre solicitudes para cuidar la cuota.
- [ ] Si el recálculo falla (sin internet, cuota, sin ruta posible): conservar la ruta anterior, avisar "Sin ruta nueva" y reintentar en la siguiente desviación, pasados los 30 s.
- [ ] Botón "Otra ruta": pide `alternative_routes` a ORS desde la posición actual y deja elegir (cubre calles cerradas que la app no puede detectar; ORS no informa tráfico en vivo).
- [ ] Unit tests de `SeguimientoRuta`: distancia a la polilínea, 2 lecturas consecutivas, lectura imprecisa ignorada, intervalo mínimo.
- [ ] **Detección de llegada:** cuando la distancia al destino baja de un umbral (p. ej. 50 m), se dispara `obtenerOCrearDesdeInegi`/marcado de visita (Fase 15) automáticamente.
- [ ] Botón "Trazar ruta desde mi ubicación" en Detalle/Mapa: permiso → ubicación → ORS → distancia/tiempo/polilínea → seguimiento en vivo.
- [ ] Mensaje específico por falla: permiso denegado, GPS apagado, sin señal, sin internet para ORS.
- [ ] Tests: unit test de qué mensaje mostrar según el estado (permiso/GPS/red); prueba manual con Extended Controls → Location.

### Fase 14 – Favoritos (nueva, 1 día)

- [ ] Columna `esFavorita: Boolean = false` en `Gasolinera` (parte de la migración 1→2 de la Fase 10.4).
- [ ] `GasolineraDao`: `actualizarFavorita(id, esFavorita)` y consulta ordenada de favoritas.
- [ ] UI: ícono de estrella en `TarjetaGasolinera` y en Detalle; toggle optimista vía ViewModel.
- [ ] Filtro "Favoritas" en Catálogo y Mapa (reutiliza el patrón de filtros ya existente).
- [ ] Test instrumentado: marcar/desmarcar persiste y el filtro solo muestra favoritas.

### Fase 15 – Gasolineras visitadas (nueva, 1 día)

- [ ] Columnas `visitada: Boolean = false` y `fechaUltimaVisita: Long? = null` en `Gasolinera` (misma migración).
- [ ] Se marcan automáticamente al: (a) llegar por una ruta GPS activa (Fase 13) o (b) registrar una `CargaCombustible` en esa estación (Mis cargas, ya existente).
- [ ] `GasolineraDao`: `marcarVisitada(id, fechaHora)` y consulta ordenada por última visita.
- [ ] UI: insignia "Visitada el …" en Detalle/tarjeta; filtro "Visitadas" en Catálogo y Mapa (pin con otro color).
- [ ] Test: registrar una carga marca `visitada = true`; llegar por ruta GPS (simulado) también la marca.

### Fase 16 – Detección de carga de gasolina (nueva, 1 día)

Estima si el usuario cargó gasolina midiendo cuánto tiempo permanece junto a una estación. Es una **suposición**: la app siempre pregunta antes de registrar nada.

- [x] `logic/DeteccionCarga` (función pura): con lecturas (posición, hora) guarda la hora de entrada al acercarse a ≤ 50 m de una estación con coordenadas y la de salida al alejarse a > 80 m (el margen evita entradas/salidas falsas por ruido del GPS). Ignora lecturas con `accuracy` > 50 m.
- [x] Permanencia entre 3 y 20 min = carga probable. Menos = pasó de largo o semáforo; más = estacionado o en otra actividad. Umbrales como constantes, a calibrar en campo.
- [x] Vigila todas las estaciones de Room con coordenadas (no solo el destino), mientras el seguimiento GPS está activo.
- [~] (diálogo y estación prellenada hechos; **falta prellenar la hora**) Al salir con carga probable: diálogo "¿Cargaste gasolina en X?". "Sí" abre Mis cargas con estación y hora prellenadas (litros, combustible y precio los captura el usuario; guardar marca la visita, Fase 15). "No" lo descarta. Nunca se crea una `CargaCombustible` automática.
- [ ] (**pendiente: mantener la pantalla encendida durante el seguimiento**) Alcance: funciona con la app en pantalla (mantener la pantalla encendida durante el seguimiento). No se pide ubicación en segundo plano; si al salir de la app se pierde la sesión, no hay detección.
- [ ] Sin cambios de esquema: la entrada/salida vive en memoria.
- [x] Unit tests con lecturas simuladas: paso rápido, permanencia válida, permanencia larga, ruido en el borde del radio, lectura imprecisa.

## Cronograma resumido (foco Etapa 2, ≈ 10 días-persona sobre la base de Etapa 1)

| Fase | Duración | Dependencias |
|---|---|---|
| 10 INEGI (DENUE) en vivo | 2 d | Etapa 1 completa |
| 11 Mapa con OpenStreetMap | 1.5 d | 10 (comparte lat/long) |
| 12 Rutas con OpenRouteService | 1.5 d | 10 |
| 13 GPS: origen, seguimiento y recálculo dinámico | 2 d | 11, 12 |
| 14 Favoritos | 1 d | 10 (misma migración de esquema) — paralelizable con 11–13 |
| 15 Gasolineras visitadas | 1 d | 13 (llegada por GPS) y Fase 6 (Mis cargas) |
| 16 Detección de carga de gasolina | 1 d | 13 (ubicación) y 15 |

Fases 8 y 9 (pulido y entregables de Etapa 1) quedan pendientes pero sin bloquear el inicio de 10–16; se recomienda cerrarlas junto con la documentación final de Etapa 2.

## Riesgos y cómo mitigarlos

| Riesgo | Mitigación |
|---|---|
| Pérdida de datos al cambiar el esquema (Fase 10/14/15 comparten la migración 1→2) | Una sola migración no destructiva con las seis columnas nuevas; probada antes de repartir trabajo |
| Cuota de INEGI/ORS agotada o token inválido | Manejo explícito del error, mensaje claro, sin reintentos automáticos |
| App sin internet al usar INEGI/mapa/rutas | Cada pantalla distingue su propio estado de error de red; Room sigue funcionando sin conexión |
| La búsqueda por palabra clave del DENUE deja estaciones fuera | Palabra `gasolina` + filtro por clase de actividad (validado en CDMX y Monterrey); si en zonas rurales faltan resultados, reducir el radio o ajustar la palabra |
| Estación de INEGI duplicada al reincorporarla | `idInegi` único + `obtenerOCrearDesdeInegi` busca antes de insertar |
| Permiso de ubicación denegado o GPS apagado | Mensaje específico por estado, nunca un crash; el resto de la app no depende del GPS |
| Tile server de OSM bloquea peticiones | *User agent* configurado en osmdroid; válido para uso académico |
| Seguimiento en vivo agota la batería o pide ruta a ORS en cada emisión de GPS | Recalcular solo si la desviación supera un umbral; liberar `ProveedorUbicacion` al salir del Mapa/Detalle |
| Falsos positivos de "llegada" por imprecisión del GPS | Umbral de distancia conservador (p. ej. 50 m) y exigir que se mantenga en 2 lecturas consecutivas |
| Recálculos en cadena por GPS impreciso (túneles, edificios) | Filtrar por `accuracy`, 2 lecturas consecutivas y mínimo 30 s entre solicitudes |
| Carga detectada que no ocurrió (tienda, taller, tráfico junto a la estación) o carga real no detectada | Siempre confirmar con el usuario; registro manual en Mis cargas sigue disponible |

## Trazabilidad requisitos → fase

RF-01 a RF-12 (CRUD, filtros, precios, evaluaciones, saturación, calculadora, recomendaciones, panel) → Etapa 1 (F1–F7) · Gasolineras reales (INEGI) → F10 · Mapa → F11 · Rutas reales → F12 · GPS y seguimiento en vivo → F13 · Favoritos → F14 · Gasolineras visitadas → F15 · Ruta alterna dinámica → F13 · Detección de carga → F16 · Estaciones cercanas a mi ubicación → F10/F11 (anexos) · Mis cargas / Historial de precios → F1+F2+F6 (Etapa 1, vigentes)
