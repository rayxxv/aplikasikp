package com.aplikasikp.ui.koordinator.riwayat_koordinator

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
class RiwayatKoordinatorViewModel (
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
        .catch { emit(emptyList()) }
        .map { list ->
            list.associateBy { it.id }
        }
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
        list.filter { permohonan ->
            permohonan.status == StatusPermohonan.DIPLOTTING || permohonan.status == StatusPermohonan.TIDAK_DISETUJUI
        }
        .filter { permohonan ->
            val mhs = mhsMap[permohonan.mahasiswaId]
            val nameMatch = mhs?.nama?.contains(query, ignoreCase = true) == true
            val nimMatch = mhs?.nim?.contains(query, ignoreCase = true) == true
            query.isBlank() || nameMatch || nimMatch
        }
        .filter { permohonan ->
            when (filter) {
                "Disetujui" -> permohonan.status == StatusPermohonan.DIPLOTTING
                "Tidak Disetujui" -> permohonan.status == StatusPermohonan.TIDAK_DISETUJUI
                else -> true
            }
        }
        .let { filtered ->
            if (ascending) filtered.sortedBy { it.plotting?.plottedAt ?: it.updatedAt }
            else filtered.sortedByDescending { it.plotting?.plottedAt ?: it.updatedAt }
        }
    }
        .catch { emit(emptyList()) }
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

