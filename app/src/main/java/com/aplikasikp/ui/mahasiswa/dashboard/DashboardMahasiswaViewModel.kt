package com.aplikasikp.ui.mahasiswa.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.NotifikasiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
class DashboardMahasiswaViewModel (
    private val authRepository: AuthRepository,
    private val permohonanRepository: PermohonanRepository,
    private val notifikasiRepository: NotifikasiRepository,
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser

    val activePermohonan: StateFlow<PermohonanKP?> =
        permohonanRepository.observePermohonanByMahasiswa(authRepository.getCurrentUserId()!!)
            .map { list -> list.maxByOrNull { it.createdAt } }
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val unreadCount: StateFlow<Int> =
        notifikasiRepository.observeUnreadCount(authRepository.getCurrentUserId()!!)
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)
}
