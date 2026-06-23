package com.aplikasikp.ui.tendik.dashboard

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
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
data class TendikStats(
    val total: Int = 0,
    val menunggu: Int = 0,
    val terverifikasi: Int = 0,
    val ditolak: Int = 0
)

data class RecentQueueItem(
    val permohonanId: String,
    val mahasiswaId: String,
    val mahasiswaNama: String,
    val mahasiswaNim: String,
    val status: StatusPermohonan,
    val timeLabel: String
)

class DashboardTendikViewModel (
    private val authRepository: AuthRepository,
    private val permohonanRepository: PermohonanRepository,
    private val userRepository: UserRepository,
    private val notifikasiRepository: NotifikasiRepository,
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser

    val unreadCount: StateFlow<Int> =
        notifikasiRepository.observeUnreadCount(authRepository.getCurrentUserId()!!)
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val stats: StateFlow<TendikStats> = permohonanRepository
        .observeAllPermohonanForStats()
        .catch { emit(emptyList()) }
        .map { list ->
            TendikStats(
                total = list.count {
                    it.status == StatusPermohonan.SAH ||
                    it.status == StatusPermohonan.DIPLOTTING ||
                    it.status == StatusPermohonan.TIDAK_DISETUJUI ||
                    it.status == StatusPermohonan.REVISI ||
                    it.status == StatusPermohonan.DITOLAK
                },
                menunggu = list.count {
                    it.status == StatusPermohonan.DIAJUKAN ||
                    it.status == StatusPermohonan.SEDANG_DIVERIFIKASI ||
                    it.status == StatusPermohonan.REVISI
                },
                terverifikasi = list.count {
                    it.status == StatusPermohonan.SAH ||
                    it.status == StatusPermohonan.DIPLOTTING ||
                    it.status == StatusPermohonan.TIDAK_DISETUJUI
                },
                ditolak = list.count { it.status == StatusPermohonan.DITOLAK }
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, TendikStats())

    val recentQueue: StateFlow<List<RecentQueueItem>> = combine(
        permohonanRepository.observeAllPermohonan(),
        userRepository.observeAllMahasiswa()
    ) { permohonanList, mahasiswaList ->
        val mahasiswaMap = mahasiswaList.associateBy { it.id }
        permohonanList.sortedByDescending { it.createdAt }
            .take(3)
            .map { permohonan ->
                val mhs = mahasiswaMap[permohonan.mahasiswaId]
                RecentQueueItem(
                    permohonanId = permohonan.id,
                    mahasiswaId = permohonan.mahasiswaId,
                    mahasiswaNama = mhs?.nama ?: "Mahasiswa",
                    mahasiswaNim = mhs?.nim ?: permohonan.mahasiswaId,
                    status = permohonan.status,
                    timeLabel = getRelativeTimeLabel(permohonan.createdAt)
                )
            }
    }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private fun getRelativeTimeLabel(instant: Instant): String {
        val now = Clock.System.now()
        val duration = now - instant
        val minutes = duration.inWholeMinutes
        return when {
            minutes < 1 -> "Baru saja"
            minutes < 60 -> "$minutes mnt lalu"
            else -> {
                val hours = duration.inWholeHours
                if (hours < 24) "$hours jam lalu"
                else "${duration.inWholeDays} hari lalu"
            }
        }
    }
}
