package com.example.mastermartini.data

import com.example.mastermartini.data.remote.EventosSesion
import com.example.mastermartini.data.remote.ReglasSesion
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.util.concurrent.atomic.AtomicInteger

// Prueba las reglas del token JWT y el aviso de sesión vencida sin necesitar Android ni OkHttp
@OptIn(ExperimentalCoroutinesApi::class)
class SesionJwtTest : StringSpec({

    "agrega el token cuando hay uno guardado" {
        ReglasSesion.debeAgregarToken("jwt", "GET", "/api/cursos", yaTraeAuthorization = false).shouldBeTrue()
        ReglasSesion.debeAgregarToken("jwt", "PUT", "/api/usuarios/4", yaTraeAuthorization = false).shouldBeTrue()
    }

    "no agrega token si no hay uno o si la petición ya trae Authorization" {
        ReglasSesion.debeAgregarToken(null, "GET", "/api/cursos", yaTraeAuthorization = false).shouldBeFalse()
        ReglasSesion.debeAgregarToken("  ", "GET", "/api/cursos", yaTraeAuthorization = false).shouldBeFalse()
        ReglasSesion.debeAgregarToken("jwt", "GET", "/api/cursos", yaTraeAuthorization = true).shouldBeFalse()
    }

    "no agrega token en login, registro, recuperar ni restablecer aunque haya uno guardado" {
        listOf("login", "registro", "recuperar", "restablecer").forEach { ruta ->
            ReglasSesion.debeAgregarToken("jwt", "POST", "/api/usuarios/$ruta", yaTraeAuthorization = false)
                .shouldBeFalse()
        }
        ReglasSesion.esRutaDeAutenticacion("post", "/api/usuarios/login/").shouldBeTrue()
    }

    "las demás rutas de usuarios sí llevan token, incluso con otro método en la ruta de login" {
        ReglasSesion.esRutaDeAutenticacion("GET", "/api/usuarios/login").shouldBeFalse()
        ReglasSesion.esRutaDeAutenticacion("POST", "/api/usuarios/4").shouldBeFalse()
        ReglasSesion.esRutaDeAutenticacion("POST", "/api/inscripciones").shouldBeFalse()
    }

    "solo un 401 con token es sesión vencida" {
        ReglasSesion.esSesionVencida(401, "Bearer jwt").shouldBeTrue()
        ReglasSesion.esSesionVencida(401, null).shouldBeFalse()
        ReglasSesion.esSesionVencida(403, "Bearer jwt").shouldBeFalse()
        ReglasSesion.esSesionVencida(200, "Bearer jwt").shouldBeFalse()
    }

    "una sesión guardada sin token es de una versión anterior" {
        ReglasSesion.esSesionSinToken(idUsuario = 4L, token = null).shouldBeTrue()
        ReglasSesion.esSesionSinToken(idUsuario = 4L, token = "").shouldBeTrue()
        ReglasSesion.esSesionSinToken(idUsuario = 4L, token = "jwt").shouldBeFalse()
        ReglasSesion.esSesionSinToken(idUsuario = null, token = null).shouldBeFalse()
    }

    "un 401 con token borra la sesión y emite el evento una sola vez" {
        runTest {
            val eventos = mutableListOf<Unit>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                EventosSesion.sesionExpirada.collect { eventos.add(it) }
            }
            var cierres = 0

            EventosSesion.revisarRespuesta(401, "Bearer token-a") { cierres++ }.shouldBeTrue()
            EventosSesion.revisarRespuesta(401, "Bearer token-a") { cierres++ }.shouldBeFalse()
            EventosSesion.revisarRespuesta(401, "Bearer token-a") { cierres++ }.shouldBeFalse()
            runCurrent()

            cierres shouldBe 1
            eventos.size shouldBe 1
        }
    }

    "un 401 sin token (contraseña incorrecta) no cierra la sesión ni emite el evento" {
        runTest {
            val eventos = mutableListOf<Unit>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                EventosSesion.sesionExpirada.collect { eventos.add(it) }
            }
            var cierres = 0

            EventosSesion.revisarRespuesta(401, null) { cierres++ }.shouldBeFalse()
            EventosSesion.revisarRespuesta(200, "Bearer token-b") { cierres++ }.shouldBeFalse()
            runCurrent()

            cierres shouldBe 0
            eventos.size shouldBe 0
        }
    }

    "varios 401 al mismo tiempo cierran la sesión una sola vez" {
        val cierres = AtomicInteger(0)
        coroutineScope {
            repeat(50) {
                launch(Dispatchers.Default) {
                    EventosSesion.revisarRespuesta(401, "Bearer token-c") { cierres.incrementAndGet() }
                }
            }
        }
        cierres.get() shouldBe 1
    }

    "un token nuevo que vence vuelve a avisar" {
        var cierres = 0
        EventosSesion.revisarRespuesta(401, "Bearer token-d") { cierres++ }.shouldBeTrue()
        EventosSesion.revisarRespuesta(401, "Bearer token-e") { cierres++ }.shouldBeTrue()
        cierres shouldBe 2
    }

    "cuando la sesión expira se borran las recetas en memoria" {
        CatalogoCache.recetas = recetasDePrueba
        EventosSesion.revisarRespuesta(401, "Bearer token-f") { }.shouldBeTrue()
        CatalogoCache.recetas.shouldBeNull()
    }
})
