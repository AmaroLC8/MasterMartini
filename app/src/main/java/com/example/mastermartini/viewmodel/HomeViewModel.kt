package com.example.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CatalogoCache
import com.example.mastermartini.data.CursoRepository
import com.example.mastermartini.data.FavoritoRepository
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.data.local.MasterMartiniDatabase
import com.example.mastermartini.data.textoDeError
import com.example.mastermartini.model.AccesoPlanPro
import com.example.mastermartini.model.Curso
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ViewModel de la pantalla principal: recetas del servidor y favoritos desde Room
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val cursoRepository = CursoRepository()
    private val favoritoRepository = FavoritoRepository(
        MasterMartiniDatabase.getInstance(application).favoritoDao()
    )
    private val usuarioRepository = UsuarioRepositoryRemoto()
    private val almacenamiento = AlmacenamientoLocal(application)

    // Recetas del servidor: Cargando, Exito (lista) o Error (con Reintentar)
    private val _cursos = MutableStateFlow<EstadoUi<List<Curso>>>(EstadoUi.Cargando)
    val cursos: StateFlow<EstadoUi<List<Curso>>> = _cursos.asStateFlow()

    val favoritos: StateFlow<List<Int>> = favoritoRepository.obtenerIdsFavoritos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalFavoritos: StateFlow<Int> = favoritoRepository.contarFavoritos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // La MasterClass destacada solo se reproduce con Plan Pro (o siendo Instructor o Administrador)
    private val _puedeVerMasterclass = MutableStateFlow(calcularAccesoMasterclass())
    val puedeVerMasterclass: StateFlow<Boolean> = _puedeVerMasterclass.asStateFlow()

    init {
        cargarCursos(forzarRecarga = false)
    }

    // Se llama al volver a Inicio: lee lo local y refresca el perfil por si Ventas activó Plan Pro
    fun actualizarAccesoMasterclass() {
        _puedeVerMasterclass.value = calcularAccesoMasterclass()
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return
        val teniaPlanPro = almacenamiento.tienePlanPro()
        viewModelScope.launch {
            try {
                val usuario = usuarioRepository.obtenerPerfil(usuarioId)
                almacenamiento.guardarSesion(usuario)
                if (usuario.planPro != teniaPlanPro) CatalogoCache.limpiar()
                _puedeVerMasterclass.value = calcularAccesoMasterclass()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Falla silenciosa para no interrumpir la pantalla principal
            }
        }
    }

    private fun calcularAccesoMasterclass(): Boolean {
        return AccesoPlanPro.puedeVerMasterclass(almacenamiento.tienePlanPro(), almacenamiento.obtenerRol())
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
