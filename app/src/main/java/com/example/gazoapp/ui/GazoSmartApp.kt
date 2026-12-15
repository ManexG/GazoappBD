
package com.example.gazoapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.gazoapp.model.ResultadoInegi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GazoSmartApp(viewModel: GazoViewModel) {

    var pantallaActual by remember {
        mutableStateOf(Pantalla.INICIO)
    }


    var gasolineraEditarId by remember {
        mutableStateOf<Int?>(null)
    }

    // aqui esta el id para ver los detalles
    var gasolineraDetalleId by remember {
        mutableStateOf<Int?>(null)
    }

    var detalleInegi by remember {
        mutableStateOf<ResultadoInegi?>(null)
    }

    // esta es para la estación preseleccionada al entrar a Mis cargas / Historial de precios

    var cargasPreseleccionId by remember {
        mutableStateOf<Int?>(null)
    }
    // Hora de llegada a la estación detectada (Fase 16); null = ahora.
    var cargasHoraMs by remember { mutableStateOf<Long?>(null) }

    var historialPreseleccionId by remember {
        mutableStateOf<Int?>(null)
    }

    fun abrirPantalla(pantalla: Pantalla) {
        pantallaActual = pantalla
    }

    // este boton hace que vuelvas al inicio
    BackHandler(enabled = pantallaActual != Pantalla.INICIO) {
        pantallaActual = if (pantallaActual == Pantalla.FORMULARIO) Pantalla.CATALOGO else Pantalla.INICIO
    }

    val estadoMenu = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )

    val scope = rememberCoroutineScope()

    // aqui estan todas las pnatallas del menu principal
    val opciones = listOf(
        Pantalla.INICIO,
        Pantalla.CATALOGO,
        Pantalla.MAPA,
        Pantalla.BUSCAR_INEGI,
        Pantalla.COMPARADOR,
        Pantalla.SERVICIO,
        Pantalla.SATURACION,
        Pantalla.CALCULADORA,
        Pantalla.RECOMENDACIONES,
        Pantalla.MIS_CARGAS,
        Pantalla.HISTORIAL_PRECIOS
    )

    ModalNavigationDrawer(
        drawerState = estadoMenu,
        // En el mapa el deslizamiento lateral se usa para mover el mapa; el menú abre con ☰.
        gesturesEnabled = pantallaActual != Pantalla.MAPA || estadoMenu.isOpen,

        drawerContent = {

            ModalDrawerSheet {

                Text(
                    text = "GazoSmart",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(16.dp)
                )

                HorizontalDivider()

                opciones.forEach { pantalla ->

                    NavigationDrawerItem(
                        label = {
                            Text(pantalla.titulo)
                        },

                        selected = pantallaActual == pantalla,

                        onClick = {
                            if (pantalla == Pantalla.MIS_CARGAS) {
                                cargasPreseleccionId = null
                                cargasHoraMs = null
                            }

                            if (pantalla == Pantalla.HISTORIAL_PRECIOS) {
                                historialPreseleccionId = null
                            }

                            pantallaActual = pantalla

                            scope.launch {
                                estadoMenu.close()
                            }
                        },

                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 4.dp
                        )
                    )
                }
            }
        }

    ) {

        Scaffold(
            // esta es la barra superior
            topBar = {

                TopAppBar(
                    title = {
                        Text(pantallaActual.titulo)
                    },

                    navigationIcon = {

                        IconButton(
                            onClick = {
                                scope.launch {
                                    estadoMenu.open()
                                }
                            }
                        ) {
                            Text("☰")
                        }
                    }
                )
            },

            // con este podemos agregar la gasolinera
            bottomBar = {

                if (pantallaActual == Pantalla.CATALOGO) {

                    Surface(
                        tonalElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    gasolineraEditarId = null
                                    gasolineraDetalleId = null
                                    abrirPantalla(Pantalla.FORMULARIO)
                                },
                                text = {
                                    Text("Agregar gasolinera")
                                },
                                icon = {
                                    Text(
                                        "+",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }

        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {

                Box(
                    modifier = Modifier.weight(1f)
                ) {

                    when (pantallaActual) {

                        Pantalla.INICIO -> PantallaInicio(
                            viewModel = viewModel,
                            onNavegar = { abrirPantalla(it) }
                        )

                        // aqui se muestra todo el catalogo
                        Pantalla.CATALOGO -> {
                            PantallaCatalogo(
                                viewModel = viewModel,

                                onEditar = { id ->
                                    gasolineraEditarId = id
                                    abrirPantalla(Pantalla.FORMULARIO)
                                },

                                onDetalle = { id ->
                                    gasolineraDetalleId = id
                                    abrirPantalla(Pantalla.DETALLE)
                                }
                            )
                        }

                        Pantalla.MAPA -> PantallaMapa(
                            viewModel = viewModel,
                            onCargaConfirmada = { id, entradaMs ->
                                cargasPreseleccionId = id
                                cargasHoraMs = entradaMs
                                abrirPantalla(Pantalla.MIS_CARGAS)
                            }
                        )

                        Pantalla.BUSCAR_INEGI -> BuscarInegi(
                            viewModel = viewModel,
                            onVerDetalle = { resultado ->
                                viewModel.seleccionarInegi(resultado) { idLocal ->
                                    detalleInegi = resultado
                                    gasolineraDetalleId = idLocal
                                    abrirPantalla(Pantalla.DETALLE_INEGI)
                                }
                            }
                        )

                        Pantalla.DETALLE_INEGI -> {
                            val detalle = detalleInegi

                            if (detalle != null) {
                                PantallaDetalleInegi(
                                    resultado = detalle,
                                    onRegresar = {
                                        abrirPantalla(Pantalla.BUSCAR_INEGI)
                                    }
                                )
                            }
                        }

                        Pantalla.COMPARADOR -> PantallaComparador(viewModel)

                        Pantalla.SERVICIO -> PantallaServicio(viewModel)

                        Pantalla.SATURACION -> PantallaSaturacion(viewModel)

                        Pantalla.CALCULADORA -> PantallaCalculadora(viewModel)

                        Pantalla.RECOMENDACIONES -> PantallaRecomendaciones(viewModel)

                        Pantalla.MIS_CARGAS -> PantallaMisCargas(
                            viewModel = viewModel,
                            gasolineraPreseleccionadaId = cargasPreseleccionId,
                            horaPreseleccionadaMs = cargasHoraMs
                        )

                        Pantalla.HISTORIAL_PRECIOS -> PantallaHistorialPrecios(
                            viewModel = viewModel,
                            gasolineraPreseleccionadaId = historialPreseleccionId
                        )

                        // esto es para el formulario de registro y edicioon
                        Pantalla.FORMULARIO -> {

                            PantallaFormulario(
                                viewModel = viewModel,
                                gasolineraId = gasolineraEditarId,
                                onGuardar = {
                                    gasolineraEditarId = null
                                    gasolineraDetalleId = null
                                    abrirPantalla(Pantalla.CATALOGO)
                                },
                                onCancelar = {
                                    gasolineraEditarId = null
                                    gasolineraDetalleId = null
                                    abrirPantalla(Pantalla.CATALOGO)
                                }
                            )
                        }

                        // aqui estan los detalles de la gasolinera
                        Pantalla.DETALLE -> {

                            val id = gasolineraDetalleId

                            if (id != null) {

                                PantallaDetalleGasolinera(
                                    viewModel = viewModel,

                                    gasolineraId = id,

                                    onEditar = { idEditar ->
                                        gasolineraEditarId = idEditar
                                        abrirPantalla(Pantalla.FORMULARIO)
                                    },

                                    onEliminar = {
                                        viewModel.eliminarGasolinera(id)

                                        gasolineraDetalleId = null
                                        gasolineraEditarId = null

                                        abrirPantalla(Pantalla.CATALOGO)
                                    },

                                    onRegresar = {
                                        gasolineraDetalleId = null

                                        abrirPantalla(Pantalla.CATALOGO)
                                    },

                                    onVerCargas = { idEstacion ->
                                        cargasPreseleccionId = idEstacion
                                        cargasHoraMs = null
                                        abrirPantalla(Pantalla.MIS_CARGAS)
                                    },

                                    onVerHistorial = { idEstacion ->
                                        historialPreseleccionId = idEstacion
                                        abrirPantalla(Pantalla.HISTORIAL_PRECIOS)
                                    }
                                )

                            } else {

                                PantallaInicio(
                                    viewModel = viewModel,
                                    onNavegar = { abrirPantalla(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
