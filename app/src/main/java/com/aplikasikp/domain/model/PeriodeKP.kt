package com.aplikasikp.domain.model

import kotlinx.datetime.LocalDate

data class PeriodeKP(val mulai: LocalDate, val selesai: LocalDate) {
    init {
        require(selesai > mulai) { "Tanggal selesai harus setelah tanggal mulai" }
    }
}