package com.aplikasikp.ui.mahasiswa.status_pendaftaran

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StatusPendaftaranViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val berkasRepository: BerkasRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _dosenPembimbingNama = MutableStateFlow<String>("-")
    val dosenPembimbingNama: StateFlow<String> = _dosenPembimbingNama.asStateFlow()

    init {
        viewModelScope.launch {
            activePermohonan.collectLatest { permohonan ->
                val dosbingId = permohonan?.plotting?.dosbingId
                if (!dosbingId.isNullOrBlank()) {
                    _dosenPembimbingNama.value = "Memuat..."
                    userRepository.getUserById(dosbingId)
                        .onSuccess { user ->
                            _dosenPembimbingNama.value = user.nama
                        }
                        .onError {
                            _dosenPembimbingNama.value = "Gagal memuat nama dosen"
                        }
                } else {
                    _dosenPembimbingNama.value = "-"
                }
            }
        }
    }

    val activePermohonan: StateFlow<PermohonanKP?> =
        permohonanRepository.observePermohonanByMahasiswa(authRepository.getCurrentUserId()!!)
            .catch { e ->
                Log.e("StatusPendaftaranVM", "Error observing permohonan", e)
                emit(emptyList())
            }
            .map { list ->
                list.maxByOrNull { it.createdAt }
            }
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val berkasList: StateFlow<List<BerkasMetadata>> = activePermohonan
        .flatMapLatest { permohonan ->
            if (permohonan != null) {
                berkasRepository.observeBerkasByPermohonan(permohonan.id)
                    .catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val riwayatPermohonanList: StateFlow<List<PermohonanKP>> =
        permohonanRepository.observePermohonanByMahasiswa(authRepository.getCurrentUserId()!!)
            .catch { e ->
                Log.e("StatusPendaftaranVM", "Error observing riwayat permohonan", e)
                emit(emptyList())
            }
            .map { list ->
                val latest = list.maxByOrNull { it.createdAt }
                if (latest != null) {
                    list.filter { it.id != latest.id }.sortedByDescending { it.createdAt }
                } else {
                    emptyList()
                }
            }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _isResubmitting = MutableStateFlow(false)
    val isResubmitting: StateFlow<Boolean> = _isResubmitting.asStateFlow()

    private val _resubmitError = MutableStateFlow<String?>(null)
    val resubmitError: StateFlow<String?> = _resubmitError.asStateFlow()

    fun resubmitPermohonan() {
        val permohonan = activePermohonan.value ?: return
        if (permohonan.status != StatusPermohonan.REVISI && permohonan.status != StatusPermohonan.DITOLAK && permohonan.status != StatusPermohonan.TIDAK_DISETUJUI) return

        viewModelScope.launch {
            _isResubmitting.value = true
            _resubmitError.value = null
            try {
                berkasList.value.forEach { berkas ->
                    berkasRepository.updateBerkasStatus(
                        permohonanId = berkas.permohonanId,
                        berkasId = berkas.id,
                        status = StatusVerifikasi.MENUNGGU,
                        catatanRevisi = null,
                        verifiedBy = null
                    )
                }
                permohonanRepository.updateStatusWithCatatan(permohonan.id, StatusPermohonan.DIAJUKAN, null)
                    .onError { error -> _resubmitError.value = error.message }
            } catch (e: Exception) {
                _resubmitError.value = e.message ?: "Gagal memproses perbaikan"
            } finally {
                _isResubmitting.value = false
            }
        }
    }
}

