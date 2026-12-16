
package com.example.gazoapp.ui

enum class Pantalla(val titulo: String) {
    INICIO(titulo = "Inicio"),
    CATALOGO(titulo = "Catálogo"),

    MAPA(titulo = "Mapa de gasolineras"),
    COMPARADOR(titulo = "Comparador de precios"),
    SERVICIO(titulo = "Evaluaciones de servicio"),
    SATURACION(titulo = "Saturación"),
    CALCULADORA(titulo = "Calculadora"),
    RECOMENDACIONES(titulo = "Recomendaciones"),
    MIS_CARGAS(titulo = "Mis cargas"),
    HISTORIAL_PRECIOS(titulo = "Historial de precios"),

    BUSCAR_INEGI(titulo = "Buscar en INEGI"),

    DETALLE_INEGI(titulo = "Detalle de resultado INEGI"),
    FORMULARIO(titulo = "Registro de gasolineras"),
    DETALLE(titulo = "Detalle de gasolinera")
}
