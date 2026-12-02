package com.example.mastermartini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.EstadoSolicitud
import com.example.mastermartini.model.Solicitud
import com.example.mastermartini.ui.components.ChipOpcion
import com.example.mastermartini.ui.components.DatoConIcono
import com.example.mastermartini.ui.components.ErrorConReintentar
import com.example.mastermartini.ui.components.EtiquetaEstadoSolicitud
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.EstadoUi
import com.example.mastermartini.viewmodel.SolicitudesPanelViewModel

// Panel de Ventas y Administrador con las solicitudes de cotización, filtrables por estado
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SolicitudesPanelScreen(
    viewModel: SolicitudesPanelViewModel,
    onVolver: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensajeSnackbar) {
        val mensaje = uiState.mensajeSnackbar
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.snackbarMostrado()
        }
    }

    Scaffold(
        containerColor = BlancoHueso,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = "Solicitudes de cotización", fontWeight = FontWeight.Bold) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Filtro por estado: "Todas" (null) o uno de los tres estados
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
            ) {
                ChipOpcion(
                    texto = "Todas",
                    seleccionado = uiState.filtro == null,
                    onClick = { viewModel.elegirFiltro(null) }
                )
                EstadoSolicitud.entries.forEach { estado ->
                    ChipOpcion(
                        texto = estado.nombreVisible,
                        seleccionado = uiState.filtro == estado,
                        onClick = { viewModel.elegirFiltro(estado) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (val estado = uiState.estado) {
                    is EstadoUi.Cargando -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = VerdeItaliano)
                        }
                    }

                    is EstadoUi.Error -> {
                        ErrorConReintentar(mensaje = estado.mensaje, onReintentar = { viewModel.cargar() })
                    }

                    is EstadoUi.Exito -> {
                        if (estado.datos.isEmpty()) {
                            SinSolicitudes()
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(estado.datos, key = { solicitud -> solicitud.id }) { solicitud ->
                                    TarjetaSolicitudPanel(
                                        solicitud = solicitud,
                                        actualizando = solicitud.id in uiState.actualizando,
                                        onCambiarEstado = { nuevo -> viewModel.cambiarEstado(solicitud, nuevo) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Estado vacío cuando no hay solicitudes con el filtro elegido
@Composable
private fun SinSolicitudes() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Inbox,
            contentDescription = null,
            tint = VerdeItaliano,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = "No hay solicitudes con este estado",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextoOscuro,
            textAlign = TextAlign.Center
        )
    }
}

// Tarjeta con el pedido, los datos del cliente y los botones para cambiar el estado
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaSolicitudPanel(
    solicitud: Solicitud,
    actualizando: Boolean,
    onCambiarEstado: (EstadoSolicitud) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BlancoPuro),
        border = BorderStroke(1.dp, DoradoCalidad.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = solicitud.productoNombre,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    modifier = Modifier.weight(1f)
                )
                EtiquetaEstadoSolicitud(estado = solicitud.estadoSolicitud)
            }
            DatoConIcono(icono = Icons.Filled.Scale, texto = "Cantidad: ${solicitud.cantidad}")
            DatoConIcono(icono = Icons.Filled.LocationOn, texto = "Comuna: ${solicitud.comuna}")
            val comentario = solicitud.comentario
            if (!comentario.isNullOrBlank()) {
                Text(text = "\"$comentario\"", fontSize = 16.sp, color = TextoOscuro)
            }

            // Datos del cliente que el servidor agregó con el token de quien pidió
            Text(text = "Cliente", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
            DatoConIcono(icono = Icons.Filled.Person, texto = solicitud.clienteNombre ?: "Sin nombre")
            DatoConIcono(icono = Icons.Filled.Email, texto = solicitud.clienteCorreo ?: "Sin correo")
            DatoConIcono(icono = Icons.Filled.Phone, texto = solicitud.clienteTelefono ?: "Sin teléfono")

            val fecha = solicitud.fechaLegible
            val atendida = solicitud.atendidaPor
            if (fecha.isNotEmpty() || atendida != null) {
                val partes = listOfNotNull(
                    fecha.takeIf { it.isNotEmpty() }?.let { "Pedida el $it" },
                    atendida?.let { "atendida por $it" }
                )
                DatoConIcono(icono = Icons.Filled.Event, texto = partes.joinToString(" · "))
            }

            // Un botón por cada estado distinto del actual
            Text(text = "Cambiar estado a:", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EstadoSolicitud.entries
                    .filter { estado -> estado != solicitud.estadoSolicitud }
                    .forEach { estado ->
                        OutlinedButton(
                            onClick = { onCambiarEstado(estado) },
                            enabled = !actualizando,
                            border = BorderStroke(2.dp, VerdeItaliano),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VerdeOscuro),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 56.dp)
                        ) {
                            Text(text = estado.nombreVisible, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                if (actualizando) {
                    CircularProgressIndicator(color = VerdeItaliano, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
