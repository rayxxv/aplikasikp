package com.aplikasikp.domain.model

import com.aplikasikp.domain.model.enums.TipeNotifikasi

import kotlinx.datetime.Instant

data class Notifikasi(
    val id: String,
    val penerimaUserId: String,
    val tipe: TipeNotifikasi,
    val judul: String,
    val pesan: String,
    val isRead: Boolean = false,
    val createdAt: Instant,
    val deepLinkUrl: String? = null,
    val referenceId: String? = null
)
