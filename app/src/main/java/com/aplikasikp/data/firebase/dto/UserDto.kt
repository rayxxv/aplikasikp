package com.aplikasikp.data.firebase.dto

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName
import com.aplikasikp.domain.model.Admin
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.model.Tendik
import com.aplikasikp.domain.model.User
import kotlinx.datetime.Instant
import android.util.Log

data class UserDto(
    @JvmField var id: String = "",
    @JvmField var email: String = "",
    @JvmField var nama: String = "",
    @JvmField var role: String = "",
    @JvmField var aktif: Boolean = true,
    @JvmField var nim: String? = null,
    @JvmField var programStudi: String? = null,
    @JvmField var nip: String? = null,


    @Exclude
    @JvmField var fcmToken: String? = null,

    @JvmField var fotoProfilStoragePath: String? = null,
    @JvmField var fotoProfilDownloadUrl: String? = null,
    @JvmField var fotoProfilMime: String? = null,
    @JvmField var fotoProfilUkuranByte: Long? = null,
    @JvmField var fotoProfilUploadedAt: Long? = null,
    @JvmField var bolehDaftarKembali: Boolean? = null,
)

fun UserDto.toDomain(): User? {
    val fotoProfil = buildFotoProfil(
        storagePath = fotoProfilStoragePath,
        downloadUrl = fotoProfilDownloadUrl,
        mime = fotoProfilMime,
        ukuranByte = fotoProfilUkuranByte,
        uploadedAt = fotoProfilUploadedAt,
        ownerId = id,
    )

    return when (role.uppercase()) {
        "MAHASISWA" -> Mahasiswa(
            id = id,
            nim = nim ?: "",
            nama = nama,
            programStudi = if (programStudi.isNullOrBlank()) "Informatika" else programStudi!!,
            email = email,
            aktif = aktif,
            fotoProfil = fotoProfil,
            bolehDaftarKembali = bolehDaftarKembali ?: false
        )

        "TENDIK" -> Tendik(
            id = id,
            nip = nip ?: "",
            nama = nama,
            email = email,
            aktif = aktif,
            fotoProfil = fotoProfil,
        )

        "DOSEN", "KOORDINATOR" -> Dosen(
            id = id,
            nip = nip ?: "",
            nama = nama,
            programStudi = if (programStudi.isNullOrBlank()) "Informatika" else programStudi!!,
            email = email,
            isKoordinator = role == "KOORDINATOR",
            aktif = aktif,
            fotoProfil = fotoProfil,
        )

        "ADMIN" -> Admin(
            id = id,
            email = email,
            nama = nama,
            fotoProfil = fotoProfil,
        )

        else -> {
            Log.e("UserDto", "Unknown role: $role for user $id. Skipping user.")
            null
        }
    }
}

fun User.toDto(): UserDto {
    val fotoProfilMeta = fotoProfil
    return when (this) {
        is Mahasiswa -> UserDto(
            id = id, email = email, nama = nama, role = "MAHASISWA", aktif = aktif,
            nim = nim, programStudi = programStudi,
            bolehDaftarKembali = bolehDaftarKembali,
            fotoProfilStoragePath = fotoProfilMeta?.storagePath,
            fotoProfilDownloadUrl = fotoProfilMeta?.downloadUrl,
            fotoProfilMime = fotoProfilMeta?.mime,
            fotoProfilUkuranByte = fotoProfilMeta?.ukuranByte,
            fotoProfilUploadedAt = fotoProfilMeta?.uploadedAt?.toEpochMilliseconds(),
        )
        is Tendik -> UserDto(
            id = id, email = email, nama = nama, role = "TENDIK", aktif = aktif,
            nip = nip,
            fotoProfilStoragePath = fotoProfilMeta?.storagePath,
            fotoProfilDownloadUrl = fotoProfilMeta?.downloadUrl,
            fotoProfilMime = fotoProfilMeta?.mime,
            fotoProfilUkuranByte = fotoProfilMeta?.ukuranByte,
            fotoProfilUploadedAt = fotoProfilMeta?.uploadedAt?.toEpochMilliseconds(),
        )
        is Dosen -> UserDto(
            id = id, email = email, nama = nama,
            role = if (isKoordinator) "KOORDINATOR" else "DOSEN",
            aktif = aktif, nip = nip, programStudi = programStudi,
            fotoProfilStoragePath = fotoProfilMeta?.storagePath,
            fotoProfilDownloadUrl = fotoProfilMeta?.downloadUrl,
            fotoProfilMime = fotoProfilMeta?.mime,
            fotoProfilUkuranByte = fotoProfilMeta?.ukuranByte,
            fotoProfilUploadedAt = fotoProfilMeta?.uploadedAt?.toEpochMilliseconds(),
        )
        is Admin -> UserDto(
            id = id, email = email, nama = nama, role = "ADMIN",
            fotoProfilStoragePath = fotoProfilMeta?.storagePath,
            fotoProfilDownloadUrl = fotoProfilMeta?.downloadUrl,
            fotoProfilMime = fotoProfilMeta?.mime,
            fotoProfilUkuranByte = fotoProfilMeta?.ukuranByte,
            fotoProfilUploadedAt = fotoProfilMeta?.uploadedAt?.toEpochMilliseconds(),
        )
    }
}

private fun buildFotoProfil(
    storagePath: String?,
    downloadUrl: String?,
    mime: String?,
    ukuranByte: Long?,
    uploadedAt: Long?,
    ownerId: String,
): BerkasMetadata? {
    if (storagePath == null || downloadUrl == null || mime == null ||
        ukuranByte == null || uploadedAt == null
    ) return null

    return BerkasMetadata(
        id = storagePath,
        permohonanId = "",
        kategori = KategoriBerkas.LAINNYA,
        storagePath = storagePath,
        downloadUrl = downloadUrl,
        mime = mime,
        ukuranByte = ukuranByte,
        ownerId = ownerId,
        uploadedAt = Instant.fromEpochMilliseconds(uploadedAt),
        statusVerifikasi = StatusVerifikasi.DIVERIFIKASI,
    )
}
