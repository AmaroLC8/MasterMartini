package com.example.mastermartini.data.remote

import android.content.Context
import android.os.Build
import com.example.mastermartini.BuildConfig
import com.example.mastermartini.data.AlmacenamientoLocal
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Cliente Retrofit singleton que centraliza las instancias API de los microservicios y adjunta el JWT
object RetrofitClient {

    @Volatile
    private var proveedorToken: () -> String? = { null }

    // Borra la sesión guardada cuando el servidor rechaza el token
    @Volatile
    private var cerrarSesionGuardada: () -> Unit = {}

    fun configurarSesion(context: Context) {
        val almacenamiento = AlmacenamientoLocal(context.applicationContext)
        proveedorToken = { almacenamiento.obtenerToken() }
        cerrarSesionGuardada = { almacenamiento.cerrarSesion() }
    }

    private val isEmulator: Boolean by lazy {
        Build.FINGERPRINT?.startsWith("generic") == true ||
            Build.FINGERPRINT?.startsWith("unknown") == true ||
            Build.MODEL?.contains("google_sdk") == true ||
            Build.MODEL?.contains("Emulator") == true ||
            Build.MODEL?.contains("Android SDK built for x86") == true ||
            Build.MANUFACTURER?.contains("Genymotion") == true ||
            (Build.BRAND?.startsWith("generic") == true && Build.DEVICE?.startsWith("generic") == true) ||
            Build.PRODUCT?.contains("sdk_gphone") == true ||
            Build.PRODUCT == "google_sdk" ||
            Build.HARDWARE?.contains("goldfish") == true ||
            Build.HARDWARE?.contains("ranchu") == true
    }

    // 10.0.2.2 apunta al PC desde el emulador; localhost funciona en dispositivo físico vía adb reverse
    // SERVIDOR_HOST viene de "servidor.host" en local.properties (vacío si no está)
    private val host: String by lazy {
        UrlServidor.elegirHost(BuildConfig.SERVIDOR_HOST, isEmulator)
    }

    // Gateway EC2 (URL_SERVIDOR) por defecto; si se define servidor.host en local.properties usa host + puerto
    private val BASE_URL_CURSOS
        get() = UrlServidor.armarUrl(BuildConfig.DEBUG, host, 9092, BuildConfig.URL_SERVIDOR, BuildConfig.SERVIDOR_HOST)
    private val BASE_URL_USUARIOS
        get() = UrlServidor.armarUrl(BuildConfig.DEBUG, host, 9091, BuildConfig.URL_SERVIDOR, BuildConfig.SERVIDOR_HOST)
    private val BASE_URL_INTERACCIONES
        get() = UrlServidor.armarUrl(BuildConfig.DEBUG, host, 9093, BuildConfig.URL_SERVIDOR, BuildConfig.SERVIDOR_HOST)

    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
    }

    // Adjunta Authorization: Bearer <token> en las peticiones al API Gateway cuando existe sesión iniciada
    // Las reglas (qué rutas llevan token y qué 401 cierra la sesión) están en ReglasSesion y EventosSesion
    private val authInterceptor = Interceptor { chain ->
        val peticionOriginal = chain.request()
        val token = proveedorToken()
        val agregarToken = ReglasSesion.debeAgregarToken(
            token = token,
            metodo = peticionOriginal.method,
            ruta = peticionOriginal.url.encodedPath,
            yaTraeAuthorization = peticionOriginal.header("Authorization") != null
        )
        val peticion = if (agregarToken) {
            peticionOriginal.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            peticionOriginal
        }
        val respuesta = chain.proceed(peticion)
        // 401 con token = sesión vencida: se borra la sesión y MainActivity vuelve al login
        EventosSesion.revisarRespuesta(respuesta.code, peticion.header("Authorization"), cerrarSesionGuardada)
        respuesta
    }

    private val httpClientBackend = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .build()

    private val httpClientPublico = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .build()

    val cursosApi: CursosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_CURSOS)
            .client(httpClientBackend)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CursosApiService::class.java)
    }

    val usuariosApi: UsuarioApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_USUARIOS)
            .client(httpClientBackend)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuarioApi::class.java)
    }

    val interaccionesApi: InteraccionesApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_INTERACCIONES)
            .client(httpClientBackend)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(InteraccionesApi::class.java)
    }

    // Solicitudes de cotización: mismo microservicio de interacciones y mismo cliente con token
    val solicitudApi: SolicitudApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_INTERACCIONES)
            .client(httpClientBackend)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SolicitudApi::class.java)
    }

    val climaApi: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(httpClientPublico)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }
}