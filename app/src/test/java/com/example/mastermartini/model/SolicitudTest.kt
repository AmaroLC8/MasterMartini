package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SolicitudTest : StringSpec({

    "desdeCodigo reconoce los tres estados aunque vengan en minúsculas o con espacios" {
        EstadoSolicitud.desdeCodigo("NUEVA") shouldBe EstadoSolicitud.NUEVA
        EstadoSolicitud.desdeCodigo(" contactado ") shouldBe EstadoSolicitud.CONTACTADO
        EstadoSolicitud.desdeCodigo("Cerrada") shouldBe EstadoSolicitud.CERRADA
    }

    "desdeCodigo usa NUEVA si el estado es desconocido o no viene" {
        EstadoSolicitud.desdeCodigo("PERDIDA") shouldBe EstadoSolicitud.NUEVA
        EstadoSolicitud.desdeCodigo(null) shouldBe EstadoSolicitud.NUEVA
    }

    "cada estado tiene el texto que ve el usuario" {
        EstadoSolicitud.entries.map { it.nombreVisible } shouldBe listOf("Nueva", "Contactado", "Cerrada")
    }

    "la solicitud expone su estado como enum y su fecha legible" {
        val solicitud = Solicitud(estado = "CERRADA", fechaCreacion = "2026-12-01T09:00:00")
        solicitud.estadoSolicitud shouldBe EstadoSolicitud.CERRADA
        solicitud.fechaLegible shouldBe "1 dic 2026"
    }

    "una solicitud sin fecha muestra la fecha vacía y parte como Nueva" {
        val solicitud = Solicitud()
        solicitud.fechaLegible shouldBe ""
        solicitud.estadoSolicitud shouldBe EstadoSolicitud.NUEVA
    }
})
