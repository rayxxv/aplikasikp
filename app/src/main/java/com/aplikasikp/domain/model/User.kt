package com.aplikasikp.domain.model

import com.aplikasikp.domain.model.enums.Role

sealed interface User {
    val id: String
    val email: String
    val nama: String
    val role: Role
    val fotoProfil: BerkasMetadata?
}

data class Mahasiswa(
    override val id: String,
    val nim: String,
    override val nama: String,
    val programStudi: String = "Informatika",
    override val email: String,
    val aktif: Boolean = true,
    override val fotoProfil: BerkasMetadata? = null,
    val bolehDaftarKembali: Boolean = false
) : User {
    override val role: Role get() = Role.MAHASISWA
}

data class Tendik(
    override val id: String,
    val nip: String,
    override val nama: String,
    override val email: String,
    val aktif: Boolean = true,
    override val fotoProfil: BerkasMetadata? = null
) : User {
    override val role: Role get() = Role.TENDIK
}

data class Dosen(
    override val id: String,
    val nip: String,
    override val nama: String,
    val programStudi: String = "Informatika",
    override val email: String,
    val isKoordinator: Boolean = false,
    val aktif: Boolean = true,
    override val fotoProfil: BerkasMetadata? = null
) : User {
    override val role: Role get() = if (isKoordinator) Role.KOORDINATOR else Role.DOSEN
}

data class Admin(
    override val id: String,
    override val email: String,
    override val nama: String,
    override val fotoProfil: BerkasMetadata? = null
) : User {
    override val role: Role get() = Role.ADMIN
}