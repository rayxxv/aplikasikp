package com.aplikasikp.ui.tendik.antrean_verifikasi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
class AntreanVerifikasiViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending

    val mahasiswaMap: StateFlow<Map<String, Mahasiswa>> = userRepository
        .observeAllMahasiswa()
        .catch { emit(emptyList()) }
        .map { list ->
            list.associateBy { it.id }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    val antreanList: StateFlow<List<PermohonanKP>> = combine(
        permohonanRepository.observeAllPermohonan(),
        _searchQuery,
        mahasiswaMap,
        _sortAscending
    ) { list, query, mhsMap, ascending ->
        val filtered = list.filter { permohonan ->
            val mhs = mhsMap[permohonan.mahasiswaId]
            val nameMatch = mhs?.nama?.contains(query, ignoreCase = true) == true
            val nimMatch = mhs?.nim?.contains(query, ignoreCase = true) == true
            query.isBlank() || nameMatch || nimMatch
        }
        if (ascending) {
            filtered.sortedBy { it.createdAt }
        } else {
            filtered.sortedByDescending { it.createdAt }
        }
    }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun toggleSortOrder() {
        _sortAscending.value = !_sortAscending.value
    }
}