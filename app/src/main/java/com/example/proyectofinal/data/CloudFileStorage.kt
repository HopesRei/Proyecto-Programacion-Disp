package com.example.proyectofinal.data

import android.net.Uri
import com.example.proyectofinal.model.StudyDocument
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import java.io.File
import java.net.URI

data class CloudFileUploadResult(
    val downloadUrl: String,
    val storagePath: String
)

/**
 * Abstraction over cloud binary storage (Firebase Storage) so documents of any type
 * (PDF, Word, PPT, images, etc.) are uploaded to the cloud and can be downloaded from any device.
 */
interface CloudFileStorage {
    suspend fun uploadFile(document: StudyDocument): CloudFileUploadResult?
}

internal fun sanitizeStorageFileName(fileName: String?): String {
    val trimmed = fileName?.trim().orEmpty()
    val fallback = if (trimmed.isBlank()) "documento.pdf" else trimmed
    return fallback.replace(Regex("[^A-Za-z0-9._-]"), "_")
}

internal fun buildStoragePath(documentId: Long, fileName: String?): String {
    return "documents/${documentId}_${sanitizeStorageFileName(fileName)}"
}

internal fun resolveLocalFile(fileUri: String?): File? {
    if (fileUri.isNullOrBlank()) return null
    return when {
        fileUri.startsWith("file:", ignoreCase = true) -> {
            runCatching { File(URI(fileUri)) }.getOrNull()
                ?: File(fileUri.removePrefix("file://").removePrefix("file:"))
        }
        fileUri.startsWith("/") -> File(fileUri)
        else -> null
    }
}

class FirebaseCloudFileStorage : CloudFileStorage {

    override suspend fun uploadFile(document: StudyDocument): CloudFileUploadResult? {
        if (!document.downloadUrl.isNullOrBlank()) {
            return CloudFileUploadResult(
                downloadUrl = document.downloadUrl,
                storagePath = document.storagePath.orEmpty()
            )
        }

        val localFile = resolveLocalFile(document.fileUri)
        val uploadUri: Uri = when {
            localFile != null && localFile.exists() -> Uri.fromFile(localFile)
            document.fileUri?.startsWith("content://", ignoreCase = true) == true -> Uri.parse(document.fileUri)
            else -> return null
        }

        val storagePath = document.storagePath
            ?.takeIf { it.isNotBlank() }
            ?: buildStoragePath(document.id, document.fileName)

        val storageRef = Firebase.storage.reference.child(storagePath)
        storageRef.putFile(uploadUri).await()
        val downloadUrl = storageRef.downloadUrl.await().toString()

        return CloudFileUploadResult(
            downloadUrl = downloadUrl,
            storagePath = storagePath
        )
    }
}
