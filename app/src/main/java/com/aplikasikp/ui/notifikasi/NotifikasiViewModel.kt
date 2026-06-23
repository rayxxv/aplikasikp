package com.aplikasikp.ui.notifikasi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.Notifikasi
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.NotifikasiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
class NotifikasiViewModel (
    private val notifikasiRepository: NotifikasiRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    init {
        clearUnreadBadge()
    }

    fun clearUnreadBadge() {
        val userId = authRepository.getCurrentUserId() ?: return
        notifikasiRepository.clearUnreadBadge(userId)
    }

    val notifikasiList: StateFlow<List<Notifikasi>> =
        notifikasiRepository.observeNotifikasiInAppByUser(authRepository.getCurrentUserId()!!)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun onNotifikasiTap(notifikasi: Notifikasi, onDeepLink: (String) -> Unit) {
        viewModelScope.launch {
            notifikasiRepository.markAsRead(notifikasi.id)
        }
        val deepLinkUrl = notifikasi.deepLinkUrl
        if (deepLinkUrl != null) {
            onDeepLink(deepLinkUrl)
        }
    }

    fun markAllAsRead() {
        val userId = authRepository.getCurrentUserId() ?: return
        viewModelScope.launch {
            notifikasiRepository.markAllAsRead(userId)
        }
    }
}
