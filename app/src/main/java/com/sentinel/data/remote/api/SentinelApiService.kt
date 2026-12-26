package com.sentinel.data.remote.api

import com.sentinel.data.remote.dto.AuthResponseDto
import com.sentinel.data.remote.dto.EmergencyAlertDto
import com.sentinel.data.remote.dto.EmergencyContactDto
import com.sentinel.data.remote.dto.LoginRequestDto
import com.sentinel.data.remote.dto.RegisterRequestDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Retrofit contract for the FastAPI backend.
 *
 * The Hilt-provided [okhttp3.OkHttpClient] adds the bearer token through
 * [com.sentinel.data.remote.AuthInterceptor] when one is available.
 */
interface SentinelApiService {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @GET("contacts")
    suspend fun getContacts(): List<EmergencyContactDto>

    @POST("contacts")
    suspend fun addContact(@Body contact: EmergencyContactDto): EmergencyContactDto

    @PUT("contacts/{id}")
    suspend fun updateContact(
        @Path("id") id: Long,
        @Body contact: EmergencyContactDto
    ): EmergencyContactDto

    @DELETE("contacts/{id}")
    suspend fun deleteContact(@Path("id") id: Long)

    @POST("alerts")
    suspend fun sendAlert(@Body alert: EmergencyAlertDto): EmergencyAlertDto
}
