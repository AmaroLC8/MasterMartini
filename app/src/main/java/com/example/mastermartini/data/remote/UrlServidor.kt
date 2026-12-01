package com.example.mastermartini.data.remote

// Reglas puras (sin Android) para armar la URL de cada microservicio; así se pueden probar
object UrlServidor {

    // Usa el host de local.properties si existe; si no, 10.0.2.2 en emulador o localhost en celular (adb reverse)
    fun elegirHost(hostLocal: String, esEmulador: Boolean): String {
        if (hostLocal.isNotBlank()) return hostLocal.trim()
        return if (esEmulador) "10.0.2.2" else "localhost"
    }

    // Si existe una URL de gateway (AWS EC2 / Docker) y no se forzó servidor.host local, todos usan esa URL;
    // si no, en debug cada microservicio va en su propio puerto (9091, 9092, 9093)
    fun armarUrl(
        esDebug: Boolean,
        host: String,
        puerto: Int,
        urlServidor: String,
        hostLocal: String = ""
    ): String {
        val urlNormalizada = normalizarUrl(urlServidor)
        if (!esDebug) return urlNormalizada
        if (hostLocal.isBlank() && urlNormalizada.isNotBlank()) return urlNormalizada
        return "http://$host:$puerto/"
    }

    private fun normalizarUrl(url: String): String {
        val limpia = url.trim()
        if (limpia.isEmpty()) return ""
        return if (limpia.endsWith("/")) limpia else "$limpia/"
    }
}
