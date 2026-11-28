package io.github.jqssun.gpssetter.update

import com.google.gson.annotations.SerializedName

data class GitHubRelease(
    @SerializedName("tag_name") val tagName: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("html_url") val htmlUrl: String? = null,
    @SerializedName("assets") val assets: List<Asset> = emptyList(),
    @SerializedName("body") val body: String? = null,
) {
    data class Asset(
        @SerializedName("name") val name: String? = null,
        @SerializedName("browser_download_url") val browserDownloadUrl: String? = null,
    )
}
