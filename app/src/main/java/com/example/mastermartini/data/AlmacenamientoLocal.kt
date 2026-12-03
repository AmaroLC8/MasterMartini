package com.example.mastermartini.data

import android.content.Context
import android.content.SharedPreferences
import com.example.mastermartini.data.remote.ReglasSesion
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario

// Gestiona el almacenamiento local de sesión, preferencias y rutas en SharedPreferences
class AlmacenamientoLocal(context: Context) {

    private val preferences: SharedPreferences =
        context.getSharedPreferences("master_martini_prefs", Context.MODE_PRIVATE)

    // Persiste la sesión activa, el nombre del negocio y la encuesta si viene del servidor
    fun guardarSesion(usuario: Usuario) {
        val editor = preferences.edit()

        editor.putLong("KEY_ID_USUARIO", usuario.id)
        editor.putString("KEY_ROL", usuario.rol.codigo)
        editor.putBoolean("KEY_PLAN_PRO", usuario.planPro)
        // Último día del plan para mostrar "activo hasta el ..." y el aviso de vencimiento
        if (usuario.planProHasta.isNullOrBlank()) {
            editor.remove("KEY_PLAN_PRO_HASTA")
        } else {
            editor.putString("KEY_PLAN_PRO_HASTA", usuario.planProHasta)
        }

        editor.putString("KEY_NOMBRE", usuario.nombre)
        editor.putString("KEY_NOMBRE_NEGOCIO", usuario.nombreNegocio)
        editor.putString("KEY_RUT", usuario.rut)
        editor.putString("KEY_CORREO", usuario.correo)
        editor.putString("KEY_RUBRO", usuario.rubro)
        editor.putString("KEY_TELEFONO", usuario.telefono)
        editor.putString("KEY_PERSONAS_NEGOCIO", usuario.personasNegocio)
        if (!usuario.token.isNullOrBlank()) {
            editor.putString("KEY_TOKEN", usuario.token)
        }
        if (!usuario.encuestaNivel.isNullOrBlank() || usuario.encuestaIntereses.isNotEmpty()) {
            // Si el servidor trae otro lugar, las coordenadas guardadas ya no le corresponden
            if ((usuario.encuestaUbicacion ?: "") != obtenerUbicacionEncuesta()) {
                editor.remove(KEY_ENCUESTA_LATITUD)
                editor.remove(KEY_ENCUESTA_LONGITUD)
            }
            editor.putStringSet("KEY_ENCUESTA_INTERESES", usuario.encuestaIntereses.toSet())
            editor.putString("KEY_ENCUESTA_NIVEL", usuario.encuestaNivel ?: "")
            editor.putString("KEY_ENCUESTA_UBICACION", usuario.encuestaUbicacion ?: "")
        }
        editor.remove("KEY_TAMANO_NEGOCIO")
        editor.remove("KEY_PASSWORD")

        editor.apply()
    }

    fun obtenerNombre(): String = preferences.getString("KEY_NOMBRE", "Emprendedor") ?: "Emprendedor"
    fun obtenerNombreNegocio(): String = preferences.getString("KEY_NOMBRE_NEGOCIO", "") ?: ""
    fun obtenerRut(): String = preferences.getString("KEY_RUT", "") ?: ""
    fun obtenerCorreo(): String = preferences.getString("KEY_CORREO", "") ?: ""
    fun obtenerRubro(): String = preferences.getString("KEY_RUBRO", "Panadería") ?: "Panadería"
    fun obtenerTelefono(): String = preferences.getString("KEY_TELEFONO", "") ?: ""
    fun obtenerPersonasNegocio(): String = preferences.getString("KEY_PERSONAS_NEGOCIO", "") ?: ""
    fun obtenerToken(): String? = preferences.getString("KEY_TOKEN", null)

    fun obtenerIdUsuario(): Long? {
        val id = preferences.getLong("KEY_ID_USUARIO", -1L)
        return if (id == -1L) null else id
    }

    fun obtenerRol(): Rol = Rol.desdeCodigo(preferences.getString("KEY_ROL", "CLIENTE") ?: "CLIENTE")

    fun tienePlanPro(): Boolean = preferences.getBoolean("KEY_PLAN_PRO", false)

    // "2027-03-02" o null si no tiene fecha guardada
    fun obtenerPlanProHasta(): String? = preferences.getString("KEY_PLAN_PRO_HASTA", null)

    fun existePerfil(): Boolean = preferences.contains("KEY_NOMBRE")

    // Elimina los datos de sesión conservando encuesta y foto del dispositivo
    fun cerrarSesion() {
        val editor = preferences.edit()
        editor.remove("KEY_ID_USUARIO")
        editor.remove("KEY_ROL")
        editor.remove("KEY_PLAN_PRO")
        editor.remove("KEY_PLAN_PRO_HASTA")
        editor.remove("KEY_NOMBRE")
        editor.remove("KEY_NOMBRE_NEGOCIO")
        editor.remove("KEY_RUT")
        editor.remove("KEY_CORREO")
        editor.remove("KEY_RUBRO")
        editor.remove("KEY_TELEFONO")
        editor.remove("KEY_PERSONAS_NEGOCIO")
        editor.remove("KEY_TOKEN")
        editor.apply()
    }

    // Borra TODO lo guardado (sesión, token, encuesta y ruta de la foto) al eliminar la cuenta
    fun borrarTodo() {
        preferences.edit().clear().apply()
    }

    // Cierra una sesión guardada por una versión anterior que no tiene token; devuelve true si la cerró
    fun cerrarSesionSinToken(): Boolean {
        if (!ReglasSesion.esSesionSinToken(obtenerIdUsuario(), obtenerToken())) return false
        cerrarSesion()
        return true
    }

    // Guarda las preferencias de la encuesta inicial del usuario
    fun guardarEncuesta(intereses: Set<String>, nivel: String, ubicacion: String) {
        val editor = preferences.edit()
        editor.putStringSet("KEY_ENCUESTA_INTERESES", intereses)
        editor.putString("KEY_ENCUESTA_NIVEL", nivel)
        editor.putString("KEY_ENCUESTA_UBICACION", ubicacion)
        editor.apply()
    }

    fun obtenerInteresesEncuesta(): Set<String> =
        preferences.getStringSet("KEY_ENCUESTA_INTERESES", emptySet())?.toSet() ?: emptySet()

    fun obtenerNivelEncuesta(): String = preferences.getString("KEY_ENCUESTA_NIVEL", "") ?: ""
    fun obtenerUbicacionEncuesta(): String = preferences.getString("KEY_ENCUESTA_UBICACION", "") ?: ""

    fun existeEncuesta(): Boolean = preferences.contains("KEY_ENCUESTA_NIVEL")

    // Guarda la latitud y longitud del GPS de la encuesta; con null (sin GPS) las borra
    fun guardarCoordenadasEncuesta(latitud: Double?, longitud: Double?) {
        val editor = preferences.edit()
        if (latitud == null || longitud == null) {
            editor.remove(KEY_ENCUESTA_LATITUD)
            editor.remove(KEY_ENCUESTA_LONGITUD)
        } else {
            // SharedPreferences no tiene putDouble: el Double se guarda como sus bits en un Long (sin perder decimales)
            editor.putLong(KEY_ENCUESTA_LATITUD, latitud.toRawBits())
            editor.putLong(KEY_ENCUESTA_LONGITUD, longitud.toRawBits())
        }
        editor.apply()
    }

    // (latitud, longitud) del taller, o null si la encuesta se guardó sin GPS
    fun obtenerCoordenadasEncuesta(): Pair<Double, Double>? {
        if (!preferences.contains(KEY_ENCUESTA_LATITUD) || !preferences.contains(KEY_ENCUESTA_LONGITUD)) {
            return null
        }
        val latitud = Double.fromBits(preferences.getLong(KEY_ENCUESTA_LATITUD, 0L))
        val longitud = Double.fromBits(preferences.getLong(KEY_ENCUESTA_LONGITUD, 0L))
        return latitud to longitud
    }

    fun guardarRutaFoto(ruta: String) {
        preferences.edit().putString("KEY_FOTO_LOCAL", ruta).apply()
    }

    fun obtenerRutaFoto(): String = preferences.getString("KEY_FOTO_LOCAL", "") ?: ""

    companion object {
        const val KEY_ENCUESTA_LATITUD = "KEY_ENCUESTA_LATITUD"
        const val KEY_ENCUESTA_LONGITUD = "KEY_ENCUESTA_LONGITUD"
    }
}
