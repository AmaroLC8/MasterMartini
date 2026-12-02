package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario
import com.example.mastermartini.model.VigenciaPlanPro
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

// Prueba la pantalla "Beneficios del Plan Pro": precio, estado, sincronización y lista de beneficios
@OptIn(ExperimentalCoroutinesApi::class)
class PlanProViewModelTest : StringSpec({

    val app = aplicacionDePrueba()

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkConstructor(AlmacenamientoLocal::class, UsuarioRepositoryRemoto::class)
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns false
        every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns null
        every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns null
        // Fecha fija para el aviso de vencimiento
        mockkObject(VigenciaPlanPro)
        every { VigenciaPlanPro.hoyEnChile() } returns "2027-02-27"
        every { anyConstructed<AlmacenamientoLocal>().obtenerNombre() } returns "Carlos Mendoza"
        every { anyConstructed<AlmacenamientoLocal>().obtenerCorreo() } returns "cliente@example.com"
        every { anyConstructed<AlmacenamientoLocal>().guardarSesion(any()) } just Runs
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    "muestra el precio en pesos, datos del usuario y que no tiene Plan Pro" {
        val vm = PlanProViewModel(app)
        vm.uiState.value.precio shouldBe "$9.990"
        vm.uiState.value.tienePlanPro.shouldBeFalse()
        vm.uiState.value.nombreUsuario shouldBe "Carlos Mendoza"
        vm.uiState.value.correoUsuario shouldBe "cliente@example.com"
        vm.uiState.value.textoEstado shouldBe "No tienes Plan Pro"
        vm.uiState.value.avisoVencimiento.shouldBeNull()
    }

    "muestra las dos formas de tener el Plan Pro" {
        val vm = PlanProViewModel(app)
        TEXTO_INCLUIDO_POR_COMPRAS shouldBe "Incluido si compras insumos cada mes (pídeselo a tu ejecutivo)"
        vm.uiState.value.textoContratar shouldBe "O contrátalo por $9.990 al mes"
    }

    "con Plan Pro muestra hasta qué fecha está activo y el aviso si vence pronto" {
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns true
        every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns "2027-03-02"
        val vm = PlanProViewModel(app)
        vm.uiState.value.textoEstado shouldBe "Plan Pro activo hasta el 2 de marzo de 2027"
        vm.uiState.value.avisoVencimiento shouldBe "Vence en 3 días"

        every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns "2027-06-30"
        vm.cargar()
        vm.uiState.value.avisoVencimiento.shouldBeNull()
    }

    "lista los 3 beneficios del Plan Pro sin incluir certificado ni calculadora" {
        val vm = PlanProViewModel(app)
        vm.uiState.value.beneficios shouldHaveSize 3
        vm.uiState.value.beneficios.map { it.titulo } shouldBe listOf(
            "Cursos intermedios y avanzados",
            "Recetas exclusivas",
            "Respuesta prioritaria del instructor"
        )
        vm.uiState.value.beneficios.none { it.titulo.contains("Certificado") }.shouldBeTrue()
        vm.uiState.value.beneficios.none { it.titulo.contains("Calculadora") }.shouldBeTrue()
        TEXTO_CERTIFICADO_PARA_TODOS shouldBe "Certificado al completar cualquier curso: incluido para todos"
        TEXTO_CALCULADORA_PARA_TODOS shouldBe "Calculadora de rendimiento en recetas: incluida para todos"
    }

    "al volver a abrir la pantalla se lee otra vez el Plan Pro local" {
        val vm = PlanProViewModel(app)
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns true
        vm.cargar()
        vm.uiState.value.tienePlanPro.shouldBeTrue()
    }

    "al cargar con sesión iniciada sincroniza el Plan Pro desde el servidor" {
        runTest {
            val usuarioActualizado = Usuario(
                id = 5L,
                nombre = "Carlos Mendoza",
                rut = "11111111-1",
                correo = "cliente@example.com",
                rubro = "Panadería",
                telefono = "912345678",
                personasNegocio = "2 a 5 personas",
                rol = Rol.Cliente,
                planPro = true
            )
            every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns 5L
            coEvery { anyConstructed<UsuarioRepositoryRemoto>().obtenerPerfil(5L) } returns usuarioActualizado

            val vm = PlanProViewModel(app)
            every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returnsMany listOf(false, true)
            vm.cargar()
            advanceUntilIdle()

            verify { anyConstructed<AlmacenamientoLocal>().guardarSesion(usuarioActualizado) }
            vm.uiState.value.tienePlanPro.shouldBeTrue()
        }
    }

    "si falla la red al sincronizar el perfil mantiene el estado local sin error" {
        runTest {
            every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns 5L
            coEvery { anyConstructed<UsuarioRepositoryRemoto>().obtenerPerfil(5L) } throws RuntimeException("Sin red")

            val vm = PlanProViewModel(app)
            vm.cargar()
            advanceUntilIdle()

            vm.uiState.value.tienePlanPro.shouldBeFalse()
        }
    }
})
