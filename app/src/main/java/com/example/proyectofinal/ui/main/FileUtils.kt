package com.example.proyectofinal.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.webkit.MimeTypeMap
import android.widget.Toast
import java.io.ByteArrayOutputStream
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.proyectofinal.data.await
import com.example.proyectofinal.data.decodeBase64ChunkToStream
import com.example.proyectofinal.data.parseFirestoreChunksPath
import com.example.proyectofinal.data.resolveLocalFile
import com.example.proyectofinal.data.sanitizeStorageFileName
import com.example.proyectofinal.model.StudyDocument
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

private const val TAG_FILE_UTILS = "FileUtils"
private val fileDownloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

private fun getCachedCloudFile(context: Context, doc: StudyDocument): File {
    val cacheDir = File(context.cacheDir, "downloaded_docs").apply { mkdirs() }
    val safeName = sanitizeStorageFileName(doc.fileName ?: "${doc.title}.pdf")
    return File(cacheDir, "doc_${doc.id}_$safeName")
}

private fun openLocalFile(context: Context, file: File, displayName: String) {
    try {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val ext = file.extension.lowercase(Locale.US)
        val resolvedMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Abrir archivo").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (e: Exception) {
        Log.e(TAG_FILE_UTILS, "Error abriendo archivo $displayName", e)
        Toast.makeText(
            context,
            "No se pudo abrir \"$displayName\". Verifica que tengas una app compatible.",
            Toast.LENGTH_LONG
        ).show()
    }
}

private suspend fun downloadFromCloudToFile(doc: StudyDocument, targetFile: File): File {
    val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
    if (tempFile.exists()) tempFile.delete()

    try {
        val chunksPath = parseFirestoreChunksPath(doc.storagePath, doc.downloadUrl)
        if (chunksPath != null) {
            val snapshot = Firebase.firestore
                .collection(chunksPath)
                .orderBy("index", Query.Direction.ASCENDING)
                .get()
                .await()

            if (snapshot.isEmpty) {
                error("No se encontraron fragmentos del archivo en la nube")
            }

            tempFile.outputStream().buffered().use { output ->
                for (chunkDoc in snapshot.documents) {
                    val base64Data = chunkDoc.getString("data")
                        ?: error("Fragmento corrupto en la nube (${chunkDoc.id})")
                    decodeBase64ChunkToStream(base64Data, output)
                }
            }
        } else {
            val url = doc.downloadUrl?.takeIf { it.isNotBlank() && (it.startsWith("http://") || it.startsWith("https://")) }
                ?: error("No hay URL de descarga válida disponible para el documento")
            URL(url).openStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        if (!tempFile.exists() || tempFile.length() == 0L) {
            error("El archivo descargado está vacío")
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        return targetFile
    } catch (e: Exception) {
        if (tempFile.exists()) tempFile.delete()
        throw e
    }
}

fun downloadDocument(context: Context, doc: StudyDocument) {
    val displayName = doc.fileName ?: doc.title


    val localFile = resolveLocalFile(doc.fileUri)
    if (localFile != null && localFile.exists() && localFile.length() > 0L) {
        openLocalFile(context, localFile, displayName)
        return
    }


    val cachedCloudFile = getCachedCloudFile(context, doc)
    if (cachedCloudFile.exists() && cachedCloudFile.length() > 0L) {
        openLocalFile(context, cachedCloudFile, displayName)
        return
    }


    if (!doc.downloadUrl.isNullOrBlank() || !doc.storagePath.isNullOrBlank()) {
        val appContext = context.applicationContext
        Toast.makeText(
            context,
            "Descargando \"$displayName\" desde la nube...",
            Toast.LENGTH_SHORT
        ).show()

        fileDownloadScope.launch {
            runCatching {
                downloadFromCloudToFile(doc, cachedCloudFile)
            }.onSuccess { downloadedFile ->
                withContext(Dispatchers.Main) {
                    openLocalFile(appContext, downloadedFile, displayName)
                }
            }.onFailure { e ->
                Log.e(TAG_FILE_UTILS, "Error descargando archivo $displayName desde la nube", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        "No se pudo descargar \"$displayName\". Verifica tu conexión a internet.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        return
    }


    val base64 = doc.fileBase64
    if (!base64.isNullOrBlank()) {
        val decoded = decodeBase64ToFile(context, base64, doc.fileName ?: "documento.jpg")
        if (decoded != null && decoded.exists()) {
            openLocalFile(context, decoded, displayName)
            return
        }
    }


    val rawUri = doc.fileUri
    if (!rawUri.isNullOrBlank() && rawUri.startsWith("content://", ignoreCase = true)) {
        try {
            val parsedUri = Uri.parse(rawUri)
            val resolvedMime = context.contentResolver.getType(parsedUri) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(parsedUri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Abrir archivo"))
        } catch (e: Exception) {
            Log.e(TAG_FILE_UTILS, "Error abriendo archivo $displayName", e)
            Toast.makeText(
                context,
                "No se pudo abrir \"$displayName\". Verifica que tengas una app compatible.",
                Toast.LENGTH_LONG
            ).show()
        }
        return
    }

    Toast.makeText(
        context,
        if (rawUri.isNullOrBlank()) {
            "Este documento no tiene un archivo adjunto disponible para abrir."
        } else {
            "El archivo \"$displayName\" no se encuentra disponible localmente ni en la nube."
        },
        Toast.LENGTH_LONG
    ).show()
}

data class CameraCaptureTarget(
    val file: File,
    val contentUri: Uri
)

/**
 * Returns the runtime permission required for reading media/files on the current Android version.
 */
fun requiredStoragePermission(): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
}

fun hasPermission(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

/**
 * Creates a temporary JPEG file in `cacheDir/camera_captures/` and exposes it via [FileProvider]
 * so the system camera app can write the captured photo securely.
 */
fun createCameraCaptureTarget(context: Context): CameraCaptureTarget? {
    return runCatching {
        val captureDir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val photoFile = File(captureDir, "apunte_${System.currentTimeMillis()}.jpg")
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        CameraCaptureTarget(file = photoFile, contentUri = contentUri)
    }.onFailure { e ->
        Log.e(TAG_FILE_UTILS, "No se pudo preparar el archivo temporal de cámara", e)
    }.getOrNull()
}

/**
 * Moves a captured camera photo from cache into persistent app storage (`filesDir/documents/`)
 * so it can be uploaded and opened like any other attached study document.
 */
fun persistCapturedPhoto(context: Context, photoFile: File): PersistedFileResult? {
    if (!photoFile.exists() || photoFile.length() <= 0L) {
        photoFile.delete()
        return null
    }

    val displayName = photoFile.name.ifBlank { "apunte_${System.currentTimeMillis()}.jpg" }
    val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
    val targetFile = File(docsDir, displayName)

    val persistedFile = runCatching {
        photoFile.copyTo(targetFile, overwrite = true)
        photoFile.delete()
        targetFile
    }.onFailure { e ->
        Log.e(TAG_FILE_UTILS, "No se pudo guardar la foto capturada", e)
        if (targetFile.exists()) targetFile.delete()
    }.getOrNull() ?: return null

    return PersistedFileResult(
        uriString = Uri.fromFile(persistedFile).toString(),
        fileName = displayName,
        fileSize = formatFileSize(persistedFile.length())
    )
}
