package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.UsuarioException
import com.example.mastermartini.data.UsuarioRepository
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario
import com.example.mastermartini.model.VigenciaPlanPro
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
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GestionClientesViewModelTest : StringSpec({

    val repo = mockk<UsuarioRepository>()
    val almacenamiento = mockk<AlmacenamientoLocal>()
    val jose = usuarioDePrueba(1, nombre = "José Pérez", correo = "jose@panaderia.cl")
    // María tiene Plan Pro pagado que vence el 2 de marzo (3 días después de "hoy")
    val maria = usuarioDePrueba(5, nombre = "María Soto", correo = "maria@dulces.cl").copy(
        planPro = true, planProHasta = "2027-03-02", planProMotivo = "PAGO", planProActivadoPor = "Vendedora Ana"
    )

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        // Fecha fija para que los avisos de vencimiento no dependan del día en que se corre la prueba
        mockkObject(VigenciaPlanPro)
        every { VigenciaPlanPro.hoyEnChile() } returns "2027-02-27"
        clearMocks(repo, almacenamiento)
        every { almacenamiento.obtenerIdUsuario() } returns 3L
        coEvery { repo.listarUsuarios(Rol.Cliente) } returns listOf(jose, maria)
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkObject(VigenciaPlanPro)
    }

    // Devuelve los clientes que se ven en pantalla cuando el estado es Exito
    fun GestionClientesViewModel.clientesMostrados(): List<Usuario> {
        val estado = uiState.value.estado
        estado.shouldBeInstanceOf<EstadoUi.Exito<List<Usuario>>>()
        return estado.datos
    }

    "parte en Cargando y luego muestra solo clientes" {
        runTest {
            val vm = GestionClientesViewModel(repo, almacenamiento)
            vm.uiState.value.estado shouldBe EstadoUi.Cargando
            advanceUntilIdle()
            vm.clientesMostrados() shouldBe listOf(jose, maria)
            coVerify { repo.listarUsuarios(Rol.Cliente) }
        }
    }

    "sin sesión se muestra un error de acceso" {
        runTest {
            every { almacenamiento.obtenerIdUsuario() } returns null
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.uiState.value.estado shouldBe EstadoUi.Error("No tienes permiso para hacer esta acción.")
        }
    }

    "si el servidor falla se muestra su mensaje" {
        runTest {
            coEvery { repo.listarUsuarios(any()) } throws UsuarioException.ErrorServidor("Servicio en mantención")
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.uiState.value.estado shouldBe EstadoUi.Error("Servicio en mantención")
        }
    }

    // ---------- Búsqueda ----------

    "la búsqueda ignora tildes y mayúsculas" {
        runTest {
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.onBusquedaChange("JOSE")
            vm.clientesMostrados() shouldBe listOf(jose)
            vm.onBusquedaChange("maría")
            vm.clientesMostrados() shouldBe listOf(maria)
        }
    }

    "la búsqueda también encuentra por correo y vacía muestra todos" {
        runTest {
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.onBusquedaChange("dulces.cl")
            vm.clientesMostrados() shouldBe listOf(maria)
            vm.onBusquedaChange("zzz")
            vm.clientesMostrados().shouldBeEmpty()
            vm.onBusquedaChange("   ")
            vm.clientesMostrados() shouldBe listOf(jose, maria)
        }
    }

    "buscar mientras carga guarda el texto pero sigue en Cargando" {
        val vm = GestionClientesViewModel(repo, almacenamiento)
        vm.onBusquedaChange("jose")
        vm.uiState.value.busqueda shouldBe "jose"
        vm.uiState.value.estado shouldBe EstadoUi.Cargando
    }

    // ---------- Filtro "Por vencer" ----------

    "el filtro Por vencer muestra solo planes que vencen en 7 días o menos" {
        runTest {
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.uiState.value.hoy shouldBe "2027-02-27"

            vm.onPorVencerChange()
            vm.uiState.value.soloPorVencer shouldBe true
            vm.clientesMostrados() shouldBe listOf(maria)

            // Se combina con la búsqueda
            vm.onBusquedaChange("jose")
            vm.clientesMostrados().shouldBeEmpty()

            vm.onBusquedaChange("")
            vm.onPorVencerChange()
            vm.clientesMostrados() shouldBe listOf(jose, maria)
        }
    }

    "un plan con más de 7 días no aparece en Por vencer" {
        runTest {
            coEvery { repo.listarUsuarios(Rol.Cliente) } returns listOf(jose, maria.copy(planProHasta = "2027-06-30"))
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()
            vm.onPorVencerChange()
            vm.clientesMostrados().shouldBeEmpty()
        }
    }

    "cambiar el filtro Por vencer mientras carga sigue en Cargando" {
        val vm = GestionClientesViewModel(repo, almacenamiento)
        vm.onPorVencerChange()
        vm.uiState.value.soloPorVencer shouldBe true
        vm.uiState.value.estado shouldBe EstadoUi.Cargando
    }

    // ---------- Plan Pro ----------

    "activar el Plan Pro manda meses y motivo y avisa hasta qué fecha quedó" {
        runTest {
            coEvery { repo.cambiarPlanPro(1, true, 3, "COMPRAS") } returns
                jose.copy(planPro = true, planProHasta = "2027-05-27", planProMotivo = "COMPRAS")
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.activarPlanPro(jose, meses = 3, motivo = VigenciaPlanPro.MOTIVO_COMPRAS)
            vm.uiState.value.guardando shouldBe setOf(1L)
            // Mientras guarda, un segundo toque se ignora
            vm.activarPlanPro(jose, meses = 12, motivo = VigenciaPlanPro.MOTIVO_COMPRAS)
            advanceUntilIdle()

            vm.clientesMostrados().first().planProHasta shouldBe "2027-05-27"
            vm.uiState.value.guardando.shouldBeEmpty()
            vm.uiState.value.mensajeSnackbar shouldBe "Plan Pro activado para José Pérez hasta el 27 de mayo de 2027"
            coVerify(exactly = 1) { repo.cambiarPlanPro(any(), any(), any(), any()) }
        }
    }

    "si ya tiene Plan Pro el mensaje dice extendido" {
        runTest {
            coEvery { repo.cambiarPlanPro(5, true, 1, "PAGO") } returns maria.copy(planProHasta = "2027-04-02")
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.activarPlanPro(maria, meses = 1, motivo = VigenciaPlanPro.MOTIVO_PAGO)
            advanceUntilIdle()

            vm.uiState.value.mensajeSnackbar shouldBe "Plan Pro extendido para María Soto hasta el 2 de abril de 2027"
        }
    }

    "si el servidor no manda fecha el mensaje no la incluye" {
        runTest {
            coEvery { repo.cambiarPlanPro(1, true, 1, "COMPRAS") } returns jose.copy(planPro = true)
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.activarPlanPro(jose, meses = 1, motivo = VigenciaPlanPro.MOTIVO_COMPRAS)
            advanceUntilIdle()

            vm.uiState.value.mensajeSnackbar shouldBe "Plan Pro activado para José Pérez"
        }
    }

    "meses o motivo no válidos se rechazan sin llamar al servidor" {
        runTest {
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.activarPlanPro(jose, meses = 2, motivo = VigenciaPlanPro.MOTIVO_COMPRAS)
            vm.uiState.value.mensajeSnackbar shouldBe "Elige 1, 3 o 12 meses"

            vm.activarPlanPro(jose, meses = 1, motivo = "GRATIS")
            vm.uiState.value.mensajeSnackbar shouldBe "Elige el motivo del Plan Pro"

            vm.uiState.value.guardando.shouldBeEmpty()
            coVerify(exactly = 0) { repo.cambiarPlanPro(any(), any(), any(), any()) }
        }
    }

    "quitar el Plan Pro lo deja sin plan y lo avisa" {
        runTest {
            coEvery { repo.cambiarPlanPro(5, false) } returns
                maria.copy(planPro = false, planProHasta = null, planProMotivo = null, planProActivadoPor = null)
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.quitarPlanPro(maria)
            vm.uiState.value.guardando shouldBe setOf(5L)
            vm.quitarPlanPro(maria)
            advanceUntilIdle()

            vm.clientesMostrados().last().planPro shouldBe false
            vm.uiState.value.mensajeSnackbar shouldBe "Plan Pro quitado a María Soto"
            coVerify(exactly = 1) { repo.cambiarPlanPro(5, false, null, null) }
        }
    }

    "si el servidor rechaza el cambio el cliente queda como estaba y se muestra el error" {
        runTest {
            coEvery { repo.cambiarPlanPro(any(), any(), any(), any()) } throws UsuarioException.AccesoDenegado()
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.activarPlanPro(jose, meses = 1, motivo = VigenciaPlanPro.MOTIVO_COMPRAS)
            advanceUntilIdle()

            vm.clientesMostrados().first().planPro shouldBe false
            vm.uiState.value.guardando.shouldBeEmpty()
            vm.uiState.value.mensajeSnackbar shouldBe "No tienes permiso para hacer esta acción."
            vm.snackbarMostrado()
            vm.uiState.value.mensajeSnackbar.shouldBeNull()
        }
    }

    "si se pierde la sesión al quitar el Plan Pro no se llama al servidor" {
        runTest {
            // Hay sesión al cargar la lista, pero no al guardar
            every { almacenamiento.obtenerIdUsuario() } returnsMany listOf(3L, null)
            val vm = GestionClientesViewModel(repo, almacenamiento)
            advanceUntilIdle()

            vm.quitarPlanPro(maria)
            advanceUntilIdle()

            vm.clientesMostrados().last().planPro shouldBe true
            vm.uiState.value.mensajeSnackbar shouldBe "No tienes permiso para hacer esta acción."
            coVerify(exactly = 0) { repo.cambiarPlanPro(any(), any(), any(), any()) }
        }
    }

    "el precio del motivo Pagado viene formateado" {
        val vm = GestionClientesViewModel(repo, almacenamiento)
        vm.uiState.value.precioPlanPro shouldBe "$9.990"
    }

    "la Factory crea el ViewModel con sus dependencias" {
        GestionClientesViewModel.Factory
            .create(GestionClientesViewModel::class.java, extrasConAplicacion(aplicacionDePrueba()))
            .shouldBeInstanceOf<GestionClientesViewModel>()
    }

    "desde Indicadores se abre con el filtro Por vencer ya activado" {
        runTest {
            val vm = GestionClientesViewModel(repo, almacenamiento, soloPorVencerAlAbrir = true)
            vm.uiState.value.soloPorVencer shouldBe true
            advanceUntilIdle()
            // Solo María vence en 7 días o menos
            vm.clientesMostrados() shouldBe listOf(maria)
        }
    }

    "crearFactory pasa el filtro Por vencer al ViewModel" {
        val vm = GestionClientesViewModel.crearFactory(soloPorVencer = true)
            .create(GestionClientesViewModel::class.java, extrasConAplicacion(aplicacionDePrueba()))
        vm.uiState.value.soloPorVencer shouldBe true
    }
})
