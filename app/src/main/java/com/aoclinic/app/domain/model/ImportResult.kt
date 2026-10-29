package com.aoclinic.app.domain.model

sealed class ImportResult<out T> {
    data class Success<T>(val data: T) : ImportResult<T>()
    data class Failure(val reason: ImportFailureReason) : ImportResult<Nothing>()
}
