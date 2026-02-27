package io.github.jakobhellermann.paperlessuploadcompanion

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

@Serializable data class PostDocumentResponse(@SerialName("task_id") val taskId: String)

interface PaperlessApiService {
    @GET("api/config/")
    suspend fun getConfig(@Header("Authorization") authorization: String): Response<ResponseBody>

    @Multipart
    @POST("api/documents/post_document/")
    suspend fun postDocument(
        @Header("Authorization") authorization: String,
        @Part document: MultipartBody.Part,
    ): Response<PostDocumentResponse>
}
