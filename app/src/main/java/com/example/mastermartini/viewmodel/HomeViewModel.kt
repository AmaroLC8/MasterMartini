package com.example.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CapacitacionRepository
import com.example.mastermartini.data.CatalogoCache
import com.example.mastermartini.data.CursoRepository
import com.example.mastermartini.data.FavoritoRepository
import com.example.mastermartini.data.InscripcionRepository
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.textoDeError
import com.example.mastermartini.model.Capacitacion
import com.example.mastermartini.model.Curso
import com.example.mastermartini.model.recomendarCursos
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ViewModel de la pantalla principal: recetas del servidor, cursos recomendados y favoritos desde Room
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val cursoRepository = CursoRepository()
    private val favoritoRepository = FavoritoRepository(
        MasterMartiniDatabase.getInstance(application).favoritoDao()
    )
    private val usuarioRepository = UsuarioRepositoryRemoto()
    private val almacenamiento = AlmacenamientoLocal(application)
    private val capacitacionRepository = CapacitacionRepository()
    private val inscripcionRepository = InscripcionRepository()

    // Cursos de capacitación y cursos en los que ya está inscrito (base de las recomendaciones)
    private var catalogoCapacitaciones: List<Capacitacion> = emptyList()
    private var idsInscritos: Set<Int> = emptySet()

    // Recetas del servidor: Cargando, Exito (lista) o Error (con Reintentar)
    private val _cursos = MutableStateFlow<EstadoUi<List<Curso>>>(EstadoUi.Cargando)
    val cursos: StateFlow<EstadoUi<List<Curso>>> = _cursos.asStateFlow()

    // Hasta 3 cursos de capacitación recomendados según la encuesta
    private val _cursosRecomendados = MutableStateFlow<List<Capacitacion>>(emptyList())
    val cursosRecomendados: StateFlow<List<Capacitacion>> = _cursosRecomendados.asStateFlow()

    private val _tieneEncuesta = MutableStateFlow(almacenamiento.existeEncuesta())
    val tieneEncuesta: StateFlow<Boolean> = _tieneEncuesta.asStateFlow()

    val favoritos: StateFlow<List<Int>> = favoritoRepository.obtenerIdsFavoritos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalFavoritos: StateFlow<Int> = favoritoRepository.contarFavoritos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        cargarCursos(forzarRecarga = false)
    }

    // Se llama al volver a Inicio: sincroniza perfil/encuesta y recalcula cursos recomendados
    fun sincronizarPerfil() {
        actualizarRecomendaciones()
        cargarDatosRecomendaciones()
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return
        val teniaPlanPro = almacenamiento.tienePlanPro()
        viewModelScope.launch {
            try {
                val usuario = usuarioRepository.obtenerPerfil(usuarioId)
                almacenamiento.guardarSesion(usuario)
                actualizarRecomendaciones()
                if (usuario.planPro != teniaPlanPro) {
                    CatalogoCache.limpiar()
                    cargarCursos(forzarRecarga = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Falla silenciosa para no interrumpir la pantalla principal
            }
        }
    }

    // Recalcula con lo que ya hay en memoria (encuesta, cursos e inscripciones)
    private fun actualizarRecomendaciones() {
        val respondio = almacenamiento.existeEncuesta()
        _tieneEncuesta.value = respondio
        _cursosRecomendados.value = if (respondio) {
            recomendarCursos(
                cursos = catalogoCapacitaciones,
                intereses = almacenamiento.obtenerInteresesEncuesta(),
                nivel = almacenamiento.obtenerNivelEncuesta(),
                idsInscritos = idsInscritos,
                limite = 3
            )
        } else {
            emptyList()
        }
    }

    // Pide los cursos y las inscripciones al servidor y recalcula las recomendaciones
    private fun cargarDatosRecomendaciones() {
        // Sin encuesta no hay nada que recomendar: no se llama al servidor
        if (!almacenamiento.existeEncuesta()) return
        viewModelScope.launch {
            // Si fallan los cursos la sección no se muestra (Inicio sigue funcionando)
            catalogoCapacitaciones = capacitacionRepository.obtenerCapacitacionesRemotas().getOrDefault(emptyList())
            idsInscritos = cursosInscritos()
            actualizarRecomendaciones()
        }
    }

    // Ids de los cursos en que ya está inscrito; si falla, se recomienda igual sin excluir
    private suspend fun cursosInscritos(): Set<Int> {
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return emptySet()
        return inscripcionRepository.misInscripciones(usuarioId)
            .getOrDefault(emptyList())
            .map { inscripcion -> inscripcion.cursoId }
            .toSet()
    }

    // Acción del botón Reintentar: vuelve a pedir las recetas al servidor
    fun reintentar() {
        cargarCursos(forzarRecarga = true)
    }

    // Lee las recetas (de memoria si ya llegaron antes) y actualiza el estado
    private fun cargarCursos(forzarRecarga: Boolean) {
        _cursos.value = EstadoUi.Cargando
        viewModelScope.launch {
            cursoRepository.obtenerRecetas(forzarRecarga).fold(
                onSuccess = { lista -> _cursos.value = EstadoUi.Exito(lista) },
                onFailure = { error -> _cursos.value = EstadoUi.Error(textoDeError(error)) }
            )
        }
    }

    // Agrega o quita una receta de favoritos en Room
    fun alternarFavorito(cursoId: Int) {
        viewModelScope.launch {
            if (favoritos.value.contains(cursoId)) {
                favoritoRepository.quitar(cursoId)
            } else {
                favoritoRepository.agregar(cursoId)
            }
        }
    }
}