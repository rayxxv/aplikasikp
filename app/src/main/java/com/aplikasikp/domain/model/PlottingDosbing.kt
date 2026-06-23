package com.aplikasikp.domain.model

import kotlinx.datetime.Instant

data class PlottingDosbing(
    val dosbingId: String,
    val plottedAt: Instant
)