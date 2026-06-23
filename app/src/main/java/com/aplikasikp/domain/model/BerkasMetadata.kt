package com.aplikasikp.domain.model

import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusVerifikasi

import kotlinx.datetime.Instant

data class BerkasMetadata(
    val id: String,
    val permohonanId: String,
    val kategori: KategoriBerkas,
    val storagePath: String,
    val downloadUrl: String,
    val mime: String,
    val ukuranByte: Long,
    val ownerId: String,
    val uploadedAt: Instant,
    val statusVerifikasi: StatusVerifikasi = StatusVerifikasi.MENUNGGU,
    val catatanRevisi: String? = null,
    val verifiedAt: Instant? = null,
    val verifiedBy: String? = null
)
