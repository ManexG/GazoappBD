# GazoSmart – Diagrama de base de datos

Fuente: entidades Room en `model/` y `GazoDatabase` (versión 1) + Fases 10–15 de `PLAN_DE_TRABAJO.md`.
Los diagramas son Mermaid (se ven en GitHub, Android Studio con plugin Mermaid, o https://mermaid.live).

## 1. Esquema actual (GazoDatabase v1, `gazosmart.db`)

```mermaid
erDiagram
    GASOLINERA ||--o{ EVALUACION : "gasolineraId (CASCADE)"
    GASOLINERA ||--o{ REPORTE_SATURACION : "gasolineraId (CASCADE)"
    GASOLINERA ||--o{ CARGA_COMBUSTIBLE : "gasolineraId (CASCADE)"
    GASOLINERA ||--o{ REGISTRO_PRECIO : "gasolineraId (CASCADE)"

    GASOLINERA {
        int id PK "autoGenerate"
        string nombre
        string marca
        string direccion
        string municipio
        double precioRegular "nullable"
        double precioPremium "nullable"
        double precioDiesel "nullable"
        double distanciaDesvioIdaKm "declarada, no GPS"
        boolean activa
    }
    EVALUACION {
        int id PK
        int gasolineraId FK "indice"
        int atencion
        int limpieza
        int rapidez
        string comentario "nullable"
        datetime fecha
    }
    REPORTE_SATURACION {
        int id PK
        int gasolineraId FK "indice"
        int vehiculosEnEspera
        int esperaMinutos
        datetime fechaHora
    }
    CARGA_COMBUSTIBLE {
        int id PK
        int gasolineraId FK "indice"
        enum tipoCombustible
        double litros
        double precioPorLitro
        datetime fecha
    }
    REGISTRO_PRECIO {
        int id PK
        int gasolineraId FK "indice"
        enum tipoCombustible
        double precio
        datetime fecha
    }
```

## 2. Esquema sugerido (v2, tras Fases 10–15)

Solo cambia `GASOLINERA` (+6 columnas, `Migration(1, 2)` sin pérdida de datos). Las demás tablas no se tocan.
Las fases 11 (mapa), 12 (ORS) y 13 (GPS) **no crean tablas**: consumen `latitud/longitud`; ruta y ubicación viven en memoria.
Los resultados de la búsqueda INEGI tampoco se persisten hasta que el usuario selecciona uno (`obtenerOCrearDesdeInegi`).
Las fases 14 (favoritos) y 15 (visitadas) tampoco crean tablas: agregan columnas a `GASOLINERA` y se marcan desde la ruta GPS (F13) o desde "Mis cargas" (F6).

```mermaid
erDiagram
    GASOLINERA ||--o{ EVALUACION : "CASCADE"
    GASOLINERA ||--o{ REPORTE_SATURACION : "CASCADE"
    GASOLINERA ||--o{ CARGA_COMBUSTIBLE : "CASCADE"
    GASOLINERA ||--o{ REGISTRO_PRECIO : "CASCADE"

    GASOLINERA {
        int id PK
        string nombre
        string marca
        string direccion
        string municipio
        double precioRegular
        double precioPremium
        double precioDiesel
        double distanciaDesvioIdaKm "se conserva (manual)"
        boolean activa
        string idInegi "NUEVO F10 - indice UNICO, nullable"
        double latitud "NUEVO F10/F11 - nullable"
        double longitud "NUEVO F10/F11 - nullable"
        boolean esFavorita "NUEVO F14 - default false"
        boolean visitada "NUEVO F15 - default false"
        datetime fechaUltimaVisita "NUEVO F15 - nullable"
    }
    EVALUACION { int id PK
        int gasolineraId FK }
    REPORTE_SATURACION { int id PK
        int gasolineraId FK }
    CARGA_COMBUSTIBLE { int id PK
        int gasolineraId FK }
    REGISTRO_PRECIO { int id PK
        int gasolineraId FK }
```

## 3. Actividades pendientes que afectan la base de datos

| Fase | Actividad | Efecto en BD |
|---|---|---|
| 8 | Casos extremos (BD vacía, estación inactiva, cierre forzado) y 18 casos del README | Ninguno; la demo ya no podrá usar las estaciones A/B/C sembradas (ver F10) |
| 9 | Documento de diseño con este esquema (tablas y relaciones) | Ninguno; usar este archivo |
| 10 (previo) | Quitar `DatosPrueba.sembrar` de `onCreate`; tests insertan sus propios datos | Room arranca vacía |
| 10.4 | `idInegi` (índice único), `latitud`, `longitud`; `version = 2` + `Migration(1, 2)` | **Único cambio de esquema** |
| 10.6 | `obtenerOCrearDesdeInegi`: busca por `idInegi`, inserta en transacción si no existe | Nueva consulta `WHERE idInegi = ?` en `GasolineraDao` |
| 10.9 | Test: 2.ª llamada con mismo `idInegi` no duplica | Verifica el índice único |
| 11 | Pines con `latitud/longitud` no nulos; contador de "sin ubicación" | Solo lectura |
| 12 | Distancia real vía ORS | Ninguno (no se guarda; `distanciaDesvioIdaKm` convive) |
| 13 | GPS como origen de ruta + seguimiento en vivo; detecta llegada | Dispara el marcado de visita (F15) |
| 14 | `esFavorita`; toggle en Detalle/tarjeta | Columna nueva (misma migración 1→2) |
| 15 | `visitada`, `fechaUltimaVisita`; se marca al llegar por GPS o registrar una carga | Columnas nuevas (misma migración 1→2) |

Pendiente de decidir (F10.3): qué valor poner en `distanciaDesvioIdaKm` (NOT NULL hoy) al incorporar una estación de INEGI. Opciones: 0.0, o volverla `Double?` (otra migración).

## 4. Un diagrama ER por clase

Cada diagrama muestra la clase, sus relaciones directas y los tipos que usa. `TipoCombustible` y `NivelSaturacion` son enums (no tablas): Room guarda el enum como texto vía `Convertidores`; `NivelSaturacion` no se guarda, se calcula.

### 4.1 Gasolinera (padre de todo)
```mermaid
erDiagram
    GASOLINERA ||--o{ EVALUACION : "tiene"
    GASOLINERA ||--o{ REPORTE_SATURACION : "tiene"
    GASOLINERA ||--o{ CARGA_COMBUSTIBLE : "recibe"
    GASOLINERA ||--o{ REGISTRO_PRECIO : "historial"
    GASOLINERA {
        int id PK
        string nombre
        string marca
        string direccion
        string municipio
        double precioRegular
        double precioPremium
        double precioDiesel
        double distanciaDesvioIdaKm
        boolean activa
        string idInegi "v2 unico"
        double latitud "v2"
        double longitud "v2"
        boolean esFavorita "v2, F14"
        boolean visitada "v2, F15"
        datetime fechaUltimaVisita "v2, F15"
    }
```

### 4.2 Evaluacion
```mermaid
erDiagram
    GASOLINERA ||--o{ EVALUACION : "gasolineraId CASCADE"
    EVALUACION {
        int id PK
        int gasolineraId FK
        int atencion
        int limpieza
        int rapidez
        string comentario
        datetime fecha
        double calificacion "calculado: promedio de 3"
    }
```

### 4.3 ReporteSaturacion
```mermaid
erDiagram
    GASOLINERA ||--o{ REPORTE_SATURACION : "gasolineraId CASCADE"
    REPORTE_SATURACION }o--|| NIVEL_SATURACION : "nivel (calculado)"
    REPORTE_SATURACION {
        int id PK
        int gasolineraId FK
        int vehiculosEnEspera
        int esperaMinutos
        datetime fechaHora
    }
    NIVEL_SATURACION {
        enum valor "segun vehiculosEnEspera"
        string etiqueta
    }
```

### 4.4 CargaCombustible
```mermaid
erDiagram
    GASOLINERA ||--o{ CARGA_COMBUSTIBLE : "gasolineraId CASCADE"
    CARGA_COMBUSTIBLE }o--|| TIPO_COMBUSTIBLE : "tipoCombustible"
    CARGA_COMBUSTIBLE {
        int id PK
        int gasolineraId FK
        enum tipoCombustible
        double litros
        double precioPorLitro
        datetime fecha
        double costoTotal "calculado: litros x precio"
    }
    TIPO_COMBUSTIBLE {
        enum valor "REGULAR PREMIUM DIESEL"
        string etiqueta
    }
```

### 4.5 RegistroPrecio
```mermaid
erDiagram
    GASOLINERA ||--o{ REGISTRO_PRECIO : "gasolineraId CASCADE"
    REGISTRO_PRECIO }o--|| TIPO_COMBUSTIBLE : "tipoCombustible"
    REGISTRO_PRECIO {
        int id PK
        int gasolineraId FK
        enum tipoCombustible
        double precio
        datetime fecha
    }
    TIPO_COMBUSTIBLE {
        enum valor "REGULAR PREMIUM DIESEL"
    }
```

### 4.6 Enums
```mermaid
erDiagram
    TIPO_COMBUSTIBLE ||--o{ CARGA_COMBUSTIBLE : "usado en"
    TIPO_COMBUSTIBLE ||--o{ REGISTRO_PRECIO : "usado en"
    TIPO_COMBUSTIBLE ||--o{ GASOLINERA : "precioPorTipo() lee la columna"
    NIVEL_SATURACION ||--o{ REPORTE_SATURACION : "desdeVehiculosEnEspera()"
```

### 4.7 Clases de lógica (no persistidas, trabajan sobre las entidades)
```mermaid
erDiagram
    COSTOS ||--o{ GASOLINERA : "compara"
    COSTOS ||--|| RESULTADO_COMPARACION : "devuelve"
    ESTADISTICAS ||--o{ GASOLINERA : "min/max/prom"
    ESTADISTICAS ||--|| RESULTADO_EXTREMO : "devuelve"
    HISTORIAL_PRECIOS ||--o{ REGISTRO_PRECIO : "analiza"
    HISTORIAL_PRECIOS ||--|| TENDENCIA_PRECIO : "SUBE BAJA SIN_CAMBIO"
    RECOMENDADOR ||--o{ GASOLINERA : "evalua"
    RECOMENDADOR ||--o{ EVALUACION : "usa"
    RECOMENDADOR ||--o{ REPORTE_SATURACION : "usa"
    RECOMENDADOR ||--|| CRITERIO_RECOMENDACION : "segun"
    RECOMENDADOR ||--|| RECOMENDACION : "devuelve"
```

### 4.8 Clases planificadas (Fases 10–13, en memoria, no son tablas; favoritos/visitadas de F14–15 sí viven en `GASOLINERA`, ver 4.1)
```mermaid
erDiagram
    RESULTADO_INEGI ||--o| GASOLINERA : "obtenerOCrearDesdeInegi (por idInegi)"
    RESULTADO_INEGI {
        string idInegi
        string nombre
        string direccion
        string municipio
        double latitud
        double longitud
    }
    UBICACION ||--|| RUTA_ORS : "origen"
    GASOLINERA ||--o{ RUTA_ORS : "destino (lat/long)"
    UBICACION {
        double latitud
        double longitud
    }
    RUTA_ORS {
        double distanciaM
        double duracionS
        string geometria
    }
```
