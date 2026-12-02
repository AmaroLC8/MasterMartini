package com.example.mastermartini.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.EstadoSolicitud
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.GrisBorde
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano

// Etiqueta con ícono y texto del estado de una solicitud (Nueva, Contactado o Cerrada)
@Composable
fun EtiquetaEstadoSolicitud(estado: EstadoSolicitud) {
    // Cada estado tiene su color y su ícono; el texto siempre acompaña al ícono
    val fondo = when (estado) {
        EstadoSolicitud.NUEVA -> DoradoCalidad
        EstadoSolicitud.CONTACTADO -> VerdeItaliano
        EstadoSolicitud.CERRADA -> GrisBorde
    }
    val colorTexto = if (estado == EstadoSolicitud.CONTACTADO) BlancoPuro else TextoOscuro
    val icono = when (estado) {
        EstadoSolicitud.NUEVA -> Icons.Filled.NewReleases
        EstadoSolicitud.CONTACTADO -> Icons.Filled.SupportAgent
        EstadoSolicitud.CERRADA -> Icons.Filled.CheckCircle
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(fondo, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icono, contentDescription = null, tint = colorTexto, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = estado.nombreVisible, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorTexto)
    }
}
