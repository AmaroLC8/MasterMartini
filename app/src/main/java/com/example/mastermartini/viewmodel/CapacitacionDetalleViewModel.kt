package com.example.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.CapacitacionRepository
import com.example.mastermartini.data.CatalogoCache
import com.example.mastermartini.data.CertificadoGenerador
import com.example.mastermartini.data.InscripcionRepository
import com.example.mastermartini.data.MENSAJE_SIN_CONEXION
import com.example.mastermartini.data.PreguntaRepository
import com.example.mastermartini.data.ServidorException
import com.example.mastermartini.data.ProductoRepository
import com.example.mastermartini.data.UsuarioRepositoryRemoto
import com.example.mastermartini.model.AccesoPlanPro
import com.example.mastermartini.model.Capacitacion
import com.example.mastermartini.model.Certificado
import com.example.mastermartini.model.Inscripcion
import com.example.mastermartini.model.Pregunta
import com.example.mastermartini.model.Producto
import com.example.mastermartini.model.Rol
import com.example.mastermartini.model.VigenciaPlanPro
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

// Estado de la pantalla de detalle de un curso online
data class CapacitacionDetalleUiState(
    val cargando: Boolean = true,
    val capacitacion: Capacitacion? = null,
    val cursoNoExiste: Boolean = false,
    val errorCarga: String? = null,
    val producto: Producto? = null,
    val modulosAbiertos: Set<Int> = emptySet(),
    val puedeEditar: Boolean = false,
    val puedeEliminar: Boolean = false,
    val tienePlanPro: Boolean = false,
    // Plan Pro vigente, Instructor o Administrador (regla de AccesoPlanPro)
    val accesoPro: Boolean = false,
    // Último día del Plan Pro guardado, para decir cuándo venció
    val planProHasta: String? = null,
    val nombreUsuario: String = "",
    val rubroUsuario: String = "",
    val mostrarConfirmacionEliminar: Boolean = false,
    val eliminando: Boolean = false,
    val mensajeError: String? = null,
    val inscripcion: Inscripcion? = null,
    val procesando: Boolean = false,
    val mostrarConfirmacionCancelar: Boolean = false,
    val mensajeErrorInscripcion: String? = null,
    val preguntas: List<Pregunta> = emptyList(),
    val cargandoPreguntas: Boolean = false,
    val errorPreguntas: String? = null,
    val textoPregunta: String = "",
    val errorPregunta: String? = null,
    val enviandoPregunta: Boolean = false,
    val preguntaAEliminar: Pregunta? = null,
    val mensajeSnackbar: String? = null,
    // Certificado abierto en el diálogo (null = diálogo cerrado)
    val certificado: Certificado? = null,
    val generandoPdf: Boolean = false,
    val generandoImagen: Boolean = false,
    // Aviso que se muestra dentro del diálogo del certificado
    val mensajeCertificado: String? = null,
    // Dirección del PDF recién guardado, para la acción "Abrir" del aviso
    val pdfParaAbrir: String? = null,
    // Dirección del PNG listo para que la pantalla abra "Compartir"
    val imagenParaCompartir: String? = null
) {
    val estaInscrito: Boolean
        get() = inscripcion != null

    val totalLecciones: Int
        get() = capacitacion?.totalLecciones ?: 0

    val leccionesCompletadas: Int
        get() = (inscripcion?.leccionesCompletadas?.size ?: 0).coerceAtMost(totalLecciones)

    val porcentaje: Int
        get() = inscripcion?.porcentaje(totalLecciones) ?: 0

    // Curso Pro sin acceso: el servidor lo mandó bloqueado o el usuario no tiene acceso
    val sinAccesoAlContenido: Boolean
        get() {
            val curso = capacitacion ?: return false
            return !curso.esGratis && (curso.contenidoBloqueado || !accesoPro)
        }

    // Inscrito en un curso Pro sin plan vigente: se muestra la tarjeta "Tu Plan Pro venció"
    val mostrarPlanProVencido: Boolean
        get() = estaInscrito && sinAccesoAlContenido

    val textoPlanProVencido: String
        get() = VigenciaPlanPro.textoPlanProVencido(planProHasta)
}

// ViewModel que gestiona el detalle del curso online, permisos e inscripciones del usuario
class CapacitacionDetalleViewModel(application: Application) : AndroidViewModel(application) {

    private val capacitacionRepository = CapacitacionRepository()
    private val inscripcionRepository = InscripcionRepository()
    private val almacenamiento = AlmacenamientoLocal(application)
    private val productoRepository = ProductoRepository()
    private val preguntaRepository = PreguntaRepository()
    private val certificadoGenerador = CertificadoGenerador(application)
    private val usuarioRepository = UsuarioRepositoryRemoto()

    private val _uiState = MutableStateFlow(
        CapacitacionDetalleUiState(
            tienePlanPro = almacenamiento.tienePlanPro(),
            accesoPro = calcularAccesoPro(),
            planProHasta = almacenamiento.obtenerPlanProHasta(),
            nombreUsuario = almacenamiento.obtenerNombre(),
            rubroUsuario = almacenamiento.obtenerRubro()
        )
    )
    val uiState: StateFlow<CapacitacionDetalleUiState> = _uiState.asStateFlow()

    // Carga el curso por primera vez; si ya está cargado no lo vuelve a pedir
    fun cargarCapacitacion(id: Int) {
        if (_uiState.value.capacitacion?.id == id) return
        pedirCapacitacion(id)
    }

    // Acción del botón Reintentar cuando falló la conexión
    fun reintentarCarga(id: Int) {
        pedirCapacitacion(id)
    }

    // Pide el curso al servidor y arma el estado con su insumo, permisos e inscripción
    private fun pedirCapacitacion(id: Int) {
        _uiState.update { it.copy(cargando = true, cursoNoExiste = false, errorCarga = null) }

        viewModelScope.launch {
            val resultado = capacitacionRepository.obtenerCapacitacionPorIdRemoto(id)
            resultado.fold(
                onSuccess = { capacitacion ->
                    _uiState.value = CapacitacionDetalleUiState(
                        cargando = false,
                        capacitacion = capacitacion,
                        modulosAbiertos = setOf(0),
                        puedeEditar = calcularPuedeEditar(capacitacion),
                        puedeEliminar = calcularPuedeEliminar(),
                        tienePlanPro = almacenamiento.tienePlanPro(),
                        accesoPro = calcularAccesoPro(),
                        planProHasta = almacenamiento.obtenerPlanProHasta(),
                        nombreUsuario = almacenamiento.obtenerNombre(),
                        rubroUsuario = almacenamiento.obtenerRubro(),
                        inscripcion = buscarMiInscripcion(id)
                    )
                    cargarPreguntas(id)
                    // En un curso Pro se confirma con el servidor si el plan sigue vigente
                    if (!capacitacion.esGratis) refrescarPerfil()
                    cargarProductoDelCurso(capacitacion.insumoPrincipal)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            capacitacion = null,
                            cursoNoExiste = esCursoNoEncontrado(error),
                            errorCarga = if (esCursoNoEncontrado(error)) null else textoErrorCarga(error)
                        )
                    }
                }
            )
        }
    }

    // Recarga el curso al volver de editarlo, conservando los módulos abiertos
    fun recargarCapacitacion(id: Int) {
        viewModelScope.launch {
            val resultado = capacitacionRepository.obtenerCapacitacionPorIdRemoto(id)
            resultado.fold(
                onSuccess = { capacitacion ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            capacitacion = capacitacion,
                            cursoNoExiste = false,
                            errorCarga = null,
                            puedeEditar = calcularPuedeEditar(capacitacion),
                            puedeEliminar = calcularPuedeEliminar(),
                            tienePlanPro = almacenamiento.tienePlanPro(),
                            accesoPro = calcularAccesoPro(),
                            planProHasta = almacenamiento.obtenerPlanProHasta(),
                            nombreUsuario = almacenamiento.obtenerNombre(),
                            rubroUsuario = almacenamiento.obtenerRubro(),
                            inscripcion = buscarMiInscripcion(id)
                        )
                    }
                    cargarPreguntas(id)
                    cargarProductoDelCurso(capacitacion.insumoPrincipal)
                },
                onFailure = { error ->
                    if (esCursoNoEncontrado(error)) {
                        // Lo borraron mientras estaba abierto
                        _uiState.update { it.copy(cargando = false, capacitacion = null, cursoNoExiste = true) }
                    } else if (_uiState.value.capacitacion != null) {
                        // Se mantiene lo que ya se ve y se avisa con un Snackbar
                        _uiState.update { it.copy(mensajeSnackbar = textoErrorCarga(error)) }
                    } else {
                        _uiState.update { it.copy(cargando = false, errorCarga = textoErrorCarga(error)) }
                    }
                }
            )
        }
    }

    // Regla de acceso a cursos Pro con los datos guardados en el celular
    private fun calcularAccesoPro(): Boolean {
        return AccesoPlanPro.puedeVerCursoPro(almacenamiento.tienePlanPro(), almacenamiento.obtenerRol())
    }

    // Pide el perfil al servidor por si el Plan Pro venció o Ventas lo activó; sin red se queda con lo guardado
    private suspend fun refrescarPerfil() {
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return
        val teniaPlanPro = almacenamiento.tienePlanPro()
        try {
            val usuario = usuarioRepository.obtenerPerfil(usuarioId)
            almacenamiento.guardarSesion(usuario)
            // Si cambió el Plan Pro, las recetas en memoria quedaron con el acceso antiguo
            if (usuario.planPro != teniaPlanPro) CatalogoCache.limpiar()
            _uiState.update {
                it.copy(
                    tienePlanPro = usuario.planPro,
                    accesoPro = AccesoPlanPro.puedeVerCursoPro(usuario.planPro, usuario.rol),
                    planProHasta = usuario.planProHasta
                )
            }
            // Ahora sí hay acceso pero el curso llegó sin videos: se vuelve a pedir
            val curso = _uiState.value.capacitacion
            if (_uiState.value.accesoPro && curso != null && curso.contenidoBloqueado) {
                traerCursoConVideos(curso.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Falla silenciosa: el curso se sigue viendo con los datos guardados
        }
    }

    // Vuelve a pedir el curso para que lleguen los videos; si falla, se queda el que ya se ve
    private suspend fun traerCursoConVideos(id: Int) {
        val curso = capacitacionRepository.obtenerCapacitacionPorIdRemoto(id).getOrNull() ?: return
        _uiState.update { it.copy(capacitacion = curso) }
    }

    // Busca el producto principal del curso; si no se puede cargar, el curso se ve igual sin su tarjeta
    private suspend fun cargarProductoDelCurso(nombre: String) {
        val producto = productoRepository.obtenerProductoPorNombre(nombre).getOrNull()
        _uiState.update { it.copy(producto = producto) }
    }

    // El servidor responde 404 cuando el curso no existe o fue eliminado
    private fun esCursoNoEncontrado(error: Throwable): Boolean {
        return error is ServidorException && error.codigo == 404
    }

    private fun textoErrorCarga(error: Throwable): String {
        if (error is ServidorException) {
            return error.mensajeServidor ?: error.message ?: MENSAJE_SIN_CONEXION
        }
        return error.message ?: MENSAJE_SIN_CONEXION
    }

    private fun calcularPuedeEditar(capacitacion: Capacitacion): Boolean {
        val rol = almacenamiento.obtenerRol()
        return rol.puedeEditarCurso(capacitacion.instructorId, almacenamiento.obtenerIdUsuario())
    }

    // Eliminar no depende del curso: solo el administrador puede hacerlo
    private fun calcularPuedeEliminar(): Boolean {
        return almacenamiento.obtenerRol().puedeEliminarCursos
    }

    fun abrirConfirmacionEliminar() {
        _uiState.update { it.copy(mostrarConfirmacionEliminar = true, mensajeError = null) }
    }

    fun cerrarConfirmacionEliminar() {
        _uiState.update { it.copy(mostrarConfirmacionEliminar = false) }
    }

    // Elimina el curso en el microservicio validando sesión activa
    fun eliminarCurso(onEliminado: () -> Unit) {
        val capacitacion = _uiState.value.capacitacion ?: return
        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update {
                it.copy(
                    mostrarConfirmacionEliminar = false,
                    mensajeError = "Debes iniciar sesión como administrador"
                )
            }
            return
        }

        _uiState.update {
            it.copy(mostrarConfirmacionEliminar = false, eliminando = true, mensajeError = null)
        }
        viewModelScope.launch {
            val resultado = capacitacionRepository.eliminarCapacitacion(capacitacion.id)
            resultado.fold(
                onSuccess = {
                    _uiState.update { it.copy(eliminando = false) }
                    onEliminado()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(eliminando = false, mensajeError = textoDelError(error)) }
                }
            )
        }
    }

    private fun textoDelError(error: Throwable): String {
        if (error is ServidorException) {
            return when (error.codigo) {
                403 -> "Solo el administrador puede eliminar cursos"
                503 -> "El servicio de usuarios no está disponible"
                else -> error.mensajeServidor ?: error.message ?: "No se pudo eliminar el curso"
            }
        }
        return error.message ?: "No se pudo eliminar el curso"
    }

    private suspend fun buscarMiInscripcion(cursoId: Int): Inscripcion? {
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return null
        val inscripciones = inscripcionRepository.misInscripciones(usuarioId).getOrNull() ?: return null
        return inscripciones.find { inscripcion -> inscripcion.cursoId == cursoId }
    }

    // Registra la inscripción en el curso validando Plan Pro desde el servidor
    fun inscribirse() {
        val capacitacion = _uiState.value.capacitacion ?: return
        if (_uiState.value.procesando) return
        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update { it.copy(mensajeErrorInscripcion = "Debes iniciar sesión para inscribirte") }
            return
        }

        _uiState.update { it.copy(procesando = true, mensajeErrorInscripcion = null) }
        viewModelScope.launch {
            val resultado = inscripcionRepository.inscribirse(capacitacion.id)
            resultado.fold(
                onSuccess = { inscripcionNueva ->
                    _uiState.update { it.copy(procesando = false, inscripcion = inscripcionNueva) }
                },
                onFailure = { error ->
                    if (error is ServidorException && error.codigo == 409) {
                        val existente = buscarMiInscripcion(capacitacion.id)
                        _uiState.update { it.copy(procesando = false, inscripcion = existente) }
                    } else {
                        val texto = textoErrorInscripcion(
                            error,
                            mensaje403 = "Necesitas el Plan Pro para este curso. Pídele a nuestro equipo de ventas que lo active"
                        )
                        _uiState.update { it.copy(procesando = false, mensajeErrorInscripcion = texto) }
                    }
                }
            )
        }
    }

    // Actualiza en el servidor el estado visto/pendiente de una lección
    fun alternarLeccion(modulo: Int, leccion: Int) {
        val inscripcion = _uiState.value.inscripcion ?: return
        if (almacenamiento.obtenerIdUsuario() == null) return
        // Una lección con candado no se puede marcar
        if (estaBloqueada(modulo, leccion)) return
        val completada = !inscripcion.estaCompletada(modulo, leccion)

        viewModelScope.launch {
            val resultado = inscripcionRepository.marcarLeccion(
                inscripcionId = inscripcion.id,
                modulo = modulo,
                leccion = leccion,
                completada = completada
            )
            resultado.fold(
                onSuccess = { inscripcionActualizada ->
                    _uiState.update {
                        it.copy(inscripcion = inscripcionActualizada, mensajeErrorInscripcion = null)
                    }
                },
                onFailure = { error ->
                    if (error is ServidorException && error.codigo == 403) {
                        // Plan Pro vencido: el check no cambia, se avisa y se confirma el plan con el servidor
                        _uiState.update { it.copy(mensajeSnackbar = error.mensajeServidor ?: MENSAJE_PLAN_PRO_VENCIDO) }
                        refrescarPerfil()
                    } else {
                        _uiState.update { it.copy(mensajeErrorInscripcion = textoErrorInscripcion(error)) }
                    }
                }
            )
        }
    }

    fun abrirConfirmacionCancelar() {
        _uiState.update { it.copy(mostrarConfirmacionCancelar = true, mensajeErrorInscripcion = null) }
    }

    fun cerrarConfirmacionCancelar() {
        _uiState.update { it.copy(mostrarConfirmacionCancelar = false) }
    }

    // Cancela la inscripción vigente del usuario en el servidor
    fun cancelarInscripcion() {
        val inscripcion = _uiState.value.inscripcion ?: return
        if (almacenamiento.obtenerIdUsuario() == null) return

        _uiState.update {
            it.copy(mostrarConfirmacionCancelar = false, procesando = true, mensajeErrorInscripcion = null)
        }
        viewModelScope.launch {
            val resultado = inscripcionRepository.cancelar(inscripcion.id)
            resultado.fold(
                onSuccess = {
                    _uiState.update { it.copy(procesando = false, inscripcion = null) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(procesando = false, mensajeErrorInscripcion = textoErrorInscripcion(error))
                    }
                }
            )
        }
    }

    private fun textoErrorInscripcion(error: Throwable, mensaje403: String? = null): String {
        if (error is ServidorException) {
            if (error.codigo == 403 && mensaje403 != null) {
                return mensaje403
            }
            return error.mensajeServidor ?: error.message ?: "No se pudo completar la acción"
        }
        return error.message ?: "No se pudo completar la acción"
    }

    // ---------- Preguntas al instructor ----------

    // Pide al servidor las preguntas del curso; también sirve para reintentar
    fun cargarPreguntas(cursoId: Int) {
        _uiState.update { it.copy(cargandoPreguntas = true, errorPreguntas = null) }
        viewModelScope.launch {
            val resultado = preguntaRepository.listarDelCurso(cursoId)
            resultado.fold(
                onSuccess = { lista ->
                    _uiState.update { it.copy(cargandoPreguntas = false, preguntas = lista) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(cargandoPreguntas = false, errorPreguntas = textoErrorInscripcion(error))
                    }
                }
            )
        }
    }

    // Guarda lo que escribe el usuario sin pasar del límite de caracteres
    fun onTextoPreguntaChange(texto: String) {
        _uiState.update {
            it.copy(textoPregunta = texto.take(Pregunta.MAX_CARACTERES), errorPregunta = null)
        }
    }

    // Valida el texto y envía la pregunta; si sale bien la agrega al inicio de la lista
    fun enviarPregunta() {
        val estado = _uiState.value
        val capacitacion = estado.capacitacion ?: return
        if (estado.enviandoPregunta) return

        val texto = estado.textoPregunta.trim()
        if (texto.isEmpty()) {
            _uiState.update { it.copy(errorPregunta = "Escribe tu pregunta antes de enviarla") }
            return
        }
        if (!estado.estaInscrito) {
            _uiState.update { it.copy(errorPregunta = "Inscríbete para hacer preguntas") }
            return
        }
        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update { it.copy(errorPregunta = "Debes iniciar sesión para hacer preguntas") }
            return
        }

        _uiState.update { it.copy(enviandoPregunta = true, errorPregunta = null) }
        viewModelScope.launch {
            val resultado = preguntaRepository.preguntar(capacitacion.id, texto)
            resultado.fold(
                onSuccess = { preguntaNueva ->
                    _uiState.update {
                        it.copy(
                            enviandoPregunta = false,
                            preguntas = listOf(preguntaNueva) + it.preguntas,
                            textoPregunta = "",
                            mensajeSnackbar = "Tu pregunta fue enviada al instructor"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(enviandoPregunta = false, mensajeSnackbar = textoErrorInscripcion(error))
                    }
                }
            )
        }
    }

    // Solo el autor de la pregunta o el administrador ven el botón de eliminar
    fun puedeEliminarPregunta(pregunta: Pregunta): Boolean {
        if (almacenamiento.obtenerRol() == Rol.Administrador) return true
        val usuarioId = almacenamiento.obtenerIdUsuario() ?: return false
        return pregunta.usuarioId == usuarioId
    }

    fun abrirConfirmacionEliminarPregunta(pregunta: Pregunta) {
        _uiState.update { it.copy(preguntaAEliminar = pregunta) }
    }

    fun cerrarConfirmacionEliminarPregunta() {
        _uiState.update { it.copy(preguntaAEliminar = null) }
    }

    // Borra en el servidor la pregunta confirmada en el diálogo
    fun eliminarPregunta() {
        val pregunta = _uiState.value.preguntaAEliminar ?: return
        _uiState.update { it.copy(preguntaAEliminar = null) }
        if (almacenamiento.obtenerIdUsuario() == null) {
            _uiState.update { it.copy(mensajeSnackbar = "Debes iniciar sesión para eliminar preguntas") }
            return
        }

        viewModelScope.launch {
            val resultado = preguntaRepository.eliminar(pregunta.id)
            resultado.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            preguntas = it.preguntas.filter { actual -> actual.id != pregunta.id },
                            mensajeSnackbar = "Pregunta eliminada"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(mensajeSnackbar = textoErrorInscripcion(error)) }
                }
            )
        }
    }

    // La pantalla avisa que ya mostró el Snackbar para no repetirlo
    fun snackbarMostrado() {
        _uiState.update { it.copy(mensajeSnackbar = null) }
    }

    // ---------- Certificado: ver, descargar y compartir ----------

    // Arma el certificado con la fecha de hoy; solo si está inscrito y completó el 100 %
    fun abrirCertificado() {
        val estado = _uiState.value
        val capacitacion = estado.capacitacion ?: return
        val inscripcion = estado.inscripcion ?: return
        if (estado.porcentaje < 100) return

        val certificado = Certificado.crear(
            nombreAlumno = estado.nombreUsuario,
            rubro = estado.rubroUsuario,
            tituloCurso = capacitacion.titulo,
            totalLecciones = estado.totalLecciones,
            cursoId = capacitacion.id,
            inscripcionId = inscripcion.id,
            fechaEmision = fechaDeHoy()
        )
        _uiState.update { it.copy(certificado = certificado) }
    }

    fun cerrarCertificado() {
        _uiState.update { it.copy(certificado = null, mensajeCertificado = null, pdfParaAbrir = null) }
    }

    // Calendar funciona desde Android 7 (java.time necesita Android 8)
    private fun fechaDeHoy(): String {
        val hoy = Calendar.getInstance()
        return Certificado.formatearFecha(
            dia = hoy.get(Calendar.DAY_OF_MONTH),
            mes = hoy.get(Calendar.MONTH) + 1,
            anio = hoy.get(Calendar.YEAR)
        )
    }

    // No se genera otro archivo mientras uno está en proceso
    private fun estaGenerando(): Boolean {
        return _uiState.value.generandoPdf || _uiState.value.generandoImagen
    }

    // Genera el PDF y avisa dónde quedó; el aviso trae la acción "Abrir"
    fun descargarCertificadoPdf() {
        val certificado = _uiState.value.certificado ?: return
        if (estaGenerando()) return

        _uiState.update { it.copy(generandoPdf = true, mensajeCertificado = null, pdfParaAbrir = null) }
        viewModelScope.launch {
            val resultado = certificadoGenerador.guardarPdf(certificado)
            resultado.fold(
                onSuccess = { guardado ->
                    val mensaje = if (guardado.enDescargas) {
                        "Certificado guardado en Descargas"
                    } else {
                        "Certificado guardado en la carpeta de la app: ${guardado.carpeta}"
                    }
                    _uiState.update {
                        it.copy(generandoPdf = false, mensajeCertificado = mensaje, pdfParaAbrir = guardado.uri)
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            generandoPdf = false,
                            mensajeCertificado = "No se pudo guardar el certificado. Inténtalo de nuevo"
                        )
                    }
                }
            )
        }
    }

    // Genera la imagen PNG; la pantalla la comparte al ver imagenParaCompartir
    fun compartirCertificado() {
        val certificado = _uiState.value.certificado ?: return
        if (estaGenerando()) return

        _uiState.update { it.copy(generandoImagen = true, mensajeCertificado = null, pdfParaAbrir = null) }
        viewModelScope.launch {
            val resultado = certificadoGenerador.crearImagenParaCompartir(certificado)
            resultado.fold(
                onSuccess = { uri ->
                    _uiState.update { it.copy(generandoImagen = false, imagenParaCompartir = uri) }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            generandoImagen = false,
                            mensajeCertificado = "No se pudo preparar el certificado para compartir. Inténtalo de nuevo"
                        )
                    }
                }
            )
        }
    }

    // La pantalla ya abrió "Compartir" con la imagen
    fun imagenCompartida() {
        _uiState.update { it.copy(imagenParaCompartir = null) }
    }

    // No hay ninguna app para compartir (caso raro)
    fun avisarSinAppParaCompartir() {
        _uiState.update {
            it.copy(imagenParaCompartir = null, mensajeCertificado = "No encontramos una app para compartir")
        }
    }

    // Se tocó "Abrir" pero el celular no tiene lector de PDF
    fun avisarSinAppParaPdf() {
        _uiState.update {
            it.copy(mensajeCertificado = "No encontramos una app para abrir PDF. El archivo sigue guardado")
        }
    }

    // La pantalla avisa que ya mostró el aviso del certificado
    fun mensajeCertificadoMostrado() {
        _uiState.update { it.copy(mensajeCertificado = null, pdfParaAbrir = null) }
    }

    fun estaVista(indiceModulo: Int, indiceLeccion: Int): Boolean {
        return _uiState.value.inscripcion?.estaCompletada(indiceModulo, indiceLeccion) == true
    }

    fun alternarModulo(indice: Int) {
        val abiertos = _uiState.value.modulosAbiertos
        val nuevosAbiertos = if (abiertos.contains(indice)) {
            abiertos - indice
        } else {
            abiertos + indice
        }
        _uiState.value = _uiState.value.copy(modulosAbiertos = nuevosAbiertos)
    }

    private fun esPrimeraLeccion(indiceModulo: Int, indiceLeccion: Int): Boolean {
        return indiceModulo == 0 && indiceLeccion == 0
    }

    // La primera lección de un curso Pro es muestra gratis si no está inscrito o si no tiene acceso
    fun esMuestraGratis(indiceModulo: Int, indiceLeccion: Int): Boolean {
        val estado = _uiState.value
        val capacitacion = estado.capacitacion ?: return false
        if (capacitacion.esGratis || !esPrimeraLeccion(indiceModulo, indiceLeccion)) return false
        return !estado.estaInscrito || estado.sinAccesoAlContenido
    }

    // Curso Pro: sin acceso queda con candado aunque esté inscrito; con acceso, hasta inscribirse (salvo la muestra)
    fun estaBloqueada(indiceModulo: Int, indiceLeccion: Int): Boolean {
        val estado = _uiState.value
        val capacitacion = estado.capacitacion ?: return false
        if (capacitacion.esGratis || esPrimeraLeccion(indiceModulo, indiceLeccion)) return false
        return estado.sinAccesoAlContenido || !estado.estaInscrito
    }

    companion object {
        // Por si el servidor responde 403 sin mensaje
        const val MENSAJE_PLAN_PRO_VENCIDO =
            "Tu Plan Pro venció. Renuévalo para continuar este curso; tu avance quedó guardado"
    }
}