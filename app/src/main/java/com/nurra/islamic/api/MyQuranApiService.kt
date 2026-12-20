package com.nurra.islamic.api

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface MyQuranApiService {

    // 1. City / Region Endpoints
    @GET("sholat/kota/semua")
    suspend fun getAllCities(): Response<MyQuranResponse<List<CityDto>>>

    @GET("sholat/kota/cari/{query}")
    suspend fun searchCity(@Path("query") query: String): Response<MyQuranResponse<List<CityDto>>>

    // 2. Prayer Schedule Endpoints by City ID & Date (YYYY/MM/DD)
    @GET("sholat/jadwal/{cityId}/{year}/{month}/{day}")
    suspend fun getPrayerSchedule(
        @Path("cityId") cityId: String,
        @Path("year") year: String,
        @Path("month") month: String,
        @Path("day") day: String
    ): Response<MyQuranResponse<PrayerScheduleDetailDto>>

    // 3. Quran Endpoints
    @GET("quran/surah/semua")
    suspend fun getAllSurahs(): Response<List<SurahDto>>

    @GET("quran")
    suspend fun getAllSurahsV3(): Response<MyQuranResponse<List<SurahDto>>>

    @GET("quran/surah/{number}")
    suspend fun getSurahDetail(
        @Path("number") number: Int,
        @Query("limit") limit: Int = 300,
        @Query("page") page: Int = 1
    ): Response<MyQuranResponse<SurahDto>>

    @GET("quran/{number}")
    suspend fun getSurahDetailV3(
        @Path("number") number: Int,
        @Query("limit") limit: Int = 300,
        @Query("page") page: Int = 1
    ): Response<MyQuranResponse<SurahDto>>

    // 4. Doa & Dzikir Endpoints
    @GET("doa/semua")
    suspend fun getAllDoas(): Response<MyQuranResponse<List<DoaDto>>>

    @GET("doa/sumber/quran")
    suspend fun getDoasQuran(): Response<MyQuranResponse<List<DoaDto>>>

    @GET("doa/sumber/hadits")
    suspend fun getDoasHadits(): Response<MyQuranResponse<List<DoaDto>>>

    @GET("doa/sumber/pilihan")
    suspend fun getDoasPilihan(): Response<MyQuranResponse<List<DoaDto>>>

    @GET("doa/sumber/harian")
    suspend fun getDoasHarian(): Response<MyQuranResponse<List<DoaDto>>>

    // 5. Hadis Endpoints
    @GET("hadis/enc/explore")
    suspend fun getHadiths(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<MyQuranResponse<HadithExploreDto>>

    @GET("hadis/enc/random")
    suspend fun getRandomHadith(): Response<MyQuranResponse<HadithDto>>

    @GET("hadis/enc/show/{id}")
    suspend fun getHadithDetail(@Path("id") id: String): Response<MyQuranResponse<HadithDto>>

    @GET("hadis/enc/next/{id}")
    suspend fun getNextHadith(@Path("id") id: String): Response<MyQuranResponse<HadithDto>>

    @GET("hadis/enc/prev/{id}")
    suspend fun getPrevHadith(@Path("id") id: String): Response<MyQuranResponse<HadithDto>>

    // Flexible Raw Json Endpoints for Hadith
    @GET("hadis/enc/random")
    suspend fun getRandomHadithRaw(): Response<JsonElement>

    @GET("hadis/arb/random")
    suspend fun getRandomArbHadithRaw(): Response<JsonElement>

    @GET("hadis/enc/explore")
    suspend fun getHadithsExploreRaw(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<JsonElement>

    @GET("hadis/enc/show/{id}")
    suspend fun getHadithDetailRaw(@Path("id") id: String): Response<JsonElement>

    @GET
    suspend fun getHadithCustomUrlRaw(@Url url: String): Response<JsonElement>

    // 6. Calendar Endpoints
    @GET("cal/today")
    suspend fun getTodayCalendar(): Response<MyQuranResponse<HijriDateDto>>

    // 7. Qibla Bearing Endpoint
    @GET("qibla/{coordinate}")
    suspend fun getQiblaBearing(@Path("coordinate") coordinate: String): Response<MyQuranResponse<QiblaBearingDto>>
}
