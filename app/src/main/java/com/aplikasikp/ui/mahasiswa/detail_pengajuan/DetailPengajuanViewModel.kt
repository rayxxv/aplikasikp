package com.aplikasikp.ui.mahasiswa.detail_pengajuan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailPengajuanViewModel (
    private val berkasRepository: BerkasRepository,
    private val permohonanRepository: PermohonanRepository,
) : ViewModel() {

    private val _berkas = MutableStateFlow<BerkasMetadata?>(null)
    val berkas: StateFlow<BerkasMetadata?> = _berkas.asStateFlow()

    private val _permohonan = MutableStateFlow<PermohonanKP?>(null)
    val permohonan: StateFlow<PermohonanKP?> = _permohonan.asStateFlow()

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



    fun onSuccessHandled() {
        _isSuccess.value = false
    }

    fun onErrorConsumed() {
        _errorMessage.value = null
    }
}
