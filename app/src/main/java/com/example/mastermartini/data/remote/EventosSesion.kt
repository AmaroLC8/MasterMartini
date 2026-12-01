package com.example.mastermartini.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// Avisa a MainActivity cuando el servidor rechaza el token (sesión vencida) para volver al login
object EventosSesion {

    // SharedFlow porque es un evento de una sola vez, no un estado que se vuelve a leer
    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    // Último token que ya se dio por vencido; sirve para no avisar dos veces por el mismo
    private var ultimoTokenVencido: String? = null

    // Revisa una respuesta: con 401 y token, borra la sesión y emite el evento una sola vez por token
    // @Synchronized porque OkHttp puede entregar varios 401 al mismo tiempo desde hilos distintos
    @Synchronized
    fun revisarRespuesta(codigo: Int, authorizationEnviado: String?, cerrarSesion: () -> Unit): Boolean {
        if (!ReglasSesion.esSesionVencida(codigo, authorizationEnviado)) return false
        if (authorizationEnviado == ultimoTokenVencido) return false
        ultimoTokenVencido = authorizationEnviado
        cerrarSesion()
        _sesionExpirada.tryEmit(Unit)
        return true
    }
}
