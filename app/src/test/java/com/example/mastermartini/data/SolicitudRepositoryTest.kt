package com.example.mastermartini.data

import com.example.mastermartini.data.remote.RetrofitClient
import com.example.mastermartini.data.remote.SolicitudApi
import com.example.mastermartini.data.remote.dto.CambioEstadoRequest
import com.example.mastermartini.data.remote.dto.SolicitudRequest
import com.example.mastermartini.model.EstadoSolicitud
import com.example.mastermartini.model.Solicitud
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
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

// Endpoints de solicitudes de cotización (microservicio de interacciones) simulados con MockK
class SolicitudRepositoryTest : StringSpec({

    val api = mockk<SolicitudApi>()
    val nueva = Solicitud(
        id = 5, usuarioId = 1, clienteNombre = "Cliente de prueba", clienteCorreo = "cliente@example.com",
        clienteTelefono = "911111111", productoId = 3, productoNombre = "Bravo Crem",
        cantidad = "5 litros", comuna = "Providencia", estado = "NUEVA", fechaCreacion = "2026-12-01T09:00:00"
    )
    val contactada = nueva.copy(estado = "CONTACTADO", atendidaPor = "Vendedora de prueba")
    val sinConexion = MENSAJE_SIN_CONEXION

    beforeTest {
        clearMocks(api)
        mockkObject(RetrofitClient)
        every { RetrofitClient.solicitudApi } returns api
    }

    afterTest {
        unmockkObject(RetrofitClient)
    }

    // ---------- crear ----------

    "crear envía el body con los datos del formulario y devuelve la solicitud" {
        runTest {
            val cuerpo = SolicitudRequest(3, "Bravo Crem", "5 litros", "Providencia", null)
            coEvery { api.crear(cuerpo) } returns Response.success(nueva)
            val resultado = SolicitudRepository().crear(3, "Bravo Crem", "5 litros", "Providencia", null)
            resultado.getOrThrow() shouldBe nueva
        }
    }

    "crear con datos inválidos (400) devuelve el mensaje del campo" {
        runTest {
            coEvery { api.crear(any()) } returns
                respuestaError(400, """{"mensaje":"Datos inválidos","campos":{"comuna":"La comuna es obligatoria"}}""")
            val error = SolicitudRepository().crear(null, "Bravo Crem", "5 litros", "", null).exceptionOrNull()
            error.shouldBeInstanceOf<ServidorException>()
            error.codigo shouldBe 400
            error.mensajeServidor shouldBe "La comuna es obligatoria"
        }
    }

    "crear con respuesta exitosa sin cuerpo se trata como error" {
        runTest {
            coEvery { api.crear(any()) } returns Response.success(null)
            val error = SolicitudRepository().crear(null, "Bravo Crem", "5 litros", "Maipú", null).exceptionOrNull()
            error.shouldBeInstanceOf<ServidorException>()
            error.mensajeServidor.shouldBeNull()
        }
    }

    "crear sin conexión avisa que no hay servidor" {
        runTest {
            coEvery { api.crear(any()) } throws IOException("sin red")
            SolicitudRepository().crear(null, "Bravo Crem", "5 litros", "Maipú", null)
                .exceptionOrNull()!!.message shouldBe sinConexion
        }
    }

    // ---------- misSolicitudes ----------

    "misSolicitudes devuelve las solicitudes del usuario" {
        runTest {
            coEvery { api.misSolicitudes() } returns Response.success(listOf(contactada, nueva))
            SolicitudRepository().misSolicitudes().getOrThrow() shouldBe listOf(contactada, nueva)
        }
    }

    "misSolicitudes sin sesión (401) devuelve ServidorException" {
        runTest {
            coEvery { api.misSolicitudes() } returns
                respuestaError(401, cuerpoError("Sesión inválida o expirada, vuelve a iniciar sesión"))
            val error = SolicitudRepository().misSolicitudes().exceptionOrNull()
            error.shouldBeInstanceOf<ServidorException>()
            error.codigo shouldBe 401
        }
    }

    "misSolicitudes con respuesta exitosa sin cuerpo se trata como error" {
        runTest {
            coEvery { api.misSolicitudes() } returns Response.success(null)
            SolicitudRepository().misSolicitudes().exceptionOrNull().shouldBeInstanceOf<ServidorException>()
        }
    }

    "misSolicitudes sin conexión devuelve un fallo" {
        runTest {
            coEvery { api.misSolicitudes() } throws IOException("sin red")
            SolicitudRepository().misSolicitudes().exceptionOrNull()!!.message shouldBe sinConexion
        }
    }

    // ---------- listar ----------

    "listar sin filtro no envía el parámetro estado" {
        runTest {
            coEvery { api.listar(null) } returns Response.success(listOf(nueva, contactada))
            SolicitudRepository().listar(null).getOrThrow() shouldBe listOf(nueva, contactada)
            coVerify { api.listar(null) }
        }
    }

    "listar con filtro envía el código del estado" {
        runTest {
            coEvery { api.listar("CONTACTADO") } returns Response.success(listOf(contactada))
            SolicitudRepository().listar(EstadoSolicitud.CONTACTADO).getOrThrow() shouldBe listOf(contactada)
        }
    }

    "listar siendo cliente (403) devuelve el mensaje del servidor" {
        runTest {
            coEvery { api.listar(any()) } returns
                respuestaError(403, cuerpoError("No tienes permiso para realizar esta acción", "FORBIDDEN"))
            val error = SolicitudRepository().listar(null).exceptionOrNull()
            error.shouldBeInstanceOf<ServidorException>()
            error.codigo shouldBe 403
            error.mensajeServidor shouldBe "No tienes permiso para realizar esta acción"
        }
    }

    "listar con respuesta exitosa sin cuerpo se trata como error" {
        runTest {
            coEvery { api.listar(any()) } returns Response.success(null)
            SolicitudRepository().listar(null).exceptionOrNull().shouldBeInstanceOf<ServidorException>()
        }
    }

    "listar sin conexión devuelve un fallo" {
        runTest {
            coEvery { api.listar(any()) } throws IOException("sin red")
            SolicitudRepository().listar(EstadoSolicitud.NUEVA).exceptionOrNull()!!.message shouldBe sinConexion
        }
    }

    // ---------- cambiarEstado ----------

    "cambiarEstado envía el nuevo estado y devuelve la solicitud actualizada" {
        runTest {
            coEvery { api.cambiarEstado(5, CambioEstadoRequest(estado = "CONTACTADO")) } returns
                Response.success(contactada)
            val resultado = SolicitudRepository().cambiarEstado(5, EstadoSolicitud.CONTACTADO)
            resultado.getOrThrow().estadoSolicitud shouldBe EstadoSolicitud.CONTACTADO
        }
    }

    "cambiarEstado de una solicitud que no existe (404) devuelve ServidorException" {
        runTest {
            coEvery { api.cambiarEstado(any(), any()) } returns
                respuestaError(404, cuerpoError("Solicitud no encontrada", "NOT_FOUND"))
            val error = SolicitudRepository().cambiarEstado(99, EstadoSolicitud.CERRADA).exceptionOrNull()
            error.shouldBeInstanceOf<ServidorException>()
            error.codigo shouldBe 404
            error.mensajeServidor shouldBe "Solicitud no encontrada"
        }
    }

    "cambiarEstado con respuesta exitosa sin cuerpo se trata como error" {
        runTest {
            coEvery { api.cambiarEstado(any(), any()) } returns Response.success(null)
            SolicitudRepository().cambiarEstado(5, EstadoSolicitud.CERRADA)
                .exceptionOrNull().shouldBeInstanceOf<ServidorException>()
        }
    }

    "cambiarEstado sin conexión devuelve un fallo" {
        runTest {
            coEvery { api.cambiarEstado(any(), any()) } throws IOException("sin red")
            SolicitudRepository().cambiarEstado(5, EstadoSolicitud.CERRADA).exceptionOrNull()!!.message shouldBe sinConexion
        }
    }

    "si la corrutina se cancela, ninguna función lo trata como error de conexión" {
        runTest {
            coEvery { api.crear(any()) } throws CancellationException("pantalla cerrada")
            coEvery { api.misSolicitudes() } throws CancellationException("pantalla cerrada")
            coEvery { api.listar(any()) } throws CancellationException("pantalla cerrada")
            coEvery { api.cambiarEstado(any(), any()) } throws CancellationException("pantalla cerrada")
            shouldThrow<CancellationException> { SolicitudRepository().crear(null, "A", "1", "Maipú", null) }
            shouldThrow<CancellationException> { SolicitudRepository().misSolicitudes() }
            shouldThrow<CancellationException> { SolicitudRepository().listar(null) }
            shouldThrow<CancellationException> { SolicitudRepository().cambiarEstado(5, EstadoSolicitud.CERRADA) }
        }
    }
})
