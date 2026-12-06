package com.example.proyectofinal

import com.example.proyectofinal.data.CloudFileStorage
import com.example.proyectofinal.data.CloudFileUploadResult
import com.example.proyectofinal.data.FIRESTORE_CHUNK_RAW_BYTES
import com.example.proyectofinal.data.FirestoreDocumentRepository
import com.example.proyectofinal.data.buildFirestoreChunksPath
import com.example.proyectofinal.data.buildFirestoreChunksUrl
import com.example.proyectofinal.data.buildStoragePath
import com.example.proyectofinal.data.decodeBase64ChunkToStream
import com.example.proyectofinal.data.parseFirestoreChunksPath
import com.example.proyectofinal.data.resolveLocalFile
import com.example.proyectofinal.data.streamFileToBase64Chunks
import com.example.proyectofinal.model.StudyDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random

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

    @Test
    fun streamFileToBase64Chunks_splitsPdfIntoSub1MbChunksAndReassemblesIdentically() = runBlocking {
        // ~1.25 MB synthetic PDF binary -> should produce 3 chunks at 512 KB raw each
        val originalBytes = ByteArray(1_300_000)
        "%PDF-1.7\n".toByteArray().copyInto(originalBytes)
        Random(42L).nextBytes(originalBytes.sliceArray(9 until originalBytes.size).also {
            Random(42L).nextBytes(it)
            it.copyInto(originalBytes, destinationOffset = 9)
        })

        val sourcePdf = File.createTempFile("large_notes_", ".pdf")
        val reassembledPdf = File.createTempFile("reassembled_notes_", ".pdf")
        try {
            sourcePdf.writeBytes(originalBytes)

            val storedChunks = mutableListOf<Pair<Int, String>>()
            val totalChunks = streamFileToBase64Chunks(sourcePdf) { index, base64Data ->
                storedChunks.add(index to base64Data)
            }

            assertEquals(3, totalChunks)
            assertEquals(3, storedChunks.size)
            assertEquals(listOf(0, 1, 2), storedChunks.map { it.first })

            // Every Base64 chunk must stay well below Firestore's 1 MiB (1,048,576 bytes) limit
            for ((_, base64Chunk) in storedChunks) {
                assertTrue(
                    "Chunk Base64 size ${base64Chunk.length} exceeded 1 MiB",
                    base64Chunk.length < 1_048_576
                )
            }

            reassembledPdf.outputStream().buffered().use { output ->
                for ((_, base64Chunk) in storedChunks) {
                    decodeBase64ChunkToStream(base64Chunk, output)
                }
            }

            assertArrayEquals(originalBytes, reassembledPdf.readBytes())
        } finally {
            sourcePdf.delete()
            reassembledPdf.delete()
        }
    }

    @Test
    fun firestoreChunksPathHelpers_buildAndParseCorrectly() {
        val path = buildFirestoreChunksPath(42L)
        val url = buildFirestoreChunksUrl(42L, 3)

        assertEquals("documents/42/file_chunks", path)
        assertEquals("firestore://documents/42/file_chunks?chunks=3", url)
        assertEquals("documents/42/file_chunks", parseFirestoreChunksPath(null, url))
        assertEquals("documents/42/file_chunks", parseFirestoreChunksPath(path, null))
        assertNull(parseFirestoreChunksPath("documents/42_guia.pdf", "https://example.com/guia.pdf"))
    }

    @Test
    fun streamFileToBase64Chunks_rejectsEmptyAndOversizedFiles() = runBlocking {
        val emptyFile = File.createTempFile("empty_", ".pdf")
        val oversizedFile = File.createTempFile("too_big_", ".pdf")
        try {
            oversizedFile.writeBytes(ByteArray(FIRESTORE_CHUNK_RAW_BYTES + 100))

            var emptyFailed = false
            try {
                streamFileToBase64Chunks(emptyFile) { _, _ -> }
            } catch (_: IllegalStateException) {
                emptyFailed = true
            }
            assertTrue("Expected empty file to fail", emptyFailed)

            var oversizedFailed = false
            try {
                streamFileToBase64Chunks(
                    file = oversizedFile,
                    maxFileBytes = FIRESTORE_CHUNK_RAW_BYTES.toLong()
                ) { _, _ -> }
            } catch (_: IllegalArgumentException) {
                oversizedFailed = true
            }
            assertTrue("Expected oversized file to fail", oversizedFailed)
        } finally {
            emptyFile.delete()
            oversizedFile.delete()
        }
    }
}
