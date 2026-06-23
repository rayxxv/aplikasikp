package com.aplikasikp.ui.koordinator.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.repository.NotifikasiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
data class KoordinatorStats(
    val totalAktif: Int = 0,
    val menungguPersetujuan: Int = 0,
    val disetujui: Int = 0,
    val ditolak: Int = 0
)

data class KoordinatorUpdateItem(
    val permohonanId: String,
    val mahasiswaId: String,
    val mahasiswaNama: String,
    val mahasiswaNim: String,
    val status: StatusPermohonan,
    val statusLabel: String
)

class DashboardKoordinatorViewModel (
    private val authRepository: AuthRepository,
    private val permohonanRepository: PermohonanRepository,
    private val userRepository: UserRepository,
    private val notifikasiRepository: NotifikasiRepository,
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val unreadCount: StateFlow<Int> =
        notifikasiRepository.observeUnreadCount(authRepository.getCurrentUserId()!!)
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val stats: StateFlow<KoordinatorStats> = permohonanRepository
        .observeAllPermohonanForStats()
        .catch { emit(emptyList()) }
        .map { list ->
            KoordinatorStats(
                totalAktif = list.count {
                    it.status == StatusPermohonan.DIPLOTTING ||
                    it.status == StatusPermohonan.TIDAK_DISETUJUI
                },
                menungguPersetujuan = list.count { it.status == StatusPermohonan.SAH },
                disetujui = list.count { it.status == StatusPermohonan.DIPLOTTING },
                ditolak = list.count { it.status == StatusPermohonan.TIDAK_DISETUJUI }
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, KoordinatorStats())

    val statusUpdates: StateFlow<List<KoordinatorUpdateItem>> = combine(
        permohonanRepository.observeAllPermohonanForStats(),
        userRepository.observeAllMahasiswa()
    ) { permohonanList, mahasiswaList ->
        val mahasiswaMap = mahasiswaList.associateBy { it.id }
        permohonanList
            .filter {
                it.status == StatusPermohonan.SAH ||
                it.status == StatusPermohonan.DIPLOTTING ||
                it.status == StatusPermohonan.TIDAK_DISETUJUI
            }
            .sortedByDescending { it.updatedAt }
            .take(3)
            .map { permohonan ->
                val mhs = mahasiswaMap[permohonan.mahasiswaId]
                KoordinatorUpdateItem(
                    permohonanId = permohonan.id,
                    mahasiswaId = permohonan.mahasiswaId,
                    mahasiswaNama = mhs?.nama ?: "Mahasiswa",
                    mahasiswaNim = mhs?.nim ?: permohonan.mahasiswaId,
                    status = permohonan.status,
                    statusLabel = getStatusLabel(permohonan.status)
                )
            }
    }
    .catch { emit(emptyList()) }
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private fun getStatusLabel(status: StatusPermohonan): String {
        return when (status) {
            StatusPermohonan.SAH -> "Diverifikasi"
            StatusPermohonan.DIPLOTTING -> "Disetujui"
            StatusPermohonan.DITOLAK -> "Ditolak"
            StatusPermohonan.TIDAK_DISETUJUI -> "Tidak Disetujui"
            else -> status.name
        }
    }
}

