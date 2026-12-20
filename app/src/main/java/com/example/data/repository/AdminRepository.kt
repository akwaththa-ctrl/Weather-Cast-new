package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.model.AdminMessage
import com.example.model.Announcement
import com.example.model.AppUpdate
import com.example.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class NotificationSnapshot(
    val announcements: List<Announcement> = emptyList(),
    val messages: List<AdminMessage> = emptyList(),
    val appUpdates: List<AppUpdate> = emptyList()
)

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "akwaththa@gmail.com"
        const val MAX_IMAGE_BASE64_LENGTH = 420_000
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            user.isEmailVerified
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val safeName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Weather User").take(100)
            val safeEmail = (user.email?.takeIf { it.isNotBlank() } ?: "${user.uid}@user.local").take(160)
            val safePhoto = user.photoUrl?.toString()?.take(500)

            if (!snap.exists()) {
                val role = if (isBootstrappedAdmin(user)) "admin" else "user"
                val payload = mutableMapOf<String, Any>(
                    "userId" to user.uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "role" to role,
                    "accountEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safePhoto.isNullOrBlank()) {
                    payload["photoUrl"] = safePhoto
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safePhoto.isNullOrBlank()) {
                    updates["photoUrl"] = safePhoto
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCurrentUserProfile(uid: String): Flow<UserAccount?> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsers(adminUid: String): Flow<List<UserAccount>> = flow {
        require(adminUid.isNotBlank())
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == adminUid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAnnouncements(uid: String, isAdmin: Boolean): Flow<List<Announcement>> = flow {
        require(uid.isNotBlank())
        val path = "announcements"
        val query = if (isAdmin) {
            db.collection("announcements")
        } else {
            db.collection("announcements").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(uid: String, isAdmin: Boolean): Flow<List<AdminMessage>> = flow {
        require(uid.isNotBlank())
        val path = "admin_messages"
        val query = if (isAdmin) {
            db.collection("admin_messages")
        } else {
            db.collection("admin_messages").whereIn("targetUid", listOf("ALL", uid))
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppUpdates(uid: String, isAdmin: Boolean): Flow<List<AppUpdate>> = flow {
        require(uid.isNotBlank())
        val path = "app_updates"
        val query = if (isAdmin) {
            db.collection("app_updates")
        } else {
            db.collection("app_updates").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.versionCode }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchNotificationSnapshot(uid: String, isAdmin: Boolean): NotificationSnapshot {
        return try {
            val annQuery = if (isAdmin) {
                db.collection("announcements")
            } else {
                db.collection("announcements").whereEqualTo("published", true)
            }
            val msgQuery = if (isAdmin) {
                db.collection("admin_messages")
            } else {
                db.collection("admin_messages").whereIn("targetUid", listOf("ALL", uid))
            }
            val updQuery = if (isAdmin) {
                db.collection("app_updates")
            } else {
                db.collection("app_updates").whereEqualTo("published", true)
            }

            val announcements = annQuery.get().await()
                .toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val messages = msgQuery.get().await()
                .toObjects(AdminMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val appUpdates = updQuery.get().await()
                .toObjects(AppUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            NotificationSnapshot(
                announcements = announcements,
                messages = messages,
                appUpdates = appUpdates
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            NotificationSnapshot()
        }
    }

    suspend fun toggleUserAccountEnabled(targetUserId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank())
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "accountEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(
        authorName: String,
        title: String,
        body: String,
        imageBase64: String?,
        isUrgent: Boolean
    ): Result<Unit> {
        val docRef = db.collection("announcements").document()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(160)
            val cleanBody = body.trim().take(2000)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and body required" }
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Admin" }.take(100),
                "title" to cleanTitle,
                "body" to cleanBody,
                "priority" to if (isUrgent) "urgent" else "normal",
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanImg = imageBase64?.takeIf { it.isNotBlank() && it.length <= MAX_IMAGE_BASE64_LENGTH }
            if (cleanImg != null) {
                payload["imageBase64"] = cleanImg
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val docPath = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendAdminMessage(
        senderName: String,
        targetUid: String,
        targetLabel: String,
        title: String,
        body: String,
        imageBase64: String?
    ): Result<Unit> {
        val docRef = db.collection("admin_messages").document()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(160)
            val cleanBody = body.trim().take(2000)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and body required" }
            val payload = mutableMapOf<String, Any>(
                "senderId" to uid,
                "senderName" to senderName.trim().ifBlank { "Admin" }.take(100),
                "targetUid" to targetUid.trim().ifBlank { "ALL" }.take(128),
                "targetLabel" to targetLabel.trim().ifBlank { "All Users" }.take(120),
                "title" to cleanTitle,
                "body" to cleanBody,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val cleanImg = imageBase64?.takeIf { it.isNotBlank() && it.length <= MAX_IMAGE_BASE64_LENGTH }
            if (cleanImg != null) {
                payload["imageBase64"] = cleanImg
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishAppUpdate(
        authorName: String,
        versionName: String,
        versionCode: Long,
        releaseNotes: String,
        updateUrl: String,
        mandatory: Boolean
    ): Result<Unit> {
        val docRef = db.collection("app_updates").document()
        return try {
            val uid = requireUserId()
            val cleanVersionName = versionName.trim().take(40)
            val cleanNotes = releaseNotes.trim().take(2000)
            val cleanUrl = updateUrl.trim().take(500)
            require(cleanVersionName.isNotEmpty() && cleanNotes.isNotEmpty()) { "Version and notes required" }
            require(cleanUrl.startsWith("https://")) { "Update URL must start with https://" }
            require(versionCode in 1L..1_000_000L) { "Version code must be positive" }

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Admin" }.take(100),
                "versionName" to cleanVersionName,
                "versionCode" to versionCode,
                "releaseNotes" to cleanNotes,
                "updateUrl" to cleanUrl,
                "mandatory" to mandatory,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAppUpdate(updateId: String): Result<Unit> {
        val docPath = "app_updates/$updateId"
        return try {
            requireUserId()
            db.collection("app_updates").document(updateId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
