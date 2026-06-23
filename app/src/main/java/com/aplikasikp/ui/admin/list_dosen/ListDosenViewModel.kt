package com.aplikasikp.ui.admin.list_dosen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
class ListDosenViewModel (
    private val userRepository: UserRepository,
) : ViewModel() {

    val searchQuery: MutableStateFlow<String> = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val dosenList: StateFlow<List<Dosen>> = combine(
        userRepository.observeAllDosen().catch { emit(emptyList()) },
        searchQuery,
    ) { allDosen, query ->
        if (query.isBlank()) {
            allDosen
        } else {
            val lower = query.lowercase()
            allDosen.filter { dosen ->
                dosen.nip.lowercase().contains(lower) ||
                    dosen.nama.lowercase().contains(lower) ||
                    dosen.email.lowercase().contains(lower)
            }
        }.take(20)
    }
    .catch { emit(emptyList()) }
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }
}
