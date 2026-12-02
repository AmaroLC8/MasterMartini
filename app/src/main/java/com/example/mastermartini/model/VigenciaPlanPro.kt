package com.example.mastermartini.model

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

// Funciones puras para mostrar el vencimiento del Plan Pro (se prueban sin Android)
// Se usa Calendar y no java.time porque java.time necesita Android 8 y la app parte en Android 7
object VigenciaPlanPro {

    // Motivos que acepta el servidor
    const val MOTIVO_COMPRAS = "COMPRAS"
    const val MOTIVO_PAGO = "PAGO"

    // Duraciones que acepta el servidor (1, 3 o 12 meses)
    val MESES_PERMITIDOS = listOf(1, 3, 12)

    // Con 7 días o menos se muestra el aviso "Vence en N días"
    const val DIAS_AVISO = 7

    private const val MILIS_POR_DIA = 24L * 60 * 60 * 1000

    // "2027-03-02" -> "2 de marzo de 2027" (reutiliza el formato del certificado); fecha inválida -> ""
    fun formatearFecha(fechaIso: String?): String {
        val fecha = leerFecha(fechaIso) ?: return ""
        return Certificado.formatearFecha(fecha.dia, fecha.mes, fecha.anio)
    }

    // Días desde hoy hasta el último día del plan: 0 = vence hoy, negativo = ya venció, null = fecha inválida
    fun diasRestantes(hasta: String?, hoy: String): Int? {
        val fin = aMilisegundos(hasta) ?: return null
        val inicio = aMilisegundos(hoy) ?: return null
        return ((fin - inicio) / MILIS_POR_DIA).toInt()
    }

    // true si quedan entre 0 y 7 días (el último día todavía cuenta)
    fun estaPorVencer(hasta: String?, hoy: String): Boolean {
        val dias = diasRestantes(hasta, hoy) ?: return false
        return dias in 0..DIAS_AVISO
    }

    // "Vence hoy", "Vence en 1 día" o "Vence en N días"; null si faltan más de 7 días o ya venció
    fun avisoVencimiento(hasta: String?, hoy: String): String? {
        if (!estaPorVencer(hasta, hoy)) return null
        return when (val dias = diasRestantes(hasta, hoy)) {
            0 -> "Vence hoy"
            1 -> "Vence en 1 día"
            else -> "Vence en $dias días"
        }
    }

    // Aviso del curso Pro sin plan vigente: con fecha dice cuándo venció; sin fecha, "No tienes Plan Pro activo"
    fun textoPlanProVencido(hasta: String?): String {
        val fecha = formatearFecha(hasta)
        val inicio = if (fecha.isEmpty()) "No tienes Plan Pro activo" else "Tu Plan Pro venció el $fecha"
        return "$inicio. Tu avance está guardado: renueva para continuar"
    }

    // "Plan Pro activo hasta el 2 de marzo de 2027" o solo "Plan Pro activo" si no hay fecha
    fun textoActivoHasta(hasta: String?): String {
        val fecha = formatearFecha(hasta)
        return if (fecha.isEmpty()) "Plan Pro activo" else "Plan Pro activo hasta el $fecha"
    }

    // Motivo en palabras; el precio llega ya formateado (ej. "$9.990")
    fun textoMotivo(motivo: String?, precioMensual: String): String {
        return when (motivo) {
            MOTIVO_COMPRAS -> "Incluido por compras"
            MOTIVO_PAGO -> "Pagado $precioMensual al mes"
            else -> ""
        }
    }

    // Estado completo del cliente para el panel de Ventas, separado por " · "
    fun textoEstado(usuario: Usuario, precioMensual: String): String {
        if (!usuario.planPro) return "Sin Plan Pro"
        val partes = mutableListOf(textoActivoHasta(usuario.planProHasta))
        val motivo = textoMotivo(usuario.planProMotivo, precioMensual)
        if (motivo.isNotEmpty()) partes.add(motivo)
        if (!usuario.planProActivadoPor.isNullOrBlank()) partes.add("Activado por ${usuario.planProActivadoPor}")
        return partes.joinToString(" · ")
    }

    // Fecha de hoy en Chile como "yyyy-MM-dd" (el servidor también usa America/Santiago)
    fun hoyEnChile(): String {
        val calendario = Calendar.getInstance(TimeZone.getTimeZone("America/Santiago"))
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH) + 1,
            calendario.get(Calendar.DAY_OF_MONTH)
        )
    }

    // Partes de una fecha "yyyy-MM-dd" ya validada
    private data class Fecha(val anio: Int, val mes: Int, val dia: Int)

    // Lee "2027-03-02"; devuelve null si el texto no es una fecha real (ej. "2027-02-30")
    private fun leerFecha(fechaIso: String?): Fecha? {
        if (fechaIso == null || fechaIso.length != 10 || fechaIso[4] != '-' || fechaIso[7] != '-') return null
        val anio = fechaIso.substring(0, 4).toIntOrNull() ?: return null
        val mes = fechaIso.substring(5, 7).toIntOrNull() ?: return null
        val dia = fechaIso.substring(8, 10).toIntOrNull() ?: return null
        if (mes !in 1..12 || dia !in 1..diasDelMes(anio, mes)) return null
        return Fecha(anio, mes, dia)
    }

    // Cantidad de días del mes (febrero considera años bisiestos)
    private fun diasDelMes(anio: Int, mes: Int): Int {
        val calendario = GregorianCalendar(anio, mes - 1, 1)
        return calendario.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Medianoche UTC de la fecha: en UTC todos los días duran 24 horas (sin cambio de horario)
    private fun aMilisegundos(fechaIso: String?): Long? {
        val fecha = leerFecha(fechaIso) ?: return null
        val calendario = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        calendario.clear()
        calendario.set(fecha.anio, fecha.mes - 1, fecha.dia)
        return calendario.timeInMillis
    }
}
