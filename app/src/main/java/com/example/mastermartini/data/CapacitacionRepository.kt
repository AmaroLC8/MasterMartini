package com.example.mastermartini.data

import com.example.mastermartini.data.remote.RetrofitClient
import com.example.mastermartini.data.remote.leerMensajeError
import com.example.mastermartini.model.Capacitacion
import kotlin.coroutines.cancellation.CancellationException

// Repositorio de cursos online: todo viene del microservicio de cursos, sin datos locales
class CapacitacionRepository {

    // Trae el catálogo del servidor; un servidor sin cursos devuelve una lista vacía
    suspend fun obtenerCapacitacionesRemotas(): Result<List<Capacitacion>> {
        return try {
            val response = RetrofitClient.cursosApi.obtenerCapacitaciones()
            val lista = response.body()
            if (response.isSuccessful && lista != null) {
                Result.success(lista.map { completarImagen(it) })
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            // Si el usuario salió de la pantalla, la corrutina se cancela: no es un error de conexión
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Trae un curso por id; si no existe llega ServidorException con código 404
    suspend fun obtenerCapacitacionPorIdRemoto(id: Int): Result<Capacitacion> {
        return try {
            val response = RetrofitClient.cursosApi.obtenerCapacitacion(id)
            val curso = response.body()
            if (response.isSuccessful && curso != null) {
                Result.success(completarImagen(curso))
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Si el curso no trae imagen, usa una imagen de la empresa según su categoría
    private fun completarImagen(capacitacion: Capacitacion): Capacitacion {
        if (!capacitacion.imagenUrl.isNullOrBlank()) return capacitacion
        val respaldo = when (capacitacion.categoria) {
            "Chocolatería", "Heladería" -> DatosEmpresa.URL_IMG_CHOCOLATERIA
            "Panadería" -> DatosEmpresa.URL_IMG_PANADERIA
            else -> DatosEmpresa.URL_IMG_PASTELERIA
        }
        return capacitacion.copy(imagenUrl = respaldo)
    }

    // Crea un nuevo curso; el autor lo identifica el gateway con el JWT
    suspend fun crearCapacitacion(nuevaCapacitacion: Capacitacion): Result<Capacitacion> {
        return try {
            val response = RetrofitClient.cursosApi.crearCapacitacion(nuevaCapacitacion)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Actualiza un curso existente; el permiso lo revisa el servidor con el JWT
    suspend fun actualizarCapacitacion(id: Int, capacitacion: Capacitacion): Result<Capacitacion> {
        return try {
            val response = RetrofitClient.cursosApi.actualizarCapacitacion(id, capacitacion)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Elimina un curso; el servidor revisa con el JWT que sea el administrador
    suspend fun eliminarCapacitacion(id: Int): Result<Unit> {
        return try {
            val response = RetrofitClient.cursosApi.eliminarCapacitacion(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }
}
