package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

// Prueba los datos del certificado (fecha, código, nombre de archivo y texto) sin Android
class CertificadoTest : StringSpec({

    // Certificado inventado para las pruebas
    val certificado = Certificado.crear(
        nombreAlumno = "José Pérez",
        rubro = "Chocolatería",
        tituloCurso = "Bombones de Ñuñoa",
        totalLecciones = 6,
        cursoId = 1,
        inscripcionId = 50,
        fechaEmision = "1 de diciembre de 2026"
    )

    "la fecha se escribe en palabras con el mes en minúscula" {
        Certificado.formatearFecha(1, 12, 2026) shouldBe "1 de diciembre de 2026"
        Certificado.formatearFecha(15, 1, 2027) shouldBe "15 de enero de 2027"
        Certificado.formatearFecha(30, 9, 2026) shouldBe "30 de septiembre de 2026"
    }

    "el código completa con ceros hasta 4 dígitos" {
        Certificado.codigoVerificacion(1, 50) shouldBe "MM-0001-0050"
        Certificado.codigoVerificacion(123, 4567) shouldBe "MM-0123-4567"
        certificado.codigoVerificacion shouldBe "MM-0001-0050"
    }

    "un id de más de 4 dígitos se escribe completo" {
        Certificado.codigoVerificacion(12345, 7) shouldBe "MM-12345-0007"
    }

    "el nombre del archivo no tiene tildes, eñes ni espacios" {
        certificado.nombreArchivoPdf shouldBe "certificado-bombones-de-nunoa-jose-perez.pdf"
        certificado.nombreArchivoImagen shouldBe "certificado-bombones-de-nunoa-jose-perez.png"
        certificado.nombreArchivoPdf shouldNotContain " "
    }

    "los signos y espacios de más se cambian por un solo guion" {
        Certificado.nombreArchivo("  Tortas: ¡Nivel 2!  ", "María  José", "pdf") shouldBe
            "certificado-tortas-nivel-2-maria-jose.pdf"
    }

    "si el curso o el nombre quedan vacíos se usa un texto de respaldo" {
        Certificado.nombreArchivo("🎓", "!!!", "png") shouldBe "certificado-curso-alumno.png"
    }

    "el texto para compartir nombra el curso y no trae cuentas ni links" {
        val texto = certificado.textoCompartir
        texto shouldBe "¡Completé el curso Bombones de Ñuñoa en la Academia Master Martini! 🎓🍫 #Pasteleria #Capacitacion"
        texto shouldNotContain "@"
        texto shouldNotContain "http"
    }

    "crear guarda los datos y arma el texto de lecciones" {
        certificado.nombreAlumno shouldBe "José Pérez"
        certificado.rubro shouldBe "Chocolatería"
        certificado.tituloCurso shouldBe "Bombones de Ñuñoa"
        certificado.totalLecciones shouldBe 6
        certificado.fechaEmision shouldBe "1 de diciembre de 2026"
        certificado.textoLecciones shouldBe "6 de 6 lecciones aprobadas (100%)"
    }

    "sin nombre ni rubro usa los valores de respaldo" {
        val sinDatos = Certificado.crear(
            nombreAlumno = "  ",
            rubro = "",
            tituloCurso = "Pan de masa madre",
            totalLecciones = 4,
            cursoId = 2,
            inscripcionId = 3,
            fechaEmision = "2 de diciembre de 2026"
        )
        sinDatos.nombreAlumno shouldBe Certificado.NOMBRE_POR_DEFECTO
        sinDatos.rubro shouldBe Certificado.RUBRO_POR_DEFECTO
        sinDatos.nombreArchivoPdf shouldBe "certificado-pan-de-masa-madre-emprendedor.pdf"
    }

    "PdfGuardado guarda la dirección y la carpeta" {
        val guardado = PdfGuardado(uri = "content://descargas/1", enDescargas = true, carpeta = "Descargas")
        guardado.uri shouldBe "content://descargas/1"
        guardado.enDescargas shouldBe true
        guardado.carpeta shouldBe "Descargas"
    }
})
