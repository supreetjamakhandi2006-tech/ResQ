package com.sentinel.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/** Attaches the saved bearer token to every backend request except auth calls. */
class AuthInterceptor(
    private val tokenProvider: () -> String?,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenProvider()
        val path = original.url.encodedPath.trimStart('/')
        if (token.isNullOrBlank() || path == "auth" || path.startsWith("auth/")) {
            return chain.proceed(original)
        }
        val request = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(request)
    }
}
