package com.example.proyectofinal.model

data class StudyDocument(
    val id: Long,
    val title: String,
    val description: String,
    val career: String,
    val subject: String,
    val professor: String,
    val uploader: String,
    val type: String, // "Apuntes", "Exámenes", "Contenido"
    val timeAgo: String,
    val isSynced: Boolean,
    val fileUri: String? = null,
    val fileName: String? = null,
    val fileSize: String? = null,
    val fileBase64: String? = null,
    val downloadUrl: String? = null,
    val storagePath: String? = null
) {
    fun hasAttachableFile(): Boolean =
        !downloadUrl.isNullOrBlank() || !storagePath.isNullOrBlank() || !fileBase64.isNullOrBlank() || !fileUri.isNullOrBlank()
}
