package com.nurra.islamic.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseCheckTest {

    @Test
    fun testBetaFilteringAndApkAssetExtraction() {
        val releases = listOf(
            GitHubReleaseDto(
                tagName = "v2.0.0-beta",
                prerelease = true,
                draft = false,
                assets = listOf(GitHubAssetDto(name = "Nurra-beta.apk", browserDownloadUrl = "https://github.com/ubayzaid/Nurra/releases/download/v2.0.0-beta/Nurra-beta.apk"))
            ),
            GitHubReleaseDto(
                tagName = "v1.9.0",
                prerelease = false,
                draft = false,
                assets = listOf(
                    GitHubAssetDto(name = "source.zip", browserDownloadUrl = "https://github.com/ubayzaid/Nurra/archive/refs/tags/v1.9.0.zip"),
                    GitHubAssetDto(name = "Nurra-v1.9.0.apk", browserDownloadUrl = "https://github.com/ubayzaid/Nurra/releases/download/v1.9.0/Nurra-v1.9.0.apk")
                )
            )
        )

        // Case 1: includeBeta = false -> Should skip v2.0.0-beta and pick v1.9.0
        val includeBetaFalseReleases = releases.filter { it.draft != true && it.prerelease != true }
        assertEquals(1, includeBetaFalseReleases.size)
        val topStable = includeBetaFalseReleases.first()
        assertEquals("v1.9.0", topStable.tagName)

        val stableApkAsset = topStable.assets?.firstOrNull { it.browserDownloadUrl?.endsWith(".apk", ignoreCase = true) == true }
        assertNotNull(stableApkAsset)
        assertEquals("https://github.com/ubayzaid/Nurra/releases/download/v1.9.0/Nurra-v1.9.0.apk", stableApkAsset?.browserDownloadUrl)

        // Case 2: includeBeta = true -> Should include v2.0.0-beta
        val includeBetaTrueReleases = releases.filter { it.draft != true }
        assertEquals(2, includeBetaTrueReleases.size)
        val topBeta = includeBetaTrueReleases.first()
        assertEquals("v2.0.0-beta", topBeta.tagName)
    }

    @Test
    fun testZipAssetNotSelectedAsApk() {
        val zipOnlyRelease = GitHubReleaseDto(
            tagName = "v1.0.0",
            prerelease = false,
            draft = false,
            assets = listOf(
                GitHubAssetDto(name = "source.zip", browserDownloadUrl = "https://github.com/ubayzaid/Nurra/archive/v1.0.0.zip")
            )
        )

        val apkAsset = zipOnlyRelease.assets?.firstOrNull { it.browserDownloadUrl?.endsWith(".apk", ignoreCase = true) == true }
        assertNull(apkAsset)
    }
}
