package com.aplikasikp.data.firebase.dto

import android.util.Log
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.PeriodeKP
import com.aplikasikp.domain.model.PlottingDosbing
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

data class PermohonanDto(
    @JvmField var id: String = "",
    @JvmField var mahasiswaId: String = "",
    @JvmField var namaMitra: String = "",
    @JvmField var alamatMitra: String = "",
    @JvmField var jenis: String = "REGULER",
    @JvmField var periodeMulai: String = "2026-01-01",
    @JvmField var periodeSelesai: String = "2026-01-01",
    @JvmField var status: String = "DIAJUKAN",
    @JvmField var createdAt: Long = 0L,
    @JvmField var updatedAt: Long = 0L,
    @JvmField var tendikVerifikatorId: String? = null,
    @JvmField var koordinatorPlottingId: String? = null,
    @JvmField var dosbingId: String? = null,
    @JvmField var plottedAt: Long? = null,
    @JvmField var catatanRevisi: String? = null,
    @JvmField var dosenPembimbingDiusulkanId: String? = null,
    @JvmField var jumlahSks: Int = 0,
)

fun PermohonanDto.toDomain(): PermohonanKP {
    return try {
        val plotting = if (dosbingId != null && plottedAt != null) {
            PlottingDosbing(
                dosbingId = dosbingId!!,
                plottedAt = Instant.fromEpochMilliseconds(plottedAt!!),
            )
        } else null

        PermohonanKP(
            id = id,
            mahasiswaId = mahasiswaId,
            namaMitra = namaMitra,
            alamatMitra = alamatMitra,
            jenis = JenisKP.valueOf(jenis),
            periode = PeriodeKP(
                mulai = try { LocalDate.parse(periodeMulai) } catch (e: Exception) { LocalDate(2026, 1, 1) },
                selesai = try { LocalDate.parse(periodeSelesai) } catch (e: Exception) { LocalDate(2026, 1, 1) },
            ),
            status = StatusPermohonan.valueOf(status),
            createdAt = Instant.fromEpochMilliseconds(if (createdAt > 0) createdAt else System.currentTimeMillis()),
            updatedAt = Instant.fromEpochMilliseconds(if (updatedAt > 0) updatedAt else System.currentTimeMillis()),
            tendikVerifikatorId = tendikVerifikatorId,
            koordinatorPlottingId = koordinatorPlottingId,
            plotting = plotting,
            berkas = emptyList(),
            catatanRevisi = catatanRevisi,
            dosenPembimbingDiusulkanId = dosenPembimbingDiusulkanId,
            jumlahSks = jumlahSks,
        )
    } catch (e: Exception) {
        Log.e("PermohonanDto", "Error mapping permohonan $id: ${e.message}")
        PermohonanKP(
            id = id,
            mahasiswaId = mahasiswaId,
            namaMitra = "Data Error",
            alamatMitra = "",
            jenis = JenisKP.REGULER,
            periode = PeriodeKP(LocalDate(2026, 1, 1), LocalDate(2026, 1, 2)),
            status = StatusPermohonan.DIAJUKAN,
            createdAt = Instant.fromEpochMilliseconds(0),
            updatedAt = Instant.fromEpochMilliseconds(0),
            jumlahSks = 0
        )
    }
}

fun PermohonanKP.toDto(): PermohonanDto = PermohonanDto(
    id = id,
    mahasiswaId = mahasiswaId,
    namaMitra = namaMitra,
    alamatMitra = alamatMitra,
    jenis = jenis.name,
    periodeMulai = periode.mulai.toString(),
    periodeSelesai = periode.selesai.toString(),
    status = status.name,
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
    tendikVerifikatorId = tendikVerifikatorId,
    koordinatorPlottingId = koordinatorPlottingId,
    dosbingId = plotting?.dosbingId,
    plottedAt = plotting?.plottedAt?.toEpochMilliseconds(),
    catatanRevisi = catatanRevisi,
    dosenPembimbingDiusulkanId = dosenPembimbingDiusulkanId,
    jumlahSks = jumlahSks,
)
