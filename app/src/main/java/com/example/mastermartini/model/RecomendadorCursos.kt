package com.example.mastermartini.model

import java.text.Normalizer

// Recomienda hasta 3 recetas/cursos del catálogo que calcen con los intereses y el nivel de la encuesta
fun recomendarCursos(
    cursos: List<Curso>,
    intereses: Set<String>,
    nivel: String,
    limite: Int = 3
): List<Curso> {
    if (cursos.isEmpty() || limite <= 0) return emptyList()
    val interesesLimpios = intereses.map(::normalizarTexto).filter { it.isNotBlank() }
    val nivelLimpio = normalizarTexto(nivel)
    if (interesesLimpios.isEmpty() && nivelLimpio.isBlank()) return emptyList()

    return cursos
        .mapNotNull { curso ->
            val puntaje = calcularPuntaje(curso, interesesLimpios, nivelLimpio)
            if (puntaje > 0) curso to puntaje else null
        }
        .sortedByDescending { (_, puntaje) -> puntaje }
        .take(limite)
        .map { (curso, _) -> curso }
}

// Prioriza coincidencia en categoría y nivel (3), solo categoría (2) y solo nivel (1)
private fun calcularPuntaje(
    curso: Curso,
    interesesLimpios: List<String>,
    nivelLimpio: String
): Int {
    val categoriaLimpia = normalizarTexto(curso.categoria)
    val nivelCursoLimpio = normalizarTexto(curso.dificultad)
    val coincideCategoria = categoriaLimpia.isNotBlank() &&
            interesesLimpios.any { interes ->
                interes.contains(categoriaLimpia) || categoriaLimpia.contains(interes)
            }
    val coincideNivel = nivelCursoLimpio.isNotBlank() && nivelLimpio.isNotBlank() &&
            (nivelLimpio.contains(nivelCursoLimpio) || nivelCursoLimpio.contains(nivelLimpio))

    return when {
        coincideCategoria && coincideNivel -> 3
        coincideCategoria -> 2
        coincideNivel -> 1
        else -> 0
    }
}

// Quita tildes y pasa a minúsculas para comparar categorías y niveles sin depender del formato
private fun normalizarTexto(texto: String): String {
    val separado = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
    return separado.replace(Regex("\\p{Mn}"), "").lowercase()
}