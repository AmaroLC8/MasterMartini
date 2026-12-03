package com.example.mastermartini.data

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

// Revisa que la política tenga sus secciones, use el correo real de contacto y muestre la versión
class PoliticaPrivacidadTest : StringSpec({

    "la política tiene las tres secciones en orden" {
        PoliticaPrivacidad.secciones.map { it.titulo } shouldBe
            listOf("Qué datos pedimos", "Para qué los usamos", "Tus derechos")
    }

    "el correo para ejercer tus derechos es el de DatosEmpresa" {
        PoliticaPrivacidad.correoContacto shouldBe DatosEmpresa.CORREO_VENTAS
        val derechos = PoliticaPrivacidad.secciones.last().puntos.joinToString(" ")
        derechos shouldContain DatosEmpresa.CORREO_VENTAS
    }

    "dice que la foto de perfil queda solo en el celular" {
        PoliticaPrivacidad.secciones.first().puntos shouldContain
            "La foto de perfil queda solo en tu celular: no se envía a nuestros servidores."
    }

    "muestra la versión 1.0 y la fecha" {
        PoliticaPrivacidad.textoVersion shouldBe "Versión 1.0 · 2 de diciembre de 2026"
    }
})
