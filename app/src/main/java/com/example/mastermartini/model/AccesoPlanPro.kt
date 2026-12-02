package com.example.mastermartini.model

// Reglas puras de acceso vinculadas al Plan Pro (se prueban sin Android)
object AccesoPlanPro {

    // La calculadora de rendimiento queda disponible para todos para facilitar pedidos B2B
    fun puedeUsarCalculadora(@Suppress("UNUSED_PARAMETER") tienePlanPro: Boolean = true): Boolean {
        return true
    }

    // Puede ver los cursos Pro quien tiene Plan Pro vigente, el instructor o el administrador (igual que el backend)
    fun puedeVerCursoPro(planProVigente: Boolean, rol: Rol): Boolean {
        return planProVigente || rol == Rol.Instructor || rol == Rol.Administrador
    }
}
