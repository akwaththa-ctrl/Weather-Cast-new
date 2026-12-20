package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AdminRepository
import com.example.model.AdminMessage
import com.example.model.Announcement
import com.example.model.AppUpdate
import com.example.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FirestoreUiState<out T> {
    data object Loading : FirestoreUiState<Nothing>
    data class Success<T>(val data: T) : FirestoreUiState<T>
    data class Error(val message: String) : FirestoreUiState<Nothing>
}

class AdminViewModel(
    private val repository: AdminRepository,
    val currentUserId: String
) : ViewModel() {

    private val currentUser = Firebase.auth.currentUser
    val isAdminAccount: Boolean = repository.isBootstrappedAdmin(currentUser)

    init {
        viewModelScope.launch {
            if (currentUser != null && currentUser.uid == currentUserId) {
                repository.ensureUserProfile(currentUser)
            }
        }
    }

    val currentUserProfile: StateFlow<FirestoreUiState<UserAccount?>> =
        repository.observeCurrentUserProfile(currentUserId)
            .map<UserAccount?, FirestoreUiState<UserAccount?>> { FirestoreUiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError("observeCurrentUserProfile", error)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val announcements: StateFlow<FirestoreUiState<List<Announcement>>> =
        repository.observeAnnouncements(currentUserId, isAdminAccount)
            .map<List<Announcement>, FirestoreUiState<List<Announcement>>> { FirestoreUiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError("observeAnnouncements", error)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val messages: StateFlow<FirestoreUiState<List<AdminMessage>>> =
        repository.observeMessages(currentUserId, isAdminAccount)
            .map<List<AdminMessage>, FirestoreUiState<List<AdminMessage>>> { FirestoreUiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError("observeMessages", error)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val appUpdates: StateFlow<FirestoreUiState<List<AppUpdate>>> =
        repository.observeAppUpdates(currentUserId, isAdminAccount)
            .map<List<AppUpdate>, FirestoreUiState<List<AppUpdate>>> { FirestoreUiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError("observeAppUpdates", error)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val allUsers: StateFlow<FirestoreUiState<List<UserAccount>>> =
        if (isAdminAccount) {
            repository.observeAllUsers(currentUserId)
                .map<List<UserAccount>, FirestoreUiState<List<UserAccount>>> { FirestoreUiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError("observeAllUsers", error)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)
        } else {
            MutableStateFlow<FirestoreUiState<List<UserAccount>>>(FirestoreUiState.Success(emptyList())).asStateFlow()
        }

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    fun toggleUserEnabled(targetUid: String, enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleUserAccountEnabled(targetUid, enabled)
            if (res.isFailure) {
                _actionFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update user status"
            }
        }
    }

    fun publishAnnouncement(
        title: String,
        body: String,
        imageBase64: String?,
        isUrgent: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val name = currentUser?.displayName ?: currentUser?.email ?: "Admin"
            val res = repository.publishAnnouncement(name, title, body, imageBase64, isUrgent)
            res.fold(
                onSuccess = {
                    _actionFeedback.value = "published"
                    onSuccess()
                },
                onFailure = { err ->
                    _actionFeedback.value = err.localizedMessage ?: "Failed to publish announcement"
                }
            )
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
        }
    }

    fun sendMessage(
        targetUid: String,
        targetLabel: String,
        title: String,
        body: String,
        imageBase64: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val name = currentUser?.displayName ?: currentUser?.email ?: "Admin"
            val res = repository.sendAdminMessage(name, targetUid, targetLabel, title, body, imageBase64)
            res.fold(
                onSuccess = {
                    _actionFeedback.value = "sent"
                    onSuccess()
                },
                onFailure = { err ->
                    _actionFeedback.value = err.localizedMessage ?: "Failed to send message"
                }
            )
        }
    }

    fun publishAppUpdate(
        versionName: String,
        versionCode: Long,
        releaseNotes: String,
        updateUrl: String,
        mandatory: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val name = currentUser?.displayName ?: currentUser?.email ?: "Admin"
            val res = repository.publishAppUpdate(
                authorName = name,
                versionName = versionName,
                versionCode = versionCode,
                releaseNotes = releaseNotes,
                updateUrl = updateUrl,
                mandatory = mandatory
            )
            res.fold(
                onSuccess = {
                    _actionFeedback.value = "update_published"
                    onSuccess()
                },
                onFailure = { err ->
                    _actionFeedback.value = err.localizedMessage ?: "Failed to publish app update"
                }
            )
        }
    }

    fun deleteAppUpdate(id: String) {
        viewModelScope.launch {
            repository.deleteAppUpdate(id)
        }
    }

    private fun <T> unwrapFirestoreError(tag: String, error: Throwable): FirestoreUiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("AdminViewModel", "Error in $tag", root)
        return FirestoreUiState.Error(root.localizedMessage ?: "Firestore error")
    }
}
