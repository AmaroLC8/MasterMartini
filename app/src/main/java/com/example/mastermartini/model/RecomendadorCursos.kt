package com.example.mastermartini.model

import java.text.Normalizer

// Recomienda hasta 3 cursos de capacitación según los intereses y el nivel de la encuesta
fun recomendarCursos(
    cursos: List<Capacitacion>,
    intereses: Set<String>,
    nivel: String,
    idsInscritos: Set<Int> = emptySet(),
    limite: Int = 3
): List<Capacitacion> {
    if (cursos.isEmpty() || limite <= 0) return emptyList()
    // "Chocolatería y Coberturas" -> "chocolateria" (se compara con la categoría del curso)
    val categoriasBuscadas = intereses.map(::primeraPalabra).filter { it.isNotBlank() }.toSet()
    // "Básico / Principiante" -> "basico" (se compara con el nivel del curso)
    val nivelBuscado = primeraPalabra(nivel)
    if (categoriasBuscadas.isEmpty() && nivelBuscado.isBlank()) return emptyList()

    return cursos
        .filter { curso -> curso.id !in idsInscritos }
        .map { curso -> curso to puntajeRecomendacion(curso, categoriasBuscadas, nivelBuscado) }
        .filter { (_, puntaje) -> puntaje > 0 }
        // Mayor puntaje primero; en empate los gratis (enganchan) y luego por título
        .sortedWith(
            compareByDescending<Pair<Capacitacion, Int>> { (_, puntaje) -> puntaje }
                .thenByDescending { (curso, _) -> curso.esGratis }
                .thenBy { (curso, _) -> normalizarTexto(curso.titulo) }
        )
        .take(limite)
        .map { (curso, _) -> curso }
}

// Categoría y nivel = 3, solo categoría = 2, solo nivel = 1, nada = 0 (no se recomienda)
fun puntajeRecomendacion(
    curso: Capacitacion,
    categoriasBuscadas: Set<String>,
    nivelBuscado: String
): Int {
    val categoriaCurso = primeraPalabra(curso.categoria)
    val nivelCurso = primeraPalabra(curso.nivel)
    val coincideCategoria = categoriaCurso.isNotBlank() && categoriaCurso in categoriasBuscadas
    // Sin nivel en la encuesta no se usa el nivel
    val coincideNivel = nivelBuscado.isNotBlank() && nivelCurso == nivelBuscado

    return when {
        coincideCategoria && coincideNivel -> 3
        coincideCategoria -> 2
        coincideNivel -> 1
        else -> 0
    }
}

// Primera palabra sin tildes y en minúsculas: "Pastelería Fina" -> "pasteleria"
fun primeraPalabra(texto: String): String {
    return normalizarTexto(texto)
        .split(Regex("[^a-z0-9]+"))
        .firstOrNull { it.isNotBlank() }
        ?: ""
}

// Quita tildes y pasa a minúsculas para comparar sin depender del formato
private fun normalizarTexto(texto: String): String {
    val separado = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
    return separado.replace(Regex("\\p{Mn}"), "").lowercase()
}
