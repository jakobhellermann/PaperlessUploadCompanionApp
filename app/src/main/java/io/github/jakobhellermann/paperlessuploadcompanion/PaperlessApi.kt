package io.github.jakobhellermann.paperlessuploadcompanion

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private val json = Json { ignoreUnknownKeys = true }

object PaperlessApi {
    fun create(address: String): PaperlessApiService {
        val baseUrl = buildBaseUrl(address)
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(
                json.asConverterFactory("application/json; charset=UTF8".toMediaType())
            )
            .build()
            .create(PaperlessApiService::class.java)
    }

    private fun buildBaseUrl(address: String): String {
        val trimmed = address.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            "$trimmed/"
        } else {
            "http://$trimmed/"
        }
    }
}

fun String.asBearerToken() = "Token $this"
