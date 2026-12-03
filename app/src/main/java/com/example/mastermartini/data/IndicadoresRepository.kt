package com.example.mastermartini.data

import com.example.mastermartini.data.remote.RetrofitClient
import com.example.mastermartini.data.remote.leerMensajeError
import com.example.mastermartini.model.Indicadores
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.Response

// Junta los indicadores de usuarios, solicitudes e inscripciones para el panel de Admin y Ventas
class IndicadoresRepository {

    private val usuariosApi = RetrofitClient.usuariosApi
    private val solicitudApi = RetrofitClient.solicitudApi
    private val interaccionesApi = RetrofitClient.interaccionesApi

    // Pide los 3 a la vez (async) y espera a que terminen; una falla no detiene a las otras
    suspend fun obtenerIndicadores(): Indicadores = coroutineScope {
        val usuarios = async { pedir { usuariosApi.indicadores() } }
        val solicitudes = async { pedir { solicitudApi.indicadores() } }
        val cursos = async { pedir { interaccionesApi.indicadoresInscripciones() } }

        val resultadoUsuarios = usuarios.await()
        val resultadoSolicitudes = solicitudes.await()
        val resultadoCursos = cursos.await()

        Indicadores(
            usuarios = resultadoUsuarios.getOrNull()?.aModelo(),
            solicitudes = resultadoSolicitudes.getOrNull()?.aModelo(),
            cursos = resultadoCursos.getOrNull()?.aModelo(),
            errorUsuarios = resultadoUsuarios.exceptionOrNull()?.let(::textoDeError),
            errorSolicitudes = resultadoSolicitudes.exceptionOrNull()?.let(::textoDeError),
            errorCursos = resultadoCursos.exceptionOrNull()?.let(::textoDeError)
        )
    }

    // Hace una llamada y la convierte en Result (mismo manejo de errores que los otros repositorios)
    private suspend fun <T> pedir(llamada: suspend () -> Response<T>): Result<T> {
        return try {
            val response = llamada()
            val cuerpo = response.body()
            if (response.isSuccessful && cuerpo != null) {
                Result.success(cuerpo)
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
