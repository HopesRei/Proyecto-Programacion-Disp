package com.example.proyectofinal.ui.main

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.webkit.MimeTypeMap
import android.widget.Toast
import java.io.ByteArrayOutputStream
import androidx.core.content.FileProvider
import com.example.proyectofinal.model.StudyDocument
import java.io.File
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

private const val TAG_FILE_UTILS = "FileUtils"

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
    return String.format(Locale.US, "%.1f %s", bytes / 1024.0.pow(digitGroups.toDouble()), units[digitGroups])
}

data class PersistedFileResult(
    val uriString: String,
    val fileName: String,
    val fileSize: String
)

/**
 * Copies the selected document [uri] into app-private persistent storage (`filesDir/documents/`)
 * so the attachment remains readable across app restarts even if the temporary SAF permission expires.
 */
fun persistSelectedDocument(context: Context, uri: Uri): PersistedFileResult {
    var displayName = ""
    var sizeBytes = -1L

    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex != -1) displayName = cursor.getString(nameIndex).orEmpty()
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
            }
        }
    }.onFailure { e ->
        Log.w(TAG_FILE_UTILS, "No se pudieron leer metadatos del URI", e)
    }

    if (displayName.isBlank()) {
        displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "documento_adjunto.pdf"
    }

    val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
    val targetFile = File(docsDir, "${System.currentTimeMillis()}_$safeName")

    val copiedFile = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("No se pudo abrir el flujo de lectura del archivo")
        targetFile
    }.onFailure { e ->
        Log.w(TAG_FILE_UTILS, "No se pudo copiar el archivo al almacenamiento interno", e)
        if (targetFile.exists()) targetFile.delete()
    }.getOrNull()

    val resolvedSize = when {
        copiedFile != null && copiedFile.length() > 0L -> formatFileSize(copiedFile.length())
        sizeBytes > 0L -> formatFileSize(sizeBytes)
        else -> "Tamaño desconocido"
    }

    val persistedUri = copiedFile?.let { Uri.fromFile(it).toString() } ?: uri.toString()

    return PersistedFileResult(
        uriString = persistedUri,
        fileName = displayName,
        fileSize = resolvedSize
    )
}

fun compressImageUriToBase64(context: Context, uri: Uri, maxSizeKb: Int = 800): String? {
    return runCatching {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
        val bitmap = BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        if (bitmap == null) return@runCatching null

        val maxDimension = 1200
        val width = bitmap.width
        val height = bitmap.height
        val scaledBitmap = if (width > maxDimension || height > maxDimension) {
            val ratio = width.toFloat() / height.toFloat()
            val newWidth = if (width > height) maxDimension else (maxDimension * ratio).toInt()
            val newHeight = if (width > height) (maxDimension / ratio).toInt() else maxDimension
            Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
        } else {
            bitmap
        }

        val outputStream = ByteArrayOutputStream()
        var quality = 80
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)

        while (outputStream.size() > maxSizeKb * 1024 && quality > 20) {
            outputStream.reset()
            quality -= 15
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        }

        val bytes = outputStream.toByteArray()
        if (scaledBitmap != bitmap) {
            scaledBitmap.recycle()
        }
        bitmap.recycle()

        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }.getOrNull()
}

fun decodeBase64ToFile(context: Context, base64Str: String, fileName: String): File? {
    return runCatching {
        val bytes = Base64.decode(base64Str, Base64.DEFAULT)
        val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
        val targetFile = File(docsDir, "${System.currentTimeMillis()}_$fileName")
        targetFile.writeBytes(bytes)
        targetFile
    }.getOrNull()
}

fun downloadDocument(context: Context, doc: StudyDocument) {
    val base64 = doc.fileBase64
    val fileToOpen = if (!base64.isNullOrBlank()) {
        decodeBase64ToFile(context, base64, doc.fileName ?: "documento.jpg")
    } else {
        null
    }

    val rawUri = if (fileToOpen != null) {
        Uri.fromFile(fileToOpen).toString()
    } else {
        doc.fileUri
    }

    if (rawUri.isNullOrBlank()) {
        Toast.makeText(
            context,
            "Este documento no tiene un archivo adjunto disponible para abrir.",
            Toast.LENGTH_LONG
        ).show()
        return
    }

    try {
        val parsedUri = Uri.parse(rawUri)
        val (shareableUri, mimeType) = if (parsedUri.scheme == "file" || rawUri.startsWith("/") || fileToOpen != null) {
            val file = fileToOpen ?: File(parsedUri.path ?: rawUri)
            if (!file.exists()) {
                Toast.makeText(
                    context,
                    "El archivo \"${doc.fileName ?: doc.title}\" ya no se encuentra disponible.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase(Locale.US)
            val resolvedMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            contentUri to resolvedMime
        } else {
            val resolvedMime = context.contentResolver.getType(parsedUri) ?: "*/*"
            parsedUri to resolvedMime
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareableUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir archivo"))
    } catch (e: Exception) {
        Log.e(TAG_FILE_UTILS, "Error abriendo archivo ${doc.fileName ?: doc.title}", e)
        Toast.makeText(
            context,
            "No se pudo abrir \"${doc.fileName ?: doc.title}\". Verifica que tengas una app compatible.",
            Toast.LENGTH_LONG
        ).show()
    }
}
