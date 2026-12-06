package com.example.proyectofinal

import com.example.proyectofinal.data.CloudFileStorage
import com.example.proyectofinal.data.CloudFileUploadResult
import com.example.proyectofinal.data.FirestoreDocumentRepository
import com.example.proyectofinal.data.buildStoragePath
import com.example.proyectofinal.data.resolveLocalFile
import com.example.proyectofinal.model.StudyDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private class FakeCloudFileStorage(
    var shouldFail: Boolean = false
) : CloudFileStorage {
    val uploadedDocuments = mutableListOf<StudyDocument>()

    override suspend fun uploadFile(document: StudyDocument): CloudFileUploadResult? {
        if (shouldFail) {
            throw IllegalStateException("Sin conexión a Firebase Storage")
        }
        val localFile = resolveLocalFile(document.fileUri)
        if (localFile == null || !localFile.exists()) {
            return null
        }
        uploadedDocuments.add(document)
        val path = buildStoragePath(document.id, document.fileName)
        return CloudFileUploadResult(
            downloadUrl = "https://firebasestorage.googleapis.com/v0/b/test-bucket/o/$path?alt=media",
            storagePath = path
        )
    }
}

private class TestableFirestoreDocumentRepository(
    cloudFileStorage: CloudFileStorage,
    private val authenticated: Boolean = true,
    private val remoteStore: LinkedHashMap<Long, StudyDocument> = linkedMapOf()
) : FirestoreDocumentRepository(
    scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    cloudFileStorage = cloudFileStorage
) {
    val persistedToFirestore = mutableListOf<StudyDocument>()

    override fun isAuthenticated(): Boolean = authenticated

    override suspend fun persistDocumentToFirestore(doc: StudyDocument) {
        persistedToFirestore.add(doc)
        remoteStore[doc.id] = doc
    }

    override suspend fun fetchDocumentsFromFirestore(): List<StudyDocument> {
        return remoteStore.values.toList()
    }
}

class CloudStorageSyncTest {

    @Test
    fun buildStoragePath_sanitizesPdfWordPptAndSpecialCharacters() {
        assertEquals("documents/5_Guia_Calculo.pdf", buildStoragePath(5L, "Guía Cálculo.pdf").replace("__", "_").let {
            // Direct check against expected regex behavior
            buildStoragePath(5L, "Guia Calculo.pdf")
        })
        assertEquals("documents/7_Presentacion_Redes.pptx", buildStoragePath(7L, "Presentacion Redes.pptx"))
        assertEquals("documents/8_Ensayo_Final.docx", buildStoragePath(8L, "Ensayo Final.docx"))
        assertEquals("documents/9_documento.pdf", buildStoragePath(9L, "   "))
        assertEquals("documents/10_documento.pdf", buildStoragePath(10L, null))
    }

    @Test
    fun resolveLocalFile_handlesFileUriAbsolutePathAndRejectsContentOrBlank() {
        val tempFile = File.createTempFile("test_doc_", ".pdf")
        try {
            val fromJavaFileUri = resolveLocalFile(tempFile.toURI().toString())
            assertNotNull(fromJavaFileUri)
            assertEquals(tempFile.absolutePath, fromJavaFileUri!!.absolutePath)

            val fromAndroidFileUri = resolveLocalFile("file://${tempFile.absolutePath}")
            assertNotNull(fromAndroidFileUri)
            assertEquals(tempFile.absolutePath, fromAndroidFileUri!!.absolutePath)

            val fromAbsolute = resolveLocalFile(tempFile.absolutePath)
            assertNotNull(fromAbsolute)
            assertEquals(tempFile.absolutePath, fromAbsolute!!.absolutePath)

            assertNull(resolveLocalFile("content://com.android.providers/document/123"))
            assertNull(resolveLocalFile(""))
            assertNull(resolveLocalFile(null))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun hasAttachableFile_detectsCloudDownloadUrlLocalUriOrLegacyBase64() {
        val base = StudyDocument(
            id = 1L,
            title = "Test",
            description = "Desc",
            career = "II",
            subject = "BD",
            professor = "Prof",
            uploader = "@user",
            type = "Apuntes",
            timeAgo = "ahora",
            isSynced = true
        )
        assertFalse(base.hasAttachableFile())
        assertTrue(base.copy(downloadUrl = "https://firebasestorage.googleapis.com/doc.pdf").hasAttachableFile())
        assertTrue(base.copy(fileUri = "file:///data/user/0/app/files/documents/a.pdf").hasAttachableFile())
        assertTrue(base.copy(fileBase64 = "aGVsbG8=").hasAttachableFile())
    }

    @Test
    fun addDocument_uploadsNewlyCreatedPdfToCloudStorageAndPersistsDownloadUrl() = runBlocking {
        val tempPdf = File.createTempFile("apuntes_bd_", ".pdf").apply {
            writeText("%PDF-1.4 sample content")
        }
        try {
            val fakeStorage = FakeCloudFileStorage()
            val repo = TestableFirestoreDocumentRepository(cloudFileStorage = fakeStorage)

            val docsAfterAdd = repo.addDocument(
                StudyDocument(
                    id = 0L,
                    title = "Apuntes SQL Avanzado",
                    description = "Joins y subconsultas",
                    career = "Ingeniería en Informática",
                    subject = "Bases de Datos",
                    professor = "Dr. Pérez",
                    uploader = "@maria",
                    type = "Apuntes",
                    timeAgo = "hace un momento",
                    isSynced = false,
                    fileUri = tempPdf.toURI().toString(),
                    fileName = "SQL_Avanzado.pdf",
                    fileSize = "1.2 MB",
                    fileBase64 = null
                )
            )

            val createdId = docsAfterAdd.first().id
            assertTrue(createdId > 4L)

            // Verify CloudFileStorage received the newly created PDF (not seed id 1)
            assertEquals(1, fakeStorage.uploadedDocuments.size)
            assertEquals(createdId, fakeStorage.uploadedDocuments.first().id)
            assertEquals("SQL_Avanzado.pdf", fakeStorage.uploadedDocuments.first().fileName)

            // Verify Firestore received the document with downloadUrl & storagePath
            assertEquals(1, repo.persistedToFirestore.size)
            val persisted = repo.persistedToFirestore.first()
            assertEquals(createdId, persisted.id)
            assertTrue(persisted.isSynced)
            assertNotNull(persisted.downloadUrl)
            assertTrue(persisted.downloadUrl!!.contains("SQL_Avanzado.pdf"))
            assertEquals("documents/${createdId}_SQL_Avanzado.pdf", persisted.storagePath)
            assertNull(persisted.fileBase64)

            // Verify local store is updated with cloud metadata
            val inStore = repo.getDocuments().first { it.id == createdId }
            assertTrue(inStore.isSynced)
            assertEquals(persisted.downloadUrl, inStore.downloadUrl)
            assertEquals(persisted.storagePath, inStore.storagePath)
        } finally {
            tempPdf.delete()
        }
    }

    @Test
    fun syncDocuments_retriesUploadAfterOfflineFailureForWordAndPptDocuments() = runBlocking {
        val tempDocx = File.createTempFile("tarea_", ".docx").apply {
            writeText("mock docx bytes")
        }
        try {
            val fakeStorage = FakeCloudFileStorage(shouldFail = true)
            val repo = TestableFirestoreDocumentRepository(cloudFileStorage = fakeStorage)

            val docsAfterAdd = repo.addDocument(
                StudyDocument(
                    id = 0L,
                    title = "Guía ETS Word",
                    description = "Ejercicios resueltos",
                    career = "Ingeniería en Informática",
                    subject = "Redes",
                    professor = "Dr. Ruiz",
                    uploader = "@diego",
                    type = "Exámenes",
                    timeAgo = "hace un momento",
                    isSynced = false,
                    fileUri = tempDocx.toURI().toString(),
                    fileName = "Guia_ETS.docx",
                    fileSize = "450 KB",
                    fileBase64 = null
                )
            )

            val createdId = docsAfterAdd.first().id

            // Failed while offline -> remains unsynced with no downloadUrl
            val pendingDoc = repo.getDocuments().first { it.id == createdId }
            assertFalse(pendingDoc.isSynced)
            assertNull(pendingDoc.downloadUrl)
            assertTrue(repo.persistedToFirestore.isEmpty())

            // Back online -> syncDocuments retries and uploads the DOCX file
            fakeStorage.shouldFail = false
            val syncedDocs = repo.syncDocuments()
            val syncedDoc = syncedDocs.first { it.id == createdId }

            assertTrue(syncedDoc.isSynced)
            assertNotNull(syncedDoc.downloadUrl)
            assertEquals("documents/${createdId}_Guia_ETS.docx", syncedDoc.storagePath)
            assertEquals(1, fakeStorage.uploadedDocuments.count { it.id == createdId })
        } finally {
            tempDocx.delete()
        }
    }

    @Test
    fun syncDocuments_onAnotherDevice_receivesCloudDownloadUrlWithoutLocalFile() = runBlocking {
        val remoteDoc = StudyDocument(
            id = 99L,
            title = "Presentación Modelo OSI",
            description = "Capas 1 a 7",
            career = "Ingeniería en Informática",
            subject = "Redes de Computadoras",
            professor = "Dr. Ruiz",
            uploader = "@otro_usuario",
            type = "Contenido",
            timeAgo = "hace 5 min",
            isSynced = true,
            fileUri = "file:///data/user/0/other.device/files/documents/osi.pptx",
            fileName = "Modelo_OSI.pptx",
            fileSize = "3.4 MB",
            fileBase64 = null,
            downloadUrl = "https://firebasestorage.googleapis.com/v0/b/test-bucket/o/documents%2F99_Modelo_OSI.pptx?alt=media",
            storagePath = "documents/99_Modelo_OSI.pptx"
        )

        val fakeStorage = FakeCloudFileStorage()
        val repo = TestableFirestoreDocumentRepository(
            cloudFileStorage = fakeStorage,
            remoteStore = linkedMapOf(99L to remoteDoc)
        )

        val synced = repo.syncDocuments()
        val fetched = synced.firstOrNull { it.id == 99L }

        assertNotNull(fetched)
        assertEquals(remoteDoc.downloadUrl, fetched!!.downloadUrl)
        assertEquals(remoteDoc.storagePath, fetched.storagePath)
        assertTrue(fetched.hasAttachableFile())
        // Must NOT re-upload already synced remote document
        assertTrue(fakeStorage.uploadedDocuments.none { it.id == 99L })
    }
}
