package com.example.mastermartini.data.remote.dto

import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario

// DTOs de respuesta y petición para el microservicio de usuarios
data class UsuarioDto(
    val id: Long? = null,
    val nombre: String? = null,
    val nombreNegocio: String? = null,
    val rut: String? = null,
    val correo: String? = null,
    val telefono: String? = null,
    val rubro: String? = null,
    val personasNegocio: String? = null,
    val rol: String? = null,
    val planPro: Boolean? = null,
    val planProHasta: String? = null,
    val planProActivadoPor: String? = null,
    val planProMotivo: String? = null,
    val token: String? = null,
    val encuestaIntereses: List<String>? = null,
    val encuestaNivel: String? = null,
    val encuestaUbicacion: String? = null
)

data class MensajeDto(
    val mensaje: String? = null
)

// Mapea el DTO recibido desde el servidor al modelo de dominio Usuario
fun UsuarioDto.aModelo(): Usuario {
    return Usuario(
        id = id ?: 0L,
        nombre = nombre ?: "",
        nombreNegocio = nombreNegocio ?: "",
        rut = rut ?: "",
        correo = correo ?: "",
        telefono = telefono ?: "",
        rubro = rubro ?: "",
        personasNegocio = personasNegocio ?: "",
        rol = Rol.desdeCodigo(rol ?: Rol.Cliente.codigo),
        planPro = planPro ?: false,
        planProHasta = planProHasta?.takeIf { it.isNotBlank() },
        planProActivadoPor = planProActivadoPor?.takeIf { it.isNotBlank() },
        planProMotivo = planProMotivo?.takeIf { it.isNotBlank() },
        token = token,
        encuestaIntereses = encuestaIntereses ?: emptyList(),
        encuestaNivel = encuestaNivel,
        encuestaUbicacion = encuestaUbicacion
    )
}

data class LoginRequest(
    val usuario: String,
    val password: String
)

data class RegistroRequest(
    val nombre: String,
    val nombreNegocio: String,
    val rut: String,
    val correo: String,
    val telefono: String,
    val rubro: String,
    val personasNegocio: String,
    val password: String,
    // El servidor rechaza el registro (400) si no viene en true
    val aceptaPrivacidad: Boolean
)

data class RecuperarRequest(
    val correo: String
)

data class RestablecerRequest(
    val correo: String,
    val codigo: String,
    val nuevaPassword: String
)

data class ActualizarPerfilRequest(
    val nombre: String,
    val nombreNegocio: String,
    val telefono: String,
    val rubro: String,
    val personasNegocio: String
)

// Cuerpo para guardar las respuestas de la encuesta en el servidor
data class EncuestaRequest(
    val intereses: List<String>,
    val nivel: String?,
    val ubicacion: String?
)

// Activar: {"activo": true, "meses": 3, "motivo": "COMPRAS"}; quitar: {"activo": false} (Gson omite los null)
data class PlanProRequest(
    val activo: Boolean,
    val meses: Int? = null,
    val motivo: String? = null
)

data class CambiarRolRequest(
    val rol: String
)
