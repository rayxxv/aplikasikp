package com.aplikasikp.ui.tendik.detail_verifikasi_lanjutan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.repository.PermohonanRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
class DetailVerifikasiLanjutanViewModel (
    private val berkasRepository: BerkasRepository,
    private val permohonanRepository: PermohonanRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _berkas = MutableStateFlow<BerkasMetadata?>(null)
    val berkas: StateFlow<BerkasMetadata?> = _berkas.asStateFlow()

    private val _permohonan = MutableStateFlow<com.aplikasikp.domain.model.PermohonanKP?>(null)
    val permohonan: StateFlow<com.aplikasikp.domain.model.PermohonanKP?> = _permohonan.asStateFlow()

    private val _catatanRevisi = MutableStateFlow("")
    val catatanRevisi: StateFlow<String> = _catatanRevisi.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSuccess = MutableStateFlow(false)
    val isSuccess: StateFlow<Boolean> = _isSuccess.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadBerkas(permohonanId: String, berkasId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            kotlinx.coroutines.coroutineScope {
                launch {
                    permohonanRepository.getPermohonanById(permohonanId)
                        .onSuccess { _permohonan.value = it }
                        .onError { _errorMessage.value = it.message }
                }
                launch {
                    berkasRepository.getBerkasByDirectPath(permohonanId, berkasId)
                        .onSuccess { _berkas.value = it }
                        .onError { _errorMessage.value = it.message }
                }
            }
            _isLoading.value = false
        }
    }

    fun onCatatanRevisiChange(value: String) {
        _catatanRevisi.value = value
    }

    fun onVerifikasiClick(berkasId: String, permohonanId: String) {
        val tendikId = authRepository.getCurrentUserId() ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val latestPermohonan = validatePermohonanOwnership(permohonanId, tendikId) ?: return@launch

            val updateResult = berkasRepository.updateBerkasStatus(
                permohonanId = permohonanId,
                berkasId = berkasId,
                status = StatusVerifikasi.DIVERIFIKASI,
                verifiedBy = tendikId
            )
            if (updateResult is Result.Error) {
                _errorMessage.value = updateResult.cause.message
                _isLoading.value = false
                return@launch
            }

            val sideEffectResult = applyPermohonanSideEffect(permohonanId)
            if (sideEffectResult is Result.Error) {
                _errorMessage.value = sideEffectResult.cause.message
            } else {
                _isSuccess.value = true
            }
            _isLoading.value = false
        }
    }

    fun onMintaRevisiClick(berkasId: String, permohonanId: String) {
        if (_catatanRevisi.value.isBlank()) {
            _errorMessage.value = "Catatan revisi wajib diisi"
            return
        }
        val tendikId = authRepository.getCurrentUserId() ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val latestPermohonan = validatePermohonanOwnership(permohonanId, tendikId) ?: return@launch

            val validasiResult = com.aplikasikp.domain.validator.CatatanRevisiValidator.validate(_catatanRevisi.value)
            if (validasiResult is Result.Error) {
                _errorMessage.value = validasiResult.cause.message
                _isLoading.value = false
                return@launch
            }

            val updateResult = berkasRepository.updateBerkasStatus(
                permohonanId = permohonanId,
                berkasId = berkasId,
                status = StatusVerifikasi.REVISI,
                catatanRevisi = _catatanRevisi.value,
                verifiedBy = tendikId
            )
            if (updateResult is Result.Error) {
                _errorMessage.value = updateResult.cause.message
                _isLoading.value = false
                return@launch
            }

            val sideEffectResult = applyPermohonanSideEffect(permohonanId)
            if (sideEffectResult is Result.Error) {
                _errorMessage.value = sideEffectResult.cause.message
            } else {
                _isSuccess.value = true
            }
            _isLoading.value = false
        }
    }

    fun onTolakClick(berkasId: String, permohonanId: String) {
        if (_catatanRevisi.value.isBlank()) {
            _errorMessage.value = "Catatan revisi wajib diisi"
            return
        }
        val tendikId = authRepository.getCurrentUserId() ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val latestPermohonan = validatePermohonanOwnership(permohonanId, tendikId) ?: return@launch

            val validasiResult = com.aplikasikp.domain.validator.CatatanRevisiValidator.validate(_catatanRevisi.value)
            if (validasiResult is Result.Error) {
                _errorMessage.value = validasiResult.cause.message
                _isLoading.value = false
                return@launch
            }

            val updateResult = berkasRepository.updateBerkasStatus(
                permohonanId = permohonanId,
                berkasId = berkasId,
                status = StatusVerifikasi.DITOLAK,
                catatanRevisi = _catatanRevisi.value,
                verifiedBy = tendikId
            )
            if (updateResult is Result.Error) {
                _errorMessage.value = updateResult.cause.message
                _isLoading.value = false
                return@launch
            }

            val sideEffectResult = applyPermohonanSideEffect(permohonanId)
            if (sideEffectResult is Result.Error) {
                _errorMessage.value = sideEffectResult.cause.message
            } else {
                _isSuccess.value = true
            }
            _isLoading.value = false
        }
    }

    private suspend fun validatePermohonanOwnership(
        permohonanId: String,
        tendikId: String
    ): com.aplikasikp.domain.model.PermohonanKP? {
        val permohonanResult = permohonanRepository.getPermohonanById(permohonanId)
        if (permohonanResult !is Result.Success) {
            _errorMessage.value = (permohonanResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"
            _isLoading.value = false
            return null
        }
        val permohonan = permohonanResult.value

        if (permohonan.status != StatusPermohonan.DIAJUKAN && permohonan.status != StatusPermohonan.SEDANG_DIVERIFIKASI) {
            _errorMessage.value = "Permohonan ini sedang atau telah diverifikasi oleh Tendik lain."
            _isLoading.value = false
            return null
        }
        if (permohonan.tendikVerifikatorId != null && permohonan.tendikVerifikatorId != tendikId) {
            _errorMessage.value = "Permohonan ini sedang atau telah diverifikasi oleh Tendik lain."
            _isLoading.value = false
            return null
        }
        return permohonan
    }

    private suspend fun applyPermohonanSideEffect(permohonanId: String): Result<Unit> {


        return Result.Success(Unit)
    }

    fun onSuccessHandled() {
        _isSuccess.value = false
    }

    fun onErrorConsumed() {
        _errorMessage.value = null
    }

}


