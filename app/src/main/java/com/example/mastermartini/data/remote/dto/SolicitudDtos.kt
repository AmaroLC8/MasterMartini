package com.example.mastermartini.data.remote.dto

// Body de POST api/solicitudes; nombre, correo y teléfono del cliente los agrega el servidor
data class SolicitudRequest(
    val productoId: Int?,
    val productoNombre: String,
    val cantidad: String,
    val comuna: String,
    val comentario: String?
)

// Body de PUT api/solicitudes/{id}/estado, por ejemplo {"estado": "CONTACTADO"}
data class CambioEstadoRequest(
    val estado: String
)
