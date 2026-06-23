package com.aplikasikp.domain.model

import com.aplikasikp.domain.model.enums.KategoriBerkas

data class BerkasLampiran(
    val kategori: KategoriBerkas,
    val metadata: BerkasMetadata? = null
)
