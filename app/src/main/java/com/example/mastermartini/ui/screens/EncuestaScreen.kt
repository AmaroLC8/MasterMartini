package com.example.mastermartini.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.mastermartini.ui.theme.*
import com.example.mastermartini.viewmodel.EncuestaViewModel
import com.example.mastermartini.viewmodel.TEXTO_EXPLICACION_UBICACION

// Encuesta de intereses y nivel técnico con captura de ubicación por GPS
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncuestaScreen(
    encuestaViewModel: EncuestaViewModel,
    onVolverHome: () -> Unit
) {
    val state by encuestaViewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Explicación de para qué usamos la ubicación, antes del aviso de permisos de Android
    var mostrarExplicacionGps by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (fineGranted || coarseGranted) {
            encuestaViewModel.obtenerUbicacion()
        } else {
            encuestaViewModel.registrarRespuestaSinGps()
        }
    }

    Scaffold(
        containerColor = BlancoHueso,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Encuesta de Intereses",
                        fontWeight = FontWeight.Bold,
                        color = BlancoPuro
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVolverHome) {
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Personaliza tus capacitaciones Master Martini",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = VerdeOscuro
            )
            Text(
                text = "Indica tus áreas de preferencia y nivel técnico para sugerirte recetas e insumos.",
                fontSize = 16.sp,
                color = TextoOscuro
            )

            HorizontalDivider(color = GrisBorde)

            Card(
                colors = CardDefaults.cardColors(containerColor = BlancoPuro),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = DoradoCalidad)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1. Áreas de Interés (Selecciona al menos una):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextoOscuro
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    encuestaViewModel.opcionesIntereses.forEach { interes ->
                        val seleccionado = state.interesesSeleccionados.contains(interes)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = seleccionado,
                                    role = Role.Checkbox,
                                    onValueChange = { encuestaViewModel.toggleInteres(interes) }
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = seleccionado,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = VerdeItaliano,
                                    uncheckedColor = TextoOscuro.copy(alpha = 0.7f)
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = interes,
                                fontSize = 16.sp,
                                color = TextoOscuro
                            )
                        }
                    }

                    state.errorIntereses?.let { error ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = RojoItaliano,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = error,
                                color = RojoItaliano,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = BlancoPuro),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = DoradoCalidad)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "2. Nivel de Experiencia Técnica:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextoOscuro
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    encuestaViewModel.opcionesNivel.forEach { nivel ->
                        val seleccionado = state.nivelExperiencia == nivel
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = seleccionado,
                                    role = Role.RadioButton,
                                    onClick = { encuestaViewModel.seleccionarNivel(nivel) }
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = seleccionado,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = VerdeItaliano,
                                    unselectedColor = TextoOscuro.copy(alpha = 0.7f)
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = nivel,
                                fontSize = 16.sp,
                                color = TextoOscuro
                            )
                        }
                    }

                    state.errorNivel?.let { error ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = RojoItaliano,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = error,
                                color = RojoItaliano,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = BlancoPuro),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = VerdeItaliano
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ubicación del Taller / Negocio (GPS Nativo)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextoOscuro
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasFine || hasCoarse) {
                                encuestaViewModel.obtenerUbicacion()
                            } else {
                                // Primero se explica; el permiso se pide al tocar "Continuar"
                                mostrarExplicacionGps = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VerdeItaliano,
                            contentColor = BlancoPuro
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Usar mi ubicación actual", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (state.cargandoUbicacion) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = VerdeItaliano,
                            trackColor = GrisBorde
                        )
                    }

                    if (state.ubicacionGps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = VerdeItaliano,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = state.ubicacionGps,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VerdeOscuro
                                )
                                if (state.coordenadasGps.isNotEmpty()) {
                                    Text(
                                        text = state.coordenadasGps,
                                        fontSize = 15.sp,
                                        color = TextoOscuro
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.avisoGps != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Aviso",
                                tint = RojoItaliano
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.avisoGps ?: "",
                                color = RojoItaliano,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            state.mensajeExito?.let { mensaje ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = VerdeItaliano.copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = VerdeOscuro
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mensaje,
                            color = VerdeOscuro,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Button(
                onClick = {
                    encuestaViewModel.guardarRespuesta()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VerdeItaliano,
                    contentColor = BlancoPuro
                )
            ) {
                Text(
                    text = "GUARDAR PREFERENCIAS",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (mostrarExplicacionGps) {
        AlertDialog(
            onDismissRequest = { mostrarExplicacionGps = false },
            icon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = VerdeItaliano) },
            title = { Text(text = "¿Para qué usamos tu ubicación?", fontWeight = FontWeight.Bold) },
            text = { Text(text = TEXTO_EXPLICACION_UBICACION, fontSize = 17.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarExplicacionGps = false
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = "Continuar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                }
            },
            dismissButton = {
                // Sin ubicación la encuesta se guarda igual
                TextButton(
                    onClick = { mostrarExplicacionGps = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = "Ahora no", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
                }
            }
        )
    }
}
