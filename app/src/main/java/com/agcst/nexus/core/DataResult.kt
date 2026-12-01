package com.agcst.nexus.core

sealed class DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>()
    data class Failure(val message: String, val cause: Throwable? = null) : DataResult<Nothing>()

    val isSuccess: Boolean
        get() = this is Success

    fun getOrNull(): T? = (this as? Success)?.data
}

inline fun <T> dataResultOf(block: () -> T): DataResult<T> =
    try {
        DataResult.Success(block())
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Unexpected error", throwable)
    }
