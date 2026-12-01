package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.AlmacenamientoLocal
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockkConstructor
import io.mockk.unmockkAll

// Prueba la pantalla "Beneficios del Plan Pro": precio, estado y lista de beneficios
class PlanProViewModelTest : StringSpec({

    val app = aplicacionDePrueba()

    beforeTest {
        mockkConstructor(AlmacenamientoLocal::class)
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns false
    }

    afterTest {
        unmockkAll()
    }

    "muestra el precio en pesos y que no tiene Plan Pro" {
        val vm = PlanProViewModel(app)
        vm.uiState.value.precio shouldBe "$9.990"
        vm.uiState.value.tienePlanPro.shouldBeFalse()
    }

    "lista los 5 beneficios del Plan Pro sin incluir el certificado" {
        val vm = PlanProViewModel(app)
        vm.uiState.value.beneficios shouldHaveSize 5
        vm.uiState.value.beneficios.map { it.titulo } shouldBe listOf(
            "Cursos intermedios y avanzados",
            "Recetas exclusivas",
            "Respuesta prioritaria del instructor",
            "MasterClass exclusiva",
            "Calculadora de rendimiento"
        )
        vm.uiState.value.beneficios.none { it.titulo.contains("Certificado") }.shouldBeTrue()
        TEXTO_CERTIFICADO_PARA_TODOS shouldBe "Certificado al completar cualquier curso: incluido para todos"
    }

    "al volver a abrir la pantalla se lee otra vez el Plan Pro" {
        val vm = PlanProViewModel(app)
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns true
        vm.cargar()
        vm.uiState.value.tienePlanPro.shouldBeTrue()
    }
})
