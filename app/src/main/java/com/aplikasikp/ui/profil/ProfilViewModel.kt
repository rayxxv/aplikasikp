package com.aplikasikp.ui.profil

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.repository.StorageRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class ProfilUiState(
    val isUploadingFoto: Boolean = false,
    val uploadError: String? = null,
    val isLoggedOut: Boolean = false,
)

class ProfilViewModel (
    private val authRepository: AuthRepository,
    private val storageRepository: StorageRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val _uiState = MutableStateFlow(ProfilUiState())
    val uiState: StateFlow<ProfilUiState> = _uiState.asStateFlow()

    fun onFotoProfilPicked(uri: Uri, context: Context) {
        val userId = authRepository.getCurrentUserId() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFoto = true, uploadError = null) }

            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null) {
                    _uiState.update {
                        it.copy(
                            isUploadingFoto = false,
                            uploadError = "Gagal membaca berkas",
                        )
                    }
                    return@launch
                }

                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"

                val uuid = java.util.UUID.randomUUID().toString()
                val ext = when (mime) {
                    "image/jpeg" -> "jpg"
                    "image/png"  -> "png"
                    else         -> "jpg"
                }

                val path = "profil/${userId}/${uuid}.${ext}"

                val uploadResult = storageRepository.upload(path, bytes, mime, null)

                val storageRef = when (uploadResult) {
                    is Result.Success -> uploadResult.value
                    is Result.Error   -> {
                        _uiState.update {
                            it.copy(
                                isUploadingFoto = false,
                                uploadError = uploadResult.cause.message,
                            )
                        }
                        return@launch
                    }
                    is Result.Loading -> {
                        _uiState.update {
                            it.copy(
                                isUploadingFoto = false,
                                uploadError = "Upload sedang berjalan",
                            )
                        }
                        return@launch
                    }
                }

                val metadata = com.aplikasikp.domain.model.BerkasMetadata(
                    id = uuid,
                    permohonanId = "",
                    kategori = com.aplikasikp.domain.model.enums.KategoriBerkas.LAINNYA,
                    storagePath = storageRef.storagePath,
                    downloadUrl = storageRef.downloadUrl,
                    mime = mime,
                    ukuranByte = bytes.size.toLong(),
                    ownerId = userId,
                    uploadedAt = kotlinx.datetime.Clock.System.now()
                )

                val saveResult = userRepository.updateProfilPhoto(
                    uid = userId,
                    fotoProfil = metadata
                )

                when (saveResult) {
                    is Result.Success -> {
                        _uiState.update { it.copy(isUploadingFoto = false, uploadError = null) }
                    }
                    is Result.Error -> {
                        _uiState.update {
                            it.copy(
                                isUploadingFoto = false,
                                uploadError = saveResult.cause.message,
                            )
                        }
                    }
                    is Result.Loading -> Unit
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUploadingFoto = false,
                        uploadError = e.message ?: "Terjadi kesalahan saat mengunggah foto",
                    )
                }
            }
        }
    }

    fun onLogout() {
        viewModelScope.launch {
            val uid = authRepository.getCurrentUserId()
            if (uid != null) {
                authRepository.deleteFcmToken(uid)
            }
            authRepository.signOut()
            _uiState.update { it.copy(isLoggedOut = true) }
        }
    }

    fun onLogoutNavigationHandled() {
        _uiState.update { it.copy(isLoggedOut = false) }
    }

    fun clearUploadError() {
        _uiState.update { it.copy(uploadError = null) }
    }
}

