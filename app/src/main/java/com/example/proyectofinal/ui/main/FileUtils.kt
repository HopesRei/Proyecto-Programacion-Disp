package com.example.proyectofinal.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import android.widget.Toast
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

fun downloadDocument(context: Context, doc: StudyDocument) {
    val rawUri = doc.fileUri
    if (rawUri.isNullOrBlank()) {
        Toast.makeText(
            context,
            "Este documento de muestra no tiene un archivo adjunto disponible para abrir.",
            Toast.LENGTH_LONG
        ).show()
        return
    }

    try {
        val parsedUri = Uri.parse(rawUri)
        val (shareableUri, mimeType) = if (parsedUri.scheme == "file" || rawUri.startsWith("/")) {
            val file = File(parsedUri.path ?: rawUri)
            if (!file.exists()) {
                Toast.makeText(
                    context,
                    "El archivo \"${doc.fileName ?: doc.title}\" ya no se encuentra disponible en el dispositivo.",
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
