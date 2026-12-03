package com.example.mastermartini.data

import com.example.mastermartini.data.remote.RetrofitClient

// Repositorio para obtener la temperatura actual desde la API de Open-Meteo
class ClimaRepository {

    // Consulta la temperatura actual en °C en esas coordenadas (Santiago si no se indican); null ante errores
    suspend fun obtenerTemperaturaActual(
        latitud: Double = LATITUD_SANTIAGO,
        longitud: Double = LONGITUD_SANTIAGO
    ): Double? {
        return try {
            val respuesta = RetrofitClient.climaApi.obtenerClimaActual(latitud = latitud, longitud = longitud)
            respuesta.climaActual?.temperature
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        // Plaza de Armas de Santiago: se usa si la encuesta no tiene ubicación
        const val LATITUD_SANTIAGO = -33.45
        const val LONGITUD_SANTIAGO = -70.66
    }
}
