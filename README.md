# GazoSmart ⛽

**Comparador inteligente de precios, atención y tiempos de espera en gasolineras — ahora con mapa, rutas en tiempo real y gasolineras reales.**
Proyecto Integrador · Aplicación Android con base de datos local (SQLite + Room) y APIs externas (INEGI/DENUE, OpenRouteService).

> ⚠️ **Aviso:** las evaluaciones, reportes de saturación y precios capturados manualmente son **observaciones del usuario**, no datos oficiales ni verificados. Las gasolineras pueden provenir de una consulta en vivo al DENUE de INEGI. Todo se guarda **solo en el dispositivo**, en una base de datos SQLite.

> 🚧 **Estado:** la persistencia con Room **ya está implementada** (Etapa 1 completa). El trabajo actual (Etapa 2) agrega mapa interactivo, rutas reales con recálculo dinámico y seguimiento por GPS, detección de carga de gasolina, favoritos y gasolineras visitadas — ver [PLAN_DE_TRABAJO.md](PLAN_DE_TRABAJO.md).

---

## Tabla de contenido

1. [Descripción y problemática](#1-descripción-y-problemática)
2. [Objetivos](#2-objetivos)
3. [Alcance](#3-alcance)
4. [Stack tecnológico](#4-stack-tecnológico)
5. [Funcionalidades](#5-funcionalidades)
6. [Pantallas](#6-pantallas)
7. [Modelo de información](#7-modelo-de-información)
8. [Fórmulas y algoritmos](#8-fórmulas-y-algoritmos)
9. [Reglas de negocio](#9-reglas-de-negocio)
10. [Arquitectura y estructura del proyecto](#10-arquitectura-y-estructura-del-proyecto)
11. [Casos de prueba mínimos](#11-casos-de-prueba-mínimos)
12. [Reto de innovación](#12-reto-de-innovación)
13. [Instalación y ejecución](#13-instalación-y-ejecución)
14. [Entregables](#14-entregables)
15. [Documentación adicional](#15-documentación-adicional)

---

## 1. Descripción y problemática

El precio del combustible afecta el presupuesto de quienes usan motocicletas, automóviles u otros vehículos para trabajar, estudiar o desplazarse. Entre estaciones de una misma ciudad hay diferencias de **precio, atención, limpieza y tiempo de espera**, y elegir solo el menor precio por litro puede ser engañoso si implica un desvío largo, una fila considerable o un trayecto que en realidad no es el más corto.

**GazoSmart** organiza observaciones, contrasta alternativas, ubica estaciones reales en un mapa, traza la ruta hacia ellas en tiempo real desde la posición del usuario, y estima el costo económico de abastecer, **explicando los criterios** usados.

### Ejemplo del reto

Se necesitan 20 L de gasolina regular y hay tres estaciones:

| Estación | Regular (MXN/L) | Desvío de ida | Espera reportada |
|---|---|---|---|
| A | $23.20 | 6 km | 15 min |
| B | $23.70 | 1 km | 3 min |
| C | $24.10 | 2 km | 0 min |

¿Cuál conviene considerando precio, distancia, consumo adicional y tiempo de espera? La app responde con algoritmos transparentes y, si hay GPS y conexión, con la distancia y ruta reales.

## 2. Objetivos

**General:** desarrollar una app móvil que permita ubicar gasolineras reales en un mapa, trazar la ruta hacia ellas con seguimiento en vivo por GPS, comparar precios y atención, marcar favoritas y registrar las que se han visitado, usando Kotlin, Jetpack Compose, Room sobre SQLite y las APIs de INEGI/DENUE y OpenRouteService.

**Específicos:**

1. Modelar las entidades del problema con clases y objetos Kotlin, persistentes con Room.
2. Consultar gasolineras reales en vivo (INEGI/DENUE) e incorporarlas a la base local solo cuando el usuario las usa.
3. Mostrar las estaciones en un mapa interactivo (OpenStreetMap) con pines por favorita/visitada.
4. Trazar una ruta real hacia una estación (OpenRouteService) y seguirla en vivo con el GPS del dispositivo, recalculándola si el usuario se desvía.
5. Registrar automáticamente las estaciones visitadas y permitir marcar favoritas.
6. Aplicar validaciones y reglas de negocio coherentes; calcular precios mínimos, máximos y promedios.
7. Registrar evaluaciones de servicio, observaciones de saturación y cargas propias con fecha y hora.
8. Calcular costo de carga y costo adicional por desplazamiento; generar recomendaciones explicables.
9. Probar escenarios normales, extremos y de ausencia de datos o de red/GPS.
10. Estimar si se cargó gasolina según el tiempo de permanencia junto a una estación y confirmarlo con el usuario.

## 3. Alcance

| Incluido | No incluido |
|---|---|
| Persistencia local con SQLite + Room | Backend propio o sincronización en la nube |
| Consulta en vivo a INEGI/DENUE para estaciones reales | Autenticación o perfiles de usuario |
| Mapa interactivo (OpenStreetMap) | Navegación turn-by-turn con indicaciones de voz |
| Ruta real (OpenRouteService) con seguimiento en vivo por GPS | Pago o reserva de combustible |
| Favoritos y marcado automático de gasolineras visitadas | Multiusuario / varios dispositivos |
| Historial de cargas propias y de precios | Tráfico en vivo |
| Ruta alterna dinámica y detección de carga (con la app en pantalla) | Ubicación en segundo plano |

La app funciona sin conexión para todo lo ya guardado en Room (catálogo, evaluaciones, saturación, cargas, historial); INEGI, el mapa y las rutas requieren internet.

## 4. Stack tecnológico

| Componente | Detalle |
|---|---|
| Lenguaje | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Plataforma | Android (`minSdk 24`, `targetSdk 37`) |
| Build | Gradle (Kotlin DSL) |
| Pruebas | JUnit, Compose UI Test, `MockWebServer` |
| Almacenamiento | SQLite local mediante Room 3 (`androidx.room3`) |
| Procesamiento de anotaciones | KSP |
| Asincronía y estado | Corrutinas, `Flow` y `ViewModel` |
| Red | Retrofit + OkHttp (clientes de INEGI/DENUE y OpenRouteService) |
| Mapa | osmdroid (OpenStreetMap) |
| Ubicación | `LocationManager` (Android puro, sin librería adicional) |

## 5. Funcionalidades

| Código | Funcionalidad | Resumen |
|---|---|---|
| RF-01 | Registro de estaciones | Formulario validado, ID único autogenerado, guardado en Room |
| RF-02 | Catálogo y detalle | `LazyColumn` + `Card`; filtros de combustible, estado, saturación, favoritas y visitadas |
| RF-03 | Modificación | Actualiza el mismo registro sin duplicar ni cambiar su ID |
| RF-04 | Eliminación | `AlertDialog` de confirmación; elimina en cascada evaluaciones, reportes, cargas y precios asociados |
| RF-05 | Búsqueda y filtros | Por nombre o municipio; por combustible, estado, saturación, favorita, visitada |
| RF-06 | Precios y rankings | Mínimos, máximos y promedios de regular, premium y diésel; muestra empates |
| RF-07 | Evaluaciones | Atención, limpieza y rapidez de 1 a 5; promedio por evaluación y general |
| RF-08 | Saturación | Vehículos en fila, espera estimada, fecha/hora y antigüedad del reporte |
| RF-09 | Calculadora de carga | Litros × precio; distancia declarada o distancia real (RF-14) |
| RF-10 | Comparador de desvíos | Costo de carga + combustible extra del desvío, ordenado por costo total |
| RF-11 | Recomendaciones | Criterios: menor precio, menor costo estimado, mejor atención, menor espera |
| RF-12 | Panel estadístico | Totales, activas, mín/máx/promedio y estación mejor evaluada |
| RF-13 | Búsqueda de gasolineras reales | Consulta en vivo al DENUE de INEGI; se incorpora a Room solo al seleccionarla |
| RF-14 | Mapa interactivo | Pines por gasolinera con coordenadas; distingue favoritas y visitadas; tap → Detalle |
| RF-15 | Ruta en tiempo real por GPS | Traza la ruta real (OpenRouteService) desde la ubicación actual y sigue el avance en vivo en el mapa |
| RF-16 | Favoritos | Marcar/desmarcar una estación como favorita; filtro dedicado |
| RF-17 | Gasolineras visitadas | Se marcan automáticamente al llegar por ruta GPS o registrar una carga; filtro dedicado |
| RF-18 | Ruta alterna dinámica | Si el usuario se desvía, pide una ruta nueva desde su posición; botón "Otra ruta" para elegir alternativas |
| RF-19 | Detección de carga | Mide la permanencia junto a una estación y pregunta si se cargó gasolina; nunca registra sola |

**Clasificación de saturación:** 0–2 vehículos = **baja** · 3–5 = **media** · 6+ = **alta**.

## 6. Pantallas

| Pantalla | Contenido esencial |
|---|---|
| Inicio | Indicadores y accesos rápidos |
| Catálogo | Lista, búsqueda, filtros (incluye Favoritas / Visitadas) y tarjetas |
| Buscar en INEGI | Selector de entidad, resultados reales del DENUE; tap incorpora/navega al Detalle |
| Mapa | Pines por gasolinera (favorita/visitada con estilo propio); traza, sigue y recalcula la ruta en vivo con GPS; botón "Otra ruta" |
| Registro / edición | Formulario reutilizable con validaciones |
| Detalle | Datos, precios, evaluaciones, reportes; toggle de favorita, insignia de visitada, botón "Trazar ruta" |
| Comparador de precios | Regular, premium, diésel; orden y extremos |
| Servicio | Evaluaciones y promedios |
| Saturación | Últimos reportes y niveles |
| Calculadora | Litros, rendimiento, desvíos, distancia declarada o real, costos |
| Recomendaciones | Selección de criterio y explicación |
| Mis cargas | Registro y lista de abastecimientos propios, con costo total (marca la estación como visitada) |
| Historial de precios | Tendencia de precio por estación y combustible a lo largo del tiempo |

No hay pantallas separadas para Favoritos o Visitadas: son **filtros** del Catálogo/Mapa y un indicador en Detalle.

Componentes: `ModalNavigationDrawer`, `Scaffold`, `TopAppBar`, `LazyColumn`, `Card`, `OutlinedTextField`, `Button`, `FloatingActionButton`, `AlertDialog`, `MapView` (osmdroid vía `AndroidView`).

## 7. Modelo de información

Cada clase del modelo es una entidad de Room (`@Entity`) y se almacena en su propia tabla.

```
Gasolinera 1 ──< N Evaluacion
           1 ──< N ReporteSaturacion
           1 ──< N CargaCombustible
           1 ──< N RegistroPrecio
```

### Gasolinera

| Campo | Tipo | Regla |
|---|---|---|
| `id` | `Int` | Llave primaria autogenerada |
| `nombre` | `String` | Obligatorio |
| `marca` | `String` | Opcional |
| `direccion` | `String` | Obligatorio |
| `municipio` | `String` | Obligatorio |
| `precioRegular` / `precioPremium` / `precioDiesel` | `Double?` | > 0 si existe; al menos uno válido |
| `distanciaDesvioIdaKm` | `Double` | ≥ 0; referencia declarada, convive con la distancia real de ORS |
| `activa` | `Boolean` | Estado de operación |
| `idInegi` | `String?` | Único; identifica la estación real del DENUE (si aplica) |
| `latitud` / `longitud` | `Double?` | Coordenadas para el mapa y las rutas |
| `esFavorita` | `Boolean` | Marcado manual del usuario (default `false`) |
| `visitada` / `fechaUltimaVisita` | `Boolean` / `Long?` | Se marca sola al llegar por ruta GPS o registrar una carga |

### Evaluación de servicio

`id`, `gasolineraId`, `atencion` (1–5), `limpieza` (1–5), `rapidez` (1–5), `comentario` (opcional), `fecha`.

### Reporte de saturación

`id`, `gasolineraId`, `vehiculosEnEspera` (≥ 0), `esperaMinutos` (≥ 0), `fechaHora`.

### Carga de combustible ("Mis cargas")

`id`, `gasolineraId`, `tipoCombustible`, `litros` (> 0), `precioPorLitro` (> 0), `fecha`. `costoTotal = litros × precioPorLitro`. Registrar una carga marca la estación como visitada.

### Registro de precio ("Historial de precios")

`id`, `gasolineraId`, `tipoCombustible`, `precio` (> 0), `fecha`. Se genera al dar de alta una estación o al modificar uno de sus precios.

> Evaluaciones, reportes, cargas y registros de precio se vinculan al **ID estable** de la gasolinera mediante llave foránea (`gasolineraId`) con eliminación en cascada.

**Tipos en la base de datos:** `id` autogenerado como llave primaria; fechas como `Long` vía convertidor; `enum` como texto; precios y coordenadas ausentes como `NULL`. Los valores calculados (`costoTotal`, calificación, nivel de saturación) no se almacenan.

## 8. Fórmulas y algoritmos

| Cálculo | Expresión |
|---|---|
| Costo de carga | `litros × precio por litro` |
| Distancia extra total (declarada) | `desvío de ida × 2` |
| Distancia real (si hay GPS/internet) | respuesta de OpenRouteService entre la ubicación actual y la estación |
| Litros consumidos en desvío | `distancia extra total / rendimiento (km/L)` |
| Costo extra de desvío | `litros consumidos × precio por litro` |
| **Costo total estimado** | `costo de carga + costo extra de desvío` |
| Promedio de precios | `suma de precios válidos / cantidad de estaciones válidas` |
| Calificación de una evaluación | `(atención + limpieza + rapidez) / 3` |
| Detección de llegada (ruta en vivo) | se marca "visitada" cuando la distancia GPS al destino baja de un umbral (≈ 50 m) en lecturas consecutivas |

**Supuestos y limitaciones (se muestran en la interfaz):** el desvío declarado se recorre de ida y vuelta con rendimiento constante; la distancia/ruta real depende de cobertura de ORS y señal de GPS. No se consideran desgaste, peajes ni valor del tiempo.

**Promedio por estación:** primero se calcula la calificación de cada evaluación y luego se promedian. Una estación sin evaluaciones **no** recibe cero.

## 9. Reglas de negocio

1. No hay una capacidad fija de registros; el límite lo impone el almacenamiento del dispositivo.
2. Los IDs son únicos y **no se reutilizan**, aunque se eliminen registros o se reinicie la app.
3. Nombre, dirección y municipio son obligatorios; al menos un combustible con precio válido.
4. No se aceptan precios, litros ni rendimiento ≤ 0; distancias y esperas no pueden ser negativas.
5. Solo se comparan estaciones **activas** que ofrecen el combustible seleccionado.
6. No se crean evaluaciones, reportes ni cargas para estaciones inexistentes.
7. La eliminación requiere confirmación y no deja datos huérfanos.
8. Los empates de precio o calificación se muestran correctamente.
9. Cada reporte de saturación indica cuándo se capturó; uno antiguo no representa el estado actual.
10. La app distingue entre datos ficticios/manuales, datos reales de INEGI y resultados calculados; nunca afirma que un precio u observación es oficial.
11. Se manejan tablas vacías, errores de escritura/red, permisos de ubicación denegados y ausencia de resultados sin cierres inesperados.
12. Los datos se guardan localmente; no hay sincronización propia ni respaldo, y borrar los datos de la app los elimina.
13. Una gasolinera de INEGI solo se guarda en Room cuando el usuario la selecciona (`idInegi` único evita duplicados).
14. El GPS y el mapa son opcionales: ninguna función que dependa de Room (catálogo, evaluaciones, cargas) requiere ubicación ni internet.
15. La ruta se recalcula solo ante un desvío confirmado (más de 75 m en 2 lecturas con precisión ≤ 50 m) y con al menos 30 s entre solicitudes; si falla, se conserva la anterior.
16. Una permanencia de 3 a 20 min junto a una estación (entra a ≤ 50 m, sale a > 80 m) es solo una carga probable: se registra únicamente si el usuario la confirma y captura litros y precio.

## 10. Arquitectura y estructura del proyecto

Se separan **modelos**, **acceso a datos** (Room + clientes de red + ubicación), **lógica de cálculo** y **componentes de interfaz**. Las consultas de Room se exponen como `Flow` y el `ViewModel` las convierte en estado observable. Las operaciones de base de datos y de red no se ejecutan en el hilo principal.

```
UI (Compose) → GazoViewModel → RepositorioGazoRoom → DAOs de Room → SQLite
                              ↘ ClienteInegi / ClienteOrs (Retrofit) → APIs externas
                              ↘ ProveedorUbicacion (LocationManager) → GPS
```

```
app/src/main/java/com/example/gazoapp/
├── model/        Entidades de Room: Gasolinera (+idInegi, lat/long, favorita,
│                 visitada), Evaluacion, ReporteSaturacion, CargaCombustible,
│                 RegistroPrecio; enums
├── data/         Repositorio y datos de prueba
│   ├── local/        Base de datos (v2), DAOs y convertidores
│   ├── remote/       ClienteInegi, ClienteOrs, DTOs
│   └── location/      ProveedorUbicacion
├── logic/        Validaciones, estadísticas, costos, recomendador, seguimiento de ruta, detección de carga
├── ui/
│   ├── theme/        Color, Type, Theme
│   ├── components/   Tarjetas, diálogos, campos reutilizables
│   ├── screens/      Pantallas de la app (incluye Mapa y Buscar en INEGI)
│   └── GazoViewModel
├── GazoApplication.kt
└── MainActivity.kt
```

> Ver el detalle fase por fase en [PLAN_DE_TRABAJO.md](PLAN_DE_TRABAJO.md).

## 11. Casos de prueba mínimos

| # | Caso |
|---|---|
| 1 | Registrar una estación válida con un solo combustible |
| 2 | Rechazar campos obligatorios vacíos |
| 3 | Rechazar precios negativos o cero |
| 4 | Modificar una estación sin duplicarla |
| 5 | Eliminar con confirmación y verificar la eliminación en cascada |
| 6 | Buscar por nombre ignorando mayúsculas |
| 7 | Calcular mínimo, máximo y promedio con valores conocidos |
| 8 | Mostrar correctamente un empate de precio mínimo |
| 9 | Registrar varias evaluaciones y verificar el promedio |
| 10 | Mostrar "Sin evaluaciones" cuando no existan |
| 11 | Clasificar saturación baja, media y alta con fecha y hora |
| 12 | Calcular el importe de una carga con dos decimales |
| 13 | Comparar dos estaciones considerando desvío y rendimiento |
| 14 | Rechazar rendimiento igual a cero |
| 15 | Manejar estación inactiva y combustible no disponible |
| 16 | Manejar la base de datos vacía |
| 17 | Solicitar recomendación de atención o espera sin datos suficientes |
| 18 | Cerrar y reabrir la app: los cambios se conservan y los datos de prueba no se duplican |
| 19 | Seleccionar un resultado de INEGI dos veces: la segunda no duplica la estación (`idInegi` único) |
| 20 | Mapa sin ninguna gasolinera con coordenadas no truena; muestra el contador "sin ubicación" |
| 21 | Simular la llegada por GPS a una estación y verificar que queda marcada como visitada |
| 22 | Marcar/desmarcar una estación como favorita y verificar el filtro "Favoritas" |
| 23 | Negar el permiso de ubicación: la app muestra el mensaje correspondiente sin cerrarse |
| 24 | Simular un desvío de la ruta: se pide una ruta nueva; una sola lectura o una imprecisa no la dispara |
| 25 | Simular permanencia junto a una estación: un paso rápido no pregunta; una permanencia válida pregunta y no registra nada sin confirmación |

## 12. Reto de innovación

**Etapa 1:**

- **Mis cargas:** registro de abastecimientos del usuario (estación, combustible, litros, precio y fecha), con costo total calculado y un historial personal de gasto.
- **Historial de precios:** cada alta o cambio de precio de una estación genera un `RegistroPrecio` con fecha; muestra la tendencia (sube/baja) de un combustible en una estación a lo largo del tiempo.

**Etapa 2 (foco actual):**

- **Mapa interactivo + ruta en tiempo real:** las gasolineras reales (INEGI) se ubican en un mapa OSM; al elegir destino, se traza la ruta real (OpenRouteService) desde la posición GPS, se sigue el avance en vivo y se recalcula si el usuario se desvía.
- **Detección de carga de gasolina:** por el tiempo de permanencia junto a una estación, la app pregunta si se cargó y abre Mis cargas.
- **Gasolineras visitadas:** se marcan solas al llegar por la ruta GPS o al registrar una carga, sin pedirle al usuario un paso extra.
- **Favoritos:** marcado manual para encontrar rápido las estaciones de preferencia, con su propio filtro en Catálogo y Mapa.

## 13. Instalación y ejecución

**Requisitos:** Android Studio (versión reciente con soporte para SDK 37), JDK 11+, un emulador o dispositivo con Android 7.0 (API 24) o superior, y tokens propios de INEGI y OpenRouteService en `local.properties` para las funciones de mapa/rutas/búsqueda real (el resto de la app funciona sin ellos).

```bash
git clone https://github.com/ManexG/GazoappBD.git
cd GazoappBD
```

1. Abre la carpeta en Android Studio y espera la sincronización de Gradle.
2. Selecciona un emulador o dispositivo.
3. Pulsa **Run ▶** o ejecuta:

```bash
./gradlew installDebug
```

Para generar el APK de depuración:

```bash
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`.

Para correr las pruebas unitarias:

```bash
./gradlew test
```

Para correr las pruebas instrumentadas (incluidas las de base de datos), con un emulador o dispositivo conectado:

```bash
./gradlew connectedAndroidTest
```

## 14. Entregables

- [ ] Proyecto completo de Android Studio con código compilable
- [ ] APK de depuración instalable y funcional
- [ ] Documento breve de diseño (problema social, clases, esquema de la base de datos, reglas de negocio, navegación, integración con INEGI/ORS/GPS)
- [ ] Explicación de algoritmos (mínimos, máximos, promedios, costos, recomendaciones, detección de llegada, desvío de ruta y detección de carga)
- [ ] Evidencia de pruebas con entradas y resultados esperados/obtenidos
- [ ] Capturas de las pantallas principales, incluyendo Mapa con ruta trazada y filtros de Favoritas/Visitadas
- [ ] Demostración en emulador o dispositivo (con ubicación simulada) y defensa técnica

## 15. Documentación adicional

- [PLAN_DE_TRABAJO.md](PLAN_DE_TRABAJO.md): fases, cronograma y riesgos.
- [DIAGRAMA_BD.md](DIAGRAMA_BD.md): diagramas Mermaid del esquema de base de datos.

---

_Proyecto académico · GazoSmart_
