package com.example.mastermartini.data

import com.example.mastermartini.model.Curso
import com.example.mastermartini.model.Producto

// Memoria compartida por toda la app con la última lista de recetas y productos que llegó bien del servidor
// Así Inicio, Recetas, Buscar, Productos y Favoritos no vuelven a pedir lo mismo en cada pantalla
object CatalogoCache {

    // null = todavía no se ha descargado (o se borró); @Volatile porque OkHttp puede limpiarla desde otro hilo
    @Volatile
    var recetas: List<Curso>? = null
    @Volatile
    var productos: List<Producto>? = null

    // Olvida todo; la próxima lectura irá al servidor
    // Se llama al cambiar de sesión o de Plan Pro, porque las recetas dependen de quién las pide
    fun limpiar() {
        recetas = null
        productos = null
    }
}
