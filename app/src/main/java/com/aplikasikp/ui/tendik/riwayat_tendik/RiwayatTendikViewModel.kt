package com.aplikasikp.ui.tendik.riwayat_tendik

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
class RiwayatTendikViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedFilter = MutableStateFlow("Semua")
    val selectedFilter: StateFlow<String> = _selectedFilter

    private val _sortAscending = MutableStateFlow(false)
    val sortAscending: StateFlow<Boolean> = _sortAscending

    val mahasiswaMap: StateFlow<Map<String, Mahasiswa>> = userRepository
        .observeAllMahasiswa()
        .map { list ->
            list.associateBy { it.id }
        }
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    @Suppress("UNCHECKED_CAST")
    val riwayatList: StateFlow<List<PermohonanKP>> = combine(
        permohonanRepository.observeAllPermohonanForStats(),
        _searchQuery,
        _selectedFilter,
        mahasiswaMap,
        _sortAscending
    ) { array ->
        val list = array[0] as List<PermohonanKP>
        val query = array[1] as String
        val filter = array[2] as String
        val mhsMap = array[3] as Map<String, Mahasiswa>
        val ascending = array[4] as Boolean
        list.filter {
            it.status == StatusPermohonan.SAH ||
            it.status == StatusPermohonan.REVISI ||
            it.status == StatusPermohonan.DITOLAK
        }
            .filter { permohonan ->
                val mhs = mhsMap[permohonan.mahasiswaId]
                val nameMatch = mhs?.nama?.contains(query, ignoreCase = true) == true
                val nimMatch = mhs?.nim?.contains(query, ignoreCase = true) == true
                query.isBlank() || nameMatch || nimMatch
            }
            .filter { permohonan ->
                when (filter) {
                    "Revisi" -> permohonan.status == StatusPermohonan.REVISI
                    "Disetujui" -> permohonan.status == StatusPermohonan.SAH
                    "Ditolak" -> permohonan.status == StatusPermohonan.DITOLAK
                    else -> true
                }
            }
            .let { filtered ->
                if (ascending) filtered.sortedBy { it.updatedAt }
                else filtered.sortedByDescending { it.updatedAt }
            }
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChange(filter: String) {
        _selectedFilter.value = filter
    }

    fun toggleSortOrder() {
        _sortAscending.value = !_sortAscending.value
    }
}
