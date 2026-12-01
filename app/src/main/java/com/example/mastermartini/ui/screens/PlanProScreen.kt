package com.example.mastermartini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.BeneficioPlanPro
import com.example.mastermartini.viewmodel.PlanProViewModel
import com.example.mastermartini.viewmodel.TEXTO_CERTIFICADO_PARA_TODOS

// Pantalla "Beneficios del Plan Pro": precio, estado del usuario y lista de beneficios
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanProScreen(
    viewModel: PlanProViewModel,
    onVolver: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Relee el Plan Pro al abrir la pantalla
    LaunchedEffect(Unit) {
        viewModel.cargar()
    }

    Scaffold(
        containerColor = BlancoHueso,
        topBar = {
            TopAppBar(
                title = { Text(text = "Beneficios del Plan Pro", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Precio y estado del usuario
            Card(
                colors = CardDefaults.cardColors(containerColor = BlancoPuro),
                border = BorderStroke(2.dp, DoradoCalidad),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = DoradoCalidad,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${uiState.precio} al mes",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoOscuro
                        )
                    }
                    Text(
                        text = if (uiState.tienePlanPro) "Plan Pro activo" else "No tienes Plan Pro",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.tienePlanPro) VerdeOscuro else TextoOscuro,
                        modifier = Modifier
                            .background(
                                if (uiState.tienePlanPro) VerdeItaliano.copy(alpha = 0.12f) else DoradoCalidad.copy(alpha = 0.25f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Text(text = "Qué incluye", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)

            uiState.beneficios.forEach { beneficio ->
                FilaBeneficio(beneficio = beneficio, incluido = uiState.tienePlanPro)
            }

            // El certificado no es parte del Plan Pro: lo tienen todos
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = VerdeItaliano,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = TEXTO_CERTIFICADO_PARA_TODOS, fontSize = 16.sp, color = TextoOscuro)
            }

            if (!uiState.tienePlanPro) {
                // Sin números ni enlaces externos: el equipo de ventas lo activa desde su panel
                Card(
                    colors = CardDefaults.cardColors(containerColor = VerdeItaliano.copy(alpha = 0.10f)),
                    border = BorderStroke(1.dp, VerdeItaliano),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SupportAgent,
                            contentDescription = null,
                            tint = VerdeOscuro,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Pídele a nuestro equipo de ventas que active tu Plan Pro",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VerdeOscuro
                        )
                    }
                }
            }
        }
    }
}

// Un beneficio con ✓ si el usuario lo tiene o con candado si no
@Composable
private fun FilaBeneficio(beneficio: BeneficioPlanPro, incluido: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (incluido) Icons.Filled.CheckCircle else Icons.Filled.Lock,
            contentDescription = if (incluido) "Incluido" else "Bloqueado",
            tint = if (incluido) VerdeItaliano else DoradoCalidad,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = beneficio.titulo, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)
            Text(text = beneficio.descripcion, fontSize = 15.sp, color = TextoOscuro)
        }
    }
}
