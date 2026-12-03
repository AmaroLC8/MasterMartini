package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

// Prueba los cálculos del panel de indicadores con números fijos
class CalculosIndicadoresTest : StringSpec({

    val usuarios = IndicadoresUsuarios(
        totalClientes = 12, clientesNuevos30Dias = 3,
        clientesPorRubro = mapOf("Chocolatería" to 4, "Panadería" to 8, "Pastelería" to 4),
        planesProActivos = 5, planesProPorVencer = 1, planesProPorCompras = 4, planesProPagados = 1
    )
    val solicitudes = IndicadoresSolicitudes(
        nuevas = 4, contactadas = 2, cerradas = 6, ultimos30Dias = 5,
        productosMasCotizados = listOf(ProductoCotizado("Chocolate Ariba", 2), ProductoCotizado("Gran Master Hoja", 3))
    )
    val cursos = IndicadoresCursos(
        totalInscripciones = 9, cursosCompletados = 2,
        porCurso = listOf(
            IndicadorCurso(4, "Hojaldre y croissants", inscritos = 4, completados = 0),
            IndicadorCurso(1, "Chocolatería desde cero", inscritos = 5, completados = 2)
        ),
        preguntasSinResponder = 3
    )

    "el porcentaje se redondea y con total 0 da 0" {
        CalculosIndicadores.porcentaje(1, 3) shouldBe 33
        CalculosIndicadores.porcentaje(2, 3) shouldBe 67
        CalculosIndicadores.porcentaje(5, 5) shouldBe 100
        CalculosIndicadores.porcentaje(3, 0) shouldBe 0
        CalculosIndicadores.porcentaje(0, 10) shouldBe 0
        CalculosIndicadores.porcentaje(-1, 10) shouldBe 0
        // Nunca pasa de 100 aunque los datos vengan raros
        CalculosIndicadores.porcentaje(12, 10) shouldBe 100
    }

    "la tasa de finalización es completados sobre inscritos" {
        CalculosIndicadores.tasaFinalizacion(completados = 2, inscritos = 9) shouldBe 22
        CalculosIndicadores.tasaFinalizacion(completados = 0, inscritos = 4) shouldBe 0
        CalculosIndicadores.tasaFinalizacion(completados = 0, inscritos = 0) shouldBe 0
    }

    "las barras van de mayor a menor y en empate por orden alfabético" {
        val barras = CalculosIndicadores.barrasDeMayorAMenor(usuarios.clientesPorRubro)
        barras.map { it.etiqueta } shouldBe listOf("Panadería", "Chocolatería", "Pastelería")
        barras.map { it.valor } shouldBe listOf(8, 4, 4)
    }

    "la barra más grande ocupa todo el ancho y las demás en proporción" {
        val barras = CalculosIndicadores.barrasDeMayorAMenor(usuarios.clientesPorRubro)
        barras.map { it.fraccion } shouldBe listOf(1f, 0.5f, 0.5f)
        // Porcentaje sobre el total (16)
        barras.map { it.porcentaje } shouldBe listOf(50, 25, 25)
    }

    "con todo en cero las barras quedan vacías y sin lista no hay barras" {
        val barras = CalculosIndicadores.barras(listOf("Nueva" to 0, "Cerrada" to 0))
        barras.map { it.fraccion } shouldBe listOf(0f, 0f)
        barras.map { it.porcentaje } shouldBe listOf(0, 0)
        CalculosIndicadores.barrasDeMayorAMenor(emptyMap()).shouldBeEmpty()
    }

    "las tarjetas muestran los totales de clientes, Plan Pro y cotizaciones nuevas" {
        val resumen = CalculosIndicadores.resumir(Indicadores(usuarios, solicitudes, cursos))
        resumen.tarjetas shouldBe listOf(
            TarjetaIndicador("Clientes", "12"),
            TarjetaIndicador("Nuevos (30 días)", "3"),
            TarjetaIndicador("Plan Pro activos", "5"),
            TarjetaIndicador("Cotizaciones nuevas", "4")
        )
    }

    "el resumen de Plan Pro separa incluidos por compras y pagados" {
        val clientes = CalculosIndicadores.resumir(Indicadores(usuarios = usuarios)).clientes.shouldNotBeNull()
        clientes.planesProActivos shouldBe 5
        clientes.planesProPorVencer shouldBe 1
        clientes.barrasMotivoPro.map { it.etiqueta to it.valor } shouldBe
            listOf("Incluidos por compras" to 4, "Pagados" to 1)
        clientes.barrasMotivoPro.map { it.porcentaje } shouldBe listOf(80, 20)
    }

    "las cotizaciones van por estado en orden fijo y los productos de mayor a menor (máximo 5)" {
        val muchos = solicitudes.copy(
            productosMasCotizados = (1..7).map { n -> ProductoCotizado("Producto $n", n) }
        )
        val cotizaciones = CalculosIndicadores.resumir(Indicadores(solicitudes = muchos)).cotizaciones.shouldNotBeNull()
        cotizaciones.barrasEstado.map { it.etiqueta to it.valor } shouldBe
            listOf("Nueva" to 4, "Contactado" to 2, "Cerrada" to 6)
        cotizaciones.barrasProductos.map { it.valor } shouldBe listOf(7, 6, 5, 4, 3)
        cotizaciones.ultimos30Dias shouldBe 5

        val normal = CalculosIndicadores.resumir(Indicadores(solicitudes = solicitudes)).cotizaciones.shouldNotBeNull()
        normal.barrasProductos.map { it.etiqueta } shouldBe listOf("Gran Master Hoja", "Chocolate Ariba")
    }

    "los cursos traen la tasa general y la de cada curso, del más inscrito al menos" {
        val resumen = CalculosIndicadores.resumir(Indicadores(cursos = cursos)).cursos.shouldNotBeNull()
        resumen.totalInscripciones shouldBe 9
        resumen.cursosCompletados shouldBe 2
        resumen.tasaFinalizacion shouldBe 22
        resumen.preguntasSinResponder shouldBe 3
        resumen.filas shouldBe listOf(
            FilaCursoIndicador("Chocolatería desde cero", inscritos = 5, completados = 2, tasaFinalizacion = 40),
            FilaCursoIndicador("Hojaldre y croissants", inscritos = 4, completados = 0, tasaFinalizacion = 0)
        )
    }

    "si un servicio falla su sección queda vacía con el aviso y sus tarjetas con raya" {
        val indicadores = Indicadores(
            solicitudes = solicitudes, cursos = cursos,
            errorUsuarios = "El servicio de usuarios no está disponible"
        )
        val resumen = CalculosIndicadores.resumir(indicadores)
        resumen.clientes.shouldBeNull()
        resumen.errorClientes shouldBe "El servicio de usuarios no está disponible"
        resumen.tarjetas.map { it.valor } shouldBe listOf("—", "—", "—", "4")
        resumen.cotizaciones.shouldNotBeNull()
        resumen.cursos.shouldNotBeNull()
        resumen.errorCotizaciones.shouldBeNull()
    }

    "todosFallaron solo es true si no llegó ninguna parte" {
        Indicadores().todosFallaron shouldBe true
        Indicadores(cursos = cursos).todosFallaron shouldBe false
    }
})
