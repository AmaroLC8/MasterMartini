package com.example.mastermartini.model

import com.example.mastermartini.data.cursoGratisDePrueba
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

// Prueba el recomendador de cursos de capacitación con catálogos armados a mano
class RecomendadorCursosTest : StringSpec({

    // Curso de prueba con la categoría, el nivel y el acceso que se necesite
    fun curso(id: Int, categoria: String, nivel: String, esGratis: Boolean = true, titulo: String = "Curso $id") =
        cursoGratisDePrueba.copy(id = id, titulo = titulo, categoria = categoria, nivel = nivel, esGratis = esGratis)

    val chocolateria = setOf("Chocolatería y Coberturas")
    val basico = "Básico / Principiante"

    "categoría y nivel suman 3, solo categoría 2, solo nivel 1 y nada 0" {
        val categorias = setOf("chocolateria")
        puntajeRecomendacion(curso(1, "Chocolatería", "Básico"), categorias, "basico") shouldBe 3
        puntajeRecomendacion(curso(2, "Chocolatería", "Avanzado"), categorias, "basico") shouldBe 2
        puntajeRecomendacion(curso(3, "Panadería", "Básico"), categorias, "basico") shouldBe 1
        puntajeRecomendacion(curso(4, "Panadería", "Avanzado"), categorias, "basico") shouldBe 0
    }

    "primero va el que calza en categoría y nivel, luego solo categoría y luego solo nivel" {
        val cursos = listOf(
            curso(3, "Panadería", "Básico"),
            curso(2, "Chocolatería", "Avanzado"),
            curso(1, "Chocolatería", "Básico")
        )
        recomendarCursos(cursos, chocolateria, basico).map { it.id } shouldBe listOf(1, 2, 3)
    }

    "solo categoría: recomienda los de su interés aunque el nivel no calce" {
        val cursos = listOf(curso(1, "Pastelería", "Avanzado"), curso(2, "Heladería", "Avanzado"))
        recomendarCursos(cursos, setOf("Pastelería Fina"), basico).map { it.id } shouldBe listOf(1)
    }

    "solo nivel: el nivel de la encuesta se empareja por su primera palabra" {
        val cursos = listOf(
            curso(1, "Panadería", "Intermedio"),
            curso(2, "Panadería", "Avanzado"),
            curso(3, "Panadería", "Básico")
        )
        recomendarCursos(cursos, chocolateria, "Intermedio / Taller").map { it.id } shouldBe listOf(1)
        recomendarCursos(cursos, chocolateria, "Avanzado / Maestro Pastelero").map { it.id } shouldBe listOf(2)
        recomendarCursos(cursos, chocolateria, basico).map { it.id } shouldBe listOf(3)
    }

    "sin coincidencias no recomienda nada" {
        val cursos = listOf(curso(1, "Panadería", "Avanzado"), curso(2, "Heladería", "Intermedio"))
        recomendarCursos(cursos, chocolateria, basico).shouldBeEmpty()
    }

    "en un empate van primero los gratis y después por título" {
        val cursos = listOf(
            curso(1, "Chocolatería", "Básico", esGratis = false, titulo = "Alfajores premium"),
            curso(2, "Chocolatería", "Básico", esGratis = true, titulo = "Trufas"),
            curso(3, "Chocolatería", "Básico", esGratis = true, titulo = "bombones")
        )
        recomendarCursos(cursos, chocolateria, basico).map { it.id } shouldBe listOf(3, 2, 1)
    }

    "no recomienda cursos en los que ya está inscrito" {
        val cursos = listOf(curso(1, "Chocolatería", "Básico"), curso(2, "Chocolatería", "Avanzado"))
        recomendarCursos(cursos, chocolateria, basico, idsInscritos = setOf(1)).map { it.id } shouldBe listOf(2)
    }

    "recomienda como máximo 3 cursos" {
        val cursos = (1..6).map { id -> curso(id, "Chocolatería", "Básico") }
        recomendarCursos(cursos, chocolateria, basico).size shouldBe 3
        recomendarCursos(cursos, chocolateria, basico, limite = 0).shouldBeEmpty()
    }

    "intereses y categorías se comparan sin tildes ni mayúsculas" {
        val cursos = listOf(
            curso(1, "CHOCOLATERIA", "basico"),
            curso(2, "decoración", "Intermedio"),
            curso(3, "Panaderia", "Intermedio"),
            curso(4, "Heladería", "Intermedio")
        )
        val intereses = setOf("chocolatería y coberturas", "DECORACION Y CREMAS VEGETALES", "Panadería Tradicional e Industrial")
        recomendarCursos(cursos, intereses, "BASICO / principiante").map { it.id } shouldBe listOf(1, 2, 3)
    }

    "con la encuesta vacía o sin cursos no se recomienda nada" {
        val cursos = listOf(curso(1, "Chocolatería", "Básico"))
        recomendarCursos(cursos, emptySet(), "").shouldBeEmpty()
        recomendarCursos(cursos, setOf("  "), "  ").shouldBeEmpty()
        recomendarCursos(emptyList(), chocolateria, basico).shouldBeEmpty()
    }

    "sin nivel en la encuesta se recomienda solo por categoría" {
        val cursos = listOf(curso(1, "Chocolatería", "Avanzado"), curso(2, "Panadería", ""))
        recomendarCursos(cursos, chocolateria, "").map { it.id } shouldBe listOf(1)
    }

    "la primera palabra queda sin tildes y en minúsculas" {
        primeraPalabra("Chocolatería y Coberturas") shouldBe "chocolateria"
        primeraPalabra("  Básico / Principiante") shouldBe "basico"
        primeraPalabra("") shouldBe ""
    }
})
