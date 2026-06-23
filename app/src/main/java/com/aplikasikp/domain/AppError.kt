package com.aplikasikp.domain

sealed class AppError(open val message: String) {


    sealed class Auth(override val message: String) : AppError(message) {
        data class InvalidCredentials(
            override val message: String = "Email atau kata sandi salah"
        ) : Auth(message)

        data class Unauthenticated(
            override val message: String = "Anda belum login"
        ) : Auth(message)
    }


    data class Network(
        override val message: String = "Tidak ada koneksi internet"
    ) : AppError(message)


    data class Validation(
        override val message: String
    ) : AppError(message)


    data class NotFound(
        override val message: String = "Data tidak ditemukan"
    ) : AppError(message)


    data class Permission(
        override val message: String = "Anda tidak memiliki izin untuk melakukan tindakan ini"
    ) : AppError(message)


    sealed class Storage(override val message: String) : AppError(message) {
        data class UploadFailed(
            override val message: String = "Unggahan gagal, silakan coba lagi"
        ) : Storage(message)

        data class DeleteFailed(
            override val message: String = "Gagal menghapus berkas"
        ) : Storage(message)

        data class FileTooLarge(
            override val message: String = "Ukuran file maksimum 2 MB"
        ) : Storage(message)

        data class InvalidMimeType(
            override val message: String = "Hanya menerima file PDF, JPG, atau PNG"
        ) : Storage(message)
    }


    data class Unknown(
        val cause: Throwable? = null,
        override val message: String = cause?.message ?: "Terjadi kesalahan yang tidak diketahui"
    ) : AppError(message)
}