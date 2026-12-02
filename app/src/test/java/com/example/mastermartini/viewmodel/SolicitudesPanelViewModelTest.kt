package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.MENSAJE_SIN_CONEXION
import com.example.mastermartini.data.ServidorException
import com.example.mastermartini.data.SolicitudRepository
import com.example.mastermartini.model.EstadoSolicitud
import com.example.mastermartini.model.Solicitud
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SolicitudesPanelViewModelTest : StringSpec({

    val repo = mockk<SolicitudRepository>()
    val almacenamiento = mockk<AlmacenamientoLocal>()
    val nueva = Solicitud(
        id = 1, clienteNombre = "Cliente Uno", productoNombre = "Bravo Crem",
        cantidad = "5 litros", comuna = "Maipú", estado = "NUEVA"
    )
    val contactada = Solicitud(
        id = 2, clienteNombre = "Cliente Dos", productoNombre = "Gran Master Hoja",
        cantidad = "10 kg", comuna = "Ñuñoa", estado = "CONTACTADO"
    )

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        clearMocks(repo, almacenamiento)
        every { almacenamiento.obtenerIdUsuario() } returns 3L
        coEvery { repo.listar(null) } returns Result.success(listOf(nueva, contactada))
        coEvery { repo.listar(EstadoSolicitud.NUEVA) } returns Result.success(listOf(nueva))
    }

    afterTest {
        Dispatchers.resetMain()
    }

    // Devuelve las solicitudes que se ven en pantalla cuando el estado es Exito
    fun SolicitudesPanelViewModel.solicitudesMostradas(): List<Solicitud> {
        val estado = uiState.value.estado
        estado.shouldBeInstanceOf<EstadoUi.Exito<List<Solicitud>>>()
        return estado.datos
    }

    // ---------- Cargar y filtrar ----------

    "parte en Cargando y luego muestra todas las solicitudes" {
        runTest {
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            vm.uiState.value.estado shouldBe EstadoUi.Cargando
            vm.uiState.value.filtro.shouldBeNull()
            advanceUntilIdle()
            vm.solicitudesMostradas() shouldBe listOf(nueva, contactada)
        }
    }

    "sin sesión se muestra un error y no se llama al servidor" {
        runTest {
            every { almacenamiento.obtenerIdUsuario() } returns null
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.uiState.value.estado shouldBe EstadoUi.Error("Debes iniciar sesión para ver las solicitudes")
            coVerify(exactly = 0) { repo.listar(any()) }
        }
    }

    "si el servidor falla se muestra su mensaje y Reintentar vuelve a pedir la lista" {
        runTest {
            coEvery { repo.listar(null) } returns
                Result.failure(ServidorException(403, "No tienes permiso para realizar esta acción"))
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.uiState.value.estado shouldBe EstadoUi.Error("No tienes permiso para realizar esta acción")

            coEvery { repo.listar(null) } returns Result.success(listOf(nueva))
            vm.cargar()
            advanceUntilIdle()
            vm.solicitudesMostradas() shouldBe listOf(nueva)
        }
    }

    "elegir un filtro pide al servidor solo ese estado" {
        runTest {
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.elegirFiltro(EstadoSolicitud.NUEVA)
            vm.uiState.value.filtro shouldBe EstadoSolicitud.NUEVA
            advanceUntilIdle()
            vm.solicitudesMostradas() shouldBe listOf(nueva)
            coVerify(exactly = 1) { repo.listar(EstadoSolicitud.NUEVA) }
        }
    }

    "elegir el mismo filtro otra vez no vuelve a pedir la lista" {
        runTest {
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.elegirFiltro(null)
            advanceUntilIdle()
            coVerify(exactly = 1) { repo.listar(null) }
        }
    }

    "un filtro sin resultados deja la lista vacía" {
        runTest {
            coEvery { repo.listar(EstadoSolicitud.CERRADA) } returns Result.success(emptyList())
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            vm.elegirFiltro(EstadoSolicitud.CERRADA)
            advanceUntilIdle()
            vm.solicitudesMostradas().shouldBeEmpty()
        }
    }

    // ---------- Cambiar estado ----------

    "cambiar el estado actualiza la tarjeta y avisa con el Snackbar" {
        runTest {
            val actualizada = nueva.copy(estado = "CONTACTADO", atendidaPor = "Vendedora")
            coEvery { repo.cambiarEstado(1, EstadoSolicitud.CONTACTADO) } returns Result.success(actualizada)
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.cambiarEstado(nueva, EstadoSolicitud.CONTACTADO)
            vm.uiState.value.actualizando shouldBe setOf(1L)
            advanceUntilIdle()

            vm.solicitudesMostradas() shouldBe listOf(actualizada, contactada)
            vm.uiState.value.actualizando.shouldBeEmpty()
            vm.uiState.value.mensajeSnackbar shouldBe "Estado cambiado a Contactado"

            vm.snackbarMostrado()
            vm.uiState.value.mensajeSnackbar.shouldBeNull()
        }
    }

    "con un filtro activo, la solicitud que cambia a otro estado sale de la lista" {
        runTest {
            coEvery { repo.cambiarEstado(1, EstadoSolicitud.CERRADA) } returns
                Result.success(nueva.copy(estado = "CERRADA"))
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            vm.elegirFiltro(EstadoSolicitud.NUEVA)
            advanceUntilIdle()

            vm.cambiarEstado(nueva, EstadoSolicitud.CERRADA)
            advanceUntilIdle()

            vm.solicitudesMostradas().shouldBeEmpty()
        }
    }

    "si falla el cambio de estado la lista queda igual y se muestra el error" {
        runTest {
            coEvery { repo.cambiarEstado(any(), any()) } returns Result.failure(Exception(MENSAJE_SIN_CONEXION))
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.cambiarEstado(nueva, EstadoSolicitud.CERRADA)
            advanceUntilIdle()

            vm.solicitudesMostradas() shouldBe listOf(nueva, contactada)
            vm.uiState.value.actualizando.shouldBeEmpty()
            vm.uiState.value.mensajeSnackbar shouldBe MENSAJE_SIN_CONEXION
        }
    }

    "cambiar al mismo estado o mientras se actualiza no llama al servidor otra vez" {
        runTest {
            coEvery { repo.cambiarEstado(any(), any()) } returns Result.success(nueva.copy(estado = "CERRADA"))
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.cambiarEstado(nueva, EstadoSolicitud.NUEVA)
            vm.cambiarEstado(nueva, EstadoSolicitud.CERRADA)
            vm.cambiarEstado(nueva, EstadoSolicitud.CONTACTADO)
            advanceUntilIdle()

            coVerify(exactly = 1) { repo.cambiarEstado(any(), any()) }
        }
    }

    "si la lista aún no carga, el cambio de estado no la toca" {
        runTest {
            coEvery { repo.listar(null) } returns Result.failure(Exception(MENSAJE_SIN_CONEXION))
            coEvery { repo.cambiarEstado(any(), any()) } returns Result.success(nueva.copy(estado = "CERRADA"))
            val vm = SolicitudesPanelViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.cambiarEstado(nueva, EstadoSolicitud.CERRADA)
            advanceUntilIdle()

            vm.uiState.value.estado shouldBe EstadoUi.Error(MENSAJE_SIN_CONEXION)
        }
    }

    "la Factory crea el ViewModel con sus dependencias" {
        SolicitudesPanelViewModel.Factory
            .create(SolicitudesPanelViewModel::class.java, extrasConAplicacion(aplicacionDePrueba()))
            .shouldBeInstanceOf<SolicitudesPanelViewModel>()
    }
})
