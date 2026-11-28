package io.github.jqssun.gpssetter.update

import android.content.Context
import android.os.Build
import io.github.jqssun.gpssetter.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject

class UpdateChecker @Inject constructor(private val api: GitHubService) {
    suspend fun getLatestRelease(): Update? = withContext(Dispatchers.IO) {
        val release = runCatching { api.getLatestRelease() }
            .onFailure { Timber.w(it, "Unable to check for updates") }
            .getOrNull() ?: return@withContext null
        val tag = release.tagName ?: return@withContext null
        if (!VersionComparator.isNewer(tag, BuildConfig.VERSION_NAME)) return@withContext null

        val flavor = BuildConfig.FLAVOR.lowercase()
        val abi = Build.SUPPORTED_ABIS.firstOrNull { it in SUPPORTED_ABIS } ?: "universal"
        val apkAssets = release.assets.filter {
            val name = it.name.orEmpty()
            SAFE_APK_NAME.matches(name) &&
                name.contains(flavor, ignoreCase = true) &&
                !name.contains("unsigned", ignoreCase = true) &&
                it.browserDownloadUrl?.startsWith("https://") == true
        }
        val asset = apkAssets.firstOrNull { it.name?.contains(abi) == true }
            ?: apkAssets.firstOrNull { it.name?.contains("universal") == true }
            ?: return@withContext null

        val assetName = asset.name ?: return@withContext null
        val assetUrl = asset.browserDownloadUrl ?: return@withContext null
        Update(
            name = release.name ?: tag,
            changelog = release.body ?: "No release notes provided.",
            timestamp = release.publishedAt.orEmpty(),
            assetUrl = assetUrl,
            assetName = assetName,
            releaseUrl = release.htmlUrl ?: "https://github.com/${BuildConfig.UPDATE_REPOSITORY}/releases",
        )
    }

    fun clearCachedDownloads(context: Context) {
        File(context.externalCacheDir, "updates").deleteRecursively()
    }

    data class Update(
        val name: String,
        val changelog: String,
        val timestamp: String,
        val assetUrl: String,
        val assetName: String,
        val releaseUrl: String,
    )

    private companion object {
        val SUPPORTED_ABIS = setOf("arm64-v8a", "armeabi-v7a", "x86_64")
        val SAFE_APK_NAME = Regex("[A-Za-z0-9][A-Za-z0-9._-]*\\.apk")
    }
}
