package com.aplikasikp.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.enums.Role
import com.aplikasikp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.aplikasikp.domain.model.User

class BottomNavViewModel (
    private val authRepository: AuthRepository
) : ViewModel() {

    val userRole: StateFlow<Role?> = authRepository.currentUser
        .map { user: User? -> user?.role }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val _selectedTab = MutableStateFlow<Int?>(null)
    val selectedTab: StateFlow<Int?> = _selectedTab.asStateFlow()

    fun selectTab(itemId: Int) {
        _selectedTab.value = itemId
    }
}
