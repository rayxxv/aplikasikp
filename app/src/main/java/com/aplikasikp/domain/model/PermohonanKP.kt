package com.aplikasikp.domain.model

import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.StatusPermohonan

import kotlinx.datetime.Instant

data class PermohonanKP(
    val id: String,
    val mahasiswaId: String,
    val namaMitra: String,
    val alamatMitra: String,
    val jenis: JenisKP,
    val periode: PeriodeKP,
    val status: StatusPermohonan = StatusPermohonan.DIAJUKAN,
    val createdAt: Instant,
    val updatedAt: Instant,
    val tendikVerifikatorId: String? = null,
    val koordinatorPlottingId: String? = null,
    val plotting: PlottingDosbing? = null,
    val berkas: List<BerkasLampiran> = emptyList(),
    val catatanRevisi: String? = null,
    val dosenPembimbingDiusulkanId: String? = null,
    val jumlahSks: Int = 0
)
