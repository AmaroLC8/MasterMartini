package com.example.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CatalogoCache
import com.example.mastermartini.data.DatosEmpresa
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.model.VigenciaPlanPro
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Un beneficio del Plan Pro con una explicación corta
data class BeneficioPlanPro(
    val titulo: String,
    val descripcion: String
)

// Beneficios exclusivos del Plan Pro
val BENEFICIOS_PLAN_PRO = listOf(
    BeneficioPlanPro("Cursos intermedios y avanzados", "Todos los cursos online, no solo los básicos"),
    BeneficioPlanPro("Recetas exclusivas", "Pasos, ingredientes y video de las recetas PLAN PRO"),
    BeneficioPlanPro("Respuesta prioritaria del instructor", "Tus preguntas aparecen primero para el instructor")
)

// Beneficios transversales para todos los clientes B2B
const val TEXTO_CERTIFICADO_PARA_TODOS = "Certificado al completar cualquier curso: incluido para todos"
const val TEXTO_CALCULADORA_PARA_TODOS = "Calculadora de rendimiento en recetas: incluida para todos"

// Primera forma de tener el Plan Pro: lo activa Ventas sin costo si el cliente compra insumos cada mes
const val TEXTO_INCLUIDO_POR_COMPRAS = "Incluido si compras insumos cada mes (pídeselo a tu ejecutivo)"

// Estado de la pantalla de beneficios: precio, si ya tiene Plan Pro, usuario y beneficios
data class PlanProUiState(
    val precio: String = "",
    val tienePlanPro: Boolean = false,
    // "Plan Pro activo hasta el 2 de marzo de 2027" o "No tienes Plan Pro"
    val textoEstado: String = "",
    // "Vence en N días" o "Vence hoy" si quedan 7 días o menos
    val avisoVencimiento: String? = null,
    // Segunda forma de tenerlo: "O contrátalo por $9.990 al mes"
    val textoContratar: String = "",
    val nombreUsuario: String = "",
    val correoUsuario: String = "",
    val beneficios: List<BeneficioPlanPro> = BENEFICIOS_PLAN_PRO
)

// ViewModel de la pantalla "Beneficios del Plan Pro"
class PlanProViewModel(application: Application) : AndroidViewModel(application) {

    private val almacenamiento = AlmacenamientoLocal(application)
    private val usuarioRepository = UsuarioRepositoryRemoto()

    private val _uiState = MutableStateFlow(armarEstado())
    val uiState: StateFlow<PlanProUiState> = _uiState.asStateFlow()

    // Se llama al abrir la pantalla: muestra lo local y sincroniza con el servidor por si Ventas lo activó
    fun cargar() {
        _uiState.value = armarEstado()
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return
        val teniaPlanPro = almacenamiento.tienePlanPro()
        viewModelScope.launch {
            try {
                val usuario = usuarioRepository.obtenerPerfil(usuarioId)
                almacenamiento.guardarSesion(usuario)
                if (usuario.planPro != teniaPlanPro) CatalogoCache.limpiar()
                _uiState.value = armarEstado()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Falla silenciosa para no romper la pantalla si no hay red
            }
        }
    }

    private fun armarEstado(): PlanProUiState {
        val precio = formatearPesos(DatosEmpresa.PRECIO_PLAN_PRO)
        val tienePlanPro = almacenamiento.tienePlanPro()
        val hasta = almacenamiento.obtenerPlanProHasta()
        return PlanProUiState(
            precio = precio,
            tienePlanPro = tienePlanPro,
            textoEstado = if (tienePlanPro) VigenciaPlanPro.textoActivoHasta(hasta) else "No tienes Plan Pro",
            avisoVencimiento = if (tienePlanPro) {
                VigenciaPlanPro.avisoVencimiento(hasta, VigenciaPlanPro.hoyEnChile())
            } else {
                null
            },
            textoContratar = "O contrátalo por $precio al mes",
            nombreUsuario = almacenamiento.obtenerNombre(),
            correoUsuario = almacenamiento.obtenerCorreo()
        )
    }
}
