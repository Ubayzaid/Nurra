package com.nurra.islamic.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val BASE_URL = "https://api.myquran.com/v2/"
    private const val MYQURAN_V3_BASE_URL = "https://api.myquran.com/v3/"
    private const val EQURAN_BASE_URL = "https://equran.id/api/v2/"
    private const val GITHUB_BASE_URL = "https://api.github.com/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (com.nurra.islamic.BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val githubOkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Nurra-Android-App/${com.nurra.islamic.BuildConfig.VERSION_NAME}")
                .header("Accept", "application/vnd.github.v3+json")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val apiService: MyQuranApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MyQuranApiService::class.java)
    }

    val myQuranV3ApiService: MyQuranApiService by lazy {
        Retrofit.Builder()
            .baseUrl(MYQURAN_V3_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MyQuranApiService::class.java)
    }

    val eQuranApiService: EQuranApiService by lazy {
        Retrofit.Builder()
            .baseUrl(EQURAN_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EQuranApiService::class.java)
    }

    val gitHubApiService: GitHubReleaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(GITHUB_BASE_URL)
            .client(githubOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GitHubReleaseApiService::class.java)
    }

    suspend fun <T> safeApiCall(
        maxRetries: Int = 3,
        initialDelayMs: Long = 500,
        factor: Double = 2.0,
        block: suspend () -> retrofit2.Response<T>
    ): Result<T> {
        var currentDelay = initialDelayMs
        var lastException: Throwable? = null

        for (attempt in 1..maxRetries) {
            try {
                val response = block()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        return Result.success(body)
                    } else {
                        return Result.failure(IllegalStateException("Respons API kosong (null body)."))
                    }
                }

                val code = response.code()
                if (code == 429) {
                    val retryAfterHeader = response.headers()["Retry-After"]
                    val waitTimeMs = retryAfterHeader?.toLongOrNull()?.times(1000) ?: currentDelay
                    if (attempt < maxRetries) {
                        kotlinx.coroutines.delay(waitTimeMs)
                        currentDelay = (currentDelay * factor).toLong()
                        continue
                    }
                } else if (code in 500..599) {
                    if (attempt < maxRetries) {
                        kotlinx.coroutines.delay(currentDelay)
                        currentDelay = (currentDelay * factor).toLong()
                        continue
                    }
                } else {
                    return Result.failure(IllegalStateException("HTTP $code: ${response.message()}"))
                }
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                lastException = e
                if (attempt < maxRetries) {
                    kotlinx.coroutines.delay(currentDelay)
                    currentDelay = (currentDelay * factor).toLong()
                }
            }
        }
        return Result.failure(lastException ?: IllegalStateException("Gagal menghubungkan ke server setelah $maxRetries percobaan."))
    }
}
