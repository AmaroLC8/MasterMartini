package com.example.mastermartini.model

// Modelo de usuario autenticado con su perfil, negocio, rol, Plan Pro y encuesta
data class Usuario(
    val id: Long,
    val nombre: String,
    val nombreNegocio: String = "",
    val rut: String,
    val correo: String,
    val telefono: String,
    val rubro: String,
    val personasNegocio: String,
    val rol: Rol,
    val planPro: Boolean,
    val token: String? = null,
    val encuestaIntereses: List<String> = emptyList(),
    val encuestaNivel: String? = null,
    val encuestaUbicacion: String? = null
)
