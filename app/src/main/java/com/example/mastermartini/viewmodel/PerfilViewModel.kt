package com.example.mastermartini.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CatalogoCache
import com.example.mastermartini.data.ClimaRepository
import com.example.mastermartini.data.FavoritoRepository
import com.example.mastermartini.data.FotoRepository
import com.example.mastermartini.data.SolicitudRepository
import com.example.mastermartini.data.UsuarioException
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.textoDeError
import com.example.mastermartini.model.OpcionPanel
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.comunaDesdeUbicacion
import com.example.mastermartini.model.Solicitud
import com.example.mastermartini.model.VigenciaPlanPro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

// Estado de la pantalla de perfil con sesión, negocio, encuesta, favoritos y clima
data class PerfilUiState(
    val nombre: String = "",
    val nombreNegocio: String = "",
    val rut: String = "",
    val correo: String = "",
    val telefono: String = "",
    val rubro: String = "",
    val personasNegocio: String = "",
    val foto: Bitmap? = null,
    val intereses: List<String> = emptyList(),
    val nivel: String = "",
    val ubicacion: String = "",
    val respondioEncuesta: Boolean = false,
    val totalFavoritos: Int = 0,
    val rol: String = "",
    val planPro: Boolean = false,
    // "Plan Pro activo hasta el 2 de marzo de 2027"
    val textoPlanPro: String = "",
    // "Vence en N días" o "Vence hoy" si quedan 7 días o menos; null si no corresponde
    val avisoVencimiento: String? = null,
    val opcionesPanel: List<OpcionPanel> = emptyList(),
    val condicionesTaller: String = "",
    // Solicitudes de cotización del usuario, traídas del servidor
    val misSolicitudes: EstadoUi<List<Solicitud>> = EstadoUi.Cargando,
    // "Eliminar mi cuenta": no se muestra al Administrador (el servidor no lo permite)
    val puedeEliminarCuenta: Boolean = false,
    val mostrarDialogoEliminar: Boolean = false,
    // Lo que escribe el usuario para confirmar (debe ser ELIMINAR)
    val textoConfirmacion: String = "",
    val eliminandoCuenta: Boolean = false,
    val errorEliminar: String? = null,
    // true cuando el servidor borró la cuenta y ya se limpió el celular: la pantalla va al login
    val cuentaEliminada: Boolean = false
) {
    // El botón de confirmar se habilita solo al escribir ELIMINAR (sin importar mayúsculas ni espacios)
    val confirmacionValida: Boolean
        get() = textoConfirmacion.trim().equals(PALABRA_CONFIRMAR_ELIMINAR, ignoreCase = true)
}

// Palabra que hay que escribir para eliminar la cuenta
const val PALABRA_CONFIRMAR_ELIMINAR = "ELIMINAR"

// ViewModel del perfil que consolida sesión local, foto, conteo en Room y clima desde Open-Meteo
class PerfilViewModel(application: Application) : AndroidViewModel(application) {

    private val almacenamiento = AlmacenamientoLocal(application)
    private val fotoRepository = FotoRepository(application)
    private val favoritoRepository = FavoritoRepository(
        MasterMartiniDatabase.getInstance(application).favoritoDao()
    )
    private val climaRepository = ClimaRepository()
    private val solicitudRepository = SolicitudRepository()
    private val usuarioRepository = UsuarioRepositoryRemoto()

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            favoritoRepository.contarFavoritos().collect { total ->
                _uiState.update { it.copy(totalFavoritos = total) }
            }
        }
    }

    // Clima en la ubicación del taller (de la encuesta) o en Santiago si no la compartió
    private fun cargarClima() {
        val coordenadas = almacenamiento.obtenerCoordenadasEncuesta()
        val lugar = comunaDesdeUbicacion(almacenamiento.obtenerUbicacionEncuesta())
        viewModelScope.launch {
            val temperatura = if (coordenadas != null) {
                climaRepository.obtenerTemperaturaActual(coordenadas.first, coordenadas.second)
            } else {
                climaRepository.obtenerTemperaturaActual()
            }
            if (temperatura != null) {
                _uiState.update {
                    it.copy(condicionesTaller = textoCondicionesTaller(temperatura, coordenadas != null, lugar))
                }
            }
        }
    }

    // Recarga datos locales de sesión, encuesta, opciones de rol y foto del local
    fun cargarPerfil() {
        val planPro = almacenamiento.tienePlanPro()
        val planProHasta = almacenamiento.obtenerPlanProHasta()
        _uiState.update {
            it.copy(
                nombre = almacenamiento.obtenerNombre(),
                nombreNegocio = almacenamiento.obtenerNombreNegocio(),
                rut = almacenamiento.obtenerRut(),
                correo = almacenamiento.obtenerCorreo(),
                telefono = almacenamiento.obtenerTelefono(),
                rubro = almacenamiento.obtenerRubro(),
                personasNegocio = textoPersonas(almacenamiento.obtenerPersonasNegocio()),
                intereses = almacenamiento.obtenerInteresesEncuesta().sorted(),
                nivel = almacenamiento.obtenerNivelEncuesta(),
                ubicacion = almacenamiento.obtenerUbicacionEncuesta(),
                respondioEncuesta = almacenamiento.existeEncuesta(),
                rol = almacenamiento.obtenerRol().nombreVisible,
                planPro = planPro,
                textoPlanPro = VigenciaPlanPro.textoActivoHasta(planProHasta),
                avisoVencimiento = if (planPro) {
                    VigenciaPlanPro.avisoVencimiento(planProHasta, VigenciaPlanPro.hoyEnChile())
                } else {
                    null
                },
                opcionesPanel = almacenamiento.obtenerRol().opcionesPanel(),
                puedeEliminarCuenta = almacenamiento.obtenerRol() != Rol.Administrador
            )
        }

        viewModelScope.launch {
            val fotoGuardada = fotoRepository.obtenerFoto()
            _uiState.update { it.copy(foto = fotoGuardada) }
        }

        // Se pide cada vez que se abre el Perfil por si cambió la ubicación en la encuesta
        cargarClima()

        cargarMisSolicitudes()
    }

    // Pide al servidor las solicitudes de cotización del usuario (también es la acción de Reintentar)
    fun cargarMisSolicitudes() {
        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update { it.copy(misSolicitudes = EstadoUi.Exito(emptyList())) }
            return
        }
        _uiState.update { it.copy(misSolicitudes = EstadoUi.Cargando) }
        viewModelScope.launch {
            val resultado = solicitudRepository.misSolicitudes()
            resultado.fold(
                onSuccess = { lista -> _uiState.update { it.copy(misSolicitudes = EstadoUi.Exito(lista)) } },
                onFailure = { error ->
                    _uiState.update { it.copy(misSolicitudes = EstadoUi.Error(textoDeError(error))) }
                }
            )
        }
    }

    // ---------- Eliminar mi cuenta ----------

    fun abrirDialogoEliminar() {
        if (!_uiState.value.puedeEliminarCuenta) return
        _uiState.update { it.copy(mostrarDialogoEliminar = true, textoConfirmacion = "", errorEliminar = null) }
    }

    // Mientras se elimina no se puede cerrar el diálogo
    fun cerrarDialogoEliminar() {
        if (_uiState.value.eliminandoCuenta) return
        _uiState.update { it.copy(mostrarDialogoEliminar = false, textoConfirmacion = "", errorEliminar = null) }
    }

    fun onTextoConfirmacionChange(texto: String) {
        _uiState.update { it.copy(textoConfirmacion = texto, errorEliminar = null) }
    }

    // Pide al servidor borrar la cuenta; si responde 204 borra todo lo del celular y avisa a la pantalla
    fun eliminarCuenta() {
        val actual = _uiState.value
        if (actual.eliminandoCuenta || !actual.puedeEliminarCuenta) return
        if (!actual.confirmacionValida) {
            _uiState.update { it.copy(errorEliminar = "Escribe $PALABRA_CONFIRMAR_ELIMINAR para confirmar") }
            return
        }

        _uiState.update { it.copy(eliminandoCuenta = true, errorEliminar = null) }
        viewModelScope.launch {
            try {
                usuarioRepository.eliminarMiCuenta()
                borrarDatosLocales()
                _uiState.update { it.copy(eliminandoCuenta = false, mostrarDialogoEliminar = false, cuentaEliminada = true) }
            } catch (e: UsuarioException) {
                // Ej. 503: la cuenta no se borró, se muestra el mensaje del servidor
                _uiState.update {
                    it.copy(eliminandoCuenta = false, errorEliminar = e.message ?: "No se pudo eliminar tu cuenta")
                }
            }
        }
    }

    // Borra sesión, token, encuesta, foto y favoritos del celular, y las recetas en memoria
    private suspend fun borrarDatosLocales() {
        almacenamiento.borrarTodo()
        CatalogoCache.limpiar()
        try {
            fotoRepository.borrarFoto()
            favoritoRepository.borrarTodos()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // La cuenta ya se borró en el servidor: se sigue al login aunque falle algo del celular
        }
    }

    fun cerrarSesion() {
        almacenamiento.cerrarSesion()
        // El próximo usuario debe recibir sus propias recetas (con o sin Plan Pro)
        CatalogoCache.limpiar()
    }

    // Genera la recomendación técnica para el taller según la temperatura actual y el lugar
    private fun textoCondicionesTaller(temperatura: Double, conUbicacion: Boolean, lugar: String): String {
        val grados = temperatura.toInt()
        val recomendacion = when {
            temperatura > 26.0 -> "Mantén las cremas refrigeradas antes de batir"
            temperatura < 16.0 -> "Ideal para templado de chocolate y laminado"
            else -> "Ideal para templado de chocolate"
        }
        val donde = when {
            !conUbicacion -> "Santiago (responde la encuesta con tu ubicación para ver el clima de tu taller)"
            // Si el GPS no dio nombre de lugar solo quedaron las coordenadas
            lugar.isBlank() -> "tu ubicación"
            else -> lugar
        }
        return "Condiciones del taller hoy en $donde: $grados °C — $recomendacion"
    }

    private fun textoPersonas(guardado: String): String {
        return if (guardado.isBlank() || guardado == "Prefiero no decirlo") {
            "No indicado"
        } else {
            guardado
        }
    }
}