package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch

// Prueba las funciones puras del vencimiento del Plan Pro con fechas fijas
class VigenciaPlanProTest : StringSpec({

    // Cliente con Plan Pro para armar el texto del panel de Ventas
    val conPlan = Usuario(
        id = 1, nombre = "José", rut = "11111111-1", correo = "jose@example.com",
        telefono = "911111111", rubro = "Panadería", personasNegocio = "Solo yo",
        rol = Rol.Cliente, planPro = true, planProHasta = "2027-03-02",
        planProActivadoPor = "Vendedora Ana", planProMotivo = VigenciaPlanPro.MOTIVO_COMPRAS
    )

    "la fecha del servidor se escribe en palabras" {
        VigenciaPlanPro.formatearFecha("2027-03-02") shouldBe "2 de marzo de 2027"
        VigenciaPlanPro.formatearFecha("2026-12-31") shouldBe "31 de diciembre de 2026"
        VigenciaPlanPro.formatearFecha("2028-02-29") shouldBe "29 de febrero de 2028"
    }

    "una fecha vacía, mal escrita o que no existe queda en blanco" {
        VigenciaPlanPro.formatearFecha(null) shouldBe ""
        VigenciaPlanPro.formatearFecha("") shouldBe ""
        VigenciaPlanPro.formatearFecha("02-03-2027") shouldBe ""
        VigenciaPlanPro.formatearFecha("2027/03/02") shouldBe ""
        VigenciaPlanPro.formatearFecha("2027-13-01") shouldBe ""
        VigenciaPlanPro.formatearFecha("2027-02-29") shouldBe ""
        VigenciaPlanPro.formatearFecha("2027-0a-01") shouldBe ""
    }

    "los días que faltan cuentan el último día y cruzan meses y años" {
        VigenciaPlanPro.diasRestantes("2027-03-02", "2027-03-02") shouldBe 0
        VigenciaPlanPro.diasRestantes("2027-03-02", "2027-02-27") shouldBe 3
        VigenciaPlanPro.diasRestantes("2027-01-05", "2026-12-30") shouldBe 6
        VigenciaPlanPro.diasRestantes("2027-03-02", "2027-03-05") shouldBe -3
        VigenciaPlanPro.diasRestantes(null, "2027-03-02").shouldBeNull()
        VigenciaPlanPro.diasRestantes("2027-03-02", "hoy").shouldBeNull()
    }

    "está por vencer solo entre 0 y 7 días" {
        VigenciaPlanPro.estaPorVencer("2027-03-02", "2027-03-02").shouldBeTrue()
        VigenciaPlanPro.estaPorVencer("2027-03-09", "2027-03-02").shouldBeTrue()
        VigenciaPlanPro.estaPorVencer("2027-03-10", "2027-03-02").shouldBeFalse()
        VigenciaPlanPro.estaPorVencer("2027-03-01", "2027-03-02").shouldBeFalse()
        VigenciaPlanPro.estaPorVencer(null, "2027-03-02").shouldBeFalse()
    }

    "el aviso dice Vence hoy, Vence en 1 día o Vence en N días" {
        VigenciaPlanPro.avisoVencimiento("2027-03-02", "2027-03-02") shouldBe "Vence hoy"
        VigenciaPlanPro.avisoVencimiento("2027-03-03", "2027-03-02") shouldBe "Vence en 1 día"
        VigenciaPlanPro.avisoVencimiento("2027-03-09", "2027-03-02") shouldBe "Vence en 7 días"
        VigenciaPlanPro.avisoVencimiento("2027-03-10", "2027-03-02").shouldBeNull()
        VigenciaPlanPro.avisoVencimiento("2027-03-01", "2027-03-02").shouldBeNull()
    }

    "el aviso del curso Pro sin plan dice cuándo venció o que no tiene plan" {
        VigenciaPlanPro.textoPlanProVencido("2027-03-02") shouldBe
            "Tu Plan Pro venció el 2 de marzo de 2027. Tu avance está guardado: renueva para continuar"
        VigenciaPlanPro.textoPlanProVencido(null) shouldBe
            "No tienes Plan Pro activo. Tu avance está guardado: renueva para continuar"
    }

    "el texto activo incluye la fecha si la hay" {
        VigenciaPlanPro.textoActivoHasta("2027-03-02") shouldBe "Plan Pro activo hasta el 2 de marzo de 2027"
        VigenciaPlanPro.textoActivoHasta(null) shouldBe "Plan Pro activo"
    }

    "el motivo se muestra en palabras con el precio" {
        VigenciaPlanPro.textoMotivo("COMPRAS", "$9.990") shouldBe "Incluido por compras"
        VigenciaPlanPro.textoMotivo("PAGO", "$9.990") shouldBe "Pagado $9.990 al mes"
        VigenciaPlanPro.textoMotivo(null, "$9.990") shouldBe ""
    }

    "el estado del cliente junta fecha, motivo y vendedor" {
        VigenciaPlanPro.textoEstado(conPlan, "$9.990") shouldBe
            "Plan Pro activo hasta el 2 de marzo de 2027 · Incluido por compras · Activado por Vendedora Ana"
        VigenciaPlanPro.textoEstado(conPlan.copy(planProMotivo = "PAGO", planProActivadoPor = null), "$9.990") shouldBe
            "Plan Pro activo hasta el 2 de marzo de 2027 · Pagado $9.990 al mes"
        VigenciaPlanPro.textoEstado(conPlan.copy(planPro = false), "$9.990") shouldBe "Sin Plan Pro"
    }

    "hoy en Chile tiene el formato yyyy-MM-dd y es una fecha válida" {
        val hoy = VigenciaPlanPro.hoyEnChile()
        hoy shouldMatch Regex("\\d{4}-\\d{2}-\\d{2}")
        VigenciaPlanPro.diasRestantes(hoy, hoy) shouldBe 0
    }

    "solo se aceptan 1, 3 o 12 meses" {
        VigenciaPlanPro.MESES_PERMITIDOS shouldBe listOf(1, 3, 12)
    }
})
