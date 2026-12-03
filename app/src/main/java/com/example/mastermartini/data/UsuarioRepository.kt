package com.example.mastermartini.data

import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario

// Contrato de operaciones de autenticación, perfil y gestión de usuarios
// Quién pide cada acción lo indica el JWT, por eso no se pasa el id del solicitante
interface UsuarioRepository {

    suspend fun login(usuario: String, password: String): Usuario

    suspend fun registrar(
        nombre: String,
        nombreNegocio: String,
        rut: String,
        correo: String,
        telefono: String,
        rubro: String,
        personasNegocio: String,
        password: String
    ): Usuario

    suspend fun solicitarCodigo(correo: String)

    suspend fun restablecerPassword(correo: String, codigo: String, nuevaPassword: String)

    suspend fun obtenerPerfil(id: Long): Usuario

    suspend fun actualizarPerfil(
        id: Long,
        nombre: String,
        nombreNegocio: String,
        telefono: String,
        rubro: String,
        personasNegocio: String
    ): Usuario

    // Envía la encuesta de preferencias del usuario al backend
    suspend fun guardarEncuesta(
        id: Long,
        intereses: Set<String>,
        nivel: String,
        ubicacion: String
    ): Usuario

    // Lista usuarios opcionalmente filtrados por rol (requiere Ventas o Administrador)
    suspend fun listarUsuarios(rol: Rol?): List<Usuario>

    // Activa/extiende (meses 1, 3 o 12 y motivo) o quita el Plan Pro (requiere Ventas o Administrador)
    suspend fun cambiarPlanPro(
        idUsuario: Long,
        activo: Boolean,
        meses: Int? = null,
        motivo: String? = null
    ): Usuario

    // Cambia el rol de un usuario (requiere Administrador)
    suspend fun cambiarRol(idUsuario: Long, rol: Rol): Usuario

    // Elimina la cuenta del usuario con sesión iniciada, con su avance, preguntas y cotizaciones
    suspend fun eliminarMiCuenta()

    // Elimina una cuenta de usuario (requiere Administrador)
    suspend fun eliminarUsuario(idUsuario: Long)
}
