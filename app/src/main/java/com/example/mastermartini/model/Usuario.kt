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
    // Último día del plan ("2027-03-02") o null si no tiene
    val planProHasta: String? = null,
    // Nombre del vendedor o administrador que lo activó
    val planProActivadoPor: String? = null,
    // "COMPRAS" (incluido por compras) o "PAGO" (pagado al mes)
    val planProMotivo: String? = null,
    val token: String? = null,
    val encuestaIntereses: List<String> = emptyList(),
    val encuestaNivel: String? = null,
    val encuestaUbicacion: String? = null
)
