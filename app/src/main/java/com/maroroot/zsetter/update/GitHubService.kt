package com.maroroot.zsetter.update

import retrofit2.http.GET

interface GitHubService {
    @GET("releases/latest")
    suspend fun getLatestRelease(): GitHubRelease
}
