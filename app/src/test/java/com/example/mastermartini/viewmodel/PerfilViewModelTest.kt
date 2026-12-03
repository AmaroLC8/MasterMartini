package com.example.mastermartini.viewmodel

import android.graphics.Bitmap
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CatalogoCache
import com.example.mastermartini.data.ClimaRepository
import com.example.mastermartini.data.FotoRepository
import com.example.mastermartini.data.MENSAJE_SIN_CONEXION
import com.example.mastermartini.data.SolicitudRepository
import com.example.mastermartini.data.UsuarioException
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.data.local.FavoritoDao
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.recetasDePrueba
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Solicitud
import com.example.mastermartini.model.VigenciaPlanPro
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldBeNull
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest : StringSpec({

    val app = aplicacionDePrueba()
    val favoritoDao = mockk<FavoritoDao>()
    val baseDeDatos = mockk<MasterMartiniDatabase>()

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        // Cada prueba parte sin llamadas registradas en el DAO de favoritos
        clearMocks(favoritoDao, baseDeDatos)
        // Room se reemplaza: getInstance devuelve una base de datos de mentira
        mockkObject(MasterMartiniDatabase.Companion)
        every { MasterMartiniDatabase.getInstance(any()) } returns baseDeDatos
        every { baseDeDatos.favoritoDao() } returns favoritoDao
        every { favoritoDao.contarFavoritos() } returns flowOf(3)

        mockkConstructor(
            AlmacenamientoLocal::class, FotoRepository::class, ClimaRepository::class, SolicitudRepository::class,
            UsuarioRepositoryRemoto::class
        )
        coEvery { anyConstructed<FotoRepository>().obtenerFoto() } returns null
        every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns 1L
        coEvery { anyConstructed<SolicitudRepository>().misSolicitudes() } returns Result.success(emptyList())
        coEvery { anyConstructed<ClimaRepository>().obtenerTemperaturaActual(any(), any()) } returns null
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    "al abrir se cuenta la cantidad de favoritos guardados en Room" {
        runTest {
            val vm = PerfilViewModel(app)
            advanceUntilIdle()
            vm.uiState.value.totalFavoritos shouldBe 3
        }
    }

    "sin datos del clima no se muestra la recomendación del taller" {
        runTest {
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            advanceUntilIdle()
            vm.uiState.value.condicionesTaller shouldBe ""
        }
    }

    "la recomendación del taller cambia según la temperatura" {
        runTest {
            val casos = listOf(
                30.4 to "Condiciones del taller hoy en Maipú: 30 °C — Mantén las cremas refrigeradas antes de batir",
                12.0 to "Condiciones del taller hoy en Maipú: 12 °C — Ideal para templado de chocolate y laminado",
                20.0 to "Condiciones del taller hoy en Maipú: 20 °C — Ideal para templado de chocolate"
            )
            every { anyConstructed<AlmacenamientoLocal>().obtenerCoordenadasEncuesta() } returns Pair(-33.5107, -70.7578)
            every { anyConstructed<AlmacenamientoLocal>().obtenerUbicacionEncuesta() } returns "Maipú, Región Metropolitana"
            for ((temperatura, texto) in casos) {
                coEvery { anyConstructed<ClimaRepository>().obtenerTemperaturaActual(any(), any()) } returns temperatura
                val vm = PerfilViewModel(app)
                vm.cargarPerfil()
                advanceUntilIdle()
                vm.uiState.value.condicionesTaller shouldBe texto
            }
        }
    }

    "cargarPerfil junta la sesión, la encuesta, el rol y la foto" {
        runTest {
            val foto = mockk<Bitmap>()
            every { anyConstructed<AlmacenamientoLocal>().obtenerNombre() } returns "Ana"
            every { anyConstructed<AlmacenamientoLocal>().obtenerCorreo() } returns "ana@example.com"
            every { anyConstructed<AlmacenamientoLocal>().obtenerPersonasNegocio() } returns "2 a 5 personas"
            every { anyConstructed<AlmacenamientoLocal>().obtenerInteresesEncuesta() } returns
                setOf("Pastelería Fina", "Chocolatería y Coberturas")
            every { anyConstructed<AlmacenamientoLocal>().existeEncuesta() } returns true
            every { anyConstructed<AlmacenamientoLocal>().obtenerRol() } returns Rol.Ventas
            every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns true
            every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns "2099-03-02"
            coEvery { anyConstructed<FotoRepository>().obtenerFoto() } returns foto
            val vm = PerfilViewModel(app)

            vm.cargarPerfil()
            advanceUntilIdle()

            val estado = vm.uiState.value
            estado.nombre shouldBe "Ana"
            estado.correo shouldBe "ana@example.com"
            estado.personasNegocio shouldBe "2 a 5 personas"
            estado.intereses shouldBe listOf("Chocolatería y Coberturas", "Pastelería Fina")
            estado.respondioEncuesta.shouldBeTrue()
            estado.rol shouldBe "Ventas"
            estado.planPro.shouldBeTrue()
            estado.textoPlanPro shouldBe "Plan Pro activo hasta el 2 de marzo de 2099"
            // Falta mucho para el vencimiento: no hay aviso
            estado.avisoVencimiento.shouldBeNull()
            estado.opcionesPanel.map { it.ruta } shouldBe listOf("panel/indicadores", "panel/clientes", "panel/solicitudes")
            estado.foto shouldBe foto
        }
    }

    "si el Plan Pro vence en 7 días o menos se muestra el aviso" {
        mockkObject(VigenciaPlanPro)
        every { VigenciaPlanPro.hoyEnChile() } returns "2027-02-27"
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns true
        every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns "2027-03-02"
        val vm = PerfilViewModel(app)

        vm.cargarPerfil()
        vm.uiState.value.avisoVencimiento shouldBe "Vence en 3 días"

        every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns "2027-02-27"
        vm.cargarPerfil()
        vm.uiState.value.avisoVencimiento shouldBe "Vence hoy"
    }

    "sin Plan Pro no hay aviso aunque quede una fecha guardada" {
        mockkObject(VigenciaPlanPro)
        every { VigenciaPlanPro.hoyEnChile() } returns "2027-02-27"
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns false
        every { anyConstructed<AlmacenamientoLocal>().obtenerPlanProHasta() } returns "2027-03-02"
        val vm = PerfilViewModel(app)

        vm.cargarPerfil()
        vm.uiState.value.planPro shouldBe false
        vm.uiState.value.avisoVencimiento.shouldBeNull()
    }

    "si no indicó cuántas personas trabajan se muestra No indicado" {
        every { anyConstructed<AlmacenamientoLocal>().obtenerPersonasNegocio() } returns "Prefiero no decirlo"
        val vm = PerfilViewModel(app)
        vm.cargarPerfil()
        vm.uiState.value.personasNegocio shouldBe "No indicado"

        every { anyConstructed<AlmacenamientoLocal>().obtenerPersonasNegocio() } returns ""
        vm.cargarPerfil()
        vm.uiState.value.personasNegocio shouldBe "No indicado"
    }

    "cargarPerfil trae las solicitudes de cotización del usuario" {
        runTest {
            val solicitudes = listOf(
                Solicitud(id = 1, productoNombre = "Bravo Crem", cantidad = "5 litros", comuna = "Maipú", estado = "NUEVA"),
                Solicitud(id = 2, productoNombre = "Gran Master Hoja", cantidad = "10 kg", comuna = "Ñuñoa", estado = "CONTACTADO")
            )
            coEvery { anyConstructed<SolicitudRepository>().misSolicitudes() } returns Result.success(solicitudes)
            val vm = PerfilViewModel(app)
            vm.uiState.value.misSolicitudes shouldBe EstadoUi.Cargando

            vm.cargarPerfil()
            advanceUntilIdle()

            vm.uiState.value.misSolicitudes shouldBe EstadoUi.Exito(solicitudes)
        }
    }

    "si fallan las solicitudes se muestra el error y Reintentar las vuelve a pedir" {
        runTest {
            coEvery { anyConstructed<SolicitudRepository>().misSolicitudes() } returns
                Result.failure(Exception(MENSAJE_SIN_CONEXION))
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            advanceUntilIdle()
            vm.uiState.value.misSolicitudes shouldBe EstadoUi.Error(MENSAJE_SIN_CONEXION)

            coEvery { anyConstructed<SolicitudRepository>().misSolicitudes() } returns Result.success(emptyList())
            vm.cargarMisSolicitudes()
            advanceUntilIdle()
            vm.uiState.value.misSolicitudes shouldBe EstadoUi.Exito(emptyList())
        }
    }

    "sin sesión Mis solicitudes queda vacía y no se llama al servidor" {
        runTest {
            every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns null
            val vm = PerfilViewModel(app)
            vm.cargarMisSolicitudes()
            advanceUntilIdle()
            vm.uiState.value.misSolicitudes shouldBe EstadoUi.Exito(emptyList())
            coVerify(exactly = 0) { anyConstructed<SolicitudRepository>().misSolicitudes() }
        }
    }

    "cerrarSesion borra la sesión guardada y las recetas en memoria" {
        every { anyConstructed<AlmacenamientoLocal>().cerrarSesion() } just Runs
        CatalogoCache.recetas = recetasDePrueba
        val vm = PerfilViewModel(app)
        vm.cerrarSesion()
        verify { anyConstructed<AlmacenamientoLocal>().cerrarSesion() }
        CatalogoCache.recetas.shouldBeNull()
    }

    // ---------- Eliminar mi cuenta ----------

    // Perfil de un Cliente con el diálogo de eliminar abierto y ELIMINAR escrito
    fun dialogoListoParaEliminar(): PerfilViewModel {
        every { anyConstructed<AlmacenamientoLocal>().obtenerRol() } returns Rol.Cliente
        val vm = PerfilViewModel(app)
        vm.cargarPerfil()
        vm.abrirDialogoEliminar()
        vm.onTextoConfirmacionChange("ELIMINAR")
        return vm
    }

    "el Administrador no ve Eliminar mi cuenta ni puede abrir el diálogo" {
        runTest {
            every { anyConstructed<AlmacenamientoLocal>().obtenerRol() } returns Rol.Administrador
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            vm.uiState.value.puedeEliminarCuenta.shouldBeFalse()

            vm.abrirDialogoEliminar()
            vm.uiState.value.mostrarDialogoEliminar.shouldBeFalse()
            vm.onTextoConfirmacionChange("ELIMINAR")
            vm.eliminarCuenta()
            advanceUntilIdle()
            coVerify(exactly = 0) { anyConstructed<UsuarioRepositoryRemoto>().eliminarMiCuenta() }
        }
    }

    "un Cliente o un Vendedor sí pueden eliminar su cuenta" {
        for (rol in listOf(Rol.Cliente, Rol.Ventas, Rol.Instructor)) {
            every { anyConstructed<AlmacenamientoLocal>().obtenerRol() } returns rol
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            vm.uiState.value.puedeEliminarCuenta.shouldBeTrue()
        }
    }

    "el diálogo se abre vacío y se cierra" {
        val vm = dialogoListoParaEliminar()
        vm.cerrarDialogoEliminar()
        vm.uiState.value.mostrarDialogoEliminar.shouldBeFalse()
        vm.uiState.value.textoConfirmacion shouldBe ""

        vm.abrirDialogoEliminar()
        vm.uiState.value.mostrarDialogoEliminar.shouldBeTrue()
        vm.uiState.value.textoConfirmacion shouldBe ""
    }

    "para confirmar hay que escribir ELIMINAR" {
        runTest {
            val vm = dialogoListoParaEliminar()
            vm.uiState.value.confirmacionValida.shouldBeTrue()
            // Se aceptan minúsculas y espacios al inicio o al final
            vm.onTextoConfirmacionChange(" eliminar ")
            vm.uiState.value.confirmacionValida.shouldBeTrue()

            vm.onTextoConfirmacionChange("BORRAR")
            vm.uiState.value.confirmacionValida.shouldBeFalse()
            vm.eliminarCuenta()
            advanceUntilIdle()

            vm.uiState.value.errorEliminar shouldBe "Escribe ELIMINAR para confirmar"
            coVerify(exactly = 0) { anyConstructed<UsuarioRepositoryRemoto>().eliminarMiCuenta() }
            // Al escribir de nuevo se borra el error
            vm.onTextoConfirmacionChange("ELIMINA")
            vm.uiState.value.errorEliminar.shouldBeNull()
        }
    }

    "si el servidor responde 204 se borra todo lo del celular y se avisa a la pantalla" {
        runTest {
            coEvery { anyConstructed<UsuarioRepositoryRemoto>().eliminarMiCuenta() } just Runs
            every { anyConstructed<AlmacenamientoLocal>().borrarTodo() } just Runs
            coEvery { anyConstructed<FotoRepository>().borrarFoto() } just Runs
            coEvery { favoritoDao.borrarTodos() } just Runs
            CatalogoCache.recetas = recetasDePrueba
            val vm = dialogoListoParaEliminar()

            vm.eliminarCuenta()
            // Indicador mientras el servidor responde; un segundo toque se ignora
            vm.uiState.value.eliminandoCuenta.shouldBeTrue()
            vm.eliminarCuenta()
            vm.cerrarDialogoEliminar()
            vm.uiState.value.mostrarDialogoEliminar.shouldBeTrue()
            advanceUntilIdle()

            coVerify(exactly = 1) { anyConstructed<UsuarioRepositoryRemoto>().eliminarMiCuenta() }
            verify { anyConstructed<AlmacenamientoLocal>().borrarTodo() }
            coVerify { anyConstructed<FotoRepository>().borrarFoto() }
            coVerify { favoritoDao.borrarTodos() }
            CatalogoCache.recetas.shouldBeNull()
            vm.uiState.value.eliminandoCuenta.shouldBeFalse()
            vm.uiState.value.mostrarDialogoEliminar.shouldBeFalse()
            vm.uiState.value.cuentaEliminada.shouldBeTrue()
        }
    }

    "si el servidor responde 503 se muestra su mensaje y no se borra nada del celular" {
        runTest {
            val mensaje = "No pudimos eliminar tu cuenta ahora, inténtalo más tarde"
            coEvery { anyConstructed<UsuarioRepositoryRemoto>().eliminarMiCuenta() } throws
                UsuarioException.ErrorServidor(mensaje)
            val vm = dialogoListoParaEliminar()

            vm.eliminarCuenta()
            advanceUntilIdle()

            vm.uiState.value.errorEliminar shouldBe mensaje
            vm.uiState.value.eliminandoCuenta.shouldBeFalse()
            vm.uiState.value.mostrarDialogoEliminar.shouldBeTrue()
            vm.uiState.value.cuentaEliminada.shouldBeFalse()
            verify(exactly = 0) { anyConstructed<AlmacenamientoLocal>().borrarTodo() }
            coVerify(exactly = 0) { favoritoDao.borrarTodos() }
        }
    }

    "si falla borrar algo del celular igual se vuelve al login" {
        runTest {
            coEvery { anyConstructed<UsuarioRepositoryRemoto>().eliminarMiCuenta() } just Runs
            every { anyConstructed<AlmacenamientoLocal>().borrarTodo() } just Runs
            coEvery { anyConstructed<FotoRepository>().borrarFoto() } just Runs
            coEvery { favoritoDao.borrarTodos() } throws IllegalStateException("Room cerrado")
            val vm = dialogoListoParaEliminar()

            vm.eliminarCuenta()
            advanceUntilIdle()

            vm.uiState.value.cuentaEliminada.shouldBeTrue()
        }
    }

    // ---------- Clima según la ubicación del taller ----------

    "con coordenadas en la encuesta se pide el clima del taller y se muestra su comuna" {
        runTest {
            every { anyConstructed<AlmacenamientoLocal>().obtenerCoordenadasEncuesta() } returns Pair(-33.5107, -70.7578)
            every { anyConstructed<AlmacenamientoLocal>().obtenerUbicacionEncuesta() } returns "Maipú, Región Metropolitana"
            coEvery { anyConstructed<ClimaRepository>().obtenerTemperaturaActual(-33.5107, -70.7578) } returns 18.0
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            advanceUntilIdle()

            vm.uiState.value.condicionesTaller shouldBe
                "Condiciones del taller hoy en Maipú: 18 °C — Ideal para templado de chocolate"
            coVerify { anyConstructed<ClimaRepository>().obtenerTemperaturaActual(-33.5107, -70.7578) }
        }
    }

    "sin coordenadas se usa Santiago e invita a responder la encuesta con la ubicación" {
        runTest {
            every { anyConstructed<AlmacenamientoLocal>().obtenerCoordenadasEncuesta() } returns null
            every { anyConstructed<AlmacenamientoLocal>().obtenerUbicacionEncuesta() } returns ""
            coEvery { anyConstructed<ClimaRepository>().obtenerTemperaturaActual(any(), any()) } returns 22.0
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            advanceUntilIdle()

            vm.uiState.value.condicionesTaller shouldBe
                "Condiciones del taller hoy en Santiago (responde la encuesta con tu ubicación para ver el clima de tu taller): " +
                "22 °C — Ideal para templado de chocolate"
            coVerify {
                anyConstructed<ClimaRepository>().obtenerTemperaturaActual(
                    ClimaRepository.LATITUD_SANTIAGO, ClimaRepository.LONGITUD_SANTIAGO
                )
            }
        }
    }

    "con coordenadas pero sin nombre del lugar se dice tu ubicación" {
        runTest {
            every { anyConstructed<AlmacenamientoLocal>().obtenerCoordenadasEncuesta() } returns Pair(-33.5107, -70.7578)
            every { anyConstructed<AlmacenamientoLocal>().obtenerUbicacionEncuesta() } returns "Lat: -33.5107, Lon: -70.7578"
            coEvery { anyConstructed<ClimaRepository>().obtenerTemperaturaActual(any(), any()) } returns 10.0
            val vm = PerfilViewModel(app)
            vm.cargarPerfil()
            advanceUntilIdle()

            vm.uiState.value.condicionesTaller shouldBe
                "Condiciones del taller hoy en tu ubicación: 10 °C — Ideal para templado de chocolate y laminado"
        }
    }
})
