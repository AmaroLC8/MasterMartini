package com.example.mastermartini.model

import com.google.gson.Gson
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull

// Prueba las reglas de acceso del Plan Pro y cómo llegan los campos nuevos del servidor
class PlanProModelosTest : StringSpec({

    "la calculadora está disponible para todos los usuarios B2B" {
        AccesoPlanPro.puedeUsarCalculadora(tienePlanPro = true).shouldBeTrue()
        AccesoPlanPro.puedeUsarCalculadora(tienePlanPro = false).shouldBeTrue()
    }

    "los cursos Pro los ven quienes tienen Plan Pro vigente, el instructor y el administrador" {
        AccesoPlanPro.puedeVerCursoPro(planProVigente = true, rol = Rol.Cliente).shouldBeTrue()
        AccesoPlanPro.puedeVerCursoPro(planProVigente = false, rol = Rol.Instructor).shouldBeTrue()
        AccesoPlanPro.puedeVerCursoPro(planProVigente = false, rol = Rol.Administrador).shouldBeTrue()
        AccesoPlanPro.puedeVerCursoPro(planProVigente = true, rol = Rol.Ventas).shouldBeTrue()
    }

    "sin Plan Pro vigente un cliente o un vendedor no ven los cursos Pro" {
        AccesoPlanPro.puedeVerCursoPro(planProVigente = false, rol = Rol.Cliente).shouldBeFalse()
        AccesoPlanPro.puedeVerCursoPro(planProVigente = false, rol = Rol.Ventas).shouldBeFalse()
    }

    "contenidoBloqueado llega desde el JSON del curso y es false si no viene" {
        val bloqueado = Gson().fromJson(
            """{"id":4,"titulo":"Masa laminada","esGratis":false,"contenidoBloqueado":true,
               "modulos":[{"titulo":"M1","lecciones":[{"titulo":"L1","descripcion":"d","duracion":"5 min","videoUrl":null}]}]}""",
            Capacitacion::class.java
        )
        bloqueado.contenidoBloqueado.shouldBeTrue()
        bloqueado.modulos[0].lecciones[0].videoUrl.shouldBeNull()

        val antiguo = Gson().fromJson("""{"id":1,"titulo":"Bombones","esGratis":true}""", Capacitacion::class.java)
        antiguo.contenidoBloqueado.shouldBeFalse()
    }

    "una receta bloqueada llega sin pasos, ingredientes ni video" {
        val json = """
            {"id":1,"titulo":"Bombones","insumo":"Ariba","chef":"Chef","duracion":"15 min",
             "pasos":[],"categoria":"Chocolatería","descripcion":"Rellenos","ingredientes":[],
             "rendimiento":"Rinde 40 bombones","dificultad":"Media","esVegano":false,
             "videoUrl":null,"imagenUrl":"https://img/1.jpg","soloPlanPro":true,"bloqueada":true}
        """
        val receta = Gson().fromJson(json, Curso::class.java)
        receta.soloPlanPro.shouldBeTrue()
        receta.bloqueada.shouldBeTrue()
        receta.pasos.shouldBeEmpty()
        receta.ingredientes.shouldBeEmpty()
        receta.videoUrl.shouldBeNull()
    }

    "por defecto una receta no es exclusiva ni bloqueada y una pregunta no es de autor Pro" {
        val receta = Curso(
            id = 2, titulo = "Pan", insumo = "Harina", chef = "Chef", duracion = "1 h", pasos = emptyList(),
            categoria = "Panadería", descripcion = "", ingredientes = emptyList(), rendimiento = "", dificultad = ""
        )
        receta.soloPlanPro.shouldBeFalse()
        receta.bloqueada.shouldBeFalse()
        Pregunta().autorPlanPro.shouldBeFalse()
    }

    "autorPlanPro llega desde el JSON de la pregunta" {
        val pregunta = Gson().fromJson("""{"id":5,"texto":"¿Cuánto reposa?","autorPlanPro":true}""", Pregunta::class.java)
        pregunta.autorPlanPro.shouldBeTrue()
    }
})
