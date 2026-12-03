package com.example.mastermartini.data

// Una sección de la política: título y sus puntos
data class SeccionPrivacidad(
    val titulo: String,
    val puntos: List<String>
)

// Texto de la política de privacidad (es una base: debe validarlo el equipo legal de la empresa)
object PoliticaPrivacidad {

    // Misma versión que guarda el servidor al registrar (versionPrivacidad)
    const val VERSION = "1.0"
    const val FECHA = "2 de diciembre de 2026"

    // Correo de contacto para ejercer tus derechos (no se inventan correos)
    val correoContacto: String = DatosEmpresa.CORREO_VENTAS

    val secciones: List<SeccionPrivacidad> = listOf(
        SeccionPrivacidad(
            titulo = "Qué datos pedimos",
            puntos = listOf(
                "Datos de tu cuenta: nombre, nombre del negocio, RUT, correo, teléfono, rubro y cuántas personas trabajan en tu negocio.",
                "Respuestas de la encuesta: tus intereses, tu nivel y tu ubicación.",
                "Tu actividad: avance en los cursos, preguntas al instructor y solicitudes de cotización.",
                "La foto de perfil queda solo en tu celular: no se envía a nuestros servidores."
            )
        ),
        SeccionPrivacidad(
            titulo = "Para qué los usamos",
            puntos = listOf(
                "Darte acceso a los cursos y recetas.",
                "Que un ejecutivo te contacte por tus solicitudes de cotización.",
                "Recomendarte contenido según tus intereses y tu nivel.",
                "Asignarte un ejecutivo de tu zona, usando tu ubicación."
            )
        ),
        SeccionPrivacidad(
            titulo = "Tus derechos",
            puntos = listOf(
                "Acceder: puedes ver tus datos en tu Perfil.",
                "Corregir: puedes cambiarlos desde \"Editar perfil\".",
                "Eliminar: puedes borrar tu cuenta desde tu Perfil con \"Eliminar mi cuenta\".",
                "Oponerte a algún uso de tus datos: escríbenos a $correoContacto."
            )
        )
    )

    // Pie de la pantalla: "Versión 1.0 · 2 de diciembre de 2026"
    val textoVersion: String
        get() = "Versión $VERSION · $FECHA"
}
