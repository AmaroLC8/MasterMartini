package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

// Prueba cómo se saca la comuna del lugar guardado en la encuesta
class TextoUbicacionTest : StringSpec({

    "con nombre del lugar se toma lo que va antes de la coma" {
        comunaDesdeUbicacion("Maipú, Región Metropolitana") shouldBe "Maipú"
        comunaDesdeUbicacion("  Las Condes ,Región Metropolitana") shouldBe "Las Condes"
    }

    "si son coordenadas no hay comuna" {
        comunaDesdeUbicacion("Lat: -33.4489, Lon: -70.6693") shouldBe ""
        comunaDesdeUbicacion("-33.45, -70.66") shouldBe ""
    }

    "vacío o solo espacios da vacío" {
        comunaDesdeUbicacion("") shouldBe ""
        comunaDesdeUbicacion("   ") shouldBe ""
        comunaDesdeUbicacion(", Región Metropolitana") shouldBe ""
    }

    "sin coma se usa el texto completo" {
        comunaDesdeUbicacion("Providencia") shouldBe "Providencia"
        comunaDesdeUbicacion(" Ñuñoa ") shouldBe "Ñuñoa"
    }
})
