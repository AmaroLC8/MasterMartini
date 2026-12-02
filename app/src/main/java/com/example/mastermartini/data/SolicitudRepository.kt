package com.example.mastermartini.data

import com.example.mastermartini.data.remote.RetrofitClient
import com.example.mastermartini.data.remote.dto.CambioEstadoRequest
import com.example.mastermartini.data.remote.dto.SolicitudRequest
import com.example.mastermartini.data.remote.leerMensajeError
import com.example.mastermartini.model.EstadoSolicitud
import com.example.mastermartini.model.Solicitud
import kotlin.coroutines.cancellation.CancellationException

// Repositorio de solicitudes de cotización conectado al microservicio de interacciones
class SolicitudRepository {

    private val api = RetrofitClient.solicitudApi

    // Envía una solicitud nueva; el servidor la deja en estado NUEVA
    suspend fun crear(
        productoId: Int?,
        productoNombre: String,
        cantidad: String,
        comuna: String,
        comentario: String?
    ): Result<Solicitud> {
        return try {
            val cuerpo = SolicitudRequest(productoId, productoNombre, cantidad, comuna, comentario)
            val response = api.crear(cuerpo)
            val solicitud = response.body()
            if (response.isSuccessful && solicitud != null) {
                Result.success(solicitud)
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Trae las solicitudes del usuario con sesión iniciada
    suspend fun misSolicitudes(): Result<List<Solicitud>> {
        return try {
            val response = api.misSolicitudes()
            val lista = response.body()
            if (response.isSuccessful && lista != null) {
                Result.success(lista)
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Trae todas las solicitudes (Ventas y Admin); con estado filtra por ese estado
    suspend fun listar(estado: EstadoSolicitud?): Result<List<Solicitud>> {
        return try {
            val response = api.listar(estado?.name)
            val lista = response.body()
            if (response.isSuccessful && lista != null) {
                Result.success(lista)
            } else {
                Result.failure(ServidorException(response.code(), leerMensajeError(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(MENSAJE_SIN_CONEXION))
        }
    }

    // Cambia el estado de una solicitud y devuelve la solicitud actualizada
    suspend fun cambiarEstado(solicitudId: Long, estado: EstadoSolicitud): Result<Solicitud> {
        return try {
            val response = api.cambiarEstado(solicitudId, CambioEstadoRequest(estado = estado.name))
            val solicitud = response.body()
            if (response.isSuccessful && solicitud != null) {
                Result.success(solicitud)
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
