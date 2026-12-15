package com.nurra.islamic.api

import com.nurra.islamic.model.ImsakiyahKabKotaResponse
import com.nurra.islamic.model.ImsakiyahProvinsiResponse
import com.nurra.islamic.model.ImsakiyahScheduleResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EQuranApiService {

    @GET("surat")
    suspend fun getAllSurahs(): Response<EQuranListResponse>

    @GET("surat/{nomor}")
    suspend fun getSurahDetail(@Path("nomor") nomor: Int): Response<EQuranDetailResponse>

    @GET("imsakiyah/provinsi")
    suspend fun getImsakiyahProvinsi(): Response<ImsakiyahProvinsiResponse>

    @GET("imsakiyah/kabkota")
    suspend fun getImsakiyahKabKota(
        @Query("provinsi") provinsi: String
    ): Response<ImsakiyahKabKotaResponse>

    @GET("imsakiyah")
    suspend fun getImsakiyahSchedule(
        @Query("provinsi") provinsi: String,
        @Query("kabkota") kabkota: String
    ): Response<ImsakiyahScheduleResponse>
}
