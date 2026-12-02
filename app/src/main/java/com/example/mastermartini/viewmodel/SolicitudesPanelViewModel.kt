package com.example.mastermartini.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.SolicitudRepository
import com.example.mastermartini.data.textoDeError
import com.example.mastermartini.model.EstadoSolicitud
import com.example.mastermartini.model.Solicitud
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado del panel de solicitudes de cotización (Ventas y Administrador)
data class SolicitudesPanelUiState(
    val estado: EstadoUi<List<Solicitud>> = EstadoUi.Cargando,
    // null = todas las solicitudes
    val filtro: EstadoSolicitud? = null,
    // Ids de las solicitudes que se están actualizando (para desactivar sus botones)
    val actualizando: Set<Long> = emptySet(),
    val mensajeSnackbar: String? = null
)

// ViewModel del panel donde Ventas y el Administrador revisan y atienden las solicitudes
class SolicitudesPanelViewModel(
    private val solicitudRepository: SolicitudRepository,
    private val almacenamiento: AlmacenamientoLocal
) : ViewModel() {

    private val _uiState = MutableStateFlow(SolicitudesPanelUiState())
    val uiState: StateFlow<SolicitudesPanelUiState> = _uiState.asStateFlow()

    // Carga en curso: si se cambia el filtro rápido, la anterior se cancela
    private var trabajoCarga: Job? = null

    init {
        cargar()
    }

    // Pide al servidor las solicitudes con el filtro elegido
    fun cargar() {
        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update { it.copy(estado = EstadoUi.Error("Debes iniciar sesión para ver las solicitudes")) }
            return
        }

        _uiState.update { it.copy(estado = EstadoUi.Cargando) }
        trabajoCarga?.cancel()
        trabajoCarga = viewModelScope.launch {
            val resultado = solicitudRepository.listar(_uiState.value.filtro)
            resultado.fold(
                onSuccess = { lista -> _uiState.update { it.copy(estado = EstadoUi.Exito(lista)) } },
                onFailure = { error -> _uiState.update { it.copy(estado = EstadoUi.Error(textoDeError(error))) } }
            )
        }
    }

    // Cambia el filtro (null = todas) y vuelve a pedir la lista
    fun elegirFiltro(filtro: EstadoSolicitud?) {
        if (filtro == _uiState.value.filtro) return
        _uiState.update { it.copy(filtro = filtro) }
        cargar()
    }

    // Cambia el estado de una solicitud y actualiza la tarjeta sin recargar toda la lista
    fun cambiarEstado(solicitud: Solicitud, nuevoEstado: EstadoSolicitud) {
        if (solicitud.id in _uiState.value.actualizando) return
        if (solicitud.estadoSolicitud == nuevoEstado) return

        _uiState.update { it.copy(actualizando = it.actualizando + solicitud.id) }
        viewModelScope.launch {
            val resultado = solicitudRepository.cambiarEstado(solicitud.id, nuevoEstado)
            resultado.fold(
                onSuccess = { actualizada ->
                    _uiState.update { actual ->
                        actual.copy(
                            estado = reemplazarEnLista(actual.estado, actualizada, actual.filtro),
                            actualizando = actual.actualizando - solicitud.id,
                            mensajeSnackbar = "Estado cambiado a ${nuevoEstado.nombreVisible}"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(actualizando = it.actualizando - solicitud.id, mensajeSnackbar = textoDeError(error))
                    }
                }
            )
        }
    }

    // Pone la solicitud actualizada en la lista; si ya no cumple el filtro, la saca
    private fun reemplazarEnLista(
        estado: EstadoUi<List<Solicitud>>,
        actualizada: Solicitud,
        filtro: EstadoSolicitud?
    ): EstadoUi<List<Solicitud>> {
        if (estado !is EstadoUi.Exito) return estado
        val sigueEnElFiltro = filtro == null || actualizada.estadoSolicitud == filtro
        val nuevaLista = if (sigueEnElFiltro) {
            estado.datos.map { otra -> if (otra.id == actualizada.id) actualizada else otra }
        } else {
            estado.datos.filter { otra -> otra.id != actualizada.id }
        }
        return EstadoUi.Exito(nuevaLista)
    }

    fun snackbarMostrado() {
        _uiState.update { it.copy(mensajeSnackbar = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                SolicitudesPanelViewModel(
                    solicitudRepository = SolicitudRepository(),
                    almacenamiento = AlmacenamientoLocal(application)
                )
            }
        }
    }
}
