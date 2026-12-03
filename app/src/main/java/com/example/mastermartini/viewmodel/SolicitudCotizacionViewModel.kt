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
import com.example.mastermartini.model.Solicitud
import com.example.mastermartini.model.comunaDesdeUbicacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado del formulario "Solicitar cotización" (hoja inferior)
data class SolicitudCotizacionUiState(
    val visible: Boolean = false,
    val productoId: Int? = null,
    val producto: String = "",
    val cantidad: String = "",
    val comuna: String = "",
    val comentario: String = "",
    val errorProducto: String? = null,
    val errorCantidad: String? = null,
    val errorComuna: String? = null,
    val errorComentario: String? = null,
    val enviando: Boolean = false,
    // Error del servidor: se muestra dentro de la hoja porque la hoja tapa el Snackbar
    val errorEnvio: String? = null,
    val mensajeSnackbar: String? = null
)

// ViewModel del formulario de cotización: valida cada campo y envía la solicitud al servidor
class SolicitudCotizacionViewModel(
    private val solicitudRepository: SolicitudRepository,
    private val almacenamiento: AlmacenamientoLocal
) : ViewModel() {

    private val _uiState = MutableStateFlow(SolicitudCotizacionUiState())
    val uiState: StateFlow<SolicitudCotizacionUiState> = _uiState.asStateFlow()

    // Abre la hoja con el producto (y la cantidad, si viene de la calculadora) ya escritos
    fun abrir(productoId: Int?, producto: String, cantidad: String = "") {
        _uiState.update { actual ->
            // La comuna que ya escribió se conserva; si está vacía se toma la de la encuesta
            val comuna = actual.comuna.ifBlank { comunaDesdeUbicacion(almacenamiento.obtenerUbicacionEncuesta()) }
            SolicitudCotizacionUiState(
                visible = true,
                productoId = productoId,
                producto = producto,
                cantidad = cantidad,
                comuna = comuna
            )
        }
    }

    // Cierra la hoja sin enviar (con el botón Cancelar, deslizando hacia abajo o con Atrás)
    fun cerrar() {
        _uiState.update { it.copy(visible = false) }
    }

    fun onProductoChange(texto: String) {
        _uiState.update { it.copy(producto = texto, errorProducto = validarProducto(texto), errorEnvio = null) }
    }

    fun onCantidadChange(texto: String) {
        _uiState.update { it.copy(cantidad = texto, errorCantidad = validarCantidad(texto), errorEnvio = null) }
    }

    fun onComunaChange(texto: String) {
        _uiState.update { it.copy(comuna = texto, errorComuna = validarComuna(texto), errorEnvio = null) }
    }

    fun onComentarioChange(texto: String) {
        _uiState.update { it.copy(comentario = texto, errorComentario = validarComentario(texto), errorEnvio = null) }
    }

    // Valida todos los campos y, si están bien, envía la solicitud
    fun enviar() {
        val actual = _uiState.value
        if (actual.enviando) return

        val errorProducto = validarProducto(actual.producto)
        val errorCantidad = validarCantidad(actual.cantidad)
        val errorComuna = validarComuna(actual.comuna)
        val errorComentario = validarComentario(actual.comentario)
        _uiState.update {
            it.copy(
                errorProducto = errorProducto,
                errorCantidad = errorCantidad,
                errorComuna = errorComuna,
                errorComentario = errorComentario
            )
        }
        val hayErrores = errorProducto != null || errorCantidad != null ||
            errorComuna != null || errorComentario != null
        if (hayErrores) return

        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update { it.copy(errorEnvio = "Debes iniciar sesión para pedir una cotización") }
            return
        }

        _uiState.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            val resultado = solicitudRepository.crear(
                productoId = actual.productoId,
                productoNombre = actual.producto.trim(),
                cantidad = actual.cantidad.trim(),
                comuna = actual.comuna.trim(),
                // El comentario es opcional: vacío se envía como null
                comentario = actual.comentario.trim().ifEmpty { null }
            )
            resultado.fold(
                onSuccess = {
                    // Se cierra la hoja, se limpia el formulario y la pantalla muestra el Snackbar
                    _uiState.update {
                        SolicitudCotizacionUiState(comuna = it.comuna, mensajeSnackbar = MENSAJE_ENVIADA)
                    }
                },
                onFailure = { error ->
                    // Si la hoja sigue abierta el error va dentro; si la cerraron, va al Snackbar
                    _uiState.update {
                        if (it.visible) {
                            it.copy(enviando = false, errorEnvio = textoDeError(error))
                        } else {
                            it.copy(enviando = false, mensajeSnackbar = textoDeError(error))
                        }
                    }
                }
            )
        }
    }

    fun snackbarMostrado() {
        _uiState.update { it.copy(mensajeSnackbar = null) }
    }

    companion object {
        const val MENSAJE_ENVIADA = "Solicitud enviada. Un ejecutivo te contactará pronto"

        // Producto: obligatorio y con el mismo largo máximo del backend
        fun validarProducto(texto: String): String? {
            val limpio = texto.trim()
            return when {
                limpio.isEmpty() -> "Escribe el producto que quieres cotizar"
                limpio.length > Solicitud.MAX_PRODUCTO ->
                    "El producto puede tener como máximo ${Solicitud.MAX_PRODUCTO} caracteres"
                else -> null
            }
        }

        // Cantidad: obligatoria y con al menos un número, por ejemplo "5 kg"
        fun validarCantidad(texto: String): String? {
            val limpio = texto.trim()
            return when {
                limpio.isEmpty() -> "Escribe la cantidad, por ejemplo 5 kg"
                limpio.none { caracter -> caracter.isDigit() } -> "Incluye un número en la cantidad, por ejemplo 5 kg"
                limpio.length > Solicitud.MAX_CANTIDAD ->
                    "La cantidad puede tener como máximo ${Solicitud.MAX_CANTIDAD} caracteres"
                else -> null
            }
        }

        // Comuna: obligatoria, al menos 3 letras y solo letras, espacios, puntos, guiones o apóstrofos
        fun validarComuna(texto: String): String? {
            val limpio = texto.trim()
            val caracteresValidos = limpio.all { caracter -> caracter.isLetter() || caracter in " .-'" }
            return when {
                limpio.isEmpty() -> "Escribe tu comuna"
                !caracteresValidos -> "La comuna solo puede tener letras y espacios"
                limpio.count { caracter -> caracter.isLetter() } < 3 -> "La comuna debe tener al menos 3 letras"
                limpio.length > Solicitud.MAX_COMUNA ->
                    "La comuna puede tener como máximo ${Solicitud.MAX_COMUNA} caracteres"
                else -> null
            }
        }

        // Comentario: opcional, solo se revisa el largo máximo
        fun validarComentario(texto: String): String? {
            return if (texto.trim().length > Solicitud.MAX_COMENTARIO) {
                "El comentario puede tener como máximo ${Solicitud.MAX_COMENTARIO} caracteres"
            } else {
                null
            }
        }

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                SolicitudCotizacionViewModel(
                    solicitudRepository = SolicitudRepository(),
                    almacenamiento = AlmacenamientoLocal(application)
                )
            }
        }
    }
}
