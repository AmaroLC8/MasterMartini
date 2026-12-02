package com.example.mastermartini.model

import java.text.Normalizer
import java.util.Locale

// Datos del certificado que se ve en el diálogo, se descarga en PDF y se comparte como imagen
data class Certificado(
    val nombreAlumno: String,
    val rubro: String,
    val tituloCurso: String,
    val totalLecciones: Int,
    val fechaEmision: String,
    val codigoVerificacion: String
) {
    // Frase de lecciones igual en el diálogo, el PDF y la imagen
    val textoLecciones: String
        get() = "$totalLecciones de $totalLecciones lecciones aprobadas (100%)"

    val nombreArchivoPdf: String
        get() = nombreArchivo(tituloCurso, nombreAlumno, "pdf")

    val nombreArchivoImagen: String
        get() = nombreArchivo(tituloCurso, nombreAlumno, "png")

    val textoCompartir: String
        get() = textoParaCompartir(tituloCurso)

    companion object {
        // Valores de respaldo si el usuario no tiene nombre o rubro guardado
        const val NOMBRE_POR_DEFECTO = "Emprendedor"
        const val RUBRO_POR_DEFECTO = "Pastelería y Panadería"

        private val MESES = listOf(
            "enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
        )

        // Arma el certificado completo a partir de los datos del curso y la inscripción
        fun crear(
            nombreAlumno: String,
            rubro: String,
            tituloCurso: String,
            totalLecciones: Int,
            cursoId: Int,
            inscripcionId: Long,
            fechaEmision: String
        ): Certificado {
            return Certificado(
                nombreAlumno = nombreAlumno.trim().ifBlank { NOMBRE_POR_DEFECTO },
                rubro = rubro.trim().ifBlank { RUBRO_POR_DEFECTO },
                tituloCurso = tituloCurso,
                totalLecciones = totalLecciones,
                fechaEmision = fechaEmision,
                codigoVerificacion = codigoVerificacion(cursoId, inscripcionId)
            )
        }

        // Fecha en palabras: (1, 12, 2026) -> "1 de diciembre de 2026"; el mes va de 1 a 12
        fun formatearFecha(dia: Int, mes: Int, anio: Int): String {
            return "$dia de ${MESES[mes - 1]} de $anio"
        }

        // Código único por curso e inscripción: (1, 50) -> "MM-0001-0050"
        fun codigoVerificacion(cursoId: Int, inscripcionId: Long): String {
            return String.format(Locale.US, "MM-%04d-%04d", cursoId, inscripcionId)
        }

        // Nombre seguro para el archivo: sin tildes, sin espacios y en minúsculas
        fun nombreArchivo(tituloCurso: String, nombreAlumno: String, extension: String): String {
            val curso = textoParaArchivo(tituloCurso).ifEmpty { "curso" }
            val nombre = textoParaArchivo(nombreAlumno).ifEmpty { "alumno" }
            return "certificado-$curso-$nombre.$extension"
        }

        // Texto que acompaña la imagen al compartir (sin cuentas reales ni links)
        fun textoParaCompartir(tituloCurso: String): String {
            return "¡Completé el curso $tituloCurso en la Academia Master Martini! 🎓🍫 #Pasteleria #Capacitacion"
        }

        // "Bombón Ñuñoa" -> "bombon-nunoa": quita tildes y cambia lo que no sea letra o número por guiones
        private fun textoParaArchivo(texto: String): String {
            val sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
            return sinTildes.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
        }
    }
}

// Resultado de guardar el PDF: dirección para abrirlo y si quedó en Descargas o en la carpeta de la app
data class PdfGuardado(
    val uri: String,
    val enDescargas: Boolean,
    val carpeta: String
)
