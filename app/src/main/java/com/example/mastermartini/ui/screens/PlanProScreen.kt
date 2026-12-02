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
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.ui.components.ContactoVentas
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.RojoItaliano
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.BeneficioPlanPro
import com.example.mastermartini.viewmodel.PlanProViewModel
import com.example.mastermartini.viewmodel.TEXTO_CALCULADORA_PARA_TODOS
import com.example.mastermartini.viewmodel.TEXTO_CERTIFICADO_PARA_TODOS
import com.example.mastermartini.viewmodel.TEXTO_INCLUIDO_POR_COMPRAS

// Pantalla "Beneficios del Plan Pro": precio, estado del usuario y lista de beneficios
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanProScreen(
    viewModel: PlanProViewModel,
    onVolver: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Relee y sincroniza el Plan Pro al abrir la pantalla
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
                    // Las dos formas de tener el Plan Pro
                    FilaFormaDeTenerlo(icono = Icons.Filled.ShoppingCart, texto = TEXTO_INCLUIDO_POR_COMPRAS)
                    FilaFormaDeTenerlo(icono = Icons.Filled.Payments, texto = uiState.textoContratar)
                    Text(
                        text = uiState.textoEstado,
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
                    val aviso = uiState.avisoVencimiento
                    if (aviso != null) {
                        AvisoVencimiento(texto = aviso)
                    }
                }
            }

            Text(text = "Qué incluye", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextoOscuro)

            uiState.beneficios.forEach { beneficio ->
                FilaBeneficio(beneficio = beneficio, incluido = uiState.tienePlanPro)
            }

            // Beneficios disponibles para todos los clientes B2B
            FilaIncluidoParaTodos(texto = TEXTO_CERTIFICADO_PARA_TODOS)
            FilaIncluidoParaTodos(texto = TEXTO_CALCULADORA_PARA_TODOS)

            if (!uiState.tienePlanPro) {
                val identificacion = listOf(uiState.nombreUsuario, uiState.correoUsuario)
                    .filter { it.isNotBlank() }
                    .joinToString(" - ")
                val saludo = if (identificacion.isNotBlank()) "Hola, soy $identificacion y " else "Hola, "
                ContactoVentas(
                    titulo = "¿Quieres activar tu Plan Pro?",
                    subtitulo = "Escríbenos y un ejecutivo activará tu Plan Pro. Si compras insumos cada mes, lo activa sin costo.",
                    mensaje = "${saludo}quiero activar el Plan Pro en Master Martini."
                )
            }
        }
    }
}

// Una de las formas de tener el Plan Pro, con ícono y texto
@Composable
private fun FilaFormaDeTenerlo(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icono, contentDescription = null, tint = VerdeOscuro, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = VerdeOscuro)
    }
}

// Aviso rojo con ícono cuando el plan vence en 7 días o menos
@Composable
private fun AvisoVencimiento(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = RojoItaliano, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RojoItaliano)
    }
}

@Composable
private fun FilaIncluidoParaTodos(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = VerdeItaliano,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = texto, fontSize = 16.sp, color = TextoOscuro)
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
