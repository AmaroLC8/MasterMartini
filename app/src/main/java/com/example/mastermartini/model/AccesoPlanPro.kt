package com.example.mastermartini.model

// Reglas puras de quién puede usar cada beneficio del Plan Pro (se prueban sin Android)
object AccesoPlanPro {

    // La MasterClass la ven los clientes con Plan Pro y también instructores y administradores
    fun puedeVerMasterclass(tienePlanPro: Boolean, rol: Rol): Boolean {
        return tienePlanPro || rol == Rol.Instructor || rol == Rol.Administrador
    }

    // La calculadora de rendimiento queda disponible para todos para facilitar pedidos B2B
    fun puedeUsarCalculadora(@Suppress("UNUSED_PARAMETER") tienePlanPro: Boolean = true): Boolean {
        return true
    }
}
