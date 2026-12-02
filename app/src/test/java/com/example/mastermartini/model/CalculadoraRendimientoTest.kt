package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

// Prueba la calculadora de rendimiento (beneficio Plan Pro) sin Android
class CalculadoraRendimientoTest : StringSpec({

    "toma el número del rendimiento, entero o decimal" {
        CalculadoraRendimiento.numeroDelRendimiento("Rinde 40 bombones") shouldBe 40.0
        CalculadoraRendimiento.numeroDelRendimiento("Rinde 1,4 litros aprox.") shouldBe 1.4
        CalculadoraRendimiento.numeroDelRendimiento("Rinde 2.5 kilos") shouldBe 2.5
    }

    "un rendimiento sin número (o con 0) no sirve para calcular" {
        CalculadoraRendimiento.numeroDelRendimiento("Para compartir").shouldBeNull()
        CalculadoraRendimiento.numeroDelRendimiento("").shouldBeNull()
        CalculadoraRendimiento.numeroDelRendimiento("Rinde 0 porciones").shouldBeNull()
    }

    "lee la cantidad que escribe el usuario con coma o punto" {
        CalculadoraRendimiento.leerCantidad("80") shouldBe 80.0
        CalculadoraRendimiento.leerCantidad(" 2,5 ") shouldBe 2.5
        CalculadoraRendimiento.leerCantidad("2.5") shouldBe 2.5
    }

    "una cantidad vacía, con letras, negativa o 0 no es válida" {
        CalculadoraRendimiento.leerCantidad("").shouldBeNull()
        CalculadoraRendimiento.leerCantidad("ochenta").shouldBeNull()
        CalculadoraRendimiento.leerCantidad("-5").shouldBeNull()
        CalculadoraRendimiento.leerCantidad("0").shouldBeNull()
        CalculadoraRendimiento.leerCantidad("1,2,3").shouldBeNull()
    }

    "el factor es la cantidad deseada dividida por el rendimiento" {
        CalculadoraRendimiento.factor(rendimientoBase = 40.0, cantidadDeseada = 80.0) shouldBe 2.0
        CalculadoraRendimiento.factor(rendimientoBase = 40.0, cantidadDeseada = 20.0) shouldBe 0.5
    }

    "escala números enteros" {
        CalculadoraRendimiento.escalarIngrediente("600 g de Chocolate Ariba amargo", 2.0) shouldBe
            "1200 g de Chocolate Ariba amargo"
        CalculadoraRendimiento.escalarIngrediente("1 huevo para pintar", 3.0) shouldBe "3 huevo para pintar"
    }

    "escala decimales con coma o con punto" {
        CalculadoraRendimiento.escalarIngrediente("1,5 kg de harina", 2.0) shouldBe "3 kg de harina"
        CalculadoraRendimiento.escalarIngrediente("1.5 kg de harina", 0.5) shouldBe "0,75 kg de harina"
    }

    "escala fracciones y números mixtos" {
        CalculadoraRendimiento.escalarIngrediente("1/2 taza de leche", 3.0) shouldBe "1,5 taza de leche"
        CalculadoraRendimiento.escalarIngrediente("1 1/2 cucharadita de sal", 2.0) shouldBe "3 cucharadita de sal"
        CalculadoraRendimiento.escalarIngrediente("3/4 taza de azúcar", 2.0) shouldBe "1,5 taza de azúcar"
    }

    "los ingredientes sin número quedan igual" {
        CalculadoraRendimiento.escalarIngrediente("Sal a gusto", 2.0) shouldBe "Sal a gusto"
        CalculadoraRendimiento.escalarIngrediente("Coco rallado", 0.5) shouldBe "Coco rallado"
        // Una fracción con 0 abajo no se puede calcular
        CalculadoraRendimiento.escalarIngrediente("1/0 taza de agua", 2.0) shouldBe "1/0 taza de agua"
    }

    "gramos y mililitros se muestran sin decimales" {
        CalculadoraRendimiento.escalarIngrediente("150 g de ganache", 1.0 / 3.0) shouldBe "50 g de ganache"
        CalculadoraRendimiento.escalarIngrediente("25 g de sal", 0.5) shouldBe "13 g de sal"
        CalculadoraRendimiento.escalarIngrediente("150 ml de Decor Up", 1.5) shouldBe "225 ml de Decor Up"
        CalculadoraRendimiento.escalarIngrediente("1 g de levadura", 0.1) shouldBe "1 g de levadura"
    }

    "las demás unidades redondean a 2 decimales y quitan los ceros de más" {
        CalculadoraRendimiento.formatearCantidad(2.0, sinDecimales = false) shouldBe "2"
        CalculadoraRendimiento.formatearCantidad(0.5, sinDecimales = false) shouldBe "0,5"
        CalculadoraRendimiento.formatearCantidad(1.0 / 3.0, sinDecimales = false) shouldBe "0,33"
        CalculadoraRendimiento.formatearCantidad(10.0, sinDecimales = false) shouldBe "10"
        CalculadoraRendimiento.formatearCantidad(12.4, sinDecimales = true) shouldBe "12"
    }

    "escalarIngredientes recalcula toda la lista y mantiene el orden" {
        val ingredientes = listOf("600 g de chocolate", "1 pizca de sal", "Almendras para decorar")
        CalculadoraRendimiento.escalarIngredientes(ingredientes, 2.0) shouldBe
            listOf("1200 g de chocolate", "2 pizca de sal", "Almendras para decorar")
    }

    "los multiplicadores son x0,5, x1, x2 y x3" {
        CalculadoraRendimiento.MULTIPLICADORES shouldBe listOf(0.5, 1.0, 2.0, 3.0)
    }

    "cantidadDelInsumo saca la cantidad que va antes del nombre del insumo" {
        val ingredientes = listOf("1000 g de Gran Master Hoja", "2 litros de Bravo Crem", "Sal a gusto")
        CalculadoraRendimiento.cantidadDelInsumo(ingredientes, "Gran Master Hoja") shouldBe "1000 g"
        CalculadoraRendimiento.cantidadDelInsumo(ingredientes, "bravo crem") shouldBe "2 litros"
    }

    "cantidadDelInsumo usa la línea completa si el insumo va primero" {
        CalculadoraRendimiento.cantidadDelInsumo(listOf("Bravo Crem 1 litro"), "Bravo Crem") shouldBe "Bravo Crem 1 litro"
    }

    "cantidadDelInsumo devuelve vacío si el insumo no aparece o no tiene nombre" {
        CalculadoraRendimiento.cantidadDelInsumo(listOf("500 g de harina"), "Bravo Crem") shouldBe ""
        CalculadoraRendimiento.cantidadDelInsumo(listOf("500 g de harina"), "  ") shouldBe ""
    }
})
