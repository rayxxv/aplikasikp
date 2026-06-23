package com.aplikasikp.data.firebase.dto

import android.util.Log
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import kotlinx.datetime.Instant

data class BerkasDto(
    @JvmField var id: String = "",
    @JvmField var permohonanId: String = "",
    @JvmField var kategori: String = "LAINNYA",
    @JvmField var storagePath: String = "",
    @JvmField var downloadUrl: String = "",
    @JvmField var mime: String = "",
    @JvmField var ukuranByte: Long = 0L,
    @JvmField var ownerId: String = "",
    @JvmField var uploadedAt: Long = 0L,
    @JvmField var statusVerifikasi: String = "MENUNGGU",
    @JvmField var catatanRevisi: String? = null,
    @JvmField var verifiedAt: Long? = null,
    @JvmField var verifiedBy: String? = null,
)

fun BerkasDto.toDomain(): BerkasMetadata = try {
    BerkasMetadata(
        id = id,
        permohonanId = permohonanId ?: "",
        kategori = try {
            val katClean = (kategori ?: "LAINNYA").uppercase().trim()
            if (katClean == "KTM") KategoriBerkas.FORM_PENDAFTARAN_KP else KategoriBerkas.valueOf(katClean)
        } catch (e: Exception) { KategoriBerkas.LAINNYA },
        storagePath = storagePath ?: "",
        downloadUrl = downloadUrl ?: "",
        mime = mime ?: "",
        ukuranByte = ukuranByte ?: 0L,
        ownerId = ownerId ?: "",
        uploadedAt = Instant.fromEpochMilliseconds(if ((uploadedAt ?: 0L) > 0L) uploadedAt!! else System.currentTimeMillis()),
        statusVerifikasi = try { StatusVerifikasi.valueOf((statusVerifikasi ?: "MENUNGGU").uppercase()) } catch (e: Exception) { StatusVerifikasi.MENUNGGU },
        catatanRevisi = catatanRevisi,
        verifiedAt = verifiedAt?.let { Instant.fromEpochMilliseconds(it) },
        verifiedBy = verifiedBy,
    )
} catch (e: Exception) {
    Log.e("BerkasDto", "Error mapping berkas $id: ${e.message}")
    BerkasMetadata(
        id = id,
        permohonanId = permohonanId,
        kategori = KategoriBerkas.LAINNYA,
        storagePath = "",
        downloadUrl = "",
        mime = "",
        ukuranByte = 0,
        ownerId = ownerId,
        uploadedAt = Instant.fromEpochMilliseconds(0),
        statusVerifikasi = StatusVerifikasi.MENUNGGU
    )
}

fun BerkasMetadata.toDto(): BerkasDto = BerkasDto(
    id = id,
    permohonanId = permohonanId,
    kategori = kategori.name,
    storagePath = storagePath,
    downloadUrl = downloadUrl,
    mime = mime,
    ukuranByte = ukuranByte,
    ownerId = ownerId,
    uploadedAt = uploadedAt.toEpochMilliseconds(),
    statusVerifikasi = statusVerifikasi.name,
    catatanRevisi = catatanRevisi,
    verifiedAt = verifiedAt?.toEpochMilliseconds(),
    verifiedBy = verifiedBy,
)
