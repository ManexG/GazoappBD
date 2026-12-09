# Actividades de la Persona B: ViewModel y UI (Fase 7.5)

Persona A construye la capa de datos (7.3, 7.4, 7.6). Persona B conecta esa capa con la interfaz sin tocar archivos de A.

## Reglas de coordinación

- **Contrato:** `data/RepositorioGazo.kt` (ya en la rama). El `GazoViewModel` depende de esta interfaz, nunca de `GazoRepository`.
- **Archivos de B:** `ui/*`, `GazoApplication.kt`, `MainActivity.kt`, `AndroidManifest.xml`.
- **Archivos de A (no tocar):** `data/local/*`, `data/GazoRepository.kt`, `data/DatosPrueba.kt`, `androidTest/`.
- **Dependencias de Gradle:** ya están en `libs.versions.toml`. Si falta otra, súbela en un commit aparte y avisa.
- **Git:** rama propia desde `main` (`feature/room-ui`), PRs pequeños, `git pull --rebase` antes de cada sesión. No commitear `.idea/`.
- Hasta que A mergee 7.4, usa un repositorio falso en memoria que implemente `RepositorioGazo` para poder ejecutar la app.

## Actividades

### 1. Arranque y ViewModel
- [x] Crear `GazoApplication` y declararla en `AndroidManifest.xml` (`android:name`).
- [x] `GazoApplication` expone el `RepositorioGazo` único (sin librería de inyección de dependencias). Ya expone `RepositorioGazoRoom` (antes del repositorio falso).
- [x] Crear `ui/GazoViewModel` con `viewModelScope`:
  - Expone los `Flow` del repositorio como `StateFlow`.
  - Las altas, ediciones y bajas son funciones que lanzan una corrutina.
- [x] `MainActivity` deja de crear el repositorio y de cargar `DatosPrueba` en `onCreate`; obtiene el `GazoViewModel`.

### 2. Adaptar las pantallas
Recolectar el estado con `collectAsStateWithLifecycle` y delegar las escrituras al ViewModel:
- [x] `GazoSmartApp.kt` (navegación y drawer)
- [x] `PantallaCatalogo.kt`
- [x] `PantallaDetalleGasolinera.kt`
- [x] `PantallaFormulario.kt`
- [x] `PantallaMisCargas.kt`
- [x] `PantallaHistorialPrecios.kt`
- [x] `Pantallas.kt` (Inicio, Comparador, Servicio, Saturación, Calculadora, Recomendaciones)

### 3. Estados y robustez
- [ ] Distinguir "cargando" de "sin datos" (no mostrar "Sin estaciones" mientras llega la primera emisión).
- [ ] Mostrar un mensaje (Snackbar) si falla una escritura (excepción del repositorio). *(Los errores ya llegan vía `viewModel.error` y se muestran como texto en varias pantallas; falta el Snackbar.)*
- [ ] Evitar registros duplicados por pulsaciones repetidas: deshabilitar el botón de guardar mientras se guarda. *(`GazoViewModel.guardando` ya existe; falta usarlo para deshabilitar los botones de Formulario y Mis cargas.)*
- [x] Quitar mensajes y bloqueos de capacidad agotada (Formulario y Mis cargas), y las llamadas a `cargasLlenas()`.

### 4. Avisos y limpieza
- [ ] Cambiar el aviso visible a: "Datos ficticios guardados solo en este dispositivo".
- [x] Eliminar `data/ArregloFijo.kt` (después de que A retire `GazoRepository` viejo y no queden usos).

## Orden sugerido

1. ViewModel + `GazoApplication` con el repositorio falso.
2. Catálogo, Formulario y Detalle (flujo CRUD completo).
3. Mis cargas e Historial de precios.
4. Pantallas analíticas.
5. Estados de carga, errores y doble pulsación.
6. ~~Cambiar al repositorio real cuando A mergee 7.4, y borrar `ArregloFijo.kt`.~~ Hecho.

## Criterio de terminado

- [x] La app compila y las 10 pantallas funcionan con el repositorio real.
- [ ] Los datos persisten al cerrar y reabrir la app. *(Pendiente de probar manualmente en un emulador/dispositivo; el repositorio ya es Room, así que debería cumplirse.)*
- [x] No quedan referencias a `ArregloFijo`, `CAPACIDAD_*` ni al aviso "en memoria".
