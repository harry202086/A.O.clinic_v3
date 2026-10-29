package com.aoclinic.app.domain.model

data class ImportPreview(
    val clinicId: String,
    val clinicName: String,
    val doctors: Int,
    val assistants: Int,
    val suspended: Int,
    val alreadyImported: Int
)
