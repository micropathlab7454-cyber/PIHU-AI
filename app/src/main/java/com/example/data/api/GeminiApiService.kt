package com.example.data.api

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun callGemini(
        model: String,
        prompt: String,
        systemInstruction: String? = null,
        responseModalities: List<String>? = null,
        imageConfig: ImageConfig? = null
    ): GenerateContentResponse? {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API Key is missing or default. Please configure GEMINI_API_KEY in the Secrets Panel.")
        }

        val contentPart = Part(text = prompt)
        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(contentPart))),
            systemInstruction = systemInstruction?.let {
                Content(parts = listOf(Part(text = it)))
            },
            generationConfig = if (responseModalities != null || imageConfig != null) {
                GenerationConfig(
                    responseModalities = responseModalities,
                    imageConfig = imageConfig
                )
            } else {
                null
            }
        )

        return try {
            service.generateContent(model, apiKey, request)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
