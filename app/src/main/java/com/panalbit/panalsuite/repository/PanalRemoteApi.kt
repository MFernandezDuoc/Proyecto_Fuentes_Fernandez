package com.panalbit.panalsuite.repository

/**
 * Cliente HTTP real hacia el microservicio Spring Boot.
 *
 * La direccion base se define en app/build.gradle.kts (BACKEND_BASE_URL):
 *  - Emulador Android: http://10.0.2.2:8080/api/
 *  - Dispositivo fisico: http://<IP-de-la-PC>:8080/api/
 *
 * Se usa el conversor de texto plano porque la app ya tiene sus propios
 * mappers JSON (JsonMappers.kt). Asi el backend y la app comparten exactamente
 * el mismo contrato {success, data|message} que usaba el servicio simulado.
 */

import com.panalbit.panalsuite.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

private interface PanalRemoteEndpoints {

    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): String

    @GET("tickets")
    suspend fun fetchTickets(): String

    @FormUrlEncoded
    @POST("tickets")
    suspend fun createTicket(
        @Field("requesterName") requesterName: String,
        @Field("title") title: String,
        @Field("type") type: String,
        @Field("category") category: String,
        @Field("priority") priority: String,
        @Field("branch") branch: String,
        @Field("description") description: String
    ): String

    @FormUrlEncoded
    @POST("tickets/{ticketId}/status")
    suspend fun updateTicketStatus(
        @Path("ticketId") ticketId: String,
        @Field("status") status: String,
        @Field("changedBy") changedBy: String
    ): String

    @FormUrlEncoded
    @POST("tickets/{ticketId}/comments")
    suspend fun addComment(
        @Path("ticketId") ticketId: String,
        @Field("authorName") authorName: String,
        @Field("content") content: String
    ): String

    @FormUrlEncoded
    @POST("tickets/{ticketId}/evidences")
    suspend fun addEvidence(
        @Path("ticketId") ticketId: String,
        @Field("description") description: String,
        @Field("location") location: String?
    ): String

    @GET("users")
    suspend fun fetchUsers(): String

    @FormUrlEncoded
    @POST("users")
    suspend fun createUser(
        @Field("fullName") fullName: String,
        @Field("username") username: String,
        @Field("email") email: String,
        @Field("role") role: String
    ): String

    @FormUrlEncoded
    @POST("users/{userId}/active")
    suspend fun setUserActive(
        @Path("userId") userId: String,
        @Field("isActive") isActive: Boolean
    ): String

    @GET("health")
    suspend fun health(): String
}

object PanalRemoteApi {

    private val endpoints: PanalRemoteEndpoints by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BuildConfig.BACKEND_BASE_URL)
            .client(client)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(PanalRemoteEndpoints::class.java)
    }

    suspend fun health(): String = endpoints.health()

    suspend fun login(username: String, password: String): String =
        endpoints.login(username, password)

    suspend fun fetchTickets(): String = endpoints.fetchTickets()

    suspend fun createTicket(
        requesterName: String,
        title: String,
        type: String,
        category: String,
        priority: String,
        branch: String,
        description: String
    ): String = endpoints.createTicket(requesterName, title, type, category, priority, branch, description)

    suspend fun updateTicketStatus(ticketId: String, status: String, changedBy: String): String =
        endpoints.updateTicketStatus(ticketId, status, changedBy)

    suspend fun addComment(ticketId: String, authorName: String, content: String): String =
        endpoints.addComment(ticketId, authorName, content)

    suspend fun addEvidence(ticketId: String, description: String, location: String?): String =
        endpoints.addEvidence(ticketId, description, location)

    suspend fun fetchUsers(): String = endpoints.fetchUsers()

    suspend fun createUser(fullName: String, username: String, email: String, role: String): String =
        endpoints.createUser(fullName, username, email, role)

    suspend fun setUserActive(userId: String, isActive: Boolean): String =
        endpoints.setUserActive(userId, isActive)
}
