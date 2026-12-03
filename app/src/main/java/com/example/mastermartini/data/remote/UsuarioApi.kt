package com.example.mastermartini.data.remote

import com.example.mastermartini.data.remote.dto.ActualizarPerfilRequest
import com.example.mastermartini.data.remote.dto.CambiarRolRequest
import com.example.mastermartini.data.remote.dto.EncuestaRequest
import com.example.mastermartini.data.remote.dto.IndicadoresUsuariosDto
import com.example.mastermartini.data.remote.dto.LoginRequest
import com.example.mastermartini.data.remote.dto.MensajeDto
import com.example.mastermartini.data.remote.dto.PlanProRequest
import com.example.mastermartini.data.remote.dto.RecuperarRequest
import com.example.mastermartini.data.remote.dto.RegistroRequest
import com.example.mastermartini.data.remote.dto.RestablecerRequest
import com.example.mastermartini.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints Retrofit del microservicio de usuarios (puerto 9091)
// El gateway saca el id del usuario desde el JWT, por eso ya no se envía X-Usuario-Id
interface UsuarioApi {

    @POST("api/usuarios/registro")
    suspend fun registrar(@Body cuerpo: RegistroRequest): UsuarioDto

    @POST("api/usuarios/login")
    suspend fun login(@Body cuerpo: LoginRequest): UsuarioDto

    @POST("api/usuarios/recuperar")
    suspend fun recuperar(@Body cuerpo: RecuperarRequest): MensajeDto

    @POST("api/usuarios/restablecer")
    suspend fun restablecer(@Body cuerpo: RestablecerRequest): MensajeDto

    // Solo Ventas y Administrador (403 el resto)
    @GET("api/usuarios/indicadores")
    suspend fun indicadores(): Response<IndicadoresUsuariosDto>

    @GET("api/usuarios/{id}")
    suspend fun obtenerPorId(
        @Path("id") id: Long
    ): UsuarioDto

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(
        @Path("id") id: Long,
        @Body cuerpo: ActualizarPerfilRequest
    ): UsuarioDto

    // Guarda las preferencias de la encuesta en el perfil del usuario
    @PUT("api/usuarios/{id}/encuesta")
    suspend fun guardarEncuesta(
        @Path("id") id: Long,
        @Body cuerpo: EncuestaRequest
    ): UsuarioDto

    @GET("api/usuarios")
    suspend fun listar(
        @Query("rol") rol: String?
    ): List<UsuarioDto>

    @PUT("api/usuarios/{id}/plan-pro")
    suspend fun cambiarPlanPro(
        @Path("id") id: Long,
        @Body cuerpo: PlanProRequest
    ): UsuarioDto

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(
        @Path("id") id: Long,
        @Body cuerpo: CambiarRolRequest
    ): UsuarioDto

    // Elimina la cuenta del dueño del token (un Administrador recibe 400)
    @DELETE("api/usuarios/yo")
    suspend fun eliminarMiCuenta(): Response<Unit>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(
        @Path("id") id: Long
    ): Response<Unit>
}
