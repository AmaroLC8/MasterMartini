package com.example.mastermartini.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.Solicitud
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.GrisBorde
import com.example.mastermartini.ui.theme.RojoItaliano
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import com.example.mastermartini.viewmodel.SolicitudCotizacionUiState

// Hoja inferior con el formulario "Solicitar cotización"; no guarda estado, todo viene del ViewModel
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaSolicitudCotizacion(
    estado: SolicitudCotizacionUiState,
    onProductoChange: (String) -> Unit,
    onCantidadChange: (String) -> Unit,
    onComunaChange: (String) -> Unit,
    onComentarioChange: (String) -> Unit,
    onEnviar: () -> Unit,
    onCerrar: () -> Unit
) {
    // Se abre completa (sin quedar a medias) para que se vean todos los campos
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estadoHoja,
        containerColor = BlancoPuro
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(text = "Solicitar cotización", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
            Text(
                text = "Un ejecutivo de ventas te contactará con el precio.",
                fontSize = 16.sp,
                color = TextoOscuro,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            CampoSolicitud(
                valor = estado.producto,
                onValorChange = onProductoChange,
                etiqueta = "Producto",
                icono = Icons.Filled.Inventory2,
                error = estado.errorProducto,
                habilitado = !estado.enviando
            )
            CampoSolicitud(
                valor = estado.cantidad,
                onValorChange = onCantidadChange,
                etiqueta = "Cantidad (por ejemplo 5 kg)",
                icono = Icons.Filled.Scale,
                error = estado.errorCantidad,
                habilitado = !estado.enviando
            )
            CampoSolicitud(
                valor = estado.comuna,
                onValorChange = onComunaChange,
                etiqueta = "Comuna",
                icono = Icons.Filled.LocationOn,
                error = estado.errorComuna,
                habilitado = !estado.enviando
            )
            CampoSolicitud(
                valor = estado.comentario,
                onValorChange = onComentarioChange,
                etiqueta = "Comentario (opcional)",
                icono = Icons.AutoMirrored.Filled.Notes,
                error = estado.errorComentario,
                habilitado = !estado.enviando,
                unaLinea = false,
                // Contador de caracteres para que se note el límite antes de llegar a él
                ayuda = "${estado.comentario.trim().length}/${Solicitud.MAX_COMENTARIO}"
            )

            // Error del servidor o de sesión: va aquí porque la hoja tapa el Snackbar de la pantalla
            val errorEnvio = estado.errorEnvio
            if (errorEnvio != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = RojoItaliano)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = errorEnvio, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RojoItaliano)
                }
            }

            Button(
                onClick = onEnviar,
                enabled = !estado.enviando,
                colors = ButtonDefaults.buttonColors(containerColor = VerdeItaliano, contentColor = BlancoPuro),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .heightIn(min = 56.dp)
            ) {
                if (estado.enviando) {
                    CircularProgressIndicator(color = BlancoPuro, modifier = Modifier.size(24.dp))
                } else {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Enviar solicitud", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onCerrar,
                border = BorderStroke(2.dp, VerdeItaliano),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VerdeOscuro),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .heightIn(min = 56.dp)
            ) {
                Text(text = "Cancelar", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Campo de texto del formulario con ícono, ícono de validación y mensaje de error debajo
@Composable
private fun CampoSolicitud(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    habilitado: Boolean,
    unaLinea: Boolean = true,
    ayuda: String? = null
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        label = { Text(etiqueta, fontSize = 16.sp) },
        leadingIcon = { Icon(imageVector = icono, contentDescription = null) },
        trailingIcon = { IconoValidacion(valor = valor, error = error) },
        isError = error != null,
        supportingText = {
            // Primero el error; si no hay error se muestra la ayuda (por ejemplo el contador)
            AnimatedVisibility(visible = error != null || ayuda != null) {
                Text(
                    text = error ?: ayuda.orEmpty(),
                    color = if (error != null) RojoItaliano else TextoOscuro,
                    fontSize = 16.sp
                )
            }
        },
        enabled = habilitado,
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        textStyle = LocalTextStyle.current.copy(fontSize = 18.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = VerdeItaliano,
            unfocusedBorderColor = GrisBorde,
            focusedLabelColor = VerdeItaliano,
            focusedLeadingIconColor = VerdeItaliano,
            cursorColor = VerdeItaliano,
            errorBorderColor = RojoItaliano,
            errorLabelColor = RojoItaliano,
            errorLeadingIconColor = RojoItaliano
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
