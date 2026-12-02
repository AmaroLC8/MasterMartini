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
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.textoDeError
import com.example.mastermartini.model.OpcionPanel
import com.example.mastermartini.model.Solicitud
import com.example.mastermartini.model.VigenciaPlanPro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val misSolicitudes: EstadoUi<List<Solicitud>> = EstadoUi.Cargando
)

// ViewModel del perfil que consolida sesión local, foto, conteo en Room y clima desde Open-Meteo
class PerfilViewModel(application: Application) : AndroidViewModel(application) {

    private val almacenamiento = AlmacenamientoLocal(application)
    private val fotoRepository = FotoRepository(application)
    private val favoritoRepository = FavoritoRepository(
        MasterMartiniDatabase.getInstance(application).favoritoDao()
    )
    private val climaRepository = ClimaRepository()
    private val solicitudRepository = SolicitudRepository()

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            favoritoRepository.contarFavoritos().collect { total ->
                _uiState.update { it.copy(totalFavoritos = total) }
            }
        }

        viewModelScope.launch {
            val temperatura = climaRepository.obtenerTemperaturaActual()
            if (temperatura != null) {
                _uiState.update { it.copy(condicionesTaller = textoCondicionesTaller(temperatura)) }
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
                opcionesPanel = almacenamiento.obtenerRol().opcionesPanel()
            )
        }

        viewModelScope.launch {
            val fotoGuardada = fotoRepository.obtenerFoto()
            _uiState.update { it.copy(foto = fotoGuardada) }
        }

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

    fun cerrarSesion() {
        almacenamiento.cerrarSesion()
        // El próximo usuario debe recibir sus propias recetas (con o sin Plan Pro)
        CatalogoCache.limpiar()
    }

    // Genera la recomendación técnica para el taller según la temperatura actual
    private fun textoCondicionesTaller(temperatura: Double): String {
        val grados = temperatura.toInt()
        val recomendacion = when {
            temperatura > 26.0 -> "Mantén las cremas refrigeradas antes de batir"
            temperatura < 16.0 -> "Ideal para templado de chocolate y laminado"
            else -> "Ideal para templado de chocolate"
        }
        return "Condiciones del taller hoy en Santiago: $grados °C — $recomendacion"
    }

    private fun textoPersonas(guardado: String): String {
        return if (guardado.isBlank() || guardado == "Prefiero no decirlo") {
            "No indicado"
        } else {
            guardado
        }
    }
}