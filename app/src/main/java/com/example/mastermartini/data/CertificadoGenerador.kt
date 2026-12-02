package com.example.mastermartini.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.mastermartini.model.Certificado
import com.example.mastermartini.model.PdfGuardado
import com.example.mastermartini.ui.theme.BlancoHueso
import com.example.mastermartini.ui.theme.BlancoPuro
import com.example.mastermartini.ui.theme.DoradoCalidad
import com.example.mastermartini.ui.theme.RojoItaliano
import com.example.mastermartini.ui.theme.TextoOscuro
import com.example.mastermartini.ui.theme.VerdeItaliano
import com.example.mastermartini.ui.theme.VerdeOscuro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

// Dibuja el certificado con Canvas y lo guarda como PDF (Descargas) o PNG (para compartir)
class CertificadoGenerador(private val context: Context) {

    companion object {
        // Hoja carta horizontal en puntos de PDF (11 x 8,5 pulgadas a 72 puntos por pulgada)
        private const val ANCHO = 792f
        private const val ALTO = 612f
        private const val CENTRO_X = ANCHO / 2
        // Ancho máximo de una línea de texto antes de pasar a la siguiente
        private const val ANCHO_TEXTO = 640f
        // Ancho de la imagen para redes sociales
        private const val ANCHO_IMAGEN = 1080
    }

    // Colores del tema de la app (ui/theme/Color.kt) convertidos al formato de Canvas
    private val dorado = DoradoCalidad.toArgb()
    private val verde = VerdeItaliano.toArgb()
    private val verdeOscuro = VerdeOscuro.toArgb()
    private val rojo = RojoItaliano.toArgb()
    private val blancoHueso = BlancoHueso.toArgb()
    private val blanco = BlancoPuro.toArgb()
    private val textoOscuro = TextoOscuro.toArgb()

    // Crea el PDF y lo guarda en Descargas (Android 10+) o en la carpeta de la app (Android 7 a 9)
    suspend fun guardarPdf(certificado: Certificado): Result<PdfGuardado> = withContext(Dispatchers.IO) {
        val documento = crearPdf(certificado)
        try {
            val guardado = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                guardarEnDescargas(documento, certificado.nombreArchivoPdf)
            } else {
                guardarEnCarpetaDeLaApp(documento, certificado.nombreArchivoPdf)
            }
            Result.success(guardado)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            documento.close()
        }
    }

    // Crea el PNG en cacheDir/certificados y devuelve su dirección content:// para compartir
    suspend fun crearImagenParaCompartir(certificado: Certificado): Result<String> = withContext(Dispatchers.IO) {
        try {
            val alto = (ANCHO_IMAGEN * ALTO / ANCHO).toInt()
            val imagen = Bitmap.createBitmap(ANCHO_IMAGEN, alto, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(imagen)
            // Se agranda el lienzo para usar el mismo dibujo del PDF
            canvas.scale(ANCHO_IMAGEN / ANCHO, ANCHO_IMAGEN / ANCHO)
            dibujar(canvas, certificado)

            val carpeta = File(context.cacheDir, "certificados")
            carpeta.mkdirs()
            val archivo = File(carpeta, certificado.nombreArchivoImagen)
            FileOutputStream(archivo).use { salida ->
                imagen.compress(Bitmap.CompressFormat.PNG, 100, salida)
            }
            imagen.recycle()
            Result.success(uriDeArchivo(archivo))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Una sola página carta horizontal con el certificado dibujado
    private fun crearPdf(certificado: Certificado): PdfDocument {
        val documento = PdfDocument()
        val infoPagina = PdfDocument.PageInfo.Builder(ANCHO.toInt(), ALTO.toInt(), 1).create()
        val pagina = documento.startPage(infoPagina)
        dibujar(pagina.canvas, certificado)
        documento.finishPage(pagina)
        return documento
    }

    // MediaStore escribe en Descargas sin pedir permisos; IS_PENDING oculta el archivo hasta terminar
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun guardarEnDescargas(documento: PdfDocument, nombre: String): PdfGuardado {
        val resolver = context.contentResolver
        val valores = ContentValues()
        valores.put(MediaStore.Downloads.DISPLAY_NAME, nombre)
        valores.put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
        valores.put(MediaStore.Downloads.IS_PENDING, 1)

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
            ?: throw IOException("No se pudo crear el archivo en Descargas")
        try {
            val salida = resolver.openOutputStream(uri)
                ?: throw IOException("No se pudo escribir el archivo en Descargas")
            salida.use { documento.writeTo(it) }
            valores.clear()
            valores.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, valores, null, null)
        } catch (e: Exception) {
            // Si falla a medias se borra para no dejar un PDF vacío
            resolver.delete(uri, null, null)
            throw e
        }
        return PdfGuardado(uri = uri.toString(), enDescargas = true, carpeta = "Descargas")
    }

    // Antes de Android 10 escribir en Descargas pide permiso; se usa la carpeta propia de la app
    private fun guardarEnCarpetaDeLaApp(documento: PdfDocument, nombre: String): PdfGuardado {
        val carpeta = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        carpeta.mkdirs()
        val archivo = File(carpeta, nombre)
        FileOutputStream(archivo).use { salida -> documento.writeTo(salida) }
        return PdfGuardado(uri = uriDeArchivo(archivo), enDescargas = false, carpeta = carpeta.absolutePath)
    }

    // FileProvider entrega una dirección content:// que otras apps pueden leer con permiso temporal
    private fun uriDeArchivo(archivo: File): String {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo).toString()
    }

    // Dibuja el certificado con el mismo estilo del diálogo, en una hoja de 792 x 612
    private fun dibujar(canvas: Canvas, certificado: Certificado) {
        canvas.drawColor(blanco)

        // Borde dorado redondeado y una línea fina interior
        val bordeGrueso = pincel(dorado, 0f).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
        canvas.drawRoundRect(RectF(24f, 24f, ANCHO - 24f, ALTO - 24f), 18f, 18f, bordeGrueso)
        val bordeFino = pincel(dorado, 0f).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f }
        canvas.drawRoundRect(RectF(36f, 36f, ANCHO - 36f, ALTO - 36f), 12f, 12f, bordeFino)

        // Franja verde, blanca y roja como en el diálogo
        val inicioFranja = CENTRO_X - 90f
        canvas.drawRect(inicioFranja, 56f, inicioFranja + 60f, 64f, pincel(verde, 0f))
        canvas.drawRect(inicioFranja + 60f, 56f, inicioFranja + 120f, 64f, pincel(blancoHueso, 0f))
        canvas.drawRect(inicioFranja + 120f, 56f, inicioFranja + 180f, 64f, pincel(rojo, 0f))

        // Medalla dorada simple (círculo con anillo blanco), sin logos de la marca
        canvas.drawCircle(CENTRO_X, 100f, 22f, pincel(dorado, 0f))
        val anillo = pincel(blanco, 0f).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
        canvas.drawCircle(CENTRO_X, 100f, 14f, anillo)

        var y = textoCentrado(canvas, "Academia Master Martini", pincel(verde, 17f, negrita = true), 150f)
        y = textoCentrado(canvas, "Certificado de Aprobación", pincel(textoOscuro, 30f, negrita = true), y + 8f)

        // Línea dorada bajo el título
        val linea = pincel(dorado, 0f).apply { strokeWidth = 1.5f; alpha = 153 }
        canvas.drawLine(CENTRO_X - 200f, y - 12f, CENTRO_X + 200f, y - 12f, linea)

        y = textoCentrado(canvas, "Se otorga el presente reconocimiento a:", pincel(textoOscuro, 14f), y + 18f)
        y = textoCentrado(canvas, certificado.nombreAlumno, pincel(verdeOscuro, 34f, negrita = true), y + 18f)
        y = textoCentrado(canvas, "Especialidad / Rubro: ${certificado.rubro}", pincel(textoOscuro, 14f, negrita = true), y)
        y = textoCentrado(canvas, "Por completar satisfactoriamente el curso:", pincel(textoOscuro, 14f), y + 14f)
        y = textoCentrado(canvas, certificado.tituloCurso, pincel(textoOscuro, 20f, negrita = true), y + 4f)
        textoCentrado(canvas, certificado.textoLecciones, pincel(verdeOscuro, 14f, negrita = true), y + 2f)

        // Pie: fecha a la izquierda y código a la derecha
        canvas.drawLine(80f, 520f, ANCHO - 80f, 520f, linea)
        val pie = pincel(textoOscuro, 12f, alineacion = Paint.Align.LEFT)
        canvas.drawText("Fecha de emisión: ${certificado.fechaEmision}", 80f, 546f, pie)
        pie.textAlign = Paint.Align.RIGHT
        canvas.drawText("Código de verificación: ${certificado.codigoVerificacion}", ANCHO - 80f, 546f, pie)
    }

    // Escribe el texto centrado y lo corta en varias líneas si no cabe; devuelve dónde sigue la próxima línea
    private fun textoCentrado(canvas: Canvas, texto: String, pincel: Paint, y: Float): Float {
        val altoLinea = pincel.textSize * 1.35f
        var yActual = y
        var linea = ""
        for (palabra in texto.split(" ")) {
            val prueba = if (linea.isEmpty()) palabra else "$linea $palabra"
            if (pincel.measureText(prueba) > ANCHO_TEXTO && linea.isNotEmpty()) {
                canvas.drawText(linea, CENTRO_X, yActual, pincel)
                yActual += altoLinea
                linea = palabra
            } else {
                linea = prueba
            }
        }
        canvas.drawText(linea, CENTRO_X, yActual, pincel)
        return yActual + altoLinea
    }

    // Pincel con suavizado; por defecto centra el texto
    private fun pincel(
        color: Int,
        tamano: Float,
        negrita: Boolean = false,
        alineacion: Paint.Align = Paint.Align.CENTER
    ): Paint {
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        pincel.color = color
        pincel.textSize = tamano
        pincel.textAlign = alineacion
        pincel.typeface = if (negrita) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        return pincel
    }
}
