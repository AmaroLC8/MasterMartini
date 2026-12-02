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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.Usuario
import com.example.mastermartini.ui.components.ErrorConReintentar
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.EstadoUi
import com.example.mastermartini.viewmodel.GestionClientesViewModel

// Panel para Ventas y Administrador que lista clientes, filtra por rubro y gestiona Plan Pro
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestionClientesScreen(
    viewModel: GestionClientesViewModel,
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

            // Filtro rápido por rubro del cliente
            if (uiState.rubrosDisponibles.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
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
                                    onCambiarPlanPro = { activo -> viewModel.cambiarPlanPro(cliente, activo) },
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

// Fila de cliente con datos del negocio, encuesta (si existe) y switch de Plan Pro
@Composable
private fun FilaCliente(
    cliente: Usuario,
    guardando: Boolean,
    onCambiarPlanPro: (Boolean) -> Unit,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = cliente.planPro,
                        enabled = !guardando,
                        role = Role.Switch,
                        onValueChange = { activo -> onCambiarPlanPro(activo) }
                    )
            ) {
                Text(
                    text = if (cliente.planPro) "Plan Pro: activo" else "Plan Pro: inactivo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextoOscuro,
                    modifier = Modifier.weight(1f)
                )
                if (guardando) {
                    CircularProgressIndicator(
                        color = VerdeItaliano,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Switch(
                    checked = cliente.planPro,
                    onCheckedChange = null,
                    enabled = !guardando,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BlancoPuro,
                        checkedTrackColor = VerdeItaliano
                    )
                )
            }
        }
    }
}