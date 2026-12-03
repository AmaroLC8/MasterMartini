package com.example.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class RolTest : StringSpec({

    "Cliente no tiene permisos de gestión ni opciones en el panel" {
        val rol = Rol.Cliente
        rol.codigo shouldBe "CLIENTE"
        rol.nombreVisible shouldBe "Cliente"
        rol.puedeGestionarPlanPro.shouldBeFalse()
        rol.puedeGestionarUsuarios.shouldBeFalse()
        rol.puedeResponderPreguntas.shouldBeFalse()
        rol.puedeEliminarCursos.shouldBeFalse()
        rol.puedeEditarCurso(instructorIdDelCurso = 1, miId = 1).shouldBeFalse()
        rol.opcionesPanel().shouldBeEmpty()
    }

    "Instructor responde preguntas y ve crear curso y preguntas pendientes" {
        val rol = Rol.Instructor
        rol.codigo shouldBe "INSTRUCTOR"
        rol.puedeGestionarPlanPro.shouldBeFalse()
        rol.puedeGestionarUsuarios.shouldBeFalse()
        rol.puedeResponderPreguntas.shouldBeTrue()
        rol.puedeEliminarCursos.shouldBeFalse()
        rol.opcionesPanel().map { it.ruta } shouldContainExactly listOf("panel/crear-curso", "panel/preguntas")
    }

    "solo los roles que responden preguntas ven la opción de preguntas pendientes" {
        for (rol in Rol.todos) {
            val tieneOpcion = rol.opcionesPanel().any { it.ruta == "panel/preguntas" }
            tieneOpcion shouldBe rol.puedeResponderPreguntas
        }
        val opcion = Rol.Instructor.opcionesPanel().first { it.ruta == "panel/preguntas" }
        opcion.titulo shouldBe "Preguntas pendientes"
    }

    "Instructor solo puede editar sus propios cursos" {
        val rol = Rol.Instructor
        rol.puedeEditarCurso(instructorIdDelCurso = 7, miId = 7).shouldBeTrue()
        rol.puedeEditarCurso(instructorIdDelCurso = 7, miId = 8).shouldBeFalse()
        rol.puedeEditarCurso(instructorIdDelCurso = null, miId = 7).shouldBeFalse()
        rol.puedeEditarCurso(instructorIdDelCurso = 7, miId = null).shouldBeFalse()
    }

    "Ventas gestiona el Plan Pro y ve indicadores, clientes y solicitudes de cotización" {
        val rol = Rol.Ventas
        rol.codigo shouldBe "VENTAS"
        rol.puedeGestionarPlanPro.shouldBeTrue()
        rol.puedeGestionarUsuarios.shouldBeFalse()
        rol.puedeResponderPreguntas.shouldBeFalse()
        rol.puedeEliminarCursos.shouldBeFalse()
        rol.puedeEditarCurso(instructorIdDelCurso = 1, miId = 1).shouldBeFalse()
        rol.opcionesPanel().map { it.ruta } shouldContainExactly
            listOf("panel/indicadores", "panel/clientes", "panel/solicitudes")
    }

    "Administrador tiene todos los permisos y las seis opciones del panel" {
        val rol = Rol.Administrador
        rol.codigo shouldBe "ADMINISTRADOR"
        rol.puedeGestionarPlanPro.shouldBeTrue()
        rol.puedeGestionarUsuarios.shouldBeTrue()
        rol.puedeResponderPreguntas.shouldBeTrue()
        rol.puedeEliminarCursos.shouldBeTrue()
        rol.puedeEditarCurso(instructorIdDelCurso = null, miId = null).shouldBeTrue()
        rol.opcionesPanel().map { it.ruta } shouldContainExactly
            listOf(
                "panel/indicadores", "panel/clientes", "panel/usuarios",
                "panel/crear-curso", "panel/preguntas", "panel/solicitudes"
            )
    }

    "solo Ventas y Administrador ven la opción de solicitudes de cotización" {
        val conSolicitudes = Rol.todos.filter { rol -> rol.opcionesPanel().any { it.ruta == "panel/solicitudes" } }
        conSolicitudes shouldContainExactly listOf(Rol.Ventas, Rol.Administrador)
        val opcion = Rol.Ventas.opcionesPanel().first { it.ruta == "panel/solicitudes" }
        opcion.titulo shouldBe "Solicitudes de cotización"
    }

    "solo Ventas y Administrador ven Indicadores, y es su primera opción" {
        val conIndicadores = Rol.todos.filter { rol -> rol.opcionesPanel().any { it.ruta == "panel/indicadores" } }
        conIndicadores shouldContainExactly listOf(Rol.Ventas, Rol.Administrador)
        for (rol in conIndicadores) {
            val primera = rol.opcionesPanel().first()
            primera.ruta shouldBe "panel/indicadores"
            primera.titulo shouldBe "Indicadores"
        }
    }

    "todos contiene los cuatro roles" {
        Rol.todos shouldContainExactly
            listOf(Rol.Cliente, Rol.Instructor, Rol.Ventas, Rol.Administrador)
    }

    "desdeCodigo reconoce cada código aunque venga en minúsculas o con espacios" {
        Rol.desdeCodigo("CLIENTE") shouldBe Rol.Cliente
        Rol.desdeCodigo("instructor") shouldBe Rol.Instructor
        Rol.desdeCodigo(" Ventas ") shouldBe Rol.Ventas
        Rol.desdeCodigo("ADMINISTRADOR") shouldBe Rol.Administrador
    }

    "desdeCodigo devuelve Cliente si el código es desconocido o vacío" {
        Rol.desdeCodigo("SUPERUSUARIO") shouldBe Rol.Cliente
        Rol.desdeCodigo("") shouldBe Rol.Cliente
    }
})
