package com.nurra.islamic.api

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

@Keep
data class GitHubReleaseDto(
    @SerializedName("tag_name") val tagName: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("body") val body: String? = null,
    @SerializedName("html_url") val htmlUrl: String? = null,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("prerelease") val prerelease: Boolean? = false,
    @SerializedName("draft") val draft: Boolean? = false,
    @SerializedName("assets") val assets: List<GitHubAssetDto>? = null
)

@Keep
data class GitHubAssetDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("browser_download_url") val browserDownloadUrl: String? = null
)

interface GitHubReleaseApiService {
    @GET("repos/ubayzaid/Nurra/releases")
    suspend fun getAllReleases(@Query("per_page") perPage: Int = 20): Response<List<GitHubReleaseDto>>

    @GET("repos/ubayzaid/Nurra/releases/latest")
    suspend fun getLatestRelease(): Response<GitHubReleaseDto>
}
