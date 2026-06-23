package com.aplikasikp.data.firebase.dto

import com.aplikasikp.domain.model.Notifikasi
import com.aplikasikp.domain.model.enums.TipeNotifikasi
import kotlinx.datetime.Instant

data class NotifikasiDto(
    @JvmField var id: String = "",
    @JvmField var penerimaUserId: String = "",
    @JvmField var tipe: String = "",
    @JvmField var judul: String = "",
    @JvmField var pesan: String = "",
    @get:com.google.firebase.firestore.PropertyName("isRead")
    @set:com.google.firebase.firestore.PropertyName("isRead")
    @JvmField var isRead: Boolean = false,
    @JvmField var createdAt: Long = 0L,
    @JvmField var deepLinkUrl: String? = null,
    @JvmField var referenceId: String? = null,
)

fun NotifikasiDto.toDomain(): Notifikasi = Notifikasi(
    id = id,
    penerimaUserId = penerimaUserId,
    tipe = try { TipeNotifikasi.valueOf(tipe) } catch (e: IllegalArgumentException) { TipeNotifikasi.PERMOHONAN_BARU },
    judul = judul,
    pesan = pesan,
    isRead = isRead,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    deepLinkUrl = deepLinkUrl,
    referenceId = referenceId,
)
