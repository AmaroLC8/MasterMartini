package com.example.mastermartini.viewmodel

import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CapacitacionRepository
import com.example.mastermartini.data.CursoRepository
import com.example.mastermartini.data.InscripcionRepository
import com.example.mastermartini.data.ServidorException
import com.example.mastermartini.data.UsuarioException
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.data.cursoGratisDePrueba
import com.example.mastermartini.data.local.FavoritoDao
import com.example.mastermartini.data.local.FavoritoEntity
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.recetasDePrueba
import com.example.mastermartini.model.Inscripcion
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest : StringSpec({

    val app = aplicacionDePrueba()
    val favoritoDao = mockk<FavoritoDao>(relaxed = true)
    val baseDeDatos = mockk<MasterMartiniDatabase>()

    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        clearMocks(favoritoDao)
        mockkObject(MasterMartiniDatabase.Companion)
        every { MasterMartiniDatabase.getInstance(any()) } returns baseDeDatos
        every { baseDeDatos.favoritoDao() } returns favoritoDao
        every { favoritoDao.obtenerIdsFavoritos() } returns flowOf(listOf(2))
        every { favoritoDao.contarFavoritos() } returns flowOf(1)
        mockkConstructor(
            CursoRepository::class, UsuarioRepositoryRemoto::class, AlmacenamientoLocal::class,
            CapacitacionRepository::class, InscripcionRepository::class
        )
        every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns false
        every { anyConstructed<AlmacenamientoLocal>().obtenerRol() } returns Rol.Cliente
        every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns null
        every { anyConstructed<AlmacenamientoLocal>().guardarSesion(any()) } just Runs
        coEvery { anyConstructed<CursoRepository>().obtenerRecetas(any()) } returns Result.success(recetasDePrueba)
        // Por defecto no respondió la encuesta y el perfil no llega (no se usa la red real)
        every { anyConstructed<AlmacenamientoLocal>().existeEncuesta() } returns false
        coEvery { anyConstructed<UsuarioRepositoryRemoto>().obtenerPerfil(any()) } throws UsuarioException.SinConexion()
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    "al abrir parte en Cargando y luego muestra las recetas del servidor" {
        runTest {
            val vm = HomeViewModel(app)
            vm.cursos.value shouldBe EstadoUi.Cargando
            advanceUntilIdle()
            vm.cursos.value shouldBe EstadoUi.Exito(recetasDePrueba)
            coVerify(exactly = 1) { anyConstructed<CursoRepository>().obtenerRecetas(false) }
        }
    }

    "si el servidor no responde se muestra el error y Reintentar fuerza la recarga" {
        runTest {
            coEvery { anyConstructed<CursoRepository>().obtenerRecetas(false) } returns
                Result.failure(ServidorException(503, "Servicio en mantención"))
            val vm = HomeViewModel(app)
            advanceUntilIdle()
            vm.cursos.value shouldBe EstadoUi.Error("Servicio en mantención")

            vm.reintentar()
            vm.cursos.value shouldBe EstadoUi.Cargando
            advanceUntilIdle()
            vm.cursos.value shouldBe EstadoUi.Exito(recetasDePrueba)
            coVerify(exactly = 1) { anyConstructed<CursoRepository>().obtenerRecetas(true) }
        }
    }

    "los favoritos y su total se leen desde Room mientras la pantalla los observa" {
        runTest {
            val vm = HomeViewModel(app)
            // stateIn(WhileSubscribed) solo lee Room si alguien está mirando, como la pantalla
            backgroundScope.launch { vm.favoritos.collect {} }
            backgroundScope.launch { vm.totalFavoritos.collect {} }
            advanceUntilIdle()
            vm.favoritos.value shouldBe listOf(2)
            vm.totalFavoritos.value shouldBe 1
        }
    }

    "el corazón quita una receta favorita y agrega una que no lo es" {
        runTest {
            val vm = HomeViewModel(app)
            backgroundScope.launch { vm.favoritos.collect {} }
            advanceUntilIdle()

            vm.alternarFavorito(2)
            vm.alternarFavorito(5)
            advanceUntilIdle()

            coVerify { favoritoDao.quitar(2) }
            coVerify { favoritoDao.agregar(FavoritoEntity(cursoId = 5)) }
        }
    }

    // ---------- Sincronización de perfil ----------

    "sin sesión iniciada sincronizarPerfil no llama al servidor" {
        runTest {
            val vm = HomeViewModel(app)
            vm.sincronizarPerfil()
            advanceUntilIdle()

            coVerify(exactly = 0) { anyConstructed<UsuarioRepositoryRemoto>().obtenerPerfil(any()) }
        }
    }

    "si Ventas activa el Plan Pro en el servidor, sincronizarPerfil actualiza sesión y recarga recetas" {
        runTest {
            val usuarioPro = Usuario(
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
            every { anyConstructed<AlmacenamientoLocal>().tienePlanPro() } returns false
            coEvery { anyConstructed<UsuarioRepositoryRemoto>().obtenerPerfil(5L) } returns usuarioPro
            val vm = HomeViewModel(app)
            advanceUntilIdle()

            vm.sincronizarPerfil()
            advanceUntilIdle()

            coVerify(exactly = 1) { anyConstructed<UsuarioRepositoryRemoto>().obtenerPerfil(5L) }
            verify { anyConstructed<AlmacenamientoLocal>().guardarSesion(usuarioPro) }
            coVerify(exactly = 1) { anyConstructed<CursoRepository>().obtenerRecetas(true) }
        }
    }

    // ---------- Cursos recomendados ----------

    // Catálogo de capacitación: 1 calza en todo, 2 solo categoría, 3 Pro de su categoría, 4 nada
    val catalogo = listOf(
        cursoGratisDePrueba.copy(id = 1, titulo = "Bombones", categoria = "Chocolatería", nivel = "Básico"),
        cursoGratisDePrueba.copy(id = 2, titulo = "Trufas", categoria = "Chocolatería", nivel = "Avanzado"),
        cursoGratisDePrueba.copy(id = 3, titulo = "Huevos de Pascua", categoria = "Chocolatería", nivel = "Básico", esGratis = false),
        cursoGratisDePrueba.copy(id = 4, titulo = "Pan amasado", categoria = "Panadería", nivel = "Avanzado")
    )

    // Cliente 5 que respondió la encuesta: le interesa Chocolatería y es nivel Básico
    fun conEncuestaDeChocolateria() {
        every { anyConstructed<AlmacenamientoLocal>().existeEncuesta() } returns true
        every { anyConstructed<AlmacenamientoLocal>().obtenerInteresesEncuesta() } returns setOf("Chocolatería y Coberturas")
        every { anyConstructed<AlmacenamientoLocal>().obtenerNivelEncuesta() } returns "Básico / Principiante"
        every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns 5L
        coEvery { anyConstructed<CapacitacionRepository>().obtenerCapacitacionesRemotas() } returns Result.success(catalogo)
    }

    "recomienda cursos de capacitación sin los que ya está inscrito y recalcula al volver a Inicio" {
        runTest {
            conEncuestaDeChocolateria()
            coEvery { anyConstructed<InscripcionRepository>().misInscripciones(5L) } returnsMany listOf(
                Result.success(listOf(Inscripcion(id = 10, usuarioId = 5, cursoId = 2))),
                // Al volver a Inicio ya se inscribió también en el curso 1
                Result.success(listOf(Inscripcion(id = 10, usuarioId = 5, cursoId = 2), Inscripcion(id = 11, usuarioId = 5, cursoId = 1)))
            )
            val vm = HomeViewModel(app)

            vm.sincronizarPerfil()
            advanceUntilIdle()
            vm.tieneEncuesta.value.shouldBeTrue()
            vm.cursosRecomendados.value.map { it.id } shouldBe listOf(1, 3)

            vm.sincronizarPerfil()
            advanceUntilIdle()
            vm.cursosRecomendados.value.map { it.id } shouldBe listOf(3)
        }
    }

    "si las inscripciones fallan se recomienda igual sin excluir" {
        runTest {
            conEncuestaDeChocolateria()
            coEvery { anyConstructed<InscripcionRepository>().misInscripciones(any()) } returns
                Result.failure(ServidorException(503, "Servicio en mantención"))
            val vm = HomeViewModel(app)

            vm.sincronizarPerfil()
            advanceUntilIdle()

            // 1 y 3 calzan en todo (gratis primero), 2 solo en categoría
            vm.cursosRecomendados.value.map { it.id } shouldBe listOf(1, 3, 2)
        }
    }

    "si los cursos fallan no se muestran recomendaciones y las recetas de Inicio siguen" {
        runTest {
            conEncuestaDeChocolateria()
            coEvery { anyConstructed<CapacitacionRepository>().obtenerCapacitacionesRemotas() } returns
                Result.failure(Exception("Sin conexión"))
            coEvery { anyConstructed<InscripcionRepository>().misInscripciones(any()) } returns Result.success(emptyList())
            val vm = HomeViewModel(app)

            vm.sincronizarPerfil()
            advanceUntilIdle()

            vm.cursosRecomendados.value.shouldBeEmpty()
            vm.tieneEncuesta.value.shouldBeTrue()
            vm.cursos.value shouldBe EstadoUi.Exito(recetasDePrueba)
        }
    }

    "sin encuesta no se piden los cursos y se invita a responderla" {
        runTest {
            val vm = HomeViewModel(app)

            vm.sincronizarPerfil()
            advanceUntilIdle()

            vm.tieneEncuesta.value shouldBe false
            vm.cursosRecomendados.value.shouldBeEmpty()
            coVerify(exactly = 0) { anyConstructed<CapacitacionRepository>().obtenerCapacitacionesRemotas() }
        }
    }

    "sin sesión se recomienda sin pedir inscripciones" {
        runTest {
            conEncuestaDeChocolateria()
            every { anyConstructed<AlmacenamientoLocal>().obtenerIdUsuario() } returns null
            val vm = HomeViewModel(app)

            vm.sincronizarPerfil()
            advanceUntilIdle()

            vm.cursosRecomendados.value.map { it.id } shouldBe listOf(1, 3, 2)
            coVerify(exactly = 0) { anyConstructed<InscripcionRepository>().misInscripciones(any()) }
        }
    }
})
