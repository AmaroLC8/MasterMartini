package com.example.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.ChecklistRepository
import com.example.mastermartini.data.CursoRepository
import com.example.mastermartini.data.ProductoRepository
import com.example.mastermartini.data.esNoEncontrado
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.textoDeError
import com.example.mastermartini.model.AccesoPlanPro
import com.example.mastermartini.model.CalculadoraRendimiento
import com.example.mastermartini.model.Curso
import com.example.mastermartini.model.Producto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado de carga de un detalle: cargando, no existe (404) o error con Reintentar
data class EstadoCargaDetalle(
    val cargando: Boolean = true,
    val noExiste: Boolean = false,
    val errorCarga: String? = null
)

// Estado de la calculadora de rendimiento (beneficio Plan Pro)
data class CalculadoraUiState(
    val disponible: Boolean = false,
    val rendimientoBase: Double? = null,
    val textoCantidad: String = "",
    val errorCantidad: String? = null,
    val multiplicador: Double = 1.0,
    val ingredientes: List<String> = emptyList()
) {
    // Si el rendimiento no trae número (por ejemplo "Para compartir"), se usan multiplicadores
    val usaMultiplicadores: Boolean
        get() = rendimientoBase == null
}

// ViewModel del detalle de receta: la receta y su insumo vienen del servidor; los checklists, de Room
class DetalleViewModel(application: Application) : AndroidViewModel(application) {

    private val cursoRepository = CursoRepository()
    private val checklistRepository = ChecklistRepository(
        MasterMartiniDatabase.getInstance(application).checklistDao()
    )
    private val productoRepository = ProductoRepository()
    private val almacenamiento = AlmacenamientoLocal(application)

    private val _curso = MutableStateFlow<Curso?>(null)
    val curso: StateFlow<Curso?> = _curso.asStateFlow()

    private val _marcados = MutableStateFlow<List<Int>>(emptyList())
    val marcados: StateFlow<List<Int>> = _marcados.asStateFlow()

    private val _pasosCompletados = MutableStateFlow<List<Int>>(emptyList())
    val pasosCompletados: StateFlow<List<Int>> = _pasosCompletados.asStateFlow()

    private val _productoInsumo = MutableStateFlow<Producto?>(null)
    val productoInsumo: StateFlow<Producto?> = _productoInsumo.asStateFlow()

    private val _carga = MutableStateFlow(EstadoCargaDetalle())
    val carga: StateFlow<EstadoCargaDetalle> = _carga.asStateFlow()

    private val _calculadora = MutableStateFlow(CalculadoraUiState())
    val calculadora: StateFlow<CalculadoraUiState> = _calculadora.asStateFlow()

    private var idActual: Int? = null
    private var trabajoChecklist: Job? = null
    private var trabajoPasos: Job? = null

    // Carga la receta, su producto insumo y suscribe los checklists persistidos en Room
    fun cargarCurso(id: Int) {
        if (idActual == id && _curso.value != null) return
        idActual = id
        pedirReceta(id, forzarRecarga = false)
        escucharChecklists(id)
    }

    // Acción del botón Reintentar
    fun reintentar() {
        val id = idActual ?: return
        pedirReceta(id, forzarRecarga = true)
    }

    private fun pedirReceta(id: Int, forzarRecarga: Boolean) {
        _carga.value = EstadoCargaDetalle(cargando = true)
        viewModelScope.launch {
            cursoRepository.obtenerRecetaPorId(id, forzarRecarga).fold(
                onSuccess = { receta ->
                    _curso.value = receta
                    _carga.value = EstadoCargaDetalle(cargando = false)
                    // La calculadora parte con los ingredientes originales de la receta
                    _calculadora.value = CalculadoraUiState(
                        disponible = AccesoPlanPro.puedeUsarCalculadora(almacenamiento.tienePlanPro()),
                        rendimientoBase = CalculadoraRendimiento.numeroDelRendimiento(receta.rendimiento),
                        ingredientes = receta.ingredientes
                    )
                    // Si el producto no se puede cargar, la receta se muestra igual sin su tarjeta
                    _productoInsumo.value = productoRepository.obtenerProductoPorNombre(receta.insumo).getOrNull()
                },
                onFailure = { error ->
                    _curso.value = null
                    _productoInsumo.value = null
                    _carga.value = if (esNoEncontrado(error)) {
                        EstadoCargaDetalle(cargando = false, noExiste = true)
                    } else {
                        EstadoCargaDetalle(cargando = false, errorCarga = textoDeError(error))
                    }
                }
            )
        }
    }

    // Los ingredientes marcados y pasos completados se guardan en Room por id de receta
    private fun escucharChecklists(id: Int) {
        trabajoChecklist?.cancel()
        trabajoChecklist = viewModelScope.launch {
            checklistRepository.obtenerMarcados(id).collect { listaMarcados ->
                _marcados.value = listaMarcados
            }
        }

        trabajoPasos?.cancel()
        trabajoPasos = viewModelScope.launch {
            checklistRepository.obtenerPasosCompletados(id).collect { listaPasos ->
                _pasosCompletados.value = listaPasos
            }
        }
    }

    // Cambia el estado marcado de un ingrediente en Room
    fun alternarIngrediente(indice: Int) {
        val cursoActual = _curso.value ?: return
        val estabaMarcado = _marcados.value.contains(indice)

        viewModelScope.launch {
            checklistRepository.marcar(cursoActual.id, indice, !estabaMarcado)
        }
    }

    fun reiniciarChecklist() {
        val cursoActual = _curso.value ?: return
        viewModelScope.launch {
            checklistRepository.reiniciar(cursoActual.id)
        }
    }

    // Valida la cantidad que escribe el usuario y recalcula los ingredientes
    fun onCantidadChange(texto: String) {
        val receta = _curso.value ?: return
        val base = _calculadora.value.rendimientoBase ?: return
        if (!_calculadora.value.disponible) return

        val cantidad = CalculadoraRendimiento.leerCantidad(texto)
        val error = when {
            texto.isBlank() -> null
            cantidad == null -> "Escribe un número mayor que 0, por ejemplo 80"
            else -> null
        }
        // Sin una cantidad válida se muestran los ingredientes originales
        val ingredientes = if (cantidad == null) {
            receta.ingredientes
        } else {
            CalculadoraRendimiento.escalarIngredientes(
                receta.ingredientes,
                CalculadoraRendimiento.factor(base, cantidad)
            )
        }
        _calculadora.update {
            it.copy(textoCantidad = texto, errorCantidad = error, ingredientes = ingredientes)
        }
    }

    // Recalcula los ingredientes con un multiplicador (x0,5, x1, x2 o x3)
    fun elegirMultiplicador(multiplicador: Double) {
        val receta = _curso.value ?: return
        if (!_calculadora.value.disponible) return
        val ingredientes = CalculadoraRendimiento.escalarIngredientes(receta.ingredientes, multiplicador)
        _calculadora.update { it.copy(multiplicador = multiplicador, ingredientes = ingredientes) }
    }

    // Cantidad del insumo según la calculadora, para prellenar "Solicitar cotización"
    fun cantidadInsumoCalculada(): String {
        val receta = _curso.value ?: return ""
        return CalculadoraRendimiento.cantidadDelInsumo(_calculadora.value.ingredientes, receta.insumo)
    }

    // Cambia el estado completado de un paso en Room
    fun alternarPaso(indice: Int) {
        val cursoActual = _curso.value ?: return
        val estabaCompletado = _pasosCompletados.value.contains(indice)

        viewModelScope.launch {
            checklistRepository.marcarPaso(cursoActual.id, indice, !estabaCompletado)
        }
    }

    fun reiniciarPasos() {
        val cursoActual = _curso.value ?: return
        viewModelScope.launch {
            checklistRepository.reiniciarPasos(cursoActual.id)
        }
    }
}
