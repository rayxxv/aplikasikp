package com.aplikasikp.ui.mahasiswa.riwayat_permohonan

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class RiwayatPermohonanViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val permohonanList: StateFlow<List<PermohonanKP>> =
        permohonanRepository.observePermohonanByMahasiswa(authRepository.getCurrentUserId()!!)
            .catch { e ->
                Log.e("RiwayatPermohonanVM", "Error observing permohonan", e)
                emit(emptyList())
            }
            .map { list -> list.sortedByDescending { it.createdAt } }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
}