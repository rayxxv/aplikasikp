package com.aplikasikp.ui.admin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.NotifikasiRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
data class AdminStats(
    val totalUsers: Int = 0,
    val dosenAktif: Int = 0
)

class DashboardAdminViewModel (
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val notifikasiRepository: NotifikasiRepository,
) : ViewModel() {

    val adminName: String
        get() = "Admin"

    val unreadCount: StateFlow<Int> =
        notifikasiRepository.observeUnreadCount(authRepository.getCurrentUserId()!!)
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val stats: StateFlow<AdminStats> = combine(
        userRepository.observeAllMahasiswa(),
        userRepository.observeAllDosen()
    ) { mahasiswaList, dosenList ->
        val activeMhs = mahasiswaList.count { it.aktif }
        val activeDosen = dosenList.count { it.aktif }
        AdminStats(
            totalUsers = activeMhs + activeDosen + 1,
            dosenAktif = activeDosen
        )
    }
    .catch { emit(AdminStats()) }
    .stateIn(viewModelScope, SharingStarted.Lazily, AdminStats())
}
