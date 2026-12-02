package com.example.mastermartini.model

// Reglas puras de acceso vinculadas al Plan Pro (se prueban sin Android)
object AccesoPlanPro {

    // La calculadora de rendimiento queda disponible para todos para facilitar pedidos B2B
    fun puedeUsarCalculadora(@Suppress("UNUSED_PARAMETER") tienePlanPro: Boolean = true): Boolean {
        return true
    }
}
