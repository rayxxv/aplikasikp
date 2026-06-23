package com.aplikasikp.ui.koordinator.detail_plotting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.onSuccess
import com.aplikasikp.domain.onError
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.repository.DosenRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
class DetailPlottingViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val berkasRepository: BerkasRepository,
    private val userRepository: UserRepository,
    private val dosenRepository: DosenRepository,
) : ViewModel() {

    private val _permohonan = MutableStateFlow<PermohonanKP?>(null)
    val permohonan: StateFlow<PermohonanKP?> = _permohonan.asStateFlow()

    private val _mahasiswa = MutableStateFlow<Mahasiswa?>(null)
    val mahasiswa: StateFlow<Mahasiswa?> = _mahasiswa.asStateFlow()

    private val _berkasList = MutableStateFlow<List<BerkasMetadata>>(emptyList())
    val berkasList: StateFlow<List<BerkasMetadata>> = _berkasList.asStateFlow()

    private val _dosenPembimbingNama = MutableStateFlow<String>("Belum diplotting")
    val dosenPembimbingNama: StateFlow<String> = _dosenPembimbingNama.asStateFlow()

    private val _dosenUsulanNama = MutableStateFlow<String>("")
    val dosenUsulanNama: StateFlow<String> = _dosenUsulanNama.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadPermohonan(permohonanId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            permohonanRepository.getPermohonanById(permohonanId)
                .onSuccess { p ->
                    _permohonan.value = p

                    userRepository.getUserById(p.mahasiswaId)
                        .onSuccess { user ->
                            if (user is Mahasiswa) {
                                _mahasiswa.value = user
                            }
                        }

                    p.plotting?.dosbingId?.let { dosbingId ->
                        if (dosbingId.isNotBlank()) {
                            userRepository.getUserById(dosbingId)
                                .onSuccess { user ->
                                    _dosenPembimbingNama.value = user.nama
                                }
                                .onError {
                                    _dosenPembimbingNama.value = "Gagal memuat nama dosen ($dosbingId)"
                                }
                        }
                    }

                    p.dosenPembimbingDiusulkanId?.let { usulanId ->
                        if (usulanId.isNotBlank()) {
                            userRepository.getUserById(usulanId)
                                .onSuccess { user ->
                                    _dosenUsulanNama.value = user.nama
                                }
                                .onError {
                                    _dosenUsulanNama.value = "Gagal memuat nama dosen ($usulanId)"
                                }
                        }
                    }

                    _isLoading.value = false

                    launch {
                        berkasRepository.observeBerkasByPermohonan(p.id).collectLatest { list ->
                            _berkasList.value = list
                        }
                    }
                }
                .onError { error ->
                    _errorMessage.value = error.message
                    _isLoading.value = false
                }
        }
    }
}
