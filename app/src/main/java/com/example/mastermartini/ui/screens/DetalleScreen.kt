package com.example.mastermartini.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.ui.components.TarjetaError
import com.example.mastermartini.ui.components.TarjetaNoDisponible
import com.example.mastermartini.ui.components.ChipOpcion
import com.example.mastermartini.ui.components.ContactoVentas
import com.example.mastermartini.ui.components.HojaSolicitudCotizacion
import com.example.mastermartini.ui.components.DatoConIcono
import com.example.mastermartini.ui.components.EtiquetaAcceso
import com.example.mastermartini.ui.components.EtiquetaVegana
import com.example.mastermartini.ui.components.ImagenCabeceraCatalogo
import com.example.mastermartini.ui.components.TarjetaCandadoPlanPro
import com.example.mastermartini.ui.theme.*
import com.example.mastermartini.model.CalculadoraRendimiento
import com.example.mastermartini.viewmodel.CalculadoraUiState
import com.example.mastermartini.viewmodel.DetalleViewModel
import com.example.mastermartini.viewmodel.SolicitudCotizacionViewModel

// Pantalla de detalle de receta con video, checklist de ingredientes y pasos en Room
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    cursoId: Int,
    viewModel: DetalleViewModel,
    solicitudViewModel: SolicitudCotizacionViewModel,
    onVolver: () -> Unit,
    onVerProducto: (Int) -> Unit,
    onVerPlanPro: () -> Unit
) {
    LaunchedEffect(cursoId) {
        viewModel.cargarCurso(cursoId)
    }

    val curso by viewModel.curso.collectAsState()
    val marcados by viewModel.marcados.collectAsState()
    val pasosCompletados by viewModel.pasosCompletados.collectAsState()
    val productoInsumo by viewModel.productoInsumo.collectAsState()
    val carga by viewModel.carga.collectAsState()
    val calculadora by viewModel.calculadora.collectAsState()
    val solicitud by solicitudViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Muestra "Solicitud enviada..." cuando el ViewModel del formulario lo pide
    LaunchedEffect(solicitud.mensajeSnackbar) {
        val mensaje = solicitud.mensajeSnackbar
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            solicitudViewModel.snackbarMostrado()
        }
    }

    // Abre la cotización con el insumo de la receta y la cantidad que dio la calculadora
    fun abrirCotizacion() {
        val receta = curso ?: return
        solicitudViewModel.abrir(
            productoId = productoInsumo?.id,
            producto = receta.insumo,
            cantidad = viewModel.cantidadInsumoCalculada()
        )
    }

    Scaffold(
        containerColor = BlancoHueso,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = curso?.titulo ?: "Receta",
                        fontWeight = FontWeight.Bold,
                        color = BlancoPuro,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = BlancoPuro
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VerdeItaliano,
                    titleContentColor = BlancoPuro,
                    navigationIconContentColor = BlancoPuro
                )
            )
        }
    ) { innerPadding ->
        val cursoActual = curso

        if (cursoActual == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                // Cargando, 404 o error de conexión con Reintentar
                val errorCarga = carga.errorCarga
                when {
                    carga.noExiste -> TarjetaNoDisponible(
                        titulo = "Esta receta ya no está disponible",
                        onVolver = onVolver
                    )
                    errorCarga != null -> TarjetaError(
                        mensaje = errorCarga,
                        onReintentar = { viewModel.reintentar() }
                    )
                    else -> CircularProgressIndicator(color = VerdeItaliano)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Imagen principal de la receta antes de la ficha descriptiva
                ImagenCabeceraCatalogo(
                    imagenUrl = cursoActual.imagenUrl,
                    descripcion = cursoActual.titulo,
                    categoriaOTema = cursoActual.categoria,
                    alto = 190.dp,
                    contentScale = ContentScale.Crop,
                    forma = RoundedCornerShape(14.dp)
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = BlancoPuro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cursoActual.categoria,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlancoPuro,
                                modifier = Modifier
                                    .background(VerdeItaliano, RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                            if (cursoActual.soloPlanPro) {
                                EtiquetaAcceso(esGratis = false, tamanoTexto = 15)
                            }
                            if (cursoActual.esVegano) {
                                EtiquetaVegana(tamanoTexto = 15)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = cursoActual.titulo,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = cursoActual.descripcion,
                            fontSize = 16.sp,
                            color = TextoOscuro
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val producto = productoInsumo
                        if (producto != null) {
                            OutlinedButton(
                                onClick = { onVerProducto(producto.id) },
                                border = BorderStroke(1.dp, VerdeItaliano),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = VerdeOscuro),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Insumo Master Martini: ${cursoActual.insumo}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null
                                )
                            }
                        } else {
                            Text(
                                text = "Insumo Master Martini: ${cursoActual.insumo}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = VerdeItaliano
                            )
                        }
                        Text(
                            text = "Formulado por: ${cursoActual.chef}",
                            fontSize = 16.sp,
                            color = TextoOscuro
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DatoConIcono(icono = Icons.Filled.Schedule, texto = cursoActual.duracion)
                            DatoConIcono(icono = Icons.Filled.Restaurant, texto = cursoActual.rendimiento)
                            DatoConIcono(
                                icono = Icons.Filled.SignalCellularAlt,
                                texto = "Dificultad: ${cursoActual.dificultad}"
                            )
                        }
                    }
                }

                if (cursoActual.bloqueada) {
                    // El servidor no mandó pasos, ingredientes ni video: se muestra el candado
                    TarjetaCandadoPlanPro(
                        titulo = "Receta exclusiva del Plan Pro",
                        descripcion = "Con el Plan Pro ves los pasos, los ingredientes y el video de esta receta.",
                        onVerBeneficios = onVerPlanPro
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            tint = VerdeItaliano,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Video de la receta",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoOscuro
                        )
                    }
                    ReproductorVideoLocal(videoUrl = cursoActual.videoUrl)

                    TarjetaCalculadora(
                        rendimiento = cursoActual.rendimiento,
                        calculadora = calculadora,
                        onCantidadChange = { texto -> viewModel.onCantidadChange(texto) },
                        onElegirMultiplicador = { multiplicador -> viewModel.elegirMultiplicador(multiplicador) },
                        onVerPlanPro = onVerPlanPro,
                        onSolicitarCotizacion = { abrirCotizacion() }
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBasket,
                            contentDescription = null,
                            tint = VerdeItaliano,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ingredientes",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoOscuro
                        )
                    }

                    val totalIngredientes = cursoActual.ingredientes.size
                    val totalListos = marcados.size

                    val progreso = if (totalIngredientes > 0) {
                        totalListos.toFloat() / totalIngredientes
                    } else {
                        0f
                    }
                    val progresoAnimado by animateFloatAsState(
                        targetValue = progreso,
                        label = "progresoIngredientes"
                    )

                    Text(
                        text = "$totalListos de $totalIngredientes ingredientes listos",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VerdeOscuro
                    )
                    LinearProgressIndicator(
                        progress = { progresoAnimado },
                        color = VerdeItaliano,
                        trackColor = GrisBorde,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )

                    Column {
                        // Ingredientes ajustados por la calculadora (o los originales)
                        calculadora.ingredientes.forEachIndexed { indice, ingrediente ->
                            val estaMarcado = marcados.contains(indice)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = estaMarcado,
                                        role = Role.Checkbox,
                                        onValueChange = { viewModel.alternarIngrediente(indice) }
                                    )
                            ) {
                                Checkbox(
                                    checked = estaMarcado,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = VerdeItaliano,
                                        uncheckedColor = VerdeOscuro,
                                        checkmarkColor = BlancoPuro
                                    )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = ingrediente,
                                    fontSize = 16.sp,
                                    color = if (estaMarcado) Color(0xFF666666) else TextoOscuro,
                                    textDecoration = if (estaMarcado) TextDecoration.LineThrough else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (totalListos > 0) {
                        TextButton(
                            onClick = { viewModel.reiniciarChecklist() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Reiniciar lista",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RojoItaliano
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = VerdeItaliano,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Paso a paso",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoOscuro
                        )
                    }

                    val totalPasos = cursoActual.pasos.size
                    val totalCompletados = pasosCompletados.size

                    val progresoPasos = if (totalPasos > 0) {
                        totalCompletados.toFloat() / totalPasos
                    } else {
                        0f
                    }
                    val progresoPasosAnimado by animateFloatAsState(
                        targetValue = progresoPasos,
                        label = "progresoPasos"
                    )

                    Text(
                        text = "$totalCompletados de $totalPasos pasos completados",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VerdeOscuro
                    )
                    LinearProgressIndicator(
                        progress = { progresoPasosAnimado },
                        color = VerdeItaliano,
                        trackColor = GrisBorde,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )

                    Column {
                        cursoActual.pasos.forEachIndexed { indice, paso ->
                            FilaPaso(
                                numero = indice + 1,
                                texto = paso,
                                completado = pasosCompletados.contains(indice),
                                onAlternar = { viewModel.alternarPaso(indice) }
                            )
                        }
                    }

                    if (totalCompletados > 0) {
                        TextButton(
                            onClick = { viewModel.reiniciarPasos() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Reiniciar pasos",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RojoItaliano
                            )
                        }
                    }

                    AnimatedVisibility(visible = totalPasos > 0 && totalCompletados == totalPasos) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VerdeItaliano, RoundedCornerShape(14.dp))
                                .padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                tint = DoradoCalidad,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "¡Receta terminada!",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlancoPuro
                            )
                        }
                    }
                }

                val detalleEscala = when {
                    !cursoActual.bloqueada && calculadora.textoCantidad.isNotBlank() && calculadora.errorCantidad == null ->
                        " (para ${calculadora.textoCantidad} unidades)"
                    !cursoActual.bloqueada && calculadora.multiplicador != 1.0 ->
                        " (receta x${CalculadoraRendimiento.formatearCantidad(calculadora.multiplicador, sinDecimales = false)})"
                    else -> ""
                }
                ContactoVentas(
                    mensaje = "Hola, quiero información sobre ${cursoActual.insumo} para preparar \"${cursoActual.titulo}\"$detalleEscala.",
                    onSolicitarCotizacion = { abrirCotizacion() }
                )
            }
        }
    }

    if (solicitud.visible) {
        HojaSolicitudCotizacion(
            estado = solicitud,
            onProductoChange = { texto -> solicitudViewModel.onProductoChange(texto) },
            onCantidadChange = { texto -> solicitudViewModel.onCantidadChange(texto) },
            onComunaChange = { texto -> solicitudViewModel.onComunaChange(texto) },
            onComentarioChange = { texto -> solicitudViewModel.onComentarioChange(texto) },
            onEnviar = { solicitudViewModel.enviar() },
            onCerrar = { solicitudViewModel.cerrar() }
        )
    }
}

// Fila de paso de la receta con estado completado persistido en Room
@Composable
private fun FilaPaso(
    numero: Int,
    texto: String,
    completado: Boolean,
    onAlternar: () -> Unit
) {
    val colorFondo by animateColorAsState(
        targetValue = if (completado) VerdeItaliano else BlancoPuro,
        label = "fondoPaso"
    )
    val colorContenido by animateColorAsState(
        targetValue = if (completado) BlancoPuro else VerdeItaliano,
        label = "contenidoPaso"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = completado,
                role = Role.Checkbox,
                onValueChange = { onAlternar() }
            )
            .padding(vertical = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .background(colorFondo, CircleShape)
                .border(2.dp, VerdeItaliano, CircleShape)
        ) {
            if (completado) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colorContenido,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = "$numero",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorContenido
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = texto,
            fontSize = 16.sp,
            color = if (completado) Color(0xFF666666) else TextoOscuro,
            modifier = Modifier.weight(1f)
        )
    }
}

// Calculadora de rendimiento: con Plan Pro ajusta los ingredientes; sin Plan Pro se ve con candado
@Composable
private fun TarjetaCalculadora(
    rendimiento: String,
    calculadora: CalculadoraUiState,
    onCantidadChange: (String) -> Unit,
    onElegirMultiplicador: (Double) -> Unit,
    onVerPlanPro: () -> Unit,
    onSolicitarCotizacion: () -> Unit
) {
    if (!calculadora.disponible) {
        TarjetaCandadoPlanPro(
            titulo = "Calcular rendimiento",
            descripcion = "Con el Plan Pro ajustas los ingredientes a la cantidad que quieres preparar.",
            onVerBeneficios = onVerPlanPro
        )
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = BlancoPuro),
        border = BorderStroke(1.dp, VerdeItaliano),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Calculate,
                    contentDescription = null,
                    tint = VerdeItaliano,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Calcular rendimiento", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
            }
            Text(text = "Receta original: $rendimiento", fontSize = 16.sp, color = TextoOscuro)

            if (calculadora.usaMultiplicadores) {
                // Sin número en el rendimiento: se elige cuántas veces hacer la receta
                Text(text = "¿Cuántas veces quieres hacer la receta?", fontSize = 16.sp, color = TextoOscuro)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalculadoraRendimiento.MULTIPLICADORES.forEach { multiplicador ->
                        ChipOpcion(
                            texto = "x" + CalculadoraRendimiento.formatearCantidad(multiplicador, sinDecimales = false),
                            seleccionado = calculadora.multiplicador == multiplicador,
                            onClick = { onElegirMultiplicador(multiplicador) }
                        )
                    }
                }
            } else {
                val error = calculadora.errorCantidad
                OutlinedTextField(
                    value = calculadora.textoCantidad,
                    onValueChange = onCantidadChange,
                    label = { Text("¿Cuántas quieres hacer?", fontSize = 16.sp) },
                    isError = error != null,
                    supportingText = {
                        if (error != null) {
                            Text(text = error, color = RojoItaliano, fontSize = 16.sp)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = LocalTextStyle.current.copy(fontSize = 18.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VerdeItaliano,
                        cursorColor = VerdeItaliano
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = "La lista de ingredientes de abajo se ajusta sola.",
                fontSize = 15.sp,
                color = VerdeOscuro
            )
            // Pide cotización del insumo con la cantidad recién calculada
            OutlinedButton(
                onClick = onSolicitarCotizacion,
                border = BorderStroke(2.dp, VerdeItaliano),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VerdeOscuro),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Icon(imageVector = Icons.Filled.RequestQuote, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Solicitar cotización de estos insumos", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
