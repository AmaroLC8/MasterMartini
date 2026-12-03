package com.example.mastermartini.data

import android.content.Context
import android.content.SharedPreferences
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

// SharedPreferences se simula con MockK para revisar qué se guarda y qué se lee
class AlmacenamientoLocalTest : StringSpec({

    val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    val preferencias = mockk<SharedPreferences>(relaxed = true)
    val contexto = mockk<Context>()

    beforeTest {
        clearMocks(editor, preferencias, contexto)
        every { contexto.getSharedPreferences(any(), any()) } returns preferencias
        every { preferencias.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
    }

    "guardarSesion guarda los datos del usuario, el token cuando viene y borra la contraseña antigua" {
        val usuario = Usuario(
            id = 4, nombre = "Ana", rut = "11111111-1", correo = "ana@example.com",
            telefono = "911111111", rubro = "Panadería", personasNegocio = "Solo yo",
            rol = Rol.Ventas, planPro = true, planProHasta = "2027-03-02", token = "jwt-demo"
        )
        AlmacenamientoLocal(contexto).guardarSesion(usuario)

        verify { editor.putLong("KEY_ID_USUARIO", 4) }
        verify { editor.putString("KEY_ROL", "VENTAS") }
        verify { editor.putBoolean("KEY_PLAN_PRO", true) }
        verify { editor.putString("KEY_PLAN_PRO_HASTA", "2027-03-02") }
        verify { editor.putString("KEY_NOMBRE", "Ana") }
        verify { editor.putString("KEY_TOKEN", "jwt-demo") }
        verify { editor.remove("KEY_PASSWORD") }
        verify { editor.apply() }
    }

    "guardarSesion sin token no borra el token existente" {
        val usuario = Usuario(
            id = 4, nombre = "Ana", rut = "11111111-1", correo = "ana@example.com",
            telefono = "911111111", rubro = "Panadería", personasNegocio = "Solo yo",
            rol = Rol.Ventas, planPro = true, token = null
        )
        AlmacenamientoLocal(contexto).guardarSesion(usuario)

        verify(exactly = 0) { editor.putString("KEY_TOKEN", any()) }
        verify(exactly = 0) { editor.remove("KEY_TOKEN") }
        // Sin fecha del Plan Pro se borra la que hubiera de antes
        verify { editor.remove("KEY_PLAN_PRO_HASTA") }
    }

    "los datos del perfil se leen desde SharedPreferences" {
        every { preferencias.getString("KEY_NOMBRE", any()) } returns "Ana"
        every { preferencias.getString("KEY_RUT", any()) } returns "11111111-1"
        every { preferencias.getString("KEY_CORREO", any()) } returns "ana@example.com"
        every { preferencias.getString("KEY_RUBRO", any()) } returns "Chocolatería"
        every { preferencias.getString("KEY_TELEFONO", any()) } returns "911111111"
        every { preferencias.getString("KEY_PERSONAS_NEGOCIO", any()) } returns "Solo yo"
        every { preferencias.getString("KEY_ROL", any()) } returns "ADMINISTRADOR"
        every { preferencias.getLong("KEY_ID_USUARIO", -1L) } returns 4L
        every { preferencias.getBoolean("KEY_PLAN_PRO", false) } returns true
        every { preferencias.getString("KEY_PLAN_PRO_HASTA", null) } returns "2027-03-02"
        every { preferencias.contains("KEY_NOMBRE") } returns true

        val almacenamiento = AlmacenamientoLocal(contexto)

        almacenamiento.obtenerNombre() shouldBe "Ana"
        almacenamiento.obtenerRut() shouldBe "11111111-1"
        almacenamiento.obtenerCorreo() shouldBe "ana@example.com"
        almacenamiento.obtenerRubro() shouldBe "Chocolatería"
        almacenamiento.obtenerTelefono() shouldBe "911111111"
        almacenamiento.obtenerPersonasNegocio() shouldBe "Solo yo"
        almacenamiento.obtenerRol() shouldBe Rol.Administrador
        almacenamiento.obtenerIdUsuario() shouldBe 4L
        almacenamiento.tienePlanPro().shouldBeTrue()
        almacenamiento.obtenerPlanProHasta() shouldBe "2027-03-02"
        almacenamiento.existePerfil().shouldBeTrue()
    }

    "sin sesión guardada se usan los valores por defecto" {
        every { preferencias.getString(any(), any()) } returns null
        every { preferencias.getStringSet(any(), any()) } returns null
        every { preferencias.getLong("KEY_ID_USUARIO", -1L) } returns -1L
        every { preferencias.contains(any()) } returns false

        val almacenamiento = AlmacenamientoLocal(contexto)

        almacenamiento.obtenerNombre() shouldBe "Emprendedor"
        almacenamiento.obtenerRubro() shouldBe "Panadería"
        almacenamiento.obtenerRut() shouldBe ""
        almacenamiento.obtenerCorreo() shouldBe ""
        almacenamiento.obtenerTelefono() shouldBe ""
        almacenamiento.obtenerPersonasNegocio() shouldBe ""
        almacenamiento.obtenerRol() shouldBe Rol.Cliente
        almacenamiento.obtenerIdUsuario().shouldBeNull()
        almacenamiento.tienePlanPro().shouldBeFalse()
        almacenamiento.obtenerPlanProHasta().shouldBeNull()
        almacenamiento.existePerfil().shouldBeFalse()
        almacenamiento.obtenerInteresesEncuesta().shouldBeEmpty()
        almacenamiento.obtenerNivelEncuesta() shouldBe ""
        almacenamiento.obtenerUbicacionEncuesta() shouldBe ""
        almacenamiento.existeEncuesta().shouldBeFalse()
        almacenamiento.obtenerRutaFoto() shouldBe ""
    }

    "borrarTodo deja vacías las preferencias (sesión, token, encuesta y foto)" {
        every { editor.clear() } returns editor
        AlmacenamientoLocal(contexto).borrarTodo()
        verify { editor.clear() }
        verify { editor.apply() }
    }

    "cerrarSesion borra la sesión y el token pero no la encuesta ni la foto" {
        every { preferencias.getString("KEY_TOKEN", null) } returns "jwt-demo"
        val almacenamiento = AlmacenamientoLocal(contexto)
        almacenamiento.obtenerToken() shouldBe "jwt-demo"

        almacenamiento.cerrarSesion()

        verify { editor.remove("KEY_ID_USUARIO") }
        verify { editor.remove("KEY_NOMBRE") }
        verify { editor.remove("KEY_TOKEN") }
        verify { editor.remove("KEY_PLAN_PRO_HASTA") }
        verify(exactly = 0) { editor.remove("KEY_ENCUESTA_NIVEL") }
        verify(exactly = 0) { editor.remove("KEY_FOTO_LOCAL") }
        verify { editor.apply() }
    }

    "al abrir la app, una sesión antigua sin token se cierra" {
        every { preferencias.getLong("KEY_ID_USUARIO", -1L) } returns 4L
        every { preferencias.getString("KEY_TOKEN", null) } returns null

        AlmacenamientoLocal(contexto).cerrarSesionSinToken().shouldBeTrue()

        verify { editor.remove("KEY_ID_USUARIO") }
        verify { editor.remove("KEY_TOKEN") }
    }

    "al abrir la app, una sesión con token o sin usuario no se toca" {
        every { preferencias.getLong("KEY_ID_USUARIO", -1L) } returns 4L
        every { preferencias.getString("KEY_TOKEN", null) } returns "jwt-demo"
        AlmacenamientoLocal(contexto).cerrarSesionSinToken().shouldBeFalse()

        every { preferencias.getLong("KEY_ID_USUARIO", -1L) } returns -1L
        every { preferencias.getString("KEY_TOKEN", null) } returns null
        AlmacenamientoLocal(contexto).cerrarSesionSinToken().shouldBeFalse()

        verify(exactly = 0) { editor.remove(any()) }
    }

    "la encuesta se guarda y se vuelve a leer" {
        every { preferencias.getStringSet("KEY_ENCUESTA_INTERESES", any()) } returns setOf("Panadería")
        every { preferencias.getString("KEY_ENCUESTA_NIVEL", any()) } returns "Básico"
        every { preferencias.getString("KEY_ENCUESTA_UBICACION", any()) } returns "Santiago"
        every { preferencias.contains("KEY_ENCUESTA_NIVEL") } returns true

        val almacenamiento = AlmacenamientoLocal(contexto)
        almacenamiento.guardarEncuesta(setOf("Panadería"), "Básico", "Santiago")

        verify { editor.putStringSet("KEY_ENCUESTA_INTERESES", setOf("Panadería")) }
        verify { editor.putString("KEY_ENCUESTA_NIVEL", "Básico") }
        almacenamiento.obtenerInteresesEncuesta() shouldBe setOf("Panadería")
        almacenamiento.obtenerNivelEncuesta() shouldBe "Básico"
        almacenamiento.obtenerUbicacionEncuesta() shouldBe "Santiago"
        almacenamiento.existeEncuesta().shouldBeTrue()
    }

    "la ruta de la foto de perfil se guarda y se lee" {
        every { preferencias.getString("KEY_FOTO_LOCAL", any()) } returns "/fotos/perfil.jpg"

        val almacenamiento = AlmacenamientoLocal(contexto)
        almacenamiento.guardarRutaFoto("/fotos/perfil.jpg")

        verify { editor.putString("KEY_FOTO_LOCAL", "/fotos/perfil.jpg") }
        almacenamiento.obtenerRutaFoto() shouldBe "/fotos/perfil.jpg"
    }

    // ---------- Coordenadas de la encuesta ----------

    "guardarCoordenadasEncuesta guarda latitud y longitud sin perder decimales" {
        AlmacenamientoLocal(contexto).guardarCoordenadasEncuesta(-33.5107, -70.7578)
        verify { editor.putLong("KEY_ENCUESTA_LATITUD", (-33.5107).toRawBits()) }
        verify { editor.putLong("KEY_ENCUESTA_LONGITUD", (-70.7578).toRawBits()) }
        verify { editor.apply() }
    }

    "guardar la encuesta sin GPS (null) borra las coordenadas" {
        AlmacenamientoLocal(contexto).guardarCoordenadasEncuesta(null, null)
        verify { editor.remove("KEY_ENCUESTA_LATITUD") }
        verify { editor.remove("KEY_ENCUESTA_LONGITUD") }
        verify(exactly = 0) { editor.putLong(any(), any()) }
    }

    "obtenerCoordenadasEncuesta devuelve las guardadas o null si falta alguna" {
        every { preferencias.contains("KEY_ENCUESTA_LATITUD") } returns true
        every { preferencias.contains("KEY_ENCUESTA_LONGITUD") } returns true
        every { preferencias.getLong("KEY_ENCUESTA_LATITUD", any()) } returns (-33.5107).toRawBits()
        every { preferencias.getLong("KEY_ENCUESTA_LONGITUD", any()) } returns (-70.7578).toRawBits()
        AlmacenamientoLocal(contexto).obtenerCoordenadasEncuesta() shouldBe Pair(-33.5107, -70.7578)

        every { preferencias.contains("KEY_ENCUESTA_LONGITUD") } returns false
        AlmacenamientoLocal(contexto).obtenerCoordenadasEncuesta().shouldBeNull()
    }

    "si el servidor trae otra ubicación de encuesta se borran las coordenadas; si es la misma se conservan" {
        val conEncuesta = Usuario(
            id = 4, nombre = "Ana", rut = "11111111-1", correo = "ana@example.com",
            telefono = "911111111", rubro = "Panadería", personasNegocio = "Solo yo",
            rol = Rol.Cliente, planPro = false, encuestaNivel = "Básico / Principiante",
            encuestaUbicacion = "Maipú, Región Metropolitana"
        )
        every { preferencias.getString("KEY_ENCUESTA_UBICACION", any()) } returns "Maipú, Región Metropolitana"
        AlmacenamientoLocal(contexto).guardarSesion(conEncuesta)
        verify(exactly = 0) { editor.remove("KEY_ENCUESTA_LATITUD") }

        every { preferencias.getString("KEY_ENCUESTA_UBICACION", any()) } returns "Providencia, Región Metropolitana"
        AlmacenamientoLocal(contexto).guardarSesion(conEncuesta)
        verify { editor.remove("KEY_ENCUESTA_LATITUD") }
        verify { editor.remove("KEY_ENCUESTA_LONGITUD") }
    }
})
