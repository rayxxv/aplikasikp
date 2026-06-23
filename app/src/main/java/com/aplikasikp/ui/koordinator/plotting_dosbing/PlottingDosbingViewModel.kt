package com.aplikasikp.ui.koordinator.plotting_dosbing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.DosenRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.model.PlottingDosbing
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.datetime.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class PlottingDosbingUiState(
    val dosbingId: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val permohonan: PermohonanKP? = null,
    val mahasiswa: Mahasiswa? = null,
    val berkasList: List<BerkasMetadata> = emptyList(),
)

class PlottingDosbingViewModel (
    private val dosenRepository: DosenRepository,
    private val authRepository: AuthRepository,
    private val permohonanRepository: PermohonanRepository,
    private val userRepository: UserRepository,
    private val berkasRepository: BerkasRepository,
) : ViewModel() {

    val dosenAktifList: StateFlow<List<Dosen>> = dosenRepository
        .observeDosenAktif()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _uiState = MutableStateFlow(PlottingDosbingUiState())
    val uiState: StateFlow<PlottingDosbingUiState> = _uiState.asStateFlow()

    fun loadPermohonan(permohonanId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val permohonanResult = permohonanRepository.getPermohonanById(permohonanId)
            if (permohonanResult is Result.Success) {
                val permohonan = permohonanResult.value
                _uiState.update {
                    it.copy(
                        permohonan = permohonan,
                        dosbingId = permohonan.dosenPembimbingDiusulkanId ?: it.dosbingId
                    )
                }

                userRepository.getUserById(permohonan.mahasiswaId)
                    .onSuccess { user ->
                        if (user is Mahasiswa) {
                            _uiState.update { it.copy(mahasiswa = user) }
                        }
                    }
            } else if (permohonanResult is Result.Error) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = permohonanResult.cause.message
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isLoading = false) }

            launch {
                berkasRepository.observeBerkasByPermohonan(permohonanId)
                    .collect { list ->
                        _uiState.update { it.copy(berkasList = list) }
                    }
            }
        }
    }

    fun onDosbingSelected(dosenId: String) {
        _uiState.update { it.copy(dosbingId = dosenId, errorMessage = null) }
    }

    fun onSimpanClick(permohonanId: String) {
        val state = _uiState.value

        if (state.dosbingId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Dosen Pembimbing harus dipilih") }
            return
        }

        val koordinatorId = authRepository.getCurrentUserId() ?: return

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val permohonan = fetchAndVerifyPermohonan(permohonanId) ?: return@launch

            performSavePlotting(permohonanId, state.dosbingId, koordinatorId)
        }
    }

    private suspend fun fetchAndVerifyPermohonan(permohonanId: String): PermohonanKP? {
        val permohonanResult = permohonanRepository.getPermohonanById(permohonanId)
        if (permohonanResult !is Result.Success) {
            _uiState.update { it.copy(isLoading = false, errorMessage = (permohonanResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
            return null
        }
        val permohonan = permohonanResult.value
        if (permohonan.status != StatusPermohonan.SAH) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Pengajuan ini telah diproses (disetujui/ditolak) oleh Koordinator lain."
                )
            }
            return null
        }
        return permohonan
    }

    private suspend fun performSavePlotting(permohonanId: String, dosbingId: String, koordinatorId: String) {
        val plotting = PlottingDosbing(
            dosbingId = dosbingId,
            plottedAt = Clock.System.now()
        )
        val result = permohonanRepository.savePlotting(
            id = permohonanId,
            plotting = plotting,
            koordinatorId = koordinatorId
        )
        when (result) {
            is Result.Success -> _uiState.update {
                it.copy(isLoading = false, isSuccess = true)
            }
            is Result.Error -> _uiState.update {
                it.copy(isLoading = false, errorMessage = result.cause.message)
            }
            Result.Loading -> Unit
        }
    }

    fun tolakPermohonan(permohonanId: String, alasan: String) {
        if (alasan.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Alasan penolakan tidak boleh kosong") }
            return
        }

        val koordinatorId = authRepository.getCurrentUserId() ?: return

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val permohonan = fetchAndVerifyPermohonan(permohonanId) ?: return@launch

            performTolakPermohonan(permohonanId, alasan, koordinatorId)
        }
    }

    private suspend fun performTolakPermohonan(permohonanId: String, alasan: String, koordinatorId: String) {
        val result = permohonanRepository.updateStatusWithCatatan(permohonanId, StatusPermohonan.TIDAK_DISETUJUI, alasan, koordinatorId)
        when (result) {
            is Result.Success -> {
                _uiState.value.mahasiswa?.let { mahasiswa ->
                    userRepository.updateMahasiswa(mahasiswa.copy(bolehDaftarKembali = true))
                }
                _uiState.update {
                    it.copy(isLoading = false, isSuccess = true)
                }
            }
            is Result.Error -> _uiState.update {
                it.copy(isLoading = false, errorMessage = result.cause.message)
            }
            Result.Loading -> Unit
        }
    }

    fun onSuccessHandled() {
        _uiState.update { it.copy(isSuccess = false) }
    }

    fun onErrorConsumed() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}

