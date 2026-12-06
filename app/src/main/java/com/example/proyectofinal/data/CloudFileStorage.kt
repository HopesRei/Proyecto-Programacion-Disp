package com.example.proyectofinal.data

import com.example.proyectofinal.model.StudyDocument
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import java.io.File
import java.io.OutputStream
import java.net.URI
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Raw binary chunk size (512 KB). When encoded in Base64 (~683 KB), each chunk document
 * stays comfortably below Cloud Firestore's 1 MiB (1,048,576 bytes) per-document limit.
 */
internal const val FIRESTORE_CHUNK_RAW_BYTES = 512 * 1024

/**
 * Maximum file size supported for Firestore chunked storage (20 MB).
 */
internal const val MAX_FIRESTORE_FILE_BYTES = 20L * 1024L * 1024L

internal const val FIRESTORE_CHUNKS_SCHEME = "firestore://"
internal const val COLLECTION_FILE_CHUNKS = "file_chunks"

data class CloudFileUploadResult(
    val downloadUrl: String,
    val storagePath: String
)

/**
 * Abstraction over cloud binary storage so documents of any type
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

internal fun buildFirestoreChunksPath(documentId: Long): String {
    return "documents/$documentId/$COLLECTION_FILE_CHUNKS"
}

internal fun buildFirestoreChunksUrl(documentId: Long, chunkCount: Int): String {
    return "${FIRESTORE_CHUNKS_SCHEME}${buildFirestoreChunksPath(documentId)}?chunks=$chunkCount"
}

internal fun parseFirestoreChunksPath(storagePath: String?, downloadUrl: String?): String? {
    if (!downloadUrl.isNullOrBlank() && downloadUrl.startsWith(FIRESTORE_CHUNKS_SCHEME)) {
        val withoutScheme = downloadUrl.removePrefix(FIRESTORE_CHUNKS_SCHEME)
        return withoutScheme.substringBefore('?').trim('/').takeIf { it.isNotBlank() }
    }
    if (!storagePath.isNullOrBlank() && storagePath.endsWith("/$COLLECTION_FILE_CHUNKS")) {
        return storagePath.trim('/')
    }
    return null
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

/**
 * Streams [file] in fixed-size raw blocks and emits each block encoded as Base64
 * so large files (PDFs, Office docs, images) can be persisted in Firestore without
 * holding the entire file in memory.
 */
@OptIn(ExperimentalEncodingApi::class)
internal suspend fun streamFileToBase64Chunks(
    file: File,
    chunkSizeBytes: Int = FIRESTORE_CHUNK_RAW_BYTES,
    maxFileBytes: Long = MAX_FIRESTORE_FILE_BYTES,
    onChunk: suspend (index: Int, base64Data: String) -> Unit
): Int {
    require(chunkSizeBytes > 0) { "El tamaño de fragmento debe ser positivo" }
    val fileLength = file.length()
    if (fileLength <= 0L) {
        throw IllegalStateException("El archivo seleccionado está vacío")
    }
    if (fileLength > maxFileBytes) {
        val maxMb = maxFileBytes / (1024L * 1024L)
        throw IllegalArgumentException("El archivo excede el límite máximo de $maxMb MB")
    }

    var chunkIndex = 0
    val buffer = ByteArray(chunkSizeBytes)
    file.inputStream().buffered().use { input ->
        while (true) {
            var filled = 0
            while (filled < chunkSizeBytes) {
                val read = input.read(buffer, filled, chunkSizeBytes - filled)
                if (read == -1) break
                filled += read
            }
            if (filled <= 0) break
            val encoded = Base64.encode(buffer, 0, filled)
            onChunk(chunkIndex, encoded)
            chunkIndex++
        }
    }
    return chunkIndex
}

@OptIn(ExperimentalEncodingApi::class)
internal fun decodeBase64ChunkToStream(base64Data: String, output: OutputStream) {
    val bytes = Base64.decode(base64Data)
    output.write(bytes)
}

/**
 * Stores binary files (PDF, Word, PPT, images, etc.) directly inside Cloud Firestore
 * by splitting them into Base64 chunks smaller than 1 MB under:
 * `documents/{documentId}/file_chunks/{chunkIndex}`.
 *
 * This works on the Firebase Spark (free) plan without requiring Firebase Storage.
 */
class FirestoreChunkFileStorage : CloudFileStorage {

    override suspend fun uploadFile(document: StudyDocument): CloudFileUploadResult? {
        if (!document.downloadUrl.isNullOrBlank()) {
            return CloudFileUploadResult(
                downloadUrl = document.downloadUrl,
                storagePath = document.storagePath.orEmpty()
            )
        }

        val localFile = resolveLocalFile(document.fileUri)
        if (localFile == null || !localFile.exists()) {
            return null
        }

        val chunksPath = buildFirestoreChunksPath(document.id)
        val chunksCollection = Firebase.firestore.collection(chunksPath)

        val totalChunks = streamFileToBase64Chunks(localFile) { index, base64Data ->
            val chunkDocId = index.toString().padStart(6, '0')
            val chunkPayload = hashMapOf(
                "index" to index,
                "data" to base64Data
            )
            chunksCollection.document(chunkDocId).set(chunkPayload).await()
        }

        return CloudFileUploadResult(
            downloadUrl = buildFirestoreChunksUrl(document.id, totalChunks),
            storagePath = chunksPath
        )
    }
}
