package com.example.mastermartini.data

import com.example.mastermartini.data.remote.InteraccionesApi
import com.example.mastermartini.data.remote.RetrofitClient
import com.example.mastermartini.data.remote.SolicitudApi
import com.example.mastermartini.data.remote.UsuarioApi
import com.example.mastermartini.data.remote.dto.IndicadorCursoDto
import com.example.mastermartini.data.remote.dto.IndicadoresInscripcionesDto
import com.example.mastermartini.data.remote.dto.IndicadoresSolicitudesDto
import com.example.mastermartini.data.remote.dto.IndicadoresUsuariosDto
import com.example.mastermartini.data.remote.dto.ProductoCotizadoDto
import com.example.mastermartini.model.IndicadorCurso
import com.example.mastermartini.model.IndicadoresCursos
import com.example.mastermartini.model.IndicadoresSolicitudes
import com.example.mastermartini.model.IndicadoresUsuarios
import com.example.mastermartini.model.ProductoCotizado
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import retrofit2.Response

// Los 3 endpoints de indicadores simulados con MockK
class IndicadoresRepositoryTest : StringSpec({

    val usuariosApi = mockk<UsuarioApi>()
    val solicitudApi = mockk<SolicitudApi>()
    val interaccionesApi = mockk<InteraccionesApi>()

    // Mismos ejemplos del README del backend
    val usuariosDto = IndicadoresUsuariosDto(
        totalClientes = 12, clientesNuevos30Dias = 3,
        clientesPorRubro = mapOf("Chocolatería" to 4, "Panadería" to 8),
        planesProActivos = 5, planesProPorVencer = 1,
        planesProPorMotivo = mapOf("COMPRAS" to 4, "PAGO" to 1)
    )
    val solicitudesDto = IndicadoresSolicitudesDto(
        porEstado = mapOf("NUEVA" to 4, "CONTACTADO" to 2, "CERRADA" to 6),
        ultimos30Dias = 5,
        productosMasCotizados = listOf(ProductoCotizadoDto("Gran Master Hoja", 3), ProductoCotizadoDto("Chocolate Ariba", 2))
    )
    val inscripcionesDto = IndicadoresInscripcionesDto(
        totalInscripciones = 9, cursosCompletados = 2,
        porCurso = listOf(
            IndicadorCursoDto(1, "Chocolatería desde cero: templado y bombones", 5, 2),
            IndicadorCursoDto(4, "Hojaldre y croissants de vitrina", 4, 0)
        ),
        preguntasSinResponder = 3
    )

    beforeTest {
        clearMocks(usuariosApi, solicitudApi, interaccionesApi)
        mockkObject(RetrofitClient)
        every { RetrofitClient.usuariosApi } returns usuariosApi
        every { RetrofitClient.solicitudApi } returns solicitudApi
        every { RetrofitClient.interaccionesApi } returns interaccionesApi
        coEvery { usuariosApi.indicadores() } returns Response.success(usuariosDto)
        coEvery { solicitudApi.indicadores() } returns Response.success(solicitudesDto)
        coEvery { interaccionesApi.indicadoresInscripciones() } returns Response.success(inscripcionesDto)
    }

    afterTest {
        unmockkObject(RetrofitClient)
    }

    "si los 3 responden se arma el modelo completo sin errores" {
        runTest {
            val indicadores = IndicadoresRepository().obtenerIndicadores()

            indicadores.usuarios shouldBe IndicadoresUsuarios(
                totalClientes = 12, clientesNuevos30Dias = 3,
                clientesPorRubro = mapOf("Chocolatería" to 4, "Panadería" to 8),
                planesProActivos = 5, planesProPorVencer = 1, planesProPorCompras = 4, planesProPagados = 1
            )
            indicadores.solicitudes shouldBe IndicadoresSolicitudes(
                nuevas = 4, contactadas = 2, cerradas = 6, ultimos30Dias = 5,
                productosMasCotizados = listOf(ProductoCotizado("Gran Master Hoja", 3), ProductoCotizado("Chocolate Ariba", 2))
            )
            indicadores.cursos shouldBe IndicadoresCursos(
                totalInscripciones = 9, cursosCompletados = 2,
                porCurso = listOf(
                    IndicadorCurso(1, "Chocolatería desde cero: templado y bombones", 5, 2),
                    IndicadorCurso(4, "Hojaldre y croissants de vitrina", 4, 0)
                ),
                preguntasSinResponder = 3
            )
            indicadores.errorUsuarios.shouldBeNull()
            indicadores.errorSolicitudes.shouldBeNull()
            indicadores.errorCursos.shouldBeNull()
            coVerify(exactly = 1) { usuariosApi.indicadores() }
            coVerify(exactly = 1) { solicitudApi.indicadores() }
            coVerify(exactly = 1) { interaccionesApi.indicadoresInscripciones() }
        }
    }

    "si uno falla las otras partes llegan igual y la que falló trae el mensaje del servidor" {
        runTest {
            coEvery { interaccionesApi.indicadoresInscripciones() } returns
                respuestaError(503, cuerpoError("El servicio de cursos no está disponible"))

            val indicadores = IndicadoresRepository().obtenerIndicadores()

            indicadores.usuarios.shouldNotBeNull()
            indicadores.solicitudes.shouldNotBeNull()
            indicadores.cursos.shouldBeNull()
            indicadores.errorCursos shouldBe "El servicio de cursos no está disponible"
            indicadores.todosFallaron shouldBe false
        }
    }

    "un 403 de usuarios deja solo esa sección con el aviso" {
        runTest {
            coEvery { usuariosApi.indicadores() } returns
                respuestaError(403, cuerpoError("No tienes permiso para realizar esta acción"))

            val indicadores = IndicadoresRepository().obtenerIndicadores()

            indicadores.usuarios.shouldBeNull()
            indicadores.errorUsuarios shouldBe "No tienes permiso para realizar esta acción"
            indicadores.solicitudes.shouldNotBeNull()
            indicadores.cursos.shouldNotBeNull()
        }
    }

    "sin internet fallan los 3 con el mensaje de sin conexión" {
        runTest {
            coEvery { usuariosApi.indicadores() } throws IOException("sin red")
            coEvery { solicitudApi.indicadores() } throws IOException("sin red")
            coEvery { interaccionesApi.indicadoresInscripciones() } throws IOException("sin red")

            val indicadores = IndicadoresRepository().obtenerIndicadores()

            indicadores.todosFallaron.shouldBeTrue()
            indicadores.errorUsuarios shouldBe MENSAJE_SIN_CONEXION
            indicadores.errorSolicitudes shouldBe MENSAJE_SIN_CONEXION
            indicadores.errorCursos shouldBe MENSAJE_SIN_CONEXION
        }
    }

    "una respuesta 200 sin cuerpo cuenta como falla de esa sección" {
        runTest {
            coEvery { solicitudApi.indicadores() } returns Response.success(null)
            val indicadores = IndicadoresRepository().obtenerIndicadores()
            indicadores.solicitudes.shouldBeNull()
            indicadores.errorSolicitudes.shouldNotBeNull()
        }
    }

    "campos que no llegan quedan en 0, vacíos o con el título Curso id" {
        runTest {
            coEvery { usuariosApi.indicadores() } returns Response.success(IndicadoresUsuariosDto())
            coEvery { solicitudApi.indicadores() } returns
                Response.success(IndicadoresSolicitudesDto(productosMasCotizados = listOf(ProductoCotizadoDto())))
            coEvery { interaccionesApi.indicadoresInscripciones() } returns
                Response.success(IndicadoresInscripcionesDto(porCurso = listOf(IndicadorCursoDto(cursoId = 7, titulo = " "), IndicadorCursoDto())))

            val indicadores = IndicadoresRepository().obtenerIndicadores()

            indicadores.usuarios shouldBe IndicadoresUsuarios(0, 0, emptyMap(), 0, 0, 0, 0)
            indicadores.solicitudes shouldBe IndicadoresSolicitudes(0, 0, 0, 0, listOf(ProductoCotizado("Sin nombre", 0)))
            indicadores.cursos shouldBe IndicadoresCursos(
                totalInscripciones = 0, cursosCompletados = 0,
                porCurso = listOf(IndicadorCurso(7, "Curso 7", 0, 0), IndicadorCurso(0, "Curso 0", 0, 0)),
                preguntasSinResponder = 0
            )
        }
    }

    "si la pantalla se cierra la cancelación no se convierte en error" {
        runTest {
            coEvery { usuariosApi.indicadores() } throws CancellationException("pantalla cerrada")
            shouldThrow<CancellationException> {
                IndicadoresRepository().obtenerIndicadores()
            }
        }
    }
})
