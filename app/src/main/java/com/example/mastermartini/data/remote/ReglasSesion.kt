package com.example.mastermartini.data.remote

// Reglas puras (sin Android ni OkHttp) del token JWT; así se pueden probar con pruebas unitarias
object ReglasSesion {

    // Login, registro y recuperar contraseña se usan sin sesión, por eso nunca llevan token
    private val RUTAS_AUTENTICACION = listOf(
        "api/usuarios/login",
        "api/usuarios/registro",
        "api/usuarios/recuperar",
        "api/usuarios/restablecer"
    )

    // Indica si la petición es un POST a una de las rutas de autenticación
    fun esRutaDeAutenticacion(metodo: String, ruta: String): Boolean {
        if (!metodo.equals("POST", ignoreCase = true)) return false
        val rutaLimpia = ruta.trimEnd('/')
        return RUTAS_AUTENTICACION.any { rutaAuth -> rutaLimpia.endsWith(rutaAuth) }
    }

    // Agrega el token solo si existe, la petición no trae uno propio y no es una ruta de autenticación
    fun debeAgregarToken(token: String?, metodo: String, ruta: String, yaTraeAuthorization: Boolean): Boolean {
        if (token.isNullOrBlank() || yaTraeAuthorization) return false
        return !esRutaDeAutenticacion(metodo, ruta)
    }

    // Un 401 es "sesión vencida" solo si la petición llevaba token; sin token es clave incorrecta
    fun esSesionVencida(codigo: Int, authorizationEnviado: String?): Boolean {
        return codigo == 401 && !authorizationEnviado.isNullOrBlank()
    }

    // Sesión de una versión anterior al JWT: hay usuario guardado pero no hay token
    fun esSesionSinToken(idUsuario: Long?, token: String?): Boolean {
        return idUsuario != null && token.isNullOrBlank()
    }
}
