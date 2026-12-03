package com.example.mastermartini.model

import kotlin.math.roundToInt

// Una barra del panel: etiqueta, número, ancho (0 a 1, respecto a la mayor) y % del total
data class BarraIndicador(
    val etiqueta: String,
    val valor: Int,
    val fraccion: Float,
    val porcentaje: Int
)

// Tarjeta grande de la fila superior; valor "—" si su servicio no respondió
data class TarjetaIndicador(
    val titulo: String,
    val valor: String
)

data class ResumenClientes(
    val barrasRubro: List<BarraIndicador>,
    val planesProActivos: Int,
    val planesProPorVencer: Int,
    // Incluidos por compras vs. pagados
    val barrasMotivoPro: List<BarraIndicador>
)

data class ResumenCotizaciones(
    // Siempre en orden Nueva, Contactado, Cerrada (el recorrido de una solicitud)
    val barrasEstado: List<BarraIndicador>,
    val barrasProductos: List<BarraIndicador>,
    val ultimos30Dias: Int
)

data class FilaCursoIndicador(
    val titulo: String,
    val inscritos: Int,
    val completados: Int,
    val tasaFinalizacion: Int
)

data class ResumenCursos(
    val totalInscripciones: Int,
    val cursosCompletados: Int,
    val tasaFinalizacion: Int,
    val filas: List<FilaCursoIndicador>,
    val preguntasSinResponder: Int
)

// Todo lo que muestra el panel; una sección en null muestra su aviso de error
data class ResumenIndicadores(
    val tarjetas: List<TarjetaIndicador>,
    val clientes: ResumenClientes?,
    val errorClientes: String?,
    val cotizaciones: ResumenCotizaciones?,
    val errorCotizaciones: String?,
    val cursos: ResumenCursos?,
    val errorCursos: String?
)

// Funciones puras del panel de indicadores (no usan Android: se prueban directo)
object CalculosIndicadores {

    const val SIN_DATO = "—"

    // Porcentaje redondeado de 0 a 100; con total 0 da 0 (no divide por cero)
    fun porcentaje(parte: Int, total: Int): Int {
        if (total <= 0 || parte <= 0) return 0
        return (parte * 100.0 / total).roundToInt().coerceIn(0, 100)
    }

    // Cuántos de los inscritos terminaron el curso, en %
    fun tasaFinalizacion(completados: Int, inscritos: Int): Int = porcentaje(completados, inscritos)

    // Arma las barras en el orden recibido: la mayor ocupa todo el ancho
    fun barras(valores: List<Pair<String, Int>>): List<BarraIndicador> {
        val maximo = valores.maxOfOrNull { (_, valor) -> valor } ?: 0
        val total = valores.sumOf { (_, valor) -> valor }
        return valores.map { (etiqueta, valor) ->
            BarraIndicador(
                etiqueta = etiqueta,
                valor = valor,
                fraccion = if (maximo > 0) valor.coerceAtLeast(0).toFloat() / maximo else 0f,
                porcentaje = porcentaje(valor, total)
            )
        }
    }

    // Barras de mayor a menor; en empate, por orden alfabético
    fun barrasDeMayorAMenor(valores: Map<String, Int>): List<BarraIndicador> {
        val ordenados = valores.toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { (_, valor) -> valor }.thenBy { (etiqueta, _) -> etiqueta })
        return barras(ordenados)
    }

    // Convierte lo que llegó del servidor en lo que muestra la pantalla
    fun resumir(indicadores: Indicadores): ResumenIndicadores {
        val usuarios = indicadores.usuarios
        val solicitudes = indicadores.solicitudes
        val cursos = indicadores.cursos

        val tarjetas = listOf(
            TarjetaIndicador("Clientes", usuarios?.totalClientes?.toString() ?: SIN_DATO),
            TarjetaIndicador("Nuevos (30 días)", usuarios?.clientesNuevos30Dias?.toString() ?: SIN_DATO),
            TarjetaIndicador("Plan Pro activos", usuarios?.planesProActivos?.toString() ?: SIN_DATO),
            TarjetaIndicador("Cotizaciones nuevas", solicitudes?.nuevas?.toString() ?: SIN_DATO)
        )

        return ResumenIndicadores(
            tarjetas = tarjetas,
            clientes = usuarios?.let(::resumirClientes),
            errorClientes = indicadores.errorUsuarios,
            cotizaciones = solicitudes?.let(::resumirCotizaciones),
            errorCotizaciones = indicadores.errorSolicitudes,
            cursos = cursos?.let(::resumirCursos),
            errorCursos = indicadores.errorCursos
        )
    }

    private fun resumirClientes(usuarios: IndicadoresUsuarios) = ResumenClientes(
        barrasRubro = barrasDeMayorAMenor(usuarios.clientesPorRubro),
        planesProActivos = usuarios.planesProActivos,
        planesProPorVencer = usuarios.planesProPorVencer,
        barrasMotivoPro = barras(
            listOf(
                "Incluidos por compras" to usuarios.planesProPorCompras,
                "Pagados" to usuarios.planesProPagados
            )
        )
    )

    private fun resumirCotizaciones(solicitudes: IndicadoresSolicitudes) = ResumenCotizaciones(
        barrasEstado = barras(
            listOf(
                EstadoSolicitud.NUEVA.nombreVisible to solicitudes.nuevas,
                EstadoSolicitud.CONTACTADO.nombreVisible to solicitudes.contactadas,
                EstadoSolicitud.CERRADA.nombreVisible to solicitudes.cerradas
            )
        ),
        // El servidor ya manda el top 5; se ordena igual por si acaso y se toman 5
        barrasProductos = barras(
            solicitudes.productosMasCotizados
                .sortedWith(compareByDescending<ProductoCotizado> { it.cantidad }.thenBy { it.producto })
                .take(5)
                .map { it.producto to it.cantidad }
        ),
        ultimos30Dias = solicitudes.ultimos30Dias
    )

    private fun resumirCursos(cursos: IndicadoresCursos) = ResumenCursos(
        totalInscripciones = cursos.totalInscripciones,
        cursosCompletados = cursos.cursosCompletados,
        tasaFinalizacion = tasaFinalizacion(cursos.cursosCompletados, cursos.totalInscripciones),
        // Del curso con más inscritos al con menos
        filas = cursos.porCurso
            .sortedWith(compareByDescending<IndicadorCurso> { it.inscritos }.thenBy { it.titulo })
            .map { curso ->
                FilaCursoIndicador(
                    titulo = curso.titulo,
                    inscritos = curso.inscritos,
                    completados = curso.completados,
                    tasaFinalizacion = tasaFinalizacion(curso.completados, curso.inscritos)
                )
            },
        preguntasSinResponder = cursos.preguntasSinResponder
    )
}
