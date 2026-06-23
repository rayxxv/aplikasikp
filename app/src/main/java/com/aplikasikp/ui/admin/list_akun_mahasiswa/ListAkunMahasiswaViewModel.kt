package com.aplikasikp.ui.admin.list_akun_mahasiswa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AccountUiItem(
    val id: String,
    val name: String,
    val identifier: String,
    val email: String,
    val aktif: Boolean,
    val role: String
)

class ListAkunMahasiswaViewModel (
    private val userRepository: UserRepository,
) : ViewModel() {

    val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    val selectedTab: MutableStateFlow<Int> = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val accountList: StateFlow<List<AccountUiItem>> = combine(
        userRepository.observeAllMahasiswa().catch { emit(emptyList()) },
        userRepository.observeAllTendik().catch { emit(emptyList()) },
        searchQuery,
        selectedTab
    ) { allMahasiswa, allTendik, query, tab ->
        val currentList = if (tab == 0) {
            allMahasiswa.map { AccountUiItem(it.id, it.nama, "NIM: ${it.nim}", it.email, it.aktif, "MAHASISWA") }
        } else {
            allTendik.map { AccountUiItem(it.id, it.nama, "NIP: ${it.nip}", it.email, it.aktif, "TENDIK") }
        }

        if (query.isBlank()) {
            currentList
        } else {
            val lower = query.lowercase()
            currentList.filter { item ->
                item.identifier.lowercase().contains(lower) ||
                    item.name.lowercase().contains(lower) ||
                    item.email.lowercase().contains(lower)
            }
        }.take(20)
    }
    .catch { emit(emptyList()) }
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onTabSelected(tabIndex: Int) {
        selectedTab.value = tabIndex
    }
}
