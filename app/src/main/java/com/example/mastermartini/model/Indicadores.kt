package com.example.mastermartini.model

// Indicadores de clientes y Plan Pro (microservicio de usuarios)
data class IndicadoresUsuarios(
    val totalClientes: Int,
    val clientesNuevos30Dias: Int,
    val clientesPorRubro: Map<String, Int>,
    val planesProActivos: Int,
    val planesProPorVencer: Int,
    val planesProPorCompras: Int,
    val planesProPagados: Int
)

// Indicadores de solicitudes de cotización (microservicio de interacciones)
data class IndicadoresSolicitudes(
    val nuevas: Int,
    val contactadas: Int,
    val cerradas: Int,
    val ultimos30Dias: Int,
    val productosMasCotizados: List<ProductoCotizado>
)

data class ProductoCotizado(
    val producto: String,
    val cantidad: Int
)

// Indicadores de inscripciones y preguntas (microservicio de interacciones)
data class IndicadoresCursos(
    val totalInscripciones: Int,
    val cursosCompletados: Int,
    val porCurso: List<IndicadorCurso>,
    val preguntasSinResponder: Int
)

data class IndicadorCurso(
    val cursoId: Int,
    val titulo: String,
    val inscritos: Int,
    val completados: Int
)

// Lo que llegó de los 3 servicios: si uno falla, su parte queda en null y se guarda el mensaje
data class Indicadores(
    val usuarios: IndicadoresUsuarios? = null,
    val solicitudes: IndicadoresSolicitudes? = null,
    val cursos: IndicadoresCursos? = null,
    val errorUsuarios: String? = null,
    val errorSolicitudes: String? = null,
    val errorCursos: String? = null
) {
    // Si no llegó ninguna parte se muestra el error con Reintentar
    val todosFallaron: Boolean
        get() = usuarios == null && solicitudes == null && cursos == null
}
