package com.aoclinic.app.domain.model

data class ImportReport(
    val clinicCreated: Boolean,
    val imported: Int,
    val skippedExisting: Int,
    val failed: List<String>
)
