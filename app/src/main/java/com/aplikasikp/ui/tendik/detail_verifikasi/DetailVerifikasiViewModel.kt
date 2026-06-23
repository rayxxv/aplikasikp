package com.aplikasikp.ui.tendik.detail_verifikasi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
class DetailVerifikasiViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val berkasRepository: BerkasRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _permohonan = MutableStateFlow<PermohonanKP?>(null)
    val permohonan: StateFlow<PermohonanKP?> = _permohonan.asStateFlow()

    private val _mahasiswa = MutableStateFlow<Mahasiswa?>(null)
    val mahasiswa: StateFlow<Mahasiswa?> = _mahasiswa.asStateFlow()

    private val _berkasList = MutableStateFlow<List<BerkasMetadata>>(emptyList())
    val berkasList: StateFlow<List<BerkasMetadata>> = _berkasList.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _catatanVerifikasi = MutableStateFlow("")
    val catatanVerifikasi: StateFlow<String> = _catatanVerifikasi.asStateFlow()

    private val _selectedStatus = MutableStateFlow("")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _isSuccess = MutableStateFlow(false)
    val isSuccess: StateFlow<Boolean> = _isSuccess.asStateFlow()

    fun loadPermohonan(permohonanId: String) {
        viewModelScope.launch {
            val tendikId = authRepository.getCurrentUserId() ?: return@launch

            _isSubmitting.value = true

            try {
                val permohonanResult = permohonanRepository.getPermohonanById(permohonanId)
                if (permohonanResult is Result.Success) {
                    val p = permohonanResult.value
                    if (p.status == StatusPermohonan.DIAJUKAN) {
                        permohonanRepository.updateStatus(
                            id = permohonanId,
                            status = StatusPermohonan.SEDANG_DIVERIFIKASI
                        )
                        permohonanRepository.updateTendikVerifikator(
                            id = permohonanId,
                            tendikId = tendikId
                        )
                    }
                } else if (permohonanResult is Result.Error) {
                    _errorMessage.value = permohonanResult.cause.message
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            }

            permohonanRepository.getPermohonanById(permohonanId)
                .onSuccess { p ->
                    _permohonan.value = p
                    userRepository.getUserById(p.mahasiswaId)
                        .onSuccess { user ->
                            if (user is Mahasiswa) {
                                _mahasiswa.value = user
                            }
                        }
                }
                .onError { _errorMessage.value = it.message }

            _isSubmitting.value = false

            launch {
                berkasRepository.observeBerkasByPermohonan(permohonanId)
                    .collect { list -> _berkasList.value = list }
            }
        }
    }

    fun onCatatanVerifikasiChange(value: String) {
        _catatanVerifikasi.value = value
    }

    fun onStatusChange(value: String) {
        _selectedStatus.value = value
    }

    fun kirimHasilVerifikasi(permohonanId: String) {
        val currentBerkas = _berkasList.value
        val statusChoice = _selectedStatus.value

        if (statusChoice.isBlank()) {
            _errorMessage.value = "Silakan pilih status verifikasi terlebih dahulu"
            return
        }

        if (statusChoice != "setuju" && _catatanVerifikasi.value.isBlank()) {
            _errorMessage.value = "Catatan revisi/penolakan wajib diisi"
            return
        }

        viewModelScope.launch {
            val tendikId = authRepository.getCurrentUserId() ?: return@launch
            _isSubmitting.value = true
            _errorMessage.value = null

            try {
                val latest = validatePermohonanOwnership(permohonanId, tendikId) ?: return@launch

                if (statusChoice == "setuju") {
                    val hasInvalidBerkas = currentBerkas.any {
                        it.statusVerifikasi == StatusVerifikasi.REVISI ||
                        it.statusVerifikasi == StatusVerifikasi.DITOLAK
                    }
                    if (hasInvalidBerkas) {
                        _errorMessage.value = "Tidak dapat menyetujui permohonan karena terdapat berkas yang direvisi atau ditolak."
                        _isSubmitting.value = false
                        return@launch
                    }
                }
                when (statusChoice) {
                    "setuju" -> {
                        currentBerkas.forEach { berkas ->
                            berkasRepository.updateBerkasStatus(
                                permohonanId = permohonanId,
                                berkasId = berkas.id,
                                status = StatusVerifikasi.DIVERIFIKASI,
                                catatanRevisi = null,
                                verifiedBy = tendikId
                            )
                        }
                        permohonanRepository.updateStatusWithCatatan(permohonanId, StatusPermohonan.SAH, null)
                    }
                    "revisi" -> {
                        permohonanRepository.updateStatusWithCatatan(permohonanId, StatusPermohonan.REVISI, _catatanVerifikasi.value)
                        currentBerkas.forEach { berkas ->
                            berkasRepository.updateBerkasStatus(
                                permohonanId = permohonanId,
                                berkasId = berkas.id,
                                status = StatusVerifikasi.REVISI,
                                catatanRevisi = _catatanVerifikasi.value,
                                verifiedBy = tendikId
                            )
                        }
                    }
                    "tolak" -> {
                        permohonanRepository.updateStatusWithCatatan(permohonanId, StatusPermohonan.DITOLAK, _catatanVerifikasi.value)
                        currentBerkas.forEach { berkas ->
                            berkasRepository.updateBerkasStatus(
                                permohonanId = permohonanId,
                                berkasId = berkas.id,
                                status = StatusVerifikasi.DITOLAK,
                                catatanRevisi = _catatanVerifikasi.value,
                                verifiedBy = tendikId
                            )
                        }

                        _mahasiswa.value?.let { mahasiswa ->
                            userRepository.updateMahasiswa(mahasiswa.copy(bolehDaftarKembali = true))
                        }
                    }
                }
                _isSuccess.value = true
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Terjadi kesalahan sistem saat menyimpan verifikasi."
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    private suspend fun validatePermohonanOwnership(
        permohonanId: String,
        tendikId: String
    ): PermohonanKP? {
        val permohonanResult = permohonanRepository.getPermohonanById(permohonanId)
        if (permohonanResult !is Result.Success) {
            _errorMessage.value = (permohonanResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"
            _isSubmitting.value = false
            return null
        }
        val permohonan = permohonanResult.value

        if (permohonan.status != StatusPermohonan.DIAJUKAN && permohonan.status != StatusPermohonan.SEDANG_DIVERIFIKASI) {
            _errorMessage.value = "Permohonan ini sudah selesai diverifikasi oleh Tendik lain."
            _isSubmitting.value = false
            return null
        }
        if (permohonan.tendikVerifikatorId != null && permohonan.tendikVerifikatorId != tendikId) {
            _errorMessage.value = "Permohonan ini sedang atau telah diverifikasi oleh Tendik lain."
            _isSubmitting.value = false
            return null
        }
        return permohonan
    }

    fun onSuccessHandled() {
        _isSuccess.value = false
    }

    fun onErrorConsumed() {
        _errorMessage.value = null
    }
}

