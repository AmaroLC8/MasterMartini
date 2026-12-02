package com.example.mastermartini.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.model.Curso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.RojoItaliano
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro

// Etiquetas PLAN PRO (receta exclusiva) y vegana; se usan en todas las listas de recetas
@Composable
fun EtiquetasReceta(curso: Curso) {
    if (!curso.soloPlanPro && !curso.esVegano) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (curso.soloPlanPro) {
            EtiquetaAcceso(esGratis = false, tamanoTexto = 15)
        }
        if (curso.esVegano) {
            EtiquetaVegana()
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

// Tarjeta reutilizable para mostrar una receta en listados y búsquedas
@Composable
fun TarjetaReceta(
    curso: Curso,
    onVerDetalle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { onVerDetalle(curso.id) },
        colors = CardDefaults.cardColors(containerColor = BlancoPuro),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            // Cabecera visual de la receta con categoría sobre la imagen
            ImagenCabeceraCatalogo(
                imagenUrl = curso.imagenUrl,
                descripcion = curso.titulo,
                categoriaOTema = curso.categoria,
                alto = 135.dp,
                contentScale = ContentScale.Crop,
                insigniaTexto = curso.categoria
            )

            Column(modifier = Modifier.padding(16.dp)) {
                EtiquetasReceta(curso = curso)
                Text(
                    text = curso.titulo,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoOscuro
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = VerdeItaliano.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = VerdeItaliano,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Insumo: ${curso.insumo}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Chef técnico: ${curso.chef}",
                    fontSize = 15.sp,
                    color = TextoOscuro
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = VerdeItaliano,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Rendimiento: ${curso.rendimiento}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextoOscuro
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = DoradoCalidad,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Duración: ${curso.duracion}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RojoItaliano
                    )
                }

                TextButton(
                    onClick = { onVerDetalle(curso.id) },
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Ver receta",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = VerdeOscuro
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = VerdeOscuro
                    )
                }
            }
        }
    }
}
