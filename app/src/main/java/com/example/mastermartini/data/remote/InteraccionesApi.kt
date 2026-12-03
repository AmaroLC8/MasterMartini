package com.example.mastermartini.data.remote

import com.example.mastermartini.data.remote.dto.IndicadoresInscripcionesDto
import com.example.mastermartini.data.remote.dto.InscripcionRequest
import com.example.mastermartini.data.remote.dto.PreguntaRequest
import com.example.mastermartini.data.remote.dto.ProgresoLeccionRequest
import com.example.mastermartini.data.remote.dto.RespuestaRequest
import com.example.mastermartini.model.Inscripcion
import com.example.mastermartini.model.Pregunta
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Endpoints Retrofit del microservicio de interacciones: inscripciones, progreso y preguntas (puerto 9093)
// Quién hace la petición lo indica el JWT; el gateway agrega X-Usuario-Id al reenviarla
interface InteraccionesApi {

    @POST("api/inscripciones")
    suspend fun inscribirse(
        @Body cuerpo: InscripcionRequest
    ): Response<Inscripcion>

    // Inscripciones, cursos completados y preguntas sin responder (solo Ventas y Administrador)
    @GET("api/inscripciones/indicadores")
    suspend fun indicadoresInscripciones(): Response<IndicadoresInscripcionesDto>

    @GET("api/inscripciones/usuario/{usuarioId}")
    suspend fun misInscripciones(
        @Path("usuarioId") usuarioId: Long
    ): Response<List<Inscripcion>>

    @PUT("api/inscripciones/{id}/lecciones")
    suspend fun marcarLeccion(
        @Path("id") inscripcionId: Long,
        @Body cuerpo: ProgresoLeccionRequest
    ): Response<Inscripcion>

    @DELETE("api/inscripciones/{id}")
    suspend fun cancelar(
        @Path("id") inscripcionId: Long
    ): Response<Unit>

    // ---------- Preguntas al instructor ----------

    // Público: no necesita sesión
    @GET("api/cursos/{cursoId}/preguntas")
    suspend fun preguntasDelCurso(
        @Path("cursoId") cursoId: Int
    ): Response<List<Pregunta>>

    @POST("api/cursos/{cursoId}/preguntas")
    suspend fun preguntar(
        @Path("cursoId") cursoId: Int,
        @Body cuerpo: PreguntaRequest
    ): Response<Pregunta>

    @GET("api/preguntas/pendientes")
    suspend fun preguntasPendientes(): Response<List<Pregunta>>

    @PUT("api/preguntas/{id}/respuesta")
    suspend fun responderPregunta(
        @Path("id") preguntaId: Long,
        @Body cuerpo: RespuestaRequest
    ): Response<Pregunta>

    @DELETE("api/preguntas/{id}")
    suspend fun eliminarPregunta(
        @Path("id") preguntaId: Long
    ): Response<Unit>
}
