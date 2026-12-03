package com.example.mastermartini.data.remote.dto

import com.example.mastermartini.model.IndicadorCurso
import com.example.mastermartini.model.IndicadoresCursos
import com.example.mastermartini.model.IndicadoresSolicitudes
import com.example.mastermartini.model.IndicadoresUsuarios
import com.example.mastermartini.model.ProductoCotizado
import com.example.mastermartini.model.VigenciaPlanPro

// Respuestas de los 3 endpoints de indicadores; todo es opcional porque Gson deja en null lo que no llega

// GET api/usuarios/indicadores
data class IndicadoresUsuariosDto(
    val totalClientes: Int? = null,
    val clientesNuevos30Dias: Int? = null,
    val clientesPorRubro: Map<String, Int>? = null,
    val planesProActivos: Int? = null,
    val planesProPorVencer: Int? = null,
    // {"COMPRAS": 4, "PAGO": 1}
    val planesProPorMotivo: Map<String, Int>? = null
) {
    fun aModelo() = IndicadoresUsuarios(
        totalClientes = totalClientes ?: 0,
        clientesNuevos30Dias = clientesNuevos30Dias ?: 0,
        clientesPorRubro = clientesPorRubro ?: emptyMap(),
        planesProActivos = planesProActivos ?: 0,
        planesProPorVencer = planesProPorVencer ?: 0,
        planesProPorCompras = planesProPorMotivo?.get(VigenciaPlanPro.MOTIVO_COMPRAS) ?: 0,
        planesProPagados = planesProPorMotivo?.get(VigenciaPlanPro.MOTIVO_PAGO) ?: 0
    )
}

// GET api/solicitudes/indicadores
data class IndicadoresSolicitudesDto(
    // {"NUEVA": 4, "CONTACTADO": 2, "CERRADA": 6}
    val porEstado: Map<String, Int>? = null,
    val ultimos30Dias: Int? = null,
    val productosMasCotizados: List<ProductoCotizadoDto>? = null
) {
    fun aModelo() = IndicadoresSolicitudes(
        nuevas = porEstado?.get("NUEVA") ?: 0,
        contactadas = porEstado?.get("CONTACTADO") ?: 0,
        cerradas = porEstado?.get("CERRADA") ?: 0,
        ultimos30Dias = ultimos30Dias ?: 0,
        productosMasCotizados = productosMasCotizados.orEmpty().map { it.aModelo() }
    )
}

data class ProductoCotizadoDto(
    val producto: String? = null,
    val cantidad: Int? = null
) {
    fun aModelo() = ProductoCotizado(producto = producto ?: "Sin nombre", cantidad = cantidad ?: 0)
}

// GET api/inscripciones/indicadores
data class IndicadoresInscripcionesDto(
    val totalInscripciones: Int? = null,
    val cursosCompletados: Int? = null,
    val porCurso: List<IndicadorCursoDto>? = null,
    val preguntasSinResponder: Int? = null
) {
    fun aModelo() = IndicadoresCursos(
        totalInscripciones = totalInscripciones ?: 0,
        cursosCompletados = cursosCompletados ?: 0,
        porCurso = porCurso.orEmpty().map { it.aModelo() },
        preguntasSinResponder = preguntasSinResponder ?: 0
    )
}

data class IndicadorCursoDto(
    val cursoId: Int? = null,
    val titulo: String? = null,
    val inscritos: Int? = null,
    val completados: Int? = null
) {
    // Si el servidor no trae el título se muestra "Curso <id>", igual que el backend
    fun aModelo() = IndicadorCurso(
        cursoId = cursoId ?: 0,
        titulo = titulo?.takeIf { it.isNotBlank() } ?: "Curso ${cursoId ?: 0}",
        inscritos = inscritos ?: 0,
        completados = completados ?: 0
    )
}
