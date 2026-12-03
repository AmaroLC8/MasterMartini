package com.example.mastermartini.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.BarraIndicador
import com.example.mastermartini.model.FilaCursoIndicador
import com.example.mastermartini.model.ResumenClientes
import com.example.mastermartini.model.ResumenCotizaciones
import com.example.mastermartini.model.ResumenCursos
import com.example.mastermartini.model.ResumenIndicadores
import com.example.mastermartini.model.TarjetaIndicador
import com.example.mastermartini.ui.components.CargandoContenido
import com.example.mastermartini.ui.components.ErrorConReintentar
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.GrisBorde
import com.example.mastermartini.ui.theme.RojoItaliano
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.EstadoUi
import com.example.mastermartini.viewmodel.PanelIndicadoresViewModel

// Panel de indicadores para Administrador y Ventas (ruta "panel/indicadores")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelIndicadoresScreen(
    viewModel: PanelIndicadoresViewModel,
    onVolver: () -> Unit,
    // Abre "Clientes y Plan Pro" con el filtro "Por vencer" activado
    onVerPorVencer: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = BlancoHueso,
        topBar = {
            TopAppBar(
                title = { Text(text = "Indicadores", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = BlancoPuro
                        )
                    }
                },
                actions = {
                    // Botón con ícono y texto para volver a pedir los datos
                    TextButton(
                        onClick = { viewModel.actualizar() },
                        enabled = uiState.estado !is EstadoUi.Cargando && !uiState.actualizando,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = null, tint = BlancoPuro)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Actualizar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BlancoPuro)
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Barra fina mientras se actualiza sin borrar lo que ya se ve
            if (uiState.actualizando) {
                LinearProgressIndicator(color = DoradoCalidad, modifier = Modifier.fillMaxWidth())
            }
            when (val estado = uiState.estado) {
                is EstadoUi.Cargando -> CargandoContenido()
                is EstadoUi.Error -> ErrorConReintentar(mensaje = estado.mensaje, onReintentar = { viewModel.cargar() })
                is EstadoUi.Exito -> ContenidoIndicadores(resumen = estado.datos, onVerPorVencer = onVerPorVencer)
            }
        }
    }
}

// Todas las secciones del panel, una debajo de otra
@Composable
private fun ContenidoIndicadores(
    resumen: ResumenIndicadores,
    onVerPorVencer: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Tarjetas grandes de dos en dos para que el número se lea bien
        resumen.tarjetas.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                fila.forEach { tarjeta ->
                    TarjetaNumero(tarjeta = tarjeta, modifier = Modifier.weight(1f))
                }
            }
        }

        SeccionPanel(titulo = "Clientes por rubro", icono = Icons.Filled.Groups) {
            val clientes = resumen.clientes
            if (clientes == null) {
                AvisoSeccion(mensaje = resumen.errorClientes)
            } else if (clientes.barrasRubro.isEmpty()) {
                TextoVacio(texto = "Aún no hay clientes registrados")
            } else {
                clientes.barrasRubro.forEach { barra -> BarraHorizontal(barra = barra) }
            }
        }

        SeccionPanel(titulo = "Plan Pro", icono = Icons.Filled.WorkspacePremium) {
            val clientes = resumen.clientes
            if (clientes == null) {
                AvisoSeccion(mensaje = resumen.errorClientes)
            } else {
                SeccionPlanProIndicadores(clientes = clientes, onVerPorVencer = onVerPorVencer)
            }
        }

        SeccionPanel(titulo = "Cotizaciones", icono = Icons.Filled.RequestQuote) {
            val cotizaciones = resumen.cotizaciones
            if (cotizaciones == null) {
                AvisoSeccion(mensaje = resumen.errorCotizaciones)
            } else {
                SeccionCotizacionesIndicadores(cotizaciones = cotizaciones)
            }
        }

        SeccionPanel(titulo = "Cursos", icono = Icons.Filled.School) {
            val cursos = resumen.cursos
            if (cursos == null) {
                AvisoSeccion(mensaje = resumen.errorCursos)
            } else {
                SeccionCursosIndicadores(cursos = cursos)
            }
        }
    }
}

@Composable
private fun SeccionPlanProIndicadores(
    clientes: ResumenClientes,
    onVerPorVencer: () -> Unit
) {
    FilaDatoIndicador(etiqueta = "Activos", valor = clientes.planesProActivos.toString())
    FilaDatoIndicador(etiqueta = "Por vencer (7 días)", valor = clientes.planesProPorVencer.toString())
    Button(
        onClick = onVerPorVencer,
        colors = ButtonDefaults.buttonColors(containerColor = DoradoCalidad, contentColor = TextoOscuro),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Text(text = "Ver clientes por vencer", fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(color = GrisBorde)
    clientes.barrasMotivoPro.forEach { barra ->
        BarraHorizontal(barra = barra, color = DoradoCalidad, mostrarPorcentaje = true)
    }
}

@Composable
private fun SeccionCotizacionesIndicadores(cotizaciones: ResumenCotizaciones) {
    FilaDatoIndicador(etiqueta = "Últimos 30 días", valor = cotizaciones.ultimos30Dias.toString())
    SubtituloSeccion(texto = "Por estado")
    cotizaciones.barrasEstado.forEach { barra -> BarraHorizontal(barra = barra, mostrarPorcentaje = true) }
    SubtituloSeccion(texto = "Productos más cotizados")
    if (cotizaciones.barrasProductos.isEmpty()) {
        TextoVacio(texto = "Aún no hay cotizaciones")
    } else {
        cotizaciones.barrasProductos.forEach { barra -> BarraHorizontal(barra = barra, color = DoradoCalidad) }
    }
}

@Composable
private fun SeccionCursosIndicadores(cursos: ResumenCursos) {
    FilaDatoIndicador(etiqueta = "Inscripciones", valor = cursos.totalInscripciones.toString())
    FilaDatoIndicador(etiqueta = "Cursos completados", valor = cursos.cursosCompletados.toString())
    FilaDatoIndicador(etiqueta = "Tasa de finalización", valor = "${cursos.tasaFinalizacion} %")
    FilaDatoIndicador(
        etiqueta = "Preguntas sin responder",
        valor = cursos.preguntasSinResponder.toString(),
        destacar = cursos.preguntasSinResponder > 0
    )
    SubtituloSeccion(texto = "Por curso")
    if (cursos.filas.isEmpty()) {
        TextoVacio(texto = "Aún no hay inscripciones")
    } else {
        cursos.filas.forEach { fila -> FilaCurso(fila = fila) }
    }
}

// Tarjeta con un número grande y su título
@Composable
private fun TarjetaNumero(tarjeta: TarjetaIndicador, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BlancoPuro),
        border = BorderStroke(1.dp, VerdeItaliano.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = tarjeta.valor, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
            Text(text = tarjeta.titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextoOscuro)
        }
    }
}

// Tarjeta blanca con título e ícono, igual que las del resto del panel
@Composable
private fun SeccionPanel(
    titulo: String,
    icono: ImageVector,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BlancoPuro),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icono, contentDescription = null, tint = DoradoCalidad, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = titulo, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
            }
            contenido()
        }
    }
}

// Barra horizontal que crece desde 0 al aparecer, con el número al lado
@Composable
private fun BarraHorizontal(
    barra: BarraIndicador,
    color: Color = VerdeItaliano,
    mostrarPorcentaje: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val ancho by animateFloatAsState(
        targetValue = if (visible) barra.fraccion else 0f,
        animationSpec = tween(durationMillis = 800),
        label = "anchoBarra"
    )

    Column {
        Text(text = barra.etiqueta, fontSize = 16.sp, color = TextoOscuro)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .background(GrisBorde.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ancho)
                        .fillMaxHeight()
                        .background(color, RoundedCornerShape(6.dp))
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (mostrarPorcentaje) "${barra.valor} (${barra.porcentaje} %)" else barra.valor.toString(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextoOscuro,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(min = 36.dp)
            )
        }
    }
}

// Un curso: título, inscritos y completados, y una barra con su tasa de finalización
@Composable
private fun FilaCurso(fila: FilaCursoIndicador) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val avance by animateFloatAsState(
        targetValue = if (visible) fila.tasaFinalizacion / 100f else 0f,
        animationSpec = tween(durationMillis = 800),
        label = "avanceCurso"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(BlancoHueso, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text(text = fila.titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
        Text(
            text = "${fila.inscritos} inscritos · ${fila.completados} completados (${fila.tasaFinalizacion} %)",
            fontSize = 15.sp,
            color = VerdeOscuro
        )
        LinearProgressIndicator(
            progress = { avance },
            color = VerdeItaliano,
            trackColor = GrisBorde,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}

@Composable
private fun FilaDatoIndicador(etiqueta: String, valor: String, destacar: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text = etiqueta, fontSize = 17.sp, color = TextoOscuro, modifier = Modifier.weight(1f))
        Text(
            text = valor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (destacar) RojoItaliano else VerdeOscuro
        )
    }
}

@Composable
private fun SubtituloSeccion(texto: String) {
    Text(text = texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
}

@Composable
private fun TextoVacio(texto: String) {
    Text(text = texto, fontSize = 16.sp, color = TextoOscuro)
}

// Aviso dentro de la sección cuyo servicio no respondió (las demás se ven igual)
@Composable
private fun AvisoSeccion(mensaje: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = RojoItaliano, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "No se pudo cargar esta sección: ${mensaje ?: "inténtalo de nuevo"}",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = RojoItaliano
        )
    }
}
