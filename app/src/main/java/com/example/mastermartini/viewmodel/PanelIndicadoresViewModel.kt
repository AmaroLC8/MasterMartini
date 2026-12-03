package com.example.mastermartini.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mastermartini.data.IndicadoresRepository
import com.example.mastermartini.model.CalculosIndicadores
import com.example.mastermartini.model.ResumenIndicadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado del panel: Cargando, Error (con Reintentar) o Exito con el resumen listo para mostrar
data class PanelIndicadoresUiState(
    val estado: EstadoUi<ResumenIndicadores> = EstadoUi.Cargando,
    // true mientras se actualiza sin borrar lo que ya se ve
    val actualizando: Boolean = false
)

// ViewModel del panel de indicadores de Admin y Ventas
class PanelIndicadoresViewModel(
    private val indicadoresRepository: IndicadoresRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PanelIndicadoresUiState())
    val uiState: StateFlow<PanelIndicadoresUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    // Carga desde cero (al abrir y con Reintentar)
    fun cargar() {
        _uiState.update { it.copy(estado = EstadoUi.Cargando) }
        pedirIndicadores()
    }

    // Botón Actualizar: deja los datos a la vista mientras llegan los nuevos
    fun actualizar() {
        val actual = _uiState.value
        if (actual.actualizando || actual.estado is EstadoUi.Cargando) return
        if (actual.estado !is EstadoUi.Exito) {
            cargar()
            return
        }
        _uiState.update { it.copy(actualizando = true) }
        pedirIndicadores()
    }

    private fun pedirIndicadores() {
        viewModelScope.launch {
            val indicadores = indicadoresRepository.obtenerIndicadores()
            val nuevoEstado = if (indicadores.todosFallaron) {
                // Si no llegó nada se muestra el primer mensaje (ej. sin conexión)
                EstadoUi.Error(
                    indicadores.errorUsuarios ?: indicadores.errorSolicitudes ?: indicadores.errorCursos
                        ?: "No se pudieron cargar los indicadores"
                )
            } else {
                EstadoUi.Exito(CalculosIndicadores.resumir(indicadores))
            }
            _uiState.update { it.copy(estado = nuevoEstado, actualizando = false) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PanelIndicadoresViewModel(indicadoresRepository = IndicadoresRepository())
            }
        }
    }
}
