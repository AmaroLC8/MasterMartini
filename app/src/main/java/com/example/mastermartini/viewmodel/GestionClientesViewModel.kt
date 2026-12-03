package com.example.mastermartini.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.DatosEmpresa
import com.example.mastermartini.data.ProveedorRepositorios
import com.example.mastermartini.data.UsuarioException
import com.example.mastermartini.data.UsuarioRepository
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.Usuario
import com.example.mastermartini.model.VigenciaPlanPro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer

// Estado del panel de gestión de clientes, filtro por rubro, filtro "Por vencer" y Plan Pro
data class GestionClientesUiState(
    val estado: EstadoUi<List<Usuario>> = EstadoUi.Cargando,
    val busqueda: String = "",
    val rubrosDisponibles: List<String> = emptyList(),
    val rubroSeleccionado: String? = null,
    // Filtro rápido: solo clientes con Plan Pro que vence en 7 días o menos
    val soloPorVencer: Boolean = false,
    // Fecha de hoy en Chile ("yyyy-MM-dd") para calcular los avisos de vencimiento
    val hoy: String = "",
    // Precio mensual ya formateado para el motivo "Pagado $9.990 al mes"
    val precioPlanPro: String = formatearPesos(DatosEmpresa.PRECIO_PLAN_PRO),
    val guardando: Set<Long> = emptySet(),
    val mensajeSnackbar: String? = null
)

// ViewModel del panel de clientes: búsqueda, filtros y activar, extender o quitar el Plan Pro
class GestionClientesViewModel(
    private val usuarioRepository: UsuarioRepository,
    private val almacenamiento: AlmacenamientoLocal,
    // true si se abre desde Indicadores con "Ver clientes por vencer"
    soloPorVencerAlAbrir: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(GestionClientesUiState(soloPorVencer = soloPorVencerAlAbrir))
    val uiState: StateFlow<GestionClientesUiState> = _uiState.asStateFlow()

    private var clientes: List<Usuario> = emptyList()

    init {
        cargar()
    }

    // Obtiene el listado de clientes desde el repositorio validando la sesión activa
    fun cargar() {
        // Se recalcula al recargar por si la app quedó abierta de un día para otro
        _uiState.update { it.copy(estado = EstadoUi.Cargando, hoy = VigenciaPlanPro.hoyEnChile()) }
        viewModelScope.launch {
            try {
                verificarSesion()
                clientes = usuarioRepository.listarUsuarios(Rol.Cliente)
                val rubros = extraerRubros(clientes)
                _uiState.update { actual ->
                    val rubroActivo = actual.rubroSeleccionado?.takeIf { r -> r in rubros }
                    actual.copy(
                        rubrosDisponibles = rubros,
                        rubroSeleccionado = rubroActivo,
                        estado = EstadoUi.Exito(filtrar(actual.copy(rubroSeleccionado = rubroActivo)))
                    )
                }
            } catch (e: UsuarioException) {
                _uiState.update { it.copy(estado = EstadoUi.Error(e.message ?: "No se pudo cargar la lista")) }
            }
        }
    }

    // Sin sesión iniciada no hay token, así que se avisa antes de llamar al servidor
    private fun verificarSesion() {
        if (almacenamiento.obtenerIdUsuario() == null) throw UsuarioException.AccesoDenegado()
    }

    fun onBusquedaChange(texto: String) {
        _uiState.update { actual ->
            val nuevoEstado = if (actual.estado is EstadoUi.Exito) {
                EstadoUi.Exito(filtrar(actual.copy(busqueda = texto)))
            } else {
                actual.estado
            }
            actual.copy(busqueda = texto, estado = nuevoEstado)
        }
    }

    fun onRubroSeleccionado(rubro: String?) {
        _uiState.update { actual ->
            val nuevoRubro = if (rubro == null || actual.rubroSeleccionado == rubro) null else rubro
            val nuevoEstado = if (actual.estado is EstadoUi.Exito) {
                EstadoUi.Exito(filtrar(actual.copy(rubroSeleccionado = nuevoRubro)))
            } else {
                actual.estado
            }
            actual.copy(rubroSeleccionado = nuevoRubro, estado = nuevoEstado)
        }
    }

    // Enciende o apaga el filtro "Por vencer" (se combina con la búsqueda y el rubro)
    fun onPorVencerChange() {
        _uiState.update { actual ->
            val nuevoValor = !actual.soloPorVencer
            val nuevoEstado = if (actual.estado is EstadoUi.Exito) {
                EstadoUi.Exito(filtrar(actual.copy(soloPorVencer = nuevoValor)))
            } else {
                actual.estado
            }
            actual.copy(soloPorVencer = nuevoValor, estado = nuevoEstado)
        }
    }

    private fun extraerRubros(lista: List<Usuario>): List<String> =
        lista.map { it.rubro.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

    // Aplica búsqueda, rubro y "Por vencer" según el estado recibido
    private fun filtrar(filtros: GestionClientesUiState): List<Usuario> {
        val buscado = normalizar(filtros.busqueda).trim()
        val rubroNormalizado = filtros.rubroSeleccionado?.let(::normalizar)
        return clientes.filter { usuario ->
            val coincidePorVencer = !filtros.soloPorVencer ||
                    (usuario.planPro && VigenciaPlanPro.estaPorVencer(usuario.planProHasta, filtros.hoy))
            val coincideRubro = rubroNormalizado == null || normalizar(usuario.rubro) == rubroNormalizado
            val coincideTexto = buscado.isEmpty() ||
                    normalizar(usuario.nombre).contains(buscado) ||
                    normalizar(usuario.nombreNegocio).contains(buscado) ||
                    normalizar(usuario.correo).contains(buscado) ||
                    normalizar(usuario.rubro).contains(buscado)
            coincideRubro && coincideTexto && coincidePorVencer
        }
    }

    private fun normalizar(texto: String): String {
        val separado = Normalizer.normalize(texto, Normalizer.Form.NFD)
        return separado.replace(Regex("\\p{Mn}"), "").lowercase()
    }

    // Activa (sin plan) o extiende (con plan) el Plan Pro por 1, 3 o 12 meses con el motivo elegido
    fun activarPlanPro(cliente: Usuario, meses: Int, motivo: String) {
        if (cliente.id in _uiState.value.guardando) return
        if (meses !in VigenciaPlanPro.MESES_PERMITIDOS) {
            _uiState.update { it.copy(mensajeSnackbar = "Elige 1, 3 o 12 meses") }
            return
        }
        if (motivo != VigenciaPlanPro.MOTIVO_COMPRAS && motivo != VigenciaPlanPro.MOTIVO_PAGO) {
            _uiState.update { it.copy(mensajeSnackbar = "Elige el motivo del Plan Pro") }
            return
        }
        val accion = if (cliente.planPro) "extendido" else "activado"
        guardarPlanPro(cliente) {
            val actualizado = usuarioRepository.cambiarPlanPro(cliente.id, true, meses, motivo)
            val fecha = VigenciaPlanPro.formatearFecha(actualizado.planProHasta)
            val hasta = if (fecha.isEmpty()) "" else " hasta el $fecha"
            actualizado to "Plan Pro $accion para ${cliente.nombre}$hasta"
        }
    }

    // Quita el Plan Pro desde ya (la pantalla pide confirmación antes de llamar)
    fun quitarPlanPro(cliente: Usuario) {
        if (cliente.id in _uiState.value.guardando) return
        guardarPlanPro(cliente) {
            val actualizado = usuarioRepository.cambiarPlanPro(cliente.id, false)
            actualizado to "Plan Pro quitado a ${cliente.nombre}"
        }
    }

    // Marca al cliente como "guardando", llama al servidor y muestra el resultado o el error
    private fun guardarPlanPro(cliente: Usuario, llamada: suspend () -> Pair<Usuario, String>) {
        _uiState.update { it.copy(guardando = it.guardando + cliente.id) }
        viewModelScope.launch {
            try {
                verificarSesion()
                val (actualizado, mensaje) = llamada()
                reemplazarCliente(actualizado)
                _uiState.update { it.copy(mensajeSnackbar = mensaje) }
            } catch (e: UsuarioException) {
                _uiState.update { it.copy(mensajeSnackbar = e.message ?: "No se pudo guardar el Plan Pro") }
            } finally {
                _uiState.update { it.copy(guardando = it.guardando - cliente.id) }
            }
        }
    }

    private fun reemplazarCliente(nuevo: Usuario) {
        clientes = clientes.map { usuario -> if (usuario.id == nuevo.id) nuevo else usuario }
        val rubros = extraerRubros(clientes)
        _uiState.update { actual ->
            val rubroActivo = actual.rubroSeleccionado?.takeIf { r -> r in rubros }
            actual.copy(
                rubrosDisponibles = rubros,
                rubroSeleccionado = rubroActivo,
                estado = EstadoUi.Exito(filtrar(actual.copy(rubroSeleccionado = rubroActivo)))
            )
        }
    }

    fun snackbarMostrado() {
        _uiState.update { it.copy(mensajeSnackbar = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = crearFactory(soloPorVencer = false)

        // Igual que Factory, pero puede abrir con el filtro "Por vencer" ya encendido
        fun crearFactory(soloPorVencer: Boolean): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                GestionClientesViewModel(
                    usuarioRepository = ProveedorRepositorios.usuarioRepository,
                    almacenamiento = AlmacenamientoLocal(application),
                    soloPorVencerAlAbrir = soloPorVencer
                )
            }
        }
    }
}