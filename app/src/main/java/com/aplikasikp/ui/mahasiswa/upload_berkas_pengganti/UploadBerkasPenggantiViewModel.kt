package com.aplikasikp.ui.mahasiswa.upload_berkas_pengganti

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.repository.StorageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class UploadBerkasPenggantiUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val selectedFileName: String? = null,
)

class UploadBerkasPenggantiViewModel (
    private val storageRepository: StorageRepository,
    private val berkasRepository: BerkasRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UploadBerkasPenggantiUiState())
    val uiState: StateFlow<UploadBerkasPenggantiUiState> = _uiState.asStateFlow()

    private var currentBerkas: BerkasMetadata? = null
    private var selectedFileBytes: ByteArray? = null
    private var selectedFileMime: String? = null

    fun loadBerkas(permohonanId: String, berkasId: String) {
        viewModelScope.launch {
            berkasRepository.getBerkasByDirectPath(permohonanId, berkasId)
                .onSuccess { metadata -> currentBerkas = metadata }
                .onError { error ->
                    _uiState.update { it.copy(errorMessage = error.message) }
                }
        }
    }

    fun onFilePicked(uri: Uri, context: Context) {
        viewModelScope.launch {
            try {
                val contentResolver = context.contentResolver
                val mime = contentResolver.getType(uri) ?: "application/octet-stream"
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@launch

                val fileName = resolveFileName(uri, context)

                selectedFileBytes = bytes
                selectedFileMime = mime
                _uiState.update {
                    it.copy(
                        selectedFileName = fileName,
                        errorMessage = null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Gagal membaca file: ${e.message}")
                }
            }
        }
    }

    fun uploadBerkasPengganti() {
        if (_uiState.value.isLoading) return
        val berkas = currentBerkas ?: run {
            _uiState.update { it.copy(errorMessage = "Data berkas tidak tersedia") }
            return
        }
        val bytes = selectedFileBytes ?: run {
            _uiState.update { it.copy(errorMessage = "Pilih file terlebih dahulu") }
            return
        }
        val mime = selectedFileMime ?: "application/octet-stream"
        val ownerId = authRepository.getCurrentUserId() ?: run {
            _uiState.update { it.copy(errorMessage = "Sesi tidak valid, silakan login ulang") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            if (!validateFile(mime, bytes.size.toLong())) return@launch

            val storageRef = performUpload(ownerId, berkas.permohonanId, bytes, mime) ?: return@launch

            saveMetadataAndCleanOldFile(berkas, storageRef, mime, bytes.size.toLong(), ownerId)
        }
    }

    private fun validateFile(mime: String, size: Long): Boolean {
        val validationResult = com.aplikasikp.domain.validator.BerkasValidator.validate(mime, size)
        if (validationResult is Result.Error) {
            _uiState.update { it.copy(isLoading = false, errorMessage = validationResult.cause.message) }
            return false
        }
        return true
    }

    private suspend fun performUpload(ownerId: String, permohonanId: String, bytes: ByteArray, mime: String): com.aplikasikp.domain.model.StorageRef? {
        val uuid = java.util.UUID.randomUUID().toString()
        val ext = when (mime) {
            "application/pdf", "application/x-pdf" -> "pdf"
            "image/jpeg", "image/jpg"              -> "jpg"
            "image/png"                            -> "png"
            else                                   -> "bin"
        }
        val path = "kp/$ownerId/$permohonanId/$uuid.$ext"

        val uploadResult = storageRepository.upload(path, bytes, mime, null)
        if (uploadResult is Result.Error) {
            _uiState.update { it.copy(isLoading = false, errorMessage = uploadResult.cause.message) }
            return null
        }
        return when (uploadResult) {
            is Result.Success -> uploadResult.value
            else -> {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Upload gagal, silakan coba lagi") }
                return null
            }
        }
    }

    private suspend fun saveMetadataAndCleanOldFile(
        berkas: BerkasMetadata,
        storageRef: com.aplikasikp.domain.model.StorageRef,
        mime: String,
        size: Long,
        ownerId: String
    ) {
        val metadata = BerkasMetadata(
            id = berkas.id,
            permohonanId = berkas.permohonanId,
            kategori = berkas.kategori,
            storagePath = storageRef.storagePath,
            downloadUrl = storageRef.downloadUrl,
            mime = mime,
            ukuranByte = size,
            ownerId = ownerId,
            uploadedAt = kotlinx.datetime.Clock.System.now(),
            statusVerifikasi = com.aplikasikp.domain.model.enums.StatusVerifikasi.MENUNGGU,
            catatanRevisi = null,
            verifiedAt = null,
            verifiedBy = null
        )

        val saveResult = berkasRepository.saveBerkasMetadata(metadata)
        if (saveResult is Result.Error) {
            runCatching { storageRepository.delete(storageRef.storagePath) }
            _uiState.update { it.copy(isLoading = false, errorMessage = saveResult.cause.message) }
            return
        }

        runCatching { storageRepository.delete(berkas.storagePath) }

        _uiState.update { it.copy(isLoading = false, isSuccess = true) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetSuccess() {
        _uiState.update { it.copy(isSuccess = false) }
    }

    private fun resolveFileName(uri: Uri, context: Context): String {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                cursor.moveToFirst()
                if (nameIndex >= 0) cursor.getString(nameIndex) else null
            } ?: uri.lastPathSegment ?: "berkas"
        } catch (e: Exception) {
            uri.lastPathSegment ?: "berkas"
        }
    }
}
