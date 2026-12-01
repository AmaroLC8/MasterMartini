package com.example.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.DatosEmpresa
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Un beneficio del Plan Pro con una explicación corta
data class BeneficioPlanPro(
    val titulo: String,
    val descripcion: String
)

// Beneficios que se muestran en la pantalla "Beneficios del Plan Pro"
val BENEFICIOS_PLAN_PRO = listOf(
    BeneficioPlanPro("Cursos intermedios y avanzados", "Todos los cursos online, no solo los básicos"),
    BeneficioPlanPro("Recetas exclusivas", "Pasos, ingredientes y video de las recetas PLAN PRO"),
    BeneficioPlanPro("Respuesta prioritaria del instructor", "Tus preguntas aparecen primero para el instructor"),
    BeneficioPlanPro("MasterClass exclusiva", "La masterclass destacada de Inicio"),
    BeneficioPlanPro("Calculadora de rendimiento", "Ajusta los ingredientes a la cantidad que necesitas")
)

// El certificado no es beneficio Pro: se muestra aparte
const val TEXTO_CERTIFICADO_PARA_TODOS = "Certificado al completar cualquier curso: incluido para todos"

// Estado de la pantalla de beneficios: precio, si ya tiene Plan Pro y la lista de beneficios
data class PlanProUiState(
    val precio: String = "",
    val tienePlanPro: Boolean = false,
    val beneficios: List<BeneficioPlanPro> = BENEFICIOS_PLAN_PRO
)

// ViewModel de la pantalla "Beneficios del Plan Pro"
class PlanProViewModel(application: Application) : AndroidViewModel(application) {

    private val almacenamiento = AlmacenamientoLocal(application)

    private val _uiState = MutableStateFlow(armarEstado())
    val uiState: StateFlow<PlanProUiState> = _uiState.asStateFlow()

    // Se llama al abrir la pantalla por si el Plan Pro cambió
    fun cargar() {
        _uiState.value = armarEstado()
    }

    private fun armarEstado(): PlanProUiState {
        return PlanProUiState(
            precio = formatearPesos(DatosEmpresa.PRECIO_PLAN_PRO),
            tienePlanPro = almacenamiento.tienePlanPro()
        )
    }
}
