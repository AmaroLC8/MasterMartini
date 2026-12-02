package com.example.mastermartini.model

// Modelo de receta o ficha técnica del catálogo
data class Curso(
    val id: Int,
    val titulo: String,
    val insumo: String,
    val chef: String,
    val duracion: String,
    val pasos: List<String>,
    val categoria: String,
    val descripcion: String,
    val ingredientes: List<String>,
    val rendimiento: String,
    val dificultad: String,
    val esVegano: Boolean = false,
    val videoUrl: String? = null,
    val imagenUrl: String? = null,
    // Receta exclusiva del Plan Pro (muestra la etiqueta PLAN PRO)
    val soloPlanPro: Boolean = false,
    // El servidor la mandó sin pasos, ingredientes ni video porque quien la pide no tiene acceso
    val bloqueada: Boolean = false
)
