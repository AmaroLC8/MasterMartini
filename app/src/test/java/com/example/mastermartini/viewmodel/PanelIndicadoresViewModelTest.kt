package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.IndicadoresRepository
import com.example.mastermartini.model.Indicadores
import com.example.mastermartini.model.IndicadoresCursos
import com.example.mastermartini.model.IndicadoresSolicitudes
import com.example.mastermartini.model.ResumenIndicadores
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PanelIndicadoresViewModelTest : StringSpec({

    val repo = mockk<IndicadoresRepository>()
    val cursos = IndicadoresCursos(totalInscripciones = 9, cursosCompletados = 2, porCurso = emptyList(), preguntasSinResponder = 3)
    val solicitudes = IndicadoresSolicitudes(4, 2, 6, 5, emptyList())
    val todoBien = Indicadores(solicitudes = solicitudes, cursos = cursos)
    val sinNada = Indicadores(
        errorUsuarios = "Sin conexión al servidor",
        errorSolicitudes = "Sin conexión al servidor",
        errorCursos = "Sin conexión al servidor"
    )

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        clearMocks(repo)
        coEvery { repo.obtenerIndicadores() } returns todoBien
    }

    afterTest {
        Dispatchers.resetMain()
    }

    // El resumen que muestra la pantalla cuando el estado es Exito
    fun PanelIndicadoresViewModel.resumen(): ResumenIndicadores {
        val estado = uiState.value.estado
        estado.shouldBeInstanceOf<EstadoUi.Exito<ResumenIndicadores>>()
        return estado.datos
    }

    "al abrir parte en Cargando y luego muestra el resumen" {
        runTest {
            val vm = PanelIndicadoresViewModel(repo)
            vm.uiState.value.estado shouldBe EstadoUi.Cargando
            advanceUntilIdle()
            vm.resumen().cursos.shouldNotBeNull().tasaFinalizacion shouldBe 22
            vm.resumen().tarjetas.last().valor shouldBe "4"
        }
    }

    "si un servicio falla se muestran las otras secciones con su aviso" {
        runTest {
            coEvery { repo.obtenerIndicadores() } returns todoBien.copy(errorUsuarios = "El servicio de usuarios no está disponible")
            val vm = PanelIndicadoresViewModel(repo)
            advanceUntilIdle()
            vm.resumen().clientes.shouldBeNull()
            vm.resumen().errorClientes shouldBe "El servicio de usuarios no está disponible"
            vm.resumen().cotizaciones.shouldNotBeNull()
        }
    }

    "si no llega nada se muestra el error y Reintentar vuelve a pedir" {
        runTest {
            coEvery { repo.obtenerIndicadores() } returnsMany listOf(sinNada, todoBien)
            val vm = PanelIndicadoresViewModel(repo)
            advanceUntilIdle()
            vm.uiState.value.estado shouldBe EstadoUi.Error("Sin conexión al servidor")

            vm.cargar()
            vm.uiState.value.estado shouldBe EstadoUi.Cargando
            advanceUntilIdle()
            vm.resumen().cursos.shouldNotBeNull()
            coVerify(exactly = 2) { repo.obtenerIndicadores() }
        }
    }

    "si todos fallan sin mensaje se usa uno genérico" {
        runTest {
            coEvery { repo.obtenerIndicadores() } returns Indicadores()
            val vm = PanelIndicadoresViewModel(repo)
            advanceUntilIdle()
            vm.uiState.value.estado shouldBe EstadoUi.Error("No se pudieron cargar los indicadores")
        }
    }

    "Actualizar deja los datos a la vista mientras llegan los nuevos" {
        runTest {
            val nuevos = todoBien.copy(solicitudes = solicitudes.copy(nuevas = 7))
            coEvery { repo.obtenerIndicadores() } returnsMany listOf(todoBien, nuevos)
            val vm = PanelIndicadoresViewModel(repo)
            advanceUntilIdle()

            vm.actualizar()
            vm.uiState.value.actualizando.shouldBeTrue()
            vm.resumen().tarjetas.last().valor shouldBe "4"
            // Un segundo toque mientras actualiza se ignora
            vm.actualizar()
            advanceUntilIdle()

            vm.uiState.value.actualizando.shouldBeFalse()
            vm.resumen().tarjetas.last().valor shouldBe "7"
            coVerify(exactly = 2) { repo.obtenerIndicadores() }
        }
    }

    "Actualizar mientras carga no hace nada y desde un error carga de nuevo" {
        runTest {
            coEvery { repo.obtenerIndicadores() } returnsMany listOf(sinNada, todoBien)
            val vm = PanelIndicadoresViewModel(repo)
            vm.actualizar()
            advanceUntilIdle()
            coVerify(exactly = 1) { repo.obtenerIndicadores() }

            vm.actualizar()
            vm.uiState.value.estado shouldBe EstadoUi.Cargando
            vm.uiState.value.actualizando.shouldBeFalse()
            advanceUntilIdle()
            vm.resumen().cursos.shouldNotBeNull()
        }
    }

    "la Factory crea el ViewModel con su repositorio" {
        PanelIndicadoresViewModel.Factory
            .create(PanelIndicadoresViewModel::class.java, extrasConAplicacion(aplicacionDePrueba()))
            .shouldBeInstanceOf<PanelIndicadoresViewModel>()
    }
})
