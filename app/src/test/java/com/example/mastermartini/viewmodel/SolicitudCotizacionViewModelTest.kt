package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.MENSAJE_SIN_CONEXION
import com.example.mastermartini.data.ServidorException
import com.example.mastermartini.data.SolicitudRepository
import com.example.mastermartini.model.Solicitud
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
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
class SolicitudCotizacionViewModelTest : StringSpec({

    val repo = mockk<SolicitudRepository>()
    val almacenamiento = mockk<AlmacenamientoLocal>()
    val creada = Solicitud(id = 9, productoNombre = "Bravo Crem", cantidad = "5 litros", comuna = "Maipú")

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        clearMocks(repo, almacenamiento)
        every { almacenamiento.obtenerIdUsuario() } returns 1L
        every { almacenamiento.obtenerUbicacionEncuesta() } returns ""
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns Result.success(creada)
    }

    afterTest {
        Dispatchers.resetMain()
    }

    // Abre la hoja con un formulario válido listo para enviar
    fun SolicitudCotizacionViewModel.llenarFormulario() {
        abrir(productoId = 3, producto = "Bravo Crem", cantidad = "5 litros")
        onComunaChange("Maipú")
    }

    // ---------- Validaciones ----------

    "validarProducto exige el producto y respeta el largo máximo" {
        SolicitudCotizacionViewModel.validarProducto("  ") shouldBe "Escribe el producto que quieres cotizar"
        SolicitudCotizacionViewModel.validarProducto("x".repeat(Solicitud.MAX_PRODUCTO + 1)) shouldBe
            "El producto puede tener como máximo 255 caracteres"
        SolicitudCotizacionViewModel.validarProducto("Gran Master Hoja").shouldBeNull()
    }

    "validarCantidad exige la cantidad con al menos un número" {
        SolicitudCotizacionViewModel.validarCantidad("") shouldBe "Escribe la cantidad, por ejemplo 5 kg"
        SolicitudCotizacionViewModel.validarCantidad("muchos kilos") shouldBe
            "Incluye un número en la cantidad, por ejemplo 5 kg"
        SolicitudCotizacionViewModel.validarCantidad("5" + "k".repeat(Solicitud.MAX_CANTIDAD)) shouldBe
            "La cantidad puede tener como máximo 100 caracteres"
        SolicitudCotizacionViewModel.validarCantidad("5 kg").shouldBeNull()
        SolicitudCotizacionViewModel.validarCantidad("1 1/2 litros").shouldBeNull()
    }

    "validarComuna exige letras, mínimo 3 y largo máximo" {
        SolicitudCotizacionViewModel.validarComuna(" ") shouldBe "Escribe tu comuna"
        SolicitudCotizacionViewModel.validarComuna("Maipú 123") shouldBe "La comuna solo puede tener letras y espacios"
        SolicitudCotizacionViewModel.validarComuna("Ñu") shouldBe "La comuna debe tener al menos 3 letras"
        SolicitudCotizacionViewModel.validarComuna("a".repeat(Solicitud.MAX_COMUNA + 1)) shouldBe
            "La comuna puede tener como máximo 100 caracteres"
        SolicitudCotizacionViewModel.validarComuna("Ñuñoa").shouldBeNull()
        SolicitudCotizacionViewModel.validarComuna("Pedro Aguirre Cerda").shouldBeNull()
        SolicitudCotizacionViewModel.validarComuna("O'Higgins").shouldBeNull()
    }

    "validarComentario es opcional pero no puede pasar de 500 caracteres" {
        SolicitudCotizacionViewModel.validarComentario("").shouldBeNull()
        SolicitudCotizacionViewModel.validarComentario("x".repeat(Solicitud.MAX_COMENTARIO)).shouldBeNull()
        SolicitudCotizacionViewModel.validarComentario("x".repeat(Solicitud.MAX_COMENTARIO + 1)) shouldBe
            "El comentario puede tener como máximo 500 caracteres"
    }

    // ---------- Abrir, escribir y cerrar ----------

    "abrir muestra la hoja con el producto y la cantidad prellenados" {
        val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
        vm.uiState.value.visible.shouldBeFalse()

        vm.abrir(productoId = 3, producto = "Gran Master Hoja", cantidad = "1000 g")

        val estado = vm.uiState.value
        estado.visible.shouldBeTrue()
        estado.productoId shouldBe 3
        estado.producto shouldBe "Gran Master Hoja"
        estado.cantidad shouldBe "1000 g"
        estado.comuna shouldBe ""
    }

    "escribir en cada campo lo valida al tiro" {
        val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
        vm.abrir(productoId = null, producto = "Bravo Crem")
        vm.onProductoChange("")
        vm.onCantidadChange("mucho")
        vm.onComunaChange("12")
        vm.onComentarioChange("x".repeat(501))

        val estado = vm.uiState.value
        estado.errorProducto shouldBe "Escribe el producto que quieres cotizar"
        estado.errorCantidad shouldBe "Incluye un número en la cantidad, por ejemplo 5 kg"
        estado.errorComuna shouldBe "La comuna solo puede tener letras y espacios"
        estado.errorComentario shouldBe "El comentario puede tener como máximo 500 caracteres"
    }

    "cerrar oculta la hoja y al volver a abrir se conserva la comuna" {
        val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
        vm.llenarFormulario()
        vm.onComentarioChange("Para el lunes")
        vm.cerrar()
        vm.uiState.value.visible.shouldBeFalse()

        vm.abrir(productoId = 1, producto = "Gran Master Hoja")
        vm.uiState.value.comuna shouldBe "Maipú"
        vm.uiState.value.comentario shouldBe ""
    }

    // ---------- Enviar ----------

    "enviar con campos vacíos muestra los errores y no llama al servidor" {
        runTest {
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.abrir(productoId = null, producto = "")
            vm.enviar()
            advanceUntilIdle()

            val estado = vm.uiState.value
            estado.errorProducto.shouldNotBeNull()
            estado.errorCantidad.shouldNotBeNull()
            estado.errorComuna.shouldNotBeNull()
            estado.errorComentario.shouldBeNull()
            estado.visible.shouldBeTrue()
            coVerify(exactly = 0) { repo.crear(any(), any(), any(), any(), any()) }
        }
    }

    "enviar un formulario válido manda los datos limpios, cierra la hoja y avisa con el Snackbar" {
        runTest {
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.abrir(productoId = 3, producto = " Bravo Crem ", cantidad = " 5 litros ")
            vm.onComunaChange(" Maipú ")
            vm.onComentarioChange("   ")
            vm.enviar()
            vm.uiState.value.enviando.shouldBeTrue()
            advanceUntilIdle()

            coVerify { repo.crear(3, "Bravo Crem", "5 litros", "Maipú", null) }
            val estado = vm.uiState.value
            estado.visible.shouldBeFalse()
            estado.enviando.shouldBeFalse()
            estado.cantidad shouldBe ""
            estado.mensajeSnackbar shouldBe "Solicitud enviada. Un ejecutivo te contactará pronto"

            vm.snackbarMostrado()
            vm.uiState.value.mensajeSnackbar.shouldBeNull()
        }
    }

    "el comentario escrito se envía sin espacios de sobra" {
        runTest {
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.llenarFormulario()
            vm.onComentarioChange("  Entregar en la mañana ")
            vm.enviar()
            advanceUntilIdle()
            coVerify { repo.crear(3, "Bravo Crem", "5 litros", "Maipú", "Entregar en la mañana") }
        }
    }

    "sin sesión se avisa dentro de la hoja y no se llama al servidor" {
        runTest {
            every { almacenamiento.obtenerIdUsuario() } returns null
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.llenarFormulario()
            vm.enviar()
            advanceUntilIdle()
            vm.uiState.value.errorEnvio shouldBe "Debes iniciar sesión para pedir una cotización"
            coVerify(exactly = 0) { repo.crear(any(), any(), any(), any(), any()) }
        }
    }

    "si el servidor falla el error se muestra en la hoja y se puede volver a intentar" {
        runTest {
            coEvery { repo.crear(any(), any(), any(), any(), any()) } returns
                Result.failure(ServidorException(503, "El servicio de usuarios no está disponible"))
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.llenarFormulario()
            vm.enviar()
            advanceUntilIdle()

            val estado = vm.uiState.value
            estado.visible.shouldBeTrue()
            estado.enviando.shouldBeFalse()
            estado.errorEnvio shouldBe "El servicio de usuarios no está disponible"
            estado.comuna shouldBe "Maipú"

            // Al corregir un campo el aviso se borra
            vm.onComunaChange("Maipú centro")
            vm.uiState.value.errorEnvio.shouldBeNull()
        }
    }

    "si cierran la hoja mientras se envía, el error llega por el Snackbar" {
        runTest {
            coEvery { repo.crear(any(), any(), any(), any(), any()) } returns
                Result.failure(Exception(MENSAJE_SIN_CONEXION))
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.llenarFormulario()
            vm.enviar()
            vm.cerrar()
            advanceUntilIdle()

            vm.uiState.value.mensajeSnackbar shouldBe MENSAJE_SIN_CONEXION
            vm.uiState.value.errorEnvio.shouldBeNull()
        }
    }

    "tocar Enviar dos veces seguidas manda una sola solicitud" {
        runTest {
            val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
            vm.llenarFormulario()
            vm.enviar()
            vm.enviar()
            advanceUntilIdle()
            coVerify(exactly = 1) { repo.crear(any(), any(), any(), any(), any()) }
        }
    }

    "la Factory crea el ViewModel con su repositorio y el almacenamiento" {
        val vm = SolicitudCotizacionViewModel.Factory.create(
            SolicitudCotizacionViewModel::class.java,
            extrasConAplicacion(aplicacionDePrueba())
        )
        vm.uiState.value shouldBe SolicitudCotizacionUiState()
    }

    // ---------- Comuna prellenada desde la encuesta ----------

    "al abrir con la comuna vacía se prellena con la de la encuesta" {
        every { almacenamiento.obtenerUbicacionEncuesta() } returns "Maipú, Región Metropolitana"
        val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
        vm.abrir(productoId = 3, producto = "Bravo Crem")
        vm.uiState.value.comuna shouldBe "Maipú"
        vm.uiState.value.errorComuna.shouldBeNull()
    }

    "si el usuario ya escribió una comuna se conserva la suya" {
        every { almacenamiento.obtenerUbicacionEncuesta() } returns "Maipú, Región Metropolitana"
        val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
        vm.abrir(productoId = 3, producto = "Bravo Crem")
        vm.onComunaChange("Providencia")
        vm.cerrar()

        vm.abrir(productoId = 5, producto = "Chocolate Ariba")
        vm.uiState.value.comuna shouldBe "Providencia"
    }

    "si la encuesta tiene coordenadas o está vacía la comuna queda vacía" {
        every { almacenamiento.obtenerUbicacionEncuesta() } returns "Lat: -33.5107, Lon: -70.7578"
        val vm = SolicitudCotizacionViewModel(repo, almacenamiento)
        vm.abrir(productoId = 3, producto = "Bravo Crem")
        vm.uiState.value.comuna shouldBe ""
    }
})
