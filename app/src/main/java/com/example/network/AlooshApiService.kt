package com.example.network

import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Url

sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Error(
        val message: String,
        val code: Int? = null,
        val cause: Throwable? = null,
    ) : NetworkResult<Nothing>
}

data class HealthResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("app") val app: String = "",
    @SerializedName("channelsCount") val channelsCount: Int = 0,
)

data class ChannelsResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("count") val count: Int = 0,
    @SerializedName("channels") val channels: List<ChannelDto> = emptyList(),
)

data class ChannelDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("group") val group: String = "OTHER",
    @SerializedName("groupLabel") val groupLabel: String = "",
    @SerializedName("streamUrl") val streamUrl: String = "",
)

interface AlooshApiService {
    @GET("api.php?action=health")
    suspend fun getHealth(): HealthResponse

    @GET("api.php?action=channels")
    suspend fun getChannels(): ChannelsResponse

    @GET
    suspend fun fetchRawPlaylist(@Url playlistUrl: String): ResponseBody
}
