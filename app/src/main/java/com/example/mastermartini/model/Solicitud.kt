package com.example.mastermartini.model

// Estados de una solicitud de cotización con el texto que ve el usuario
enum class EstadoSolicitud(val nombreVisible: String) {
    NUEVA("Nueva"),
    CONTACTADO("Contactado"),
    CERRADA("Cerrada");

    companion object {
        // Convierte el texto del servidor ("NUEVA") en un estado; si no lo reconoce usa NUEVA
        fun desdeCodigo(codigo: String?): EstadoSolicitud {
            return entries.find { estado -> estado.name == codigo?.trim()?.uppercase() } ?: NUEVA
        }
    }
}

// Solicitud de cotización de un cliente a ventas, tal como la devuelve el servidor
data class Solicitud(
    val id: Long = 0,
    val usuarioId: Long = 0,
    // Los datos del cliente los completa el servidor con el token, no vienen del formulario
    val clienteNombre: String? = null,
    val clienteCorreo: String? = null,
    val clienteTelefono: String? = null,
    val productoId: Int? = null,
    val productoNombre: String = "",
    val cantidad: String = "",
    val comuna: String = "",
    val comentario: String? = null,
    val estado: String = "NUEVA",
    val fechaCreacion: String? = null,
    val fechaActualizacion: String? = null,
    // Nombre del vendedor que cambió el estado; null mientras nadie la atiende
    val atendidaPor: String? = null
) {
    // Estado como enum para mostrarlo y compararlo sin errores de escritura
    val estadoSolicitud: EstadoSolicitud
        get() = EstadoSolicitud.desdeCodigo(estado)

    // Fecha de creación lista para mostrar, por ejemplo "27 nov 2026"
    val fechaLegible: String
        get() = Pregunta.formatearFecha(fechaCreacion)

    companion object {
        // Largos máximos que acepta el backend (SolicitudRequest.java)
        const val MAX_PRODUCTO = 255
        const val MAX_CANTIDAD = 100
        const val MAX_COMUNA = 100
        const val MAX_COMENTARIO = 500
    }
}
