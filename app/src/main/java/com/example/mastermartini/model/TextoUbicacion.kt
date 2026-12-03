package com.example.mastermartini.model

// Saca la comuna del lugar de la encuesta: "Maipú, Región Metropolitana" -> "Maipú"
// Si son coordenadas ("Lat: -33.45, Lon: -70.66") o está vacío devuelve ""
fun comunaDesdeUbicacion(ubicacion: String): String {
    val primeraParte = ubicacion.substringBefore(",").trim()
    // Ninguna comuna tiene números: si hay dígitos son coordenadas
    if (primeraParte.isEmpty() || primeraParte.any { it.isDigit() }) return ""
    return primeraParte
}
