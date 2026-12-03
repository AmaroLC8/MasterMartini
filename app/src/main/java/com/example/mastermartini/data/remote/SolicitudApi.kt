package com.example.mastermartini.data.remote

import com.example.mastermartini.data.remote.dto.CambioEstadoRequest
import com.example.mastermartini.data.remote.dto.IndicadoresSolicitudesDto
import com.example.mastermartini.data.remote.dto.SolicitudRequest
import com.example.mastermartini.model.Solicitud
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints Retrofit de solicitudes de cotización (microservicio de interacciones, vía gateway)
// Todas necesitan sesión: el token lo agrega el interceptor de RetrofitClient
interface SolicitudApi {

    @POST("api/solicitudes")
    suspend fun crear(
        @Body cuerpo: SolicitudRequest
    ): Response<Solicitud>

    // Solo las del usuario del token, la más nueva primero
    @GET("api/solicitudes/mias")
    suspend fun misSolicitudes(): Response<List<Solicitud>>

    // Solo Ventas y Administrador; si estado es null Retrofit no envía el parámetro
    @GET("api/solicitudes")
    suspend fun listar(
        @Query("estado") estado: String?
    ): Response<List<Solicitud>>

    // Totales por estado y productos más cotizados (solo Ventas y Administrador)
    @GET("api/solicitudes/indicadores")
    suspend fun indicadores(): Response<IndicadoresSolicitudesDto>

    @PUT("api/solicitudes/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") solicitudId: Long,
        @Body cuerpo: CambioEstadoRequest
    ): Response<Solicitud>
}
