package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AiMessagePayload(
  val role: String,
  val content: String
)

@JsonClass(generateAdapter = true)
data class NumesChatRequest(
  val messages: List<AiMessagePayload>
)

interface NumesCloudflareApi {
  @Headers("Accept: application/json")
  @POST
  suspend fun sendChat(
    @Url url: String,
    @Body request: NumesChatRequest
  ): Response<ResponseBody>
}

object NumesCloudflareClient {
  val defaultOkHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(120, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .callTimeout(130, TimeUnit.SECONDS)
      .build()
  }

  val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  fun createApi(
    okHttpClient: OkHttpClient = defaultOkHttpClient,
    baseUrl: String = "https://bajaj.ghifaramamo.workers.dev/"
  ): NumesCloudflareApi {
    return Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(NumesCloudflareApi::class.java)
  }
}
