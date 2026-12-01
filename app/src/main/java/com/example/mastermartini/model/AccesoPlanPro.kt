package com.example.mastermartini.model

// Reglas puras de quién puede usar cada beneficio del Plan Pro (se prueban sin Android)
object AccesoPlanPro {

    // La MasterClass la ven los clientes con Plan Pro y también instructores y administradores
    fun puedeVerMasterclass(tienePlanPro: Boolean, rol: Rol): Boolean {
        return tienePlanPro || rol == Rol.Instructor || rol == Rol.Administrador
    }

    // La calculadora de rendimiento es solo para quienes tienen Plan Pro
    fun puedeUsarCalculadora(tienePlanPro: Boolean): Boolean {
        return tienePlanPro
    }
}
