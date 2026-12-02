package com.example.mastermartini.model

import java.util.Locale
import kotlin.math.roundToLong

// Reglas puras de la calculadora de rendimiento (beneficio Plan Pro): escala los ingredientes de una receta
object CalculadoraRendimiento {

    // Multiplicadores que se ofrecen cuando el rendimiento no tiene número (x1 = receta original)
    val MULTIPLICADORES = listOf(0.5, 1.0, 2.0, 3.0)

    // Número al inicio del ingrediente: mixto "1 1/2", fracción "1/2", decimal "1,5" o "1.5", o entero "600"
    private val CANTIDAD_INICIAL = Regex("""^\s*(\d+\s+\d+/\d+|\d+/\d+|\d+(?:[.,]\d+)?)""")

    // Un número entero o decimal (con coma o punto)
    private val NUMERO = Regex("""\d+(?:[.,]\d+)?""")

    // Gramos y mililitros se muestran como números enteros
    private val UNIDAD_SIN_DECIMALES = Regex("""^\s*(g|gr|grs|gramos?|ml|mililitros?)\b""", RegexOption.IGNORE_CASE)

    // Primer número del rendimiento: 40 en "Rinde 40 bombones"; null si no trae número
    fun numeroDelRendimiento(rendimiento: String): Double? {
        val texto = NUMERO.find(rendimiento)?.value ?: return null
        return leerDecimal(texto)?.takeIf { it > 0 }
    }

    // Lee lo que escribe el usuario ("80" o "2,5"); null si no es un número mayor que 0
    fun leerCantidad(texto: String): Double? {
        val limpio = texto.trim()
        if (!NUMERO.matches(limpio)) return null
        return leerDecimal(limpio)?.takeIf { it > 0 }
    }

    // Cuántas veces hay que multiplicar la receta: de 40 a 80 bombones es x2
    fun factor(rendimientoBase: Double, cantidadDeseada: Double): Double {
        return cantidadDeseada / rendimientoBase
    }

    fun escalarIngredientes(ingredientes: List<String>, factor: Double): List<String> {
        return ingredientes.map { ingrediente -> escalarIngrediente(ingrediente, factor) }
    }

    // Multiplica el número del inicio; un ingrediente sin número ("sal a gusto") queda igual
    fun escalarIngrediente(ingrediente: String, factor: Double): String {
        val coincidencia = CANTIDAD_INICIAL.find(ingrediente) ?: return ingrediente
        val cantidad = leerCantidadIngrediente(coincidencia.groupValues[1]) ?: return ingrediente
        val resto = ingrediente.substring(coincidencia.range.last + 1)
        val sinDecimales = UNIDAD_SIN_DECIMALES.containsMatchIn(resto)
        return formatearCantidad(cantidad * factor, sinDecimales) + resto
    }

    // Gramos y ml sin decimales (mínimo 1); lo demás con hasta 2 decimales, coma y sin ceros de más
    fun formatearCantidad(valor: Double, sinDecimales: Boolean): String {
        if (sinDecimales) {
            return maxOf(1L, valor.roundToLong()).toString()
        }
        val texto = String.format(Locale.US, "%.2f", valor).trimEnd('0').trimEnd('.')
        return texto.replace('.', ',')
    }

    // Cantidad del insumo en la lista: "1000 g de Gran Master Hoja" da "1000 g"; "" si no aparece
    fun cantidadDelInsumo(ingredientes: List<String>, insumo: String): String {
        if (insumo.isBlank()) return ""
        val linea = ingredientes.find { it.contains(insumo, ignoreCase = true) } ?: return ""
        val antesDelInsumo = linea.substring(0, linea.indexOf(insumo, ignoreCase = true)).trim()
        // Se quita el " de" final; si el insumo va primero ("Bravo Crem 1 litro") se usa la línea completa
        val cantidad = antesDelInsumo.removeSuffix(" de").removeSuffix(" del").trim()
        return cantidad.ifEmpty { linea.trim() }
    }

    // "1 1/2" = 1,5; "1/2" = 0,5; "1,5" = 1,5
    private fun leerCantidadIngrediente(texto: String): Double? {
        val partes = texto.trim().split(Regex("""\s+"""))
        if (partes.size == 2) {
            val entero = partes[0].toDoubleOrNull() ?: return null
            val fraccion = leerFraccion(partes[1]) ?: return null
            return entero + fraccion
        }
        val numero = partes[0]
        return if (numero.contains("/")) leerFraccion(numero) else leerDecimal(numero)
    }

    // "3/4" = 0,75; si el de abajo es 0 no se puede calcular
    private fun leerFraccion(texto: String): Double? {
        val partes = texto.split("/")
        val arriba = partes[0].toDoubleOrNull() ?: return null
        val abajo = partes[1].toDoubleOrNull() ?: return null
        if (abajo == 0.0) return null
        return arriba / abajo
    }

    // Acepta coma o punto decimal
    private fun leerDecimal(texto: String): Double? {
        return texto.replace(',', '.').toDoubleOrNull()
    }
}
