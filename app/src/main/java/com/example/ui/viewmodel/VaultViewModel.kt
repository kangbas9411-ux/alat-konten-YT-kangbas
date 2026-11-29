package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.CreatorToolType
import com.example.data.model.UserProfile
import com.example.data.model.VaultItem
import com.example.data.repository.VaultRepository
import com.google.firebase.firestore.FirebaseFirestore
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

sealed interface VaultListState {
    data object Loading : VaultListState
    data class Success(val items: List<VaultItem>) : VaultListState
    data class Error(val message: String) : VaultListState
}

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Success(val profile: UserProfile?) : ProfileState
    data class Error(val message: String) : ProfileState
}

class VaultViewModel(
    private val repository: VaultRepository,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val vaultState: StateFlow<VaultListState> = repository.observeVaultItems(currentUserId)
        .map<List<VaultItem>, VaultListState> { VaultListState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing content_vault", rootError)
            emit(VaultListState.Error(rootError.message ?: "Gagal memuat Gudang Konten."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = VaultListState.Loading
        )

    val profileState: StateFlow<ProfileState> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, ProfileState> { ProfileState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(ProfileState.Error(rootError.message ?: "Gagal memuat profil kreator."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ProfileState.Loading
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(currentUserId, initialDisplayName)
            result.onFailure { err ->
                Log.w(TAG, "Profile initialization warning: ${err.message}")
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun saveToVault(
        toolType: CreatorToolType,
        title: String,
        summary: String?,
        contentBody: String,
        tags: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            val result = repository.saveVaultItem(
                toolType = toolType,
                title = title,
                summary = summary,
                contentBody = contentBody,
                tags = tags
            )
            _statusMessage.value = result.fold(
                onSuccess = { "Tersimpan ke Gudang Konten!" },
                onFailure = { err -> "Gagal menyimpan: ${err.localizedMessage ?: "Terjadi kesalahan"}" }
            )
        }
    }

    fun updateVaultItem(
        itemId: String,
        title: String,
        summary: String?,
        contentBody: String,
        tags: List<String>
    ) {
        viewModelScope.launch {
            val result = repository.updateVaultItem(itemId, title, summary, contentBody, tags)
            _statusMessage.value = result.fold(
                onSuccess = { "Konten berhasil diperbarui." },
                onFailure = { err -> "Gagal memperbarui: ${err.localizedMessage ?: "Terjadi kesalahan"}" }
            )
        }
    }

    fun togglePin(item: VaultItem) {
        viewModelScope.launch {
            val nextPinned = !item.pinned
            val result = repository.toggleVaultItemPin(item.id, nextPinned)
            result.onFailure { err ->
                _statusMessage.value = "Gagal mengubah pin: ${err.localizedMessage ?: "Terjadi kesalahan"}"
            }
        }
    }

    fun deleteVaultItem(itemId: String) {
        viewModelScope.launch {
            val result = repository.deleteVaultItem(itemId)
            _statusMessage.value = result.fold(
                onSuccess = { "Item dihapus dari Gudang Konten." },
                onFailure = { err -> "Gagal menghapus: ${err.localizedMessage ?: "Terjadi kesalahan"}" }
            )
        }
    }

    fun updateProfile(displayName: String, channelName: String, niche: String) {
        viewModelScope.launch {
            val result = repository.updateUserProfile(currentUserId, displayName, channelName, niche)
            _statusMessage.value = result.fold(
                onSuccess = { "Profil kreator diperbarui." },
                onFailure = { err -> "Gagal memperbarui profil: ${err.localizedMessage ?: "Terjadi kesalahan"}" }
            )
        }
    }

    companion object {
        private const val TAG = "VaultViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun provideFactory(
            currentUserId: String,
            initialDisplayName: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VaultViewModel(
                    repository = VaultRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    }
}
