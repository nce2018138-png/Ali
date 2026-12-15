package com.example.model

enum class ChannelGroup(val displayName: String, val accentHex: Long) {
    SPORT("القنوات الرياضية", 0xFF00E676),
    OTHER("قنوات أخرى", 0xFF94A3B8),
}

data class SportsChannel(
    val id: String,
    val name: String,
    val group: ChannelGroup,
    val groupLabel: String,
    val streamUrl: String?,
    val qualityLabel: String = "HD",
) {
    val hasPlayableStream: Boolean
        get() = !streamUrl.isNullOrBlank() &&
            (streamUrl.startsWith("http://", ignoreCase = true) ||
                streamUrl.startsWith("https://", ignoreCase = true))

    val streamFormatBadge: String
        get() = when {
            streamUrl == null -> "غير مربوط"
            streamUrl.contains(".m3u8", ignoreCase = true) -> "HLS m3u8"
            streamUrl.contains(".ts", ignoreCase = true) -> "LIVE TS"
            else -> "بث مباشر"
        }
}
