package com.example.network

import com.example.BuildConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    const val DEFAULT_BASE_URL =
        "https://ais-pre-pjz4sq6rsu6a2mrizfjtv3-753876585993.europe-west1.run.app/"

    private const val CONNECT_TIMEOUT_SECONDS = 15L
    private const val READ_TIMEOUT_SECONDS = 20L
    private const val WRITE_TIMEOUT_SECONDS = 20L

    val gson: Gson by lazy {
        GsonBuilder()
            .create()
    }

    private val defaultHeadersInterceptor = Interceptor { chain ->
        val original = chain.request()
        val request = original.newBuilder()
            .header("Accept", "application/json, */*")
            .header("User-Agent", "aloosh-tv/1.0 (Android)")
            .method(original.method, original.body)
            .build()
        chain.proceed(request)
    }

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor(defaultHeadersInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    val retrofit: Retrofit by lazy {
        createRetrofit(DEFAULT_BASE_URL)
    }

    val apiService: AlooshApiService by lazy {
        retrofit.create(AlooshApiService::class.java)
    }

    fun createRetrofit(baseUrl: String = DEFAULT_BASE_URL): Retrofit {
        val normalizedUrl = normalizeBaseUrl(baseUrl)
        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    inline fun <reified T> createService(baseUrl: String = DEFAULT_BASE_URL): T {
        return createRetrofit(baseUrl).create(T::class.java)
    }

    suspend fun <T> safeApiCall(block: suspend () -> T): NetworkResult<T> =
        withContext(Dispatchers.IO) {
            try {
                NetworkResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                NetworkResult.Error(
                    message = "خطأ من الخادم (HTTP ${e.code()})",
                    code = e.code(),
                    cause = e,
                )
            } catch (e: IOException) {
                NetworkResult.Error(
                    message = e.localizedMessage ?: "تعذر الاتصال بالشبكة",
                    cause = e,
                )
            } catch (e: Exception) {
                NetworkResult.Error(
                    message = e.localizedMessage ?: "حدث خطأ غير متوقع",
                    cause = e,
                )
            }
        }

    private fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true),
        ) {
            "Base URL must start with http:// or https://"
        }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }
}
