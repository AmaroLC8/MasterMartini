package com.example.mastermartini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.Usuario
import com.example.mastermartini.model.VigenciaPlanPro
import com.example.mastermartini.ui.components.ErrorConReintentar
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.RojoItaliano
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.EstadoUi
import com.example.mastermartini.viewmodel.GestionClientesViewModel

// Panel para Ventas y Administrador: lista clientes, filtra por rubro o "Por vencer" y gestiona el Plan Pro
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestionClientesScreen(
    viewModel: GestionClientesViewModel,
    onVolver: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    // Cliente al que se le va a quitar el Plan Pro (abre el diálogo de confirmación)
    var clienteAQuitar by remember { mutableStateOf<Usuario?>(null) }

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
                title = { Text(text = "Clientes y Plan Pro", fontWeight = FontWeight.Bold) },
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
            OutlinedTextField(
                value = uiState.busqueda,
                onValueChange = { viewModel.onBusquedaChange(it) },
                placeholder = { Text("Buscar por nombre, negocio o correo", fontSize = 16.sp) },
                leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.busqueda.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onBusquedaChange("") }) {
                            Icon(imageVector = Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VerdeItaliano,
                    cursorColor = VerdeItaliano,
                    focusedContainerColor = BlancoPuro,
                    unfocusedContainerColor = BlancoPuro
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Filtro rápido por rubro del cliente y por Plan Pro que vence pronto
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                FilterChip(
                    selected = uiState.soloPorVencer,
                    onClick = { viewModel.onPorVencerChange() },
                    label = { Text("Por vencer") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.EventBusy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DoradoCalidad,
                        selectedLabelColor = TextoOscuro,
                        selectedLeadingIconColor = TextoOscuro
                    )
                )
                if (uiState.rubrosDisponibles.isNotEmpty()) {
                    FilterChip(
                        selected = uiState.rubroSeleccionado == null,
                        onClick = { viewModel.onRubroSeleccionado(null) },
                        label = { Text("Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VerdeItaliano,
                            selectedLabelColor = BlancoPuro
                        )
                    )
                    uiState.rubrosDisponibles.forEach { rubro ->
                        FilterChip(
                            selected = uiState.rubroSeleccionado == rubro,
                            onClick = { viewModel.onRubroSeleccionado(rubro) },
                            label = { Text(rubro) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VerdeItaliano,
                                selectedLabelColor = BlancoPuro
                            )
                        )
                    }
                }
            }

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
                        Text(
                            text = "No hay usuarios que coincidan",
                            fontSize = 18.sp,
                            color = TextoOscuro,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(estado.datos, key = { cliente -> cliente.id }) { cliente ->
                                FilaCliente(
                                    cliente = cliente,
                                    guardando = cliente.id in uiState.guardando,
                                    hoy = uiState.hoy,
                                    precioPlanPro = uiState.precioPlanPro,
                                    onActivar = { meses, motivo -> viewModel.activarPlanPro(cliente, meses, motivo) },
                                    onQuitar = { clienteAQuitar = cliente },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmación antes de quitar el Plan Pro
    val porQuitar = clienteAQuitar
    if (porQuitar != null) {
        AlertDialog(
            onDismissRequest = { clienteAQuitar = null },
            title = { Text(text = "Quitar Plan Pro", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "¿Quitar el Plan Pro a ${porQuitar.nombre}? Pierde los beneficios desde hoy.",
                    fontSize = 17.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clienteAQuitar = null
                        viewModel.quitarPlanPro(porQuitar)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = "Quitar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RojoItaliano)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { clienteAQuitar = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = "Cancelar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                }
            }
        )
    }
}

// Fila de cliente con datos del negocio, encuesta (si existe) y controles del Plan Pro
@Composable
private fun FilaCliente(
    cliente: Usuario,
    guardando: Boolean,
    hoy: String,
    precioPlanPro: String,
    onActivar: (meses: Int, motivo: String) -> Unit,
    onQuitar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tieneEncuesta = !cliente.encuestaNivel.isNullOrBlank() ||
            cliente.encuestaIntereses.isNotEmpty() ||
            !cliente.encuestaUbicacion.isNullOrBlank()

    Card(
        colors = CardDefaults.cardColors(containerColor = BlancoPuro),
        border = BorderStroke(1.dp, DoradoCalidad.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(text = cliente.nombre, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
            if (cliente.nombreNegocio.isNotBlank()) {
                Text(
                    text = "Negocio: ${cliente.nombreNegocio}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VerdeItaliano
                )
            }
            Text(text = "Rubro: ${cliente.rubro}", fontSize = 15.sp, color = VerdeOscuro)
            Text(text = "Personas en el negocio: ${cliente.personasNegocio}", fontSize = 15.sp, color = TextoOscuro)
            Text(text = cliente.correo, fontSize = 15.sp, color = TextoOscuro.copy(alpha = 0.8f))

            if (tieneEncuesta) {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = DoradoCalidad.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Encuesta",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro
                )
                if (!cliente.encuestaNivel.isNullOrBlank()) {
                    Text(text = "Nivel: ${cliente.encuestaNivel}", fontSize = 14.sp, color = TextoOscuro)
                }
                if (cliente.encuestaIntereses.isNotEmpty()) {
                    Text(
                        text = "Intereses: ${cliente.encuestaIntereses.joinToString(", ")}",
                        fontSize = 14.sp,
                        color = TextoOscuro
                    )
                }
                if (!cliente.encuestaUbicacion.isNullOrBlank()) {
                    Text(text = "Ubicación: ${cliente.encuestaUbicacion}", fontSize = 14.sp, color = TextoOscuro)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = DoradoCalidad.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(4.dp))
            SeccionPlanPro(
                cliente = cliente,
                guardando = guardando,
                hoy = hoy,
                precioPlanPro = precioPlanPro,
                onActivar = onActivar,
                onQuitar = onQuitar
            )
        }
    }
}

// Estado del Plan Pro, selector de motivo, botones de 1, 3 o 12 meses y botón para quitarlo
@Composable
private fun SeccionPlanPro(
    cliente: Usuario,
    guardando: Boolean,
    hoy: String,
    precioPlanPro: String,
    onActivar: (meses: Int, motivo: String) -> Unit,
    onQuitar: () -> Unit
) {
    // Motivo elegido en esta tarjeta; parte con el motivo actual del cliente
    var motivo by rememberSaveable(cliente.id) {
        mutableStateOf(cliente.planProMotivo ?: VigenciaPlanPro.MOTIVO_COMPRAS)
    }
    val aviso = if (cliente.planPro) VigenciaPlanPro.avisoVencimiento(cliente.planProHasta, hoy) else null

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = VigenciaPlanPro.textoEstado(cliente, precioPlanPro),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (cliente.planPro) VerdeOscuro else TextoOscuro
        )
        if (aviso != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = RojoItaliano,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = aviso, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = RojoItaliano)
            }
        }

        Text(text = "Motivo", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
        Column(modifier = Modifier.selectableGroup()) {
            listOf(VigenciaPlanPro.MOTIVO_COMPRAS, VigenciaPlanPro.MOTIVO_PAGO).forEach { opcion ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = motivo == opcion,
                            enabled = !guardando,
                            role = Role.RadioButton,
                            onClick = { motivo = opcion }
                        )
                ) {
                    RadioButton(
                        selected = motivo == opcion,
                        onClick = null,
                        enabled = !guardando,
                        colors = RadioButtonDefaults.colors(selectedColor = VerdeItaliano)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = VigenciaPlanPro.textoMotivo(opcion, precioPlanPro),
                        fontSize = 16.sp,
                        color = TextoOscuro
                    )
                }
            }
        }

        Text(
            text = if (cliente.planPro) "Extender Plan Pro por:" else "Activar Plan Pro por:",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextoOscuro
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            VigenciaPlanPro.MESES_PERMITIDOS.forEach { meses ->
                Button(
                    onClick = { onActivar(meses, motivo) },
                    enabled = !guardando,
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeItaliano),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                ) {
                    Text(
                        text = if (meses == 1) "1 mes" else "$meses meses",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (cliente.planPro) {
            OutlinedButton(
                onClick = onQuitar,
                enabled = !guardando,
                border = BorderStroke(1.dp, RojoItaliano),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(text = "Quitar Plan Pro", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RojoItaliano)
            }
        }

        // Indicador mientras el servidor guarda el cambio
        if (guardando) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = VerdeItaliano,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = "Guardando...", fontSize = 16.sp, color = TextoOscuro)
            }
        }
    }
}
