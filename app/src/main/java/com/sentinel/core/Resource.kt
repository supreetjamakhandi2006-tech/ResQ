package com.sentinel.core

/**
 * A generic class that holds a value with its loading status.
 *
 * Used across the domain layer to encapsulate result states (Success, Error, Loading)
 * for async repository and use case operations.
 */
sealed class Resource<T>(
    val data: T? = null,
    val message: String? = null,
) {
    class Success<T>(data: T) : Resource<T>(data = data)
    class Error<T>(message: String, data: T? = null) : Resource<T>(data = data, message = message)
    class Loading<T>(data: T? = null) : Resource<T>(data = data)
}
