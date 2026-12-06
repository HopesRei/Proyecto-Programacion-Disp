package com.example.proyectofinal.data

import android.util.Log
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.NoticeItem
import com.example.proyectofinal.model.StudyDocument
import com.example.proyectofinal.model.TutoringSession
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Firestore-backed implementation of [DocumentRepository] that uses the in-memory seed
 * as an immediate local cache and synchronizes changes with Cloud Firestore and Firebase Storage
 * when an authenticated Firebase user is active.
 */
open class FirestoreDocumentRepository(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val cloudFileStorage: CloudFileStorage = FirestoreChunkFileStorage()
) : InMemoryDocumentRepository(syncDelayMs = 0L) {

    private val documentSyncMutex = Mutex()

    protected open fun isAuthenticated(): Boolean {
        return try {
            Firebase.auth.currentUser != null
        } catch (e: Exception) {
            false
        }
    }

    override fun addDocument(document: StudyDocument): List<StudyDocument> {
        val updated = super.addDocument(document)
        val created = updated.firstOrNull()
        if (created != null && isAuthenticated()) {
            scope.launch {
                runCatching {
                    uploadAndPersistDocument(created)
                }.onFailure { e ->
                    Log.w(TAG, "No se pudo subir documento ${created.id} a la nube; quedará pendiente", e)
                }
            }
        }
        return updated
    }

    override fun addForumPost(post: ForumPost): List<ForumPost> {
        val updated = super.addForumPost(post)
        val created = updated.firstOrNull()
        if (created != null && isAuthenticated()) {
            scope.launch {
                runCatching { persistForumPost(created) }
                    .onFailure { e -> Log.w(TAG, "Error guardando publicación de foro", e) }
            }
        }
        return updated
    }

    override fun addForumComment(postId: Long, comment: String): List<ForumPost> {
        val updated = super.addForumComment(postId, comment)
        val post = updated.find { it.id == postId }
        if (post != null && isAuthenticated()) {
            scope.launch {
                runCatching { persistForumPost(post) }
                    .onFailure { e -> Log.w(TAG, "Error guardando comentario de foro", e) }
            }
        }
        return updated
    }

    override fun toggleTutoringEnrollment(sessionId: Long, userHandle: String): TutoringEnrollmentResult {
        val result = super.toggleTutoringEnrollment(sessionId, userHandle)
        val updated = result.updatedSession
        if (updated != null &&
            (result.status == TutoringEnrollmentStatus.ENROLLED || result.status == TutoringEnrollmentStatus.CANCELLED) &&
            isAuthenticated()
        ) {
            scope.launch {
                runCatching { persistTutorship(updated) }
                    .onFailure { e -> Log.w(TAG, "Error actualizando inscripción en tutoría", e) }
            }
        }
        return result
    }

    override fun addEtsGroup(group: EtsStudyGroup): List<EtsStudyGroup> {
        val updated = super.addEtsGroup(group)
        val created = updated.firstOrNull()
        if (created != null && isAuthenticated()) {
            scope.launch {
                runCatching { persistEtsGroup(created) }
                    .onFailure { e -> Log.w(TAG, "Error guardando grupo ETS", e) }
            }
        }
        return updated
    }

    override fun joinEtsGroup(groupId: Long, userHandle: String): JoinEtsGroupResult {
        val result = super.joinEtsGroup(groupId, userHandle)
        val updated = result.updatedGroup
        if (updated != null && result.status == JoinEtsGroupStatus.JOINED && isAuthenticated()) {
            scope.launch {
                runCatching { persistEtsGroup(updated) }
                    .onFailure { e -> Log.w(TAG, "Error guardando unión a grupo ETS", e) }
            }
        }
        return result
    }

    override fun addEtsCoordinationMessage(groupId: Long, message: String): List<EtsStudyGroup> {
        val updated = super.addEtsCoordinationMessage(groupId, message)
        val group = updated.find { it.id == groupId }
        if (group != null && isAuthenticated()) {
            scope.launch {
                runCatching { persistEtsGroup(group) }
                    .onFailure { e -> Log.w(TAG, "Error guardando mensaje de coordinación ETS", e) }
            }
        }
        return updated
    }

    override fun toggleEtsAttendance(groupId: Long, userHandle: String): List<EtsStudyGroup> {
        val updated = super.toggleEtsAttendance(groupId, userHandle)
        val group = updated.find { it.id == groupId }
        if (group != null && isAuthenticated()) {
            scope.launch {
                runCatching { persistEtsGroup(group) }
                    .onFailure { e -> Log.w(TAG, "Error guardando asistencia ETS", e) }
            }
        }
        return updated
    }

    override suspend fun syncDocuments(): List<StudyDocument> {
        if (!isAuthenticated()) {
            return documentsStore.sortedByDescending { it.id }
        }

        val pendingDocs = documentsStore.filter { !it.isSynced }
        for (doc in pendingDocs) {
            uploadAndPersistDocument(doc)
        }

        val remoteDocs = fetchDocumentsFromFirestore()
        if (remoteDocs.isNotEmpty()) {
            val merged = LinkedHashMap<Long, StudyDocument>()
            documentsStore.forEach { merged[it.id] = it }
            remoteDocs.forEach { remote ->
                val local = merged[remote.id]
                val localFileExists = resolveLocalFile(local?.fileUri)?.exists() == true
                merged[remote.id] = if (local != null && localFileExists && !remote.downloadUrl.isNullOrBlank()) {
                    remote.copy(fileUri = local.fileUri)
                } else {
                    remote
                }
            }
            documentsStore.clear()
            documentsStore.addAll(merged.values.sortedByDescending { it.id })
        }

        return documentsStore.sortedByDescending { it.id }
    }

    internal suspend fun uploadAndPersistDocument(doc: StudyDocument): StudyDocument {
        return documentSyncMutex.withLock {
            val currentIdx = documentsStore.indexOfFirst { it.id == doc.id }
            val currentDoc = if (currentIdx != -1) documentsStore[currentIdx] else doc

            if (currentDoc.isSynced && (!currentDoc.downloadUrl.isNullOrBlank() || currentDoc.fileUri.isNullOrBlank())) {
                return@withLock currentDoc
            }

            val uploadResult = if (currentDoc.downloadUrl.isNullOrBlank()) {
                cloudFileStorage.uploadFile(currentDoc)
            } else {
                CloudFileUploadResult(
                    downloadUrl = currentDoc.downloadUrl,
                    storagePath = currentDoc.storagePath.orEmpty()
                )
            }

            val docToPersist = if (uploadResult != null) {
                currentDoc.copy(
                    downloadUrl = uploadResult.downloadUrl,
                    storagePath = uploadResult.storagePath,
                    fileBase64 = null,
                    isSynced = true
                )
            } else {
                currentDoc.copy(isSynced = true)
            }

            persistDocumentToFirestore(docToPersist)

            val latestIdx = documentsStore.indexOfFirst { it.id == docToPersist.id }
            if (latestIdx != -1) {
                documentsStore[latestIdx] = docToPersist
            }
            docToPersist
        }
    }

    override suspend fun syncAll(): DashboardDataSnapshot {
        if (!isAuthenticated()) {
            return DashboardDataSnapshot(
                documents = documentsStore.toList(),
                forumPosts = forumPostsStore.toList(),
                tutorships = tutorshipsStore.toList(),
                etsGroups = etsGroupsStore.toList(),
                notices = noticesStore.toList()
            )
        }

        val syncedDocs = syncDocuments()

        val remotePosts = runCatching { fetchForumPostsFromFirestore() }.getOrDefault(emptyList())
        if (remotePosts.isNotEmpty()) {
            val merged = LinkedHashMap<Long, ForumPost>()
            forumPostsStore.forEach { merged[it.id] = it }
            remotePosts.forEach { merged[it.id] = it }
            forumPostsStore.clear()
            forumPostsStore.addAll(merged.values.sortedByDescending { it.id })
        }

        val remoteTutorships = runCatching { fetchTutorshipsFromFirestore() }.getOrDefault(emptyList())
        if (remoteTutorships.isNotEmpty()) {
            val merged = LinkedHashMap<Long, TutoringSession>()
            tutorshipsStore.forEach { merged[it.id] = it }
            remoteTutorships.forEach { merged[it.id] = it }
            tutorshipsStore.clear()
            tutorshipsStore.addAll(merged.values.sortedBy { it.id })
        }

        val remoteGroups = runCatching { fetchEtsGroupsFromFirestore() }.getOrDefault(emptyList())
        if (remoteGroups.isNotEmpty()) {
            val merged = LinkedHashMap<Long, EtsStudyGroup>()
            etsGroupsStore.forEach { merged[it.id] = it }
            remoteGroups.forEach { merged[it.id] = it }
            etsGroupsStore.clear()
            etsGroupsStore.addAll(merged.values.sortedByDescending { it.id })
        }

        val remoteNotices = runCatching { fetchNoticesFromFirestore() }.getOrDefault(emptyList())
        if (remoteNotices.isNotEmpty()) {
            noticesStore.clear()
            noticesStore.addAll(remoteNotices.sortedBy { it.id })
        }

        return DashboardDataSnapshot(
            documents = syncedDocs,
            forumPosts = forumPostsStore.toList(),
            tutorships = tutorshipsStore.toList(),
            etsGroups = etsGroupsStore.toList(),
            notices = noticesStore.toList()
        )
    }

    protected open suspend fun persistDocumentToFirestore(doc: StudyDocument) {
        val data = hashMapOf<String, Any?>(
            "id" to doc.id,
            "title" to doc.title,
            "description" to doc.description,
            "career" to doc.career,
            "subject" to doc.subject,
            "professor" to doc.professor,
            "uploader" to doc.uploader,
            "type" to doc.type,
            "timeAgo" to doc.timeAgo,
            "isSynced" to true,
            "fileUri" to doc.fileUri,
            "fileName" to doc.fileName,
            "fileSize" to doc.fileSize,
            "fileBase64" to doc.fileBase64,
            "downloadUrl" to doc.downloadUrl,
            "storagePath" to doc.storagePath
        )
        Firebase.firestore.collection(COLLECTION_DOCUMENTS)
            .document(doc.id.toString())
            .set(data)
            .await()
    }

    protected open suspend fun fetchDocumentsFromFirestore(): List<StudyDocument> {
        val snapshot = Firebase.firestore.collection(COLLECTION_DOCUMENTS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            StudyDocument(
                id = id,
                title = doc.getString("title") ?: return@mapNotNull null,
                description = doc.getString("description").orEmpty(),
                career = doc.getString("career").orEmpty(),
                subject = doc.getString("subject").orEmpty(),
                professor = doc.getString("professor").orEmpty(),
                uploader = doc.getString("uploader").orEmpty(),
                type = doc.getString("type") ?: "Apuntes",
                timeAgo = doc.getString("timeAgo") ?: "hace un momento",
                isSynced = true,
                fileUri = doc.getString("fileUri"),
                fileName = doc.getString("fileName"),
                fileSize = doc.getString("fileSize"),
                fileBase64 = doc.getString("fileBase64"),
                downloadUrl = doc.getString("downloadUrl"),
                storagePath = doc.getString("storagePath")
            )
        }
    }

    private suspend fun persistForumPost(post: ForumPost) {
        val data = hashMapOf<String, Any>(
            "id" to post.id,
            "title" to post.title,
            "author" to post.author,
            "subject" to post.subject,
            "content" to post.content,
            "timeAgo" to post.timeAgo,
            "comments" to post.comments
        )
        Firebase.firestore.collection(COLLECTION_FORUM_POSTS)
            .document(post.id.toString())
            .set(data)
            .await()
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun fetchForumPostsFromFirestore(): List<ForumPost> {
        val snapshot = Firebase.firestore.collection(COLLECTION_FORUM_POSTS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            ForumPost(
                id = id,
                title = doc.getString("title") ?: return@mapNotNull null,
                author = doc.getString("author").orEmpty(),
                subject = doc.getString("subject").orEmpty(),
                content = doc.getString("content").orEmpty(),
                timeAgo = doc.getString("timeAgo") ?: "hace un momento",
                comments = (doc.get("comments") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        }
    }

    private suspend fun persistTutorship(session: TutoringSession) {
        val data = hashMapOf<String, Any>(
            "id" to session.id,
            "tutorName" to session.tutorName,
            "subject" to session.subject,
            "schedule" to session.schedule,
            "location" to session.location,
            "capacity" to session.capacity,
            "enrolled" to session.enrolled,
            "enrolledUsers" to session.enrolledUsers
        )
        Firebase.firestore.collection(COLLECTION_TUTORSHIPS)
            .document(session.id.toString())
            .set(data)
            .await()
    }

    private suspend fun fetchTutorshipsFromFirestore(): List<TutoringSession> {
        val snapshot = Firebase.firestore.collection(COLLECTION_TUTORSHIPS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            TutoringSession(
                id = id,
                tutorName = doc.getString("tutorName") ?: return@mapNotNull null,
                subject = doc.getString("subject").orEmpty(),
                schedule = doc.getString("schedule").orEmpty(),
                location = doc.getString("location").orEmpty(),
                capacity = (doc.getLong("capacity") ?: 15L).toInt(),
                enrolled = (doc.getLong("enrolled") ?: 0L).toInt(),
                isEnrolled = false,
                enrolledUsers = (doc.get("enrolledUsers") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        }
    }

    private suspend fun persistEtsGroup(group: EtsStudyGroup) {
        val data = hashMapOf<String, Any>(
            "id" to group.id,
            "name" to group.name,
            "subject" to group.subject,
            "createdBy" to group.createdBy,
            "schedule" to group.schedule,
            "modality" to group.modality,
            "description" to group.description,
            "maxMembers" to group.maxMembers,
            "members" to group.members,
            "confirmedAttendees" to group.confirmedAttendees,
            "coordinationMessages" to group.coordinationMessages
        )
        Firebase.firestore.collection(COLLECTION_ETS_GROUPS)
            .document(group.id.toString())
            .set(data)
            .await()
    }

    private suspend fun fetchEtsGroupsFromFirestore(): List<EtsStudyGroup> {
        val snapshot = Firebase.firestore.collection(COLLECTION_ETS_GROUPS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            EtsStudyGroup(
                id = id,
                name = doc.getString("name") ?: return@mapNotNull null,
                subject = doc.getString("subject").orEmpty(),
                createdBy = doc.getString("createdBy").orEmpty(),
                schedule = doc.getString("schedule").orEmpty(),
                modality = doc.getString("modality") ?: "Presencial",
                description = doc.getString("description").orEmpty(),
                maxMembers = (doc.getLong("maxMembers") ?: 10L).toInt(),
                members = (doc.get("members") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                isJoined = false,
                confirmedAttendees = (doc.get("confirmedAttendees") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                coordinationMessages = (doc.get("coordinationMessages") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        }
    }

    private suspend fun fetchNoticesFromFirestore(): List<NoticeItem> {
        val snapshot = Firebase.firestore.collection(COLLECTION_NOTICES).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            NoticeItem(
                id = id,
                title = doc.getString("title") ?: return@mapNotNull null,
                category = doc.getString("category").orEmpty(),
                dateRange = doc.getString("dateRange").orEmpty(),
                description = doc.getString("description").orEmpty(),
                priority = doc.getString("priority") ?: "Informativo"
            )
        }
    }

    companion object {
        private const val TAG = "FirestoreDocumentRepo"
        private const val COLLECTION_DOCUMENTS = "documents"
        private const val COLLECTION_FORUM_POSTS = "forum_posts"
        private const val COLLECTION_TUTORSHIPS = "tutorships"
        private const val COLLECTION_ETS_GROUPS = "ets_groups"
        private const val COLLECTION_NOTICES = "notices"
    }
}
